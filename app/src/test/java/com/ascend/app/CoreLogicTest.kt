package com.ascend.app

import com.ascend.app.core.AgentKind
import com.ascend.app.core.AgentRouter
import com.ascend.app.core.UserProfileStore
import com.ascend.app.core.ExpressionCalculator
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

    @Test
    fun calculatorRespectsOperatorPrecedence() { assertEquals("14", ExpressionCalculator.evaluate("2+3*4")) }

    @Test
    fun calculatorSupportsParentheses() { assertEquals("10", ExpressionCalculator.evaluate("(20+10)/3")) }

    @Test
    fun profileHasABoundedMaximumLength() {
        assertEquals(5_000, UserProfileStore.MAX_PROFILE_LENGTH)
    }
}
