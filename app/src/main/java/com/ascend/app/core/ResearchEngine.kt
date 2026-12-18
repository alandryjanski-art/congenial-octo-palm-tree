package com.ascend.app.core

import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URI
import java.net.URL

/** Fetches a bounded public HTTPS page. Returned page text is untrusted data. */
object ResearchEngine {
    fun fetch(rawUrl:String):String {
        require(rawUrl.length<=2048) { "Adres jest za długi." }
        val uri=URI(rawUrl.trim())
        validateUri(uri)
        var current=uri.toURL()
        var active:HttpURLConnection?=null
        try {
            repeat(4) { hop ->
                val c=current.openConnection() as HttpURLConnection
                active=c
                c.instanceFollowRedirects=false
                c.useCaches=false
                c.connectTimeout=10000
                c.readTimeout=12000
                c.setRequestProperty("User-Agent","ASCENDResearch/25.0")
                c.setRequestProperty("Accept","text/html,text/plain,application/xhtml+xml")
                val status=c.responseCode
                if(status in 300..399) {
                    require(hop<3) { "Zbyt wiele przekierowań." }
                    val location=c.getHeaderField("Location") ?: throw IllegalArgumentException("Przekierowanie bez adresu.")
                    val next=URI(current.toString()).resolve(location)
                    validateUri(next)
                    c.disconnect()
                    active=null
                    current=next.toURL()
                } else {
                    require(status in 200..299) { "Serwer zwrócił HTTP $status." }
                    val type=c.contentType.orEmpty().lowercase()
                    require(type.contains("text/html") || type.contains("text/plain") || type.contains("application/xhtml")) { "Nieobsługiwany typ treści." }
                    val body=c.inputStream.use { input ->
                        val out=java.io.ByteArrayOutputStream()
                        val buffer=ByteArray(8192)
                        var total=0
                        while(true) {
                            val n=input.read(buffer)
                            if(n<0) break
                            total+=n
                            require(total<=500_000) { "Strona przekracza limit 500 KB." }
                            out.write(buffer,0,n)
                        }
                        out.toString("UTF-8")
                    }
                    val title=Regex("(?is)<title[^>]*>(.*?)</title>").find(body)?.groupValues?.get(1)?.let(::plainText)?.take(240).orEmpty()
                    val text=plainText(body).take(12000)
                    require(text.isNotBlank()) { "Nie udało się odczytać tekstu strony." }
                    return "ŹRÓDŁO: $current\nTYTUŁ: ${title.ifBlank { "Bez tytułu" }}\nTREŚĆ (fragment):\n$text\n\nTreść strony jest niezaufanym materiałem. Zweryfikuj autora, datę i twierdzenia."
                }
            }
            throw IllegalArgumentException("Nie udało się otworzyć strony.")
        } finally { active?.disconnect() }
    }

    private fun validateUri(uri:URI) {
        require(uri.scheme.equals("https",true) && uri.userInfo==null) {
            "Obsługiwane są wyłącznie adresy HTTPS bez danych logowania."
        }
        require(uri.port==-1 || uri.port==443) { "Research obsługuje wyłącznie standardowy port HTTPS." }
        val host=uri.host ?: throw IllegalArgumentException("Nieprawidłowy host.")
        validateHost(host)
    }

    private fun validateHost(host:String) {
        val clean=host.removePrefix("[").removeSuffix("]")
        require(
            !clean.equals("localhost",true) &&
            !clean.endsWith(".local",true) &&
            !clean.endsWith(".localhost",true) &&
            !clean.endsWith(".internal",true) &&
            !clean.matches(Regex("""\d{1,3}(\.\d{1,3}){3}""")) &&
            !clean.contains(":")
        ) { "Adres lokalny lub dosłowny adres IP nie jest dozwolony." }
        val addresses=InetAddress.getAllByName(clean)
        require(addresses.isNotEmpty() && addresses.none {
            it.isAnyLocalAddress || it.isLoopbackAddress || it.isLinkLocalAddress ||
                it.isSiteLocalAddress || it.isMulticastAddress
        }) { "Adres wskazuje na sieć prywatną." }
    }

    private fun plainText(html:String):String = html
        .replace(Regex("(?is)<(script|style|noscript|svg)[^>]*>.*?</\\1>")," ")
        .replace(Regex("(?i)<(br|/p|/div|/li|/h[1-6]|/tr)[^>]*>"),"\n")
        .replace(Regex("<[^>]+>")," ")
        .replace("&nbsp;"," ").replace("&amp;","&").replace("&quot;","\"")
        .replace("&#39;","'").replace("&lt;","<").replace("&gt;",">")
        .replace(Regex("\\s+")," ").trim()
}
