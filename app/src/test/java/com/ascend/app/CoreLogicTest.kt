package com.ascend.app

import com.ascend.app.core.AgentKind
import com.ascend.app.core.AgentRouter
import com.ascend.app.learning.ReviewState
import com.ascend.app.learning.SpacedRepetition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreLogicTest {
    @Test fun learningPromptRoutesToLearningAgent() {
        assertEquals(AgentKind.LEARNING, AgentRouter.route("Wyjaśnij mi chemię").agent)
    }
    @Test fun planningPromptRoutesToPlanningAgent() {
        assertEquals(AgentKind.PLANNING, AgentRouter.route("Zaplanuj mój dzień").agent)
    }
    @Test fun researchPromptRoutesToResearchAgent() {
        assertEquals(AgentKind.RESEARCH, AgentRouter.route("Wyszukaj źródła o astronomii").agent)
    }
    @Test fun projectPromptRoutesToProjectAgent() {
        assertEquals(AgentKind.PROJECTS, AgentRouter.route("Pokaż postęp projektu").agent)
    }
    @Test fun unknownPromptUsesGeneralAgent() {
        assertEquals(AgentKind.GENERAL, AgentRouter.route("Opowiedz ciekawostkę").agent)
    }
    @Test fun failedRecallSchedulesTomorrow() {
        val now = 1_000_000L
        val result = SpacedRepetition.review(ReviewState(), 1, now)
        assertEquals(1, result.intervalDays)
        assertEquals(now + 86_400_000L, result.dueAt)
        assertEquals(0, result.repetitions)
    }
    @Test fun successfulRecallIncreasesRepetitionCount() {
        val result = SpacedRepetition.review(ReviewState(), 4, 1000L)
        assertEquals(1, result.repetitions)
        assertTrue(result.dueAt > 1000L)
    }
    @Test fun repeatedSuccessfulRecallUsesLongerInterval() {
        val first = SpacedRepetition.review(ReviewState(), 5, 1000L)
        val second = SpacedRepetition.review(first, 5, first.dueAt)
        assertTrue(second.intervalDays > first.intervalDays)
        assertEquals(2, second.repetitions)
    }
    @Test(expected = IllegalArgumentException::class)
    fun invalidRecallQualityIsRejected() {
        SpacedRepetition.review(ReviewState(), 6, 1000L)
    }
}
