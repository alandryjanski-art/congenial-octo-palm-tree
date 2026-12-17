package com.ascend.app.research

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URLEncoder
import java.net.URL

data class ResearchResult(val title: String, val summary: String, val url: String)

class WikipediaResearch {
    fun search(query: String, language: String = "pl"): List<ResearchResult> {
        require(query.isNotBlank()) { "Wpisz temat wyszukiwania." }
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        val url = URL("https://$language.wikipedia.org/w/api.php?action=query&generator=search&gsrsearch=$encoded&gsrlimit=8&prop=extracts&exintro=1&explaintext=1&format=json")
        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"; connectTimeout = 12000; readTimeout = 20000
            setRequestProperty("User-Agent", "ASCEND-Android/3.0 (educational research app)")
        }
        try {
            if (connection.responseCode !in 200..299) throw IllegalStateException("Wyszukiwanie nie powiodło się (HTTP ${connection.responseCode}).")
            val root = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            val pages = root.optJSONObject("query")?.optJSONObject("pages") ?: return emptyList()
            val results = mutableListOf<ResearchResult>()
            val keys = pages.keys()
            while (keys.hasNext()) {
                val page = pages.getJSONObject(keys.next())
                val title = page.optString("title")
                val summary = page.optString("extract")
                val pageId = page.optLong("pageid")
                if (title.isNotBlank()) results += ResearchResult(title, summary.take(1200), "https://$language.wikipedia.org/?curid=$pageId")
            }
            return results
        } finally { connection.disconnect() }
    }
}
