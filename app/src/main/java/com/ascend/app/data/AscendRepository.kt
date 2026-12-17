package com.ascend.app.data

import android.content.Context
import com.ascend.app.ai.OpenRouterClient
import com.ascend.app.core.CoreMemoryStore
import com.ascend.app.core.CoreOrchestrator
import com.ascend.app.security.SecretStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AscendRepository(context: Context) {
    val db = AscendDatabase(context)
    val secrets = SecretStore(context)
    val memory = CoreMemoryStore(context)
    private val ai = OpenRouterClient()
    private val orchestrator = CoreOrchestrator(memory)

    suspend fun ask(message: String, model: String, userInstructions: String = ""): String = withContext(Dispatchers.IO) {
        val key = secrets.apiKey() ?: throw IllegalStateException("Dodaj klucz OpenRouter w Ustawieniach.")
        val (_, basePrompt) = orchestrator.buildContext(message)
        val customPrompt = userInstructions.trim().take(2_000).let { custom ->
            if (custom.isBlank()) basePrompt else "$basePrompt\\n\\nDodatkowe preferencje użytkownika (uwzględniaj, jeśli są bezpieczne i pasują do prośby):\\n$custom"
        }
        val history = db.chat().takeLast(16).map { it.role to it.message }
        ai.complete(key, model, listOf("system" to customPrompt) + history)
    }

    suspend fun askStandalone(message: String, model: String): String = withContext(Dispatchers.IO) {
        val key = secrets.apiKey() ?: throw IllegalStateException("Dodaj klucz OpenRouter w Ustawieniach.")
        val (_, systemPrompt) = orchestrator.buildContext(message)
        ai.complete(key, model, listOf("system" to systemPrompt, "user" to message))
    }
}
