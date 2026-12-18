package com.ascend.app.ai

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URI
import java.net.URL

data class AiProviderConfig(val id:String,val displayName:String,val endpoint:String,val model:String,val enabled:Boolean=true,val priority:Int=100)
data class ProviderResult(val providerId:String,val model:String,val text:String)
interface AiProviderAdapter { val providerId:String; fun complete(apiKey:String,config:AiProviderConfig,messages:List<Pair<String,String>>):ProviderResult }

class OpenAiCompatibleAdapter(override val providerId:String):AiProviderAdapter {
    override fun complete(apiKey:String,config:AiProviderConfig,messages:List<Pair<String,String>>):ProviderResult {
        require(apiKey.isNotBlank() && apiKey.length<=512)
        require(config.id==providerId && config.model.isNotBlank() && config.model.length<=180)
        val endpoint=ProviderEndpointPolicy.validate(config.endpoint)
        val body=JSONObject().put("model",config.model.trim()).put("messages",JSONArray().apply {
            messages.takeLast(40).forEach { (role,content) ->
                require(role in setOf("system","user","assistant"))
                put(JSONObject().put("role",role).put("content",content.take(24_000)))
            }
        }).put("temperature",0.4).put("stream",false)
        val connection=(URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod="POST";connectTimeout=15_000;readTimeout=90_000;instanceFollowRedirects=false;doOutput=true
            setRequestProperty("Authorization","Bearer "+apiKey);setRequestProperty("Content-Type","application/json");setRequestProperty("Accept","application/json")
        }
        try {
            connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code=connection.responseCode
            val stream=if(code in 200..299) connection.inputStream else connection.errorStream
            val response=stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText().take(100_000) }.orEmpty()
            if(code !in 200..299) {
                val detail=runCatching { JSONObject(response).optJSONObject("error")?.optString("message") }.getOrNull().orEmpty().take(500)
                throw IllegalStateException("Dostawca "+config.displayName+" zwrócił HTTP "+code+". "+detail)
            }
            val text=JSONObject(response).getJSONArray("choices").getJSONObject(0).getJSONObject("message").optString("content")
            return ProviderResult(providerId,config.model,text.ifBlank { "Model zwrócił pustą odpowiedź." })
        } finally { connection.disconnect() }
    }
}

object ProviderEndpointPolicy {
    fun validate(value:String):String {
        require(value.length<=500)
        val uri=URI(value.trim())
        require(uri.scheme?.lowercase()=="https") { "Dostawca musi używać HTTPS." }
        require(uri.userInfo==null && uri.query==null && uri.fragment==null)
        val host=uri.host?.lowercase() ?: throw IllegalArgumentException("Nieprawidłowy host dostawcy.")
        require(host!="localhost" && !host.endsWith(".localhost") && host!="0.0.0.0" && !host.endsWith(".local"))
        val addresses=runCatching { InetAddress.getAllByName(host).toList() }.getOrDefault(emptyList())
        require(addresses.none { it.isAnyLocalAddress || it.isLoopbackAddress || it.isLinkLocalAddress || it.isSiteLocalAddress || it.isMulticastAddress }) { "Prywatne i lokalne adresy dostawców są zablokowane." }
        require(uri.path.endsWith("/chat/completions")) { "Endpoint musi kończyć się na /chat/completions." }
        return uri.toASCIIString()
    }
}

/** Explicit registry. A provider is contacted only when enabled and its own key exists. */
class AiProviderRegistry {
    private val adapters=listOf("openrouter","openai","groq","together","mistral","deepseek","fireworks","custom").associateWith { OpenAiCompatibleAdapter(it) }
    fun adapter(id:String):AiProviderAdapter=adapters[id.lowercase()] ?: throw IllegalArgumentException("Nieobsługiwany dostawca: "+id)
    fun builtIns():List<AiProviderConfig> = listOf(
        AiProviderConfig("openrouter","OpenRouter","https://openrouter.ai/api/v1/chat/completions","openai/gpt-4o-mini"),
        AiProviderConfig("openai","OpenAI","https://api.openai.com/v1/chat/completions","gpt-4o-mini",false),
        AiProviderConfig("groq","Groq","https://api.groq.com/openai/v1/chat/completions","llama-3.3-70b-versatile",false),
        AiProviderConfig("together","Together AI","https://api.together.xyz/v1/chat/completions","meta-llama/Llama-3.3-70B-Instruct-Turbo",false),
        AiProviderConfig("mistral","Mistral","https://api.mistral.ai/v1/chat/completions","mistral-small-latest",false),
        AiProviderConfig("deepseek","DeepSeek","https://api.deepseek.com/chat/completions","deepseek-chat",false),
        AiProviderConfig("fireworks","Fireworks AI","https://api.fireworks.ai/inference/v1/chat/completions","accounts/fireworks/models/llama-v3p3-70b-instruct",false)
    )
}

class AiProviderRouter(private val registry:AiProviderRegistry=AiProviderRegistry()) {
    fun complete(configs:List<AiProviderConfig>,keyFor:(String)->String?,messages:List<Pair<String,String>>):ProviderResult {
        val failures=mutableListOf<String>()
        for(config in configs.filter { it.enabled }.sortedBy { it.priority }) {
            val key=keyFor(config.id)
            if(key.isNullOrBlank()) { failures.add(config.displayName+": brak klucza");continue }
            try { return registry.adapter(config.id).complete(key,config,messages) }
            catch(error:Exception) { failures.add(config.displayName+": "+(error.message ?: "błąd").take(240)) }
        }
        throw IllegalStateException("Żaden skonfigurowany dostawca AI nie odpowiedział. "+failures.joinToString(" | "))
    }
}
