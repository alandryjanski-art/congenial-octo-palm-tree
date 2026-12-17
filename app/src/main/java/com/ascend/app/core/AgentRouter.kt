package com.ascend.app.core

enum class AgentKind { GENERAL, PLANNING, LEARNING, RESEARCH, PROJECTS }

data class AgentDecision(val agent: AgentKind, val reason: String, val systemInstruction: String)

object AgentRouter {
    fun route(message: String): AgentDecision {
        val text = message.lowercase()
        return when {
            listOf("wyjaśnij", "naucz", "lekcja", "zadanie z", "sprawdzian", "chemia", "matematyka", "historia").any(text::contains) ->
                AgentDecision(AgentKind.LEARNING, "Wykryto intencję nauki", "Jesteś nauczycielem. Wyjaśniaj etapami, sprawdzaj zrozumienie i nie podawaj niepewnych faktów jako pewników.")
            listOf("zaplanuj", "plan dnia", "harmonogram", "priorytet", "co mam zrobić").any(text::contains) ->
                AgentDecision(AgentKind.PLANNING, "Wykryto planowanie", "Jesteś planistą. Zamieniaj cele na konkretne, realistyczne kroki i uwzględniaj priorytety.")
            listOf("źródła", "research", "zbadaj", "wyszukaj", "analiza informacji").any(text::contains) ->
                AgentDecision(AgentKind.RESEARCH, "Wykryto research", "Jesteś analitykiem. Oddzielaj fakty, interpretacje i niepewność. Nie wymyślaj źródeł.")
            listOf("projekt", "etap", "kamień milowy", "postęp").any(text::contains) ->
                AgentDecision(AgentKind.PROJECTS, "Wykryto zarządzanie projektem", "Jesteś kierownikiem projektu. Rozbijaj pracę na etapy, zależności i mierzalne rezultaty.")
            else -> AgentDecision(AgentKind.GENERAL, "Domyślna obsługa", "Jesteś asystentem ASCEND. Odpowiadaj po polsku, konkretnie i uczciwie.")
        }
    }
}
