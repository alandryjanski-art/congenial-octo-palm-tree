package com.ascend.app

import com.ascend.app.core.*
import org.junit.Assert.*
import org.junit.Test

class AscendRuntimePolicyTest {
    @Test fun simpleRequestDoesNotSpawnAgents() {
        assertFalse(AgentPlanningPolicy.plan("Cześć, jak się masz?").delegated)
    }
    @Test fun complexRequestGetsBoundedSpecialists() {
        val plan=AgentPlanningPolicy.plan("Zaprojektuj i zbuduj kompletną architekturę, opracuj strategię i dokładnie przeanalizuj rozwiązanie")
        assertTrue(plan.delegated)
        assertTrue(plan.work.size in 2..4)
        assertEquals(AgentRole.PLANNER,plan.work.first().role)
    }
    @Test fun externalAndDestructiveActionsRequireConfirmation() {
        val external=AutonomyPolicy.assess(ActionRisk.EXTERNAL,AutonomyLevel.MAXIMUM,true)
        assertTrue(external.requiresConfirmation)
        assertFalse(external.allowed)
        assertTrue(AutonomyPolicy.mayExecute(external,true))
        assertFalse(AutonomyPolicy.mayExecute(external,false))
    }
    @Test fun readOnlyWorkCanRunWithoutConfirmation() {
        val decision=AutonomyPolicy.assess(ActionRisk.READ_ONLY,AutonomyLevel.MAXIMUM,false)
        assertTrue(AutonomyPolicy.mayExecute(decision,false))
    }
    @Test fun workflowBudgetsRejectUnboundedValues() {
        assertEquals(4,WorkflowBudget().validated().maxAgentCalls)
        assertThrows(IllegalArgumentException::class.java) { WorkflowBudget(maxAgentCalls=1000).validated() }
    }
    @Test fun modelRouterNeverSelectsUnavailableOrIncapableModel() {
        val candidates=listOf(ModelCandidate("gateway-a","cheap",false,true,100,0),ModelCandidate("gateway-b","tool-model",true,true,800,2),ModelCandidate("gateway-c","offline",true,false,1,0))
        assertEquals("tool-model",ModelSelectionPolicy.choose(candidates,true)?.model)
    }
    @Test fun appChangeProposalIsScopedAndRequiresApproval() {
        val valid=UiChangeProposal("Nowy motyw","Dodaj ciemny motyw.",UiChangeType.THEME,listOf("app/src/main/java/com/ascend/app/Theme.kt"))
        assertTrue(AppChangePolicy.validate(valid).isEmpty())
        val unsafe=valid.copy(files=listOf("../../local.properties"),requiresApproval=false)
        assertTrue(AppChangePolicy.validate(unsafe).isNotEmpty())
    }
}
