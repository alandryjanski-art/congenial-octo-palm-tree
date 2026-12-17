package com.ascend.app.ai

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL\nimport kotlinx.coroutines.Dispatchers\nimport kotlinx.coroutines.withContext

class OpenRouterClient {
    fun complete(apiKey: String, model: String, messages: List<Pair<String,String>>): String {
        val body = JSONObject().put("model", model).put("messages", JSONArray().apply {
            messages.forEach { (role, content) -> put(JSONObject().put("role",role).put("content",content)) }
        }).put("temperature",0.6).put("stream",false)
        val connection = (URL("https://openrouter.ai/api/v1/chat/completions").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20000
            readTimeout = 60000
            doOutput = true
            setRequestProperty("Authorization","Bearer $apiKey")
            setRequestProperty("Content-Type","application/json")
            setRequestProperty("HTTP-Referer","https://github.com/alandryjanski-art/congenial-octo-palm-tree")
            setRequestProperty("X-Title","ASCEND Android")
        }
        try {
            connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val response = stream.bufferedReader().use { it.readText() }
            if (code !in 200..299) {
                val providerMessage = runCatching { JSONObject(response).getJSONObject("error").optString("message") }.getOrDefault("")
                val friendly = when(code) {
                    400 -> "Nieprawidłowe żądanie lub identyfikator modelu. Sprawdź nazwę modelu."
                    401 -> "Klucz OpenRouter jest nieprawidłowy. Zapisz poprawny klucz w Ustawieniach."
                    402 -> "Konto OpenRouter nie ma wystarczającego limitu lub środków dla tego modelu."
                    403 -> "Dostęp do wybranego modelu został odrzucony przez dostawcę."
                    404 -> "Nie znaleziono modelu. Sprawdź identyfikator modelu w Ustawieniach."
                    429 -> "Przekroczono limit zapytań lub limit darmowego modelu. Odczekaj chwilę albo wybierz inny model."
                    in 500..599 -> "Usługa AI ma chwilowy problem. Spróbuj ponownie później."
                    else -> "Żądanie AI nie powiodło się (HTTP $code)."
                }
                throw IllegalStateException(if(providerMessage.isBlank()) friendly else "$friendly Szczegóły: $providerMessage")
            }
            return JSONObject(response).getJSONArray("choices").getJSONObject(0).getJSONObject("message").optString("content").ifBlank { "Model zwrócił pustą odpowiedź." }
        } finally { connection.disconnect() }
    }
}
