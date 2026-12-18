package com.ascend.app.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class OpenRouterClient {
    fun complete(apiKey: String, model: String, messages: List<Pair<String, String>>): String {
        val connection = connection(apiKey, requestBody(model, messages, false))
        try {
            val code = connection.responseCode
            val response = readResponse(connection, code)
            if (code !in 200..299) throw providerError(code, response)
            return JSONObject(response).getJSONArray("choices").getJSONObject(0)
                .getJSONObject("message").optString("content")
                .ifBlank { "Model zwrócił pustą odpowiedź." }
        } finally {
            connection.disconnect()
        }
    }

    suspend fun stream(
        apiKey: String,
        model: String,
        messages: List<Pair<String, String>>,
        onDelta: suspend (String) -> Unit
    ): String = withContext(Dispatchers.IO) {
        val connection = connection(apiKey, requestBody(model, messages, true))
        val answer = StringBuilder()
        try {
            val code = connection.responseCode
            if (code !in 200..299) {
                val response = connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                throw providerError(code, response)
            }
            connection.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                while (true) {
                    val line = reader.readLine() ?: break
                    if (!line.startsWith("data:")) continue
                    val payload = line.removePrefix("data:").trim()
                    if (payload.isBlank() || payload == "[DONE]") continue
                    val json = runCatching { JSONObject(payload) }.getOrNull() ?: continue
                    json.optJSONObject("error")?.let { error ->
                        throw IllegalStateException(error.optString("message").ifBlank { "Dostawca AI przerwał generowanie." })
                    }
                    val delta = json.optJSONArray("choices")
                        ?.optJSONObject(0)
                        ?.optJSONObject("delta")
                        ?.optString("content")
                        .orEmpty()
                    if (delta.isNotEmpty()) {
                        answer.append(delta)
                        onDelta(delta)
                    }
                }
            }
            answer.toString().ifBlank { "Model zwrócił pustą odpowiedź." }
        } finally {
            connection.disconnect()
        }
    }

    /**
     * Executes OpenAI-compatible function calls returned as streamed SSE deltas.
     * Tool arguments are accumulated by index, validated as JSON, and bounded to four rounds.
     */
    suspend fun streamWithTools(
        apiKey: String,
        model: String,
        messages: List<Pair<String, String>>,
        tools: JSONArray,
        temperature: Double = 0.4,
        maxTokens: Int = 4_096,
        executeTool: suspend (String, JSONObject) -> String,
        onDelta: suspend (String) -> Unit
    ): String = withContext(Dispatchers.IO) {
        val history = JSONArray().apply {
            messages.forEach { (role, content) -> put(JSONObject().put("role", role).put("content", content)) }
        }
        repeat(4) { round ->
            val body = JSONObject()
                .put("model", model.trim())
                .put("messages", history)
                .put("tools", tools)
                .put("tool_choice", "auto")
                .put("temperature", temperature.coerceIn(0.0, 1.5))
                .put("max_tokens", maxTokens.coerceIn(512, 8_192))
                .put("stream", true)
            val connection = connection(apiKey, body)
            val answer = StringBuilder()
            val calls = sortedMapOf<Int, JSONObject>()
            try {
                val code = connection.responseCode
                if (code !in 200..299) {
                    val response = connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                    throw providerError(code, response)
                }
                connection.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                    while (true) {
                        val line = reader.readLine() ?: break
                        if (!line.startsWith("data:")) continue
                        val payload = line.removePrefix("data:").trim()
                        if (payload.isBlank() || payload == "[DONE]") continue
                        val json = runCatching { JSONObject(payload) }.getOrNull() ?: continue
                        json.optJSONObject("error")?.let { error ->
                            throw IllegalStateException(error.optString("message").ifBlank { "Dostawca AI przerwał generowanie." })
                        }
                        val delta = json.optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("delta") ?: continue
                        delta.optString("content").takeIf { it.isNotEmpty() }?.let { text -> answer.append(text); onDelta(text) }
                        val partialCalls = delta.optJSONArray("tool_calls") ?: continue
                        for (i in 0 until partialCalls.length()) {
                            val part = partialCalls.optJSONObject(i) ?: continue
                            val index = part.optInt("index", i)
                            val target = calls.getOrPut(index) {
                                JSONObject().put("id", "").put("type", "function")
                                    .put("function", JSONObject().put("name", "").put("arguments", ""))
                            }
                            if (part.has("id")) target.put("id", target.optString("id") + part.optString("id"))
                            part.optJSONObject("function")?.let { source ->
                                val targetFunction = target.getJSONObject("function")
                                if (source.has("name")) targetFunction.put("name", targetFunction.optString("name") + source.optString("name"))
                                if (source.has("arguments")) targetFunction.put("arguments", targetFunction.optString("arguments") + source.optString("arguments"))
                            }
                        }
                    }
                }
            } finally {
                connection.disconnect()
            }
            if (calls.isEmpty()) {
                val result = answer.toString().ifBlank { "Model zwrócił pustą odpowiedź." }
                return@withContext result
            }
            if (round == 3) throw IllegalStateException("AI osiągnęło limit czterech rund narzędzi. Podziel zadanie na mniejsze kroki.")
            ToolCallBatchValidator.validateIds(calls.values.map { it.optString("id") })
            require(calls.values.all { call ->
                val name=call.optJSONObject("function")?.optString("name").orEmpty()
                name.matches(Regex("[A-Za-z0-9_]{1,80}"))
            }) { "Model zwrócił wywołanie narzędzia z nieprawidłową nazwą." }
            val toolCalls = JSONArray()
            calls.values.forEach(toolCalls::put)
            history.put(JSONObject().put("role", "assistant")
                .put("content", if (answer.isEmpty()) JSONObject.NULL else answer.toString())
                .put("tool_calls", toolCalls))
            for (call in calls.values) {
                val id = call.optString("id")
                val function = call.optJSONObject("function") ?: JSONObject()
                val name = function.optString("name")
                val rawArguments = function.optString("arguments", "{}")
                val result = try {
                    require(name.matches(Regex("[A-Za-z0-9_]{1,80}"))) { "Wywołanie narzędzia zawiera nieprawidłową nazwę." }
                    require(rawArguments.length <= 16_000) { "Argumenty narzędzia przekraczają limit 16 KB." }
                    val args = JSONObject(rawArguments)
                    executeTool(name, args)
                } catch (error: Exception) {
                    "Narzędzie nie wykonało zadania: " + (error.message ?: "nieprawidłowe wywołanie")
                }
                history.put(JSONObject().put("role", "tool").put("tool_call_id", id).put("content", result.take(12_000)))
            }
        }
        "Nie udało się zakończyć zadania."
    }

    private fun requestBody(model: String, messages: List<Pair<String, String>>, stream: Boolean) =
        JSONObject().put("model", model.trim()).put("messages", JSONArray().apply {
            messages.forEach { (role, content) -> put(JSONObject().put("role", role).put("content", content)) }
        }).put("temperature", 0.6).put("stream", stream)

    private fun connection(apiKey: String, body: JSONObject): HttpURLConnection =
        (URL("https://openrouter.ai/api/v1/chat/completions").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20_000
            readTimeout = 120_000
            doOutput = true
            setRequestProperty("Authorization", "Bearer $apiKey")
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", if (body.optBoolean("stream")) "text/event-stream" else "application/json")
            setRequestProperty("HTTP-Referer", "https://github.com/alandryjanski-art/congenial-octo-palm-tree")
            setRequestProperty("X-Title", "ASCEND AI")
            outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
        }

    private fun readResponse(connection: HttpURLConnection, code: Int): String {
        val stream = if (code in 200..299) connection.inputStream else connection.errorStream
        return stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
    }

    private fun providerError(code: Int, response: String): IllegalStateException {
        val providerMessage = runCatching {
            JSONObject(response).getJSONObject("error").optString("message")
        }.getOrDefault("")
        val friendly = when (code) {
            400 -> "Nieprawidłowe żądanie lub identyfikator modelu. Sprawdź nazwę modelu."
            401 -> "Klucz OpenRouter jest nieprawidłowy. Zapisz poprawny klucz w Ustawieniach."
            402 -> "Konto OpenRouter nie ma wystarczającego limitu lub środków dla tego modelu."
            403 -> "Dostęp do wybranego modelu został odrzucony przez dostawcę."
            404 -> "Nie znaleziono modelu. Sprawdź identyfikator modelu w Ustawieniach."
            429 -> "Przekroczono limit zapytań lub limit modelu. Odczekaj chwilę albo wybierz inny model."
            in 500..599 -> "Usługa AI ma chwilowy problem. Spróbuj ponownie później."
            else -> "Żądanie AI nie powiodło się (HTTP $code)."
        }
        return IllegalStateException(if (providerMessage.isBlank()) friendly else "$friendly Szczegóły: $providerMessage")
    }
}


/** Rejects malformed or duplicate provider IDs before any tool result is sent back. */
object ToolCallBatchValidator {
    fun validateIds(ids:List<String>,maxCalls:Int=8) {
        require(maxCalls in 1..32) { "Nieprawidłowy limit wywołań narzędzi." }
        require(ids.size<=maxCalls) { "Model zwrócił zbyt wiele wywołań narzędzi w jednej rundzie (limit: $maxCalls)." }
        require(ids.size==ids.toSet().size) { "Model zwrócił powielone identyfikatory wywołań narzędzi." }
        require(ids.all { id -> id.isNotBlank() && id!="null" && id.length<=128 && id.none { it.isWhitespace() } }) {
            "Model zwrócił wywołanie narzędzia bez prawidłowego identyfikatora."
        }
    }
}
