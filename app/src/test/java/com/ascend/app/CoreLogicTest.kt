package com.ascend.app

import com.ascend.app.core.AgentKind
import com.ascend.app.core.AgentRouter
import org.junit.Assert.assertEquals
import org.junit.Test

class CoreLogicTest {
    @Test
    fun learningRequestsStayInsideTheChatAndUseLearningGuidance() {
        assertEquals(AgentKind.LEARNING, AgentRouter.route("Wyjaśnij mi chemię").agent)
    }

    @Test
    fun planningRequestsUsePlanningGuidance() {
        assertEquals(AgentKind.PLANNING, AgentRouter.route("Zaplanuj mój dzień").agent)
    }

    @Test
    fun researchRequestsUseResearchGuidance() {
        assertEquals(AgentKind.RESEARCH, AgentRouter.route("Znajdź źródła o astronomii").agent)
    }

    @Test
    fun ordinaryConversationUsesGeneralAssistant() {
        assertEquals(AgentKind.GENERAL, AgentRouter.route("Opowiedz ciekawostkę").agent)
    }
}
