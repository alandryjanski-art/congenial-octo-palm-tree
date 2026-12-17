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
