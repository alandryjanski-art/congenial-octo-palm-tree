package com.ascend.app

import com.ascend.app.core.*
import org.junit.Assert.*
import org.junit.Test

class IntelligenceTest {
    @Test fun explicitGoalIsClassifiedAsGoal() { assertEquals(MemoryCategory.GOAL, MemoryIntelligence.assess("Cel", "Moim celem jest nauczyć się programowania").category) }
    @Test fun secretsAreNeverApprovedForAutomaticMemory() { assertTrue(MemoryIntelligence.assess("Dane", "Mój API key").requiresConfirmation) }
    @Test fun goalBreakdownHasOrderedSteps() { assertEquals((1..5).toList(), GoalPlanner.breakdown("Zbudować aplikację").map { it.order }) }
    @Test fun studyCardsParseSimpleDefinitions() { assertEquals(1, LearningEngine.cardsFromText("Atom - najmniejsza część pierwiastka").size) }
    @Test fun complexTasksGetReviewStage() { assertTrue(AgentCoordinator.delegate("Wielki projekt", 8).any { it.role == "reviewer" }) }
    @Test fun budgetGuardStopsOverspending() { assertFalse(ModelCostGuard.allowed(1000, 500, 100)) }
    @Test fun knowledgeMatcherUsesJaccardOverlap() { assertTrue(KnowledgeMatcher.overlap("historia Polski", "historia Europy") > 0.2) }
    @Test fun qualityCheckFlagsUnsupportedCertainty() { assertTrue(ResponseQuality.inspect("Na pewno to prawda", false).warnings.isNotEmpty()) }
}
