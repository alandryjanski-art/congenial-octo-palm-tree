package com.ascend.app.data

import android.content.Context
import com.ascend.app.ai.OpenRouterClient
import com.ascend.app.security.SecretStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AscendRepository(context: Context) {
    val db = AscendDatabase(context)
    val secrets = SecretStore(context)
    private val ai = OpenRouterClient()

    suspend fun ask(message: String, model: String): String = withContext(Dispatchers.IO) {
        val key = secrets.apiKey() ?: throw IllegalStateException("Dodaj klucz OpenRouter w Ustawieniach.")
        val history = db.chat().takeLast(16).map { it.role to it.message }
        ai.complete(key, model, listOf("system" to "Jesteś asystentem ASCEND. Odpowiadaj po polsku, konkretnie i uczciwie. Nie udawaj wykonania działań, których nie wykonałeś. Pomagaj w nauce, planowaniu i projektach. Dostosuj wyjaśnienia do ucznia szkoły podstawowej.") + history + ("user" to message))
    }
}
