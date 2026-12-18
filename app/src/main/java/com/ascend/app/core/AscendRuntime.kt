package com.ascend.app.core

/**
 * Runtime policies shared by orchestration, model selection and future app-extension tooling.
 * These policies are deterministic so they can be tested without network access.
 */
enum class ActionRisk { READ_ONLY, LOCAL_REVERSIBLE, EXTERNAL, DESTRUCTIVE, SECURITY_SENSITIVE, FINANCIAL }
enum class AutonomyLevel { ASSISTED, PROACTIVE, DELEGATED, MAXIMUM }

data class ActionDecision(val allowed:Boolean,val requiresConfirmation:Boolean,val reason:String)

object AutonomyPolicy {
    fun assess(risk:ActionRisk, level:AutonomyLevel, explicitlyRequested:Boolean):ActionDecision = when(risk) {
        ActionRisk.READ_ONLY -> ActionDecision(true,false,"Operacja tylko do odczytu.")
        ActionRisk.LOCAL_REVERSIBLE -> ActionDecision(true,false,"Lokalna, odwracalna operacja w ramach nadanych uprawnień.")
        ActionRisk.EXTERNAL -> ActionDecision(false,true,"Działanie zewnętrzne wymaga osobnego potwierdzenia.")
        ActionRisk.DESTRUCTIVE -> ActionDecision(false,true,"Zmiana destrukcyjna wymaga potwierdzenia i możliwości odzyskania danych.")
        ActionRisk.SECURITY_SENSITIVE -> ActionDecision(false,true,"Zmiana bezpieczeństwa lub uprawnień wymaga potwierdzenia.")
        ActionRisk.FINANCIAL -> ActionDecision(false,true,"Operacja finansowa nie może być wykonywana samodzielnie.")
    }

    fun mayExecute(decision:ActionDecision, userConfirmed:Boolean):Boolean =
        decision.allowed || (decision.requiresConfirmation && userConfirmed)
}

data class WorkflowBudget(
    val maxAgentCalls:Int=4,
    val maxToolRounds:Int=4,
    val maxInputCharacters:Int=8_000,
    val maxAgentOutputCharacters:Int=2_200,
    val maxTotalOutputCharacters:Int=8_800
) {
    fun validated():WorkflowBudget {
        require(maxAgentCalls in 1..8)
        require(maxToolRounds in 1..6)
        require(maxInputCharacters in 500..20_000)
        require(maxAgentOutputCharacters in 300..5_000)
        require(maxTotalOutputCharacters in maxAgentOutputCharacters..30_000)
        return this
    }
}

enum class AgentRole { PLANNER, RESEARCHER, SPECIALIST, ANALYST, REVIEWER }
data class AgentWork(val role:AgentRole,val objective:String)
data class AgentPlan(val complexity:Int,val delegated:Boolean,val work:List<AgentWork>)

object AgentPlanningPolicy {
    fun plan(message:String):AgentPlan {
        val text=message.lowercase()
        val signals=listOf("zaprojektuj","zbuduj","opracuj","przygotuj kompletn","porównaj warianty","strategię","wiel etap","wieloetap","dokładnie przeanalizuj","rozbuduj","architektur","zaimplementuj","zaplanuj")
        val complexity=(signals.count(text::contains)*2 + (message.length/700)).coerceIn(1,10)
        if(complexity<=2) return AgentPlan(complexity,false,emptyList())
        val work=mutableListOf(AgentWork(AgentRole.PLANNER,"Rozbij zadanie na etapy, zależności i kryteria ukończenia."))
        if(complexity>=4) work+=AgentWork(AgentRole.RESEARCHER,"Zidentyfikuj wymagane fakty, ograniczenia i możliwe rozwiązania. Nie udawaj zewnętrznego researchu.")
        if(complexity>=6) work+=AgentWork(AgentRole.SPECIALIST,"Wykonaj specjalistyczną analizę zadania i przygotuj konkretne rozwiązanie.")
        if(complexity>=8) work+=AgentWork(AgentRole.REVIEWER,"Sprawdź spójność, błędy, ryzyka i nieuzasadnione założenia.")
        return AgentPlan(complexity,true,work.take(4))
    }
}

enum class UiChangeType { THEME, LAYOUT, ANIMATION, COMPONENT, NAVIGATION, APP_LOGIC }
data class UiChangeProposal(
    val title:String,
    val description:String,
    val type:UiChangeType,
    val files:List<String>,
    val requiresApproval:Boolean=true
)

object AppChangePolicy {
    private val allowedRoots=listOf("app/src/main/java/com/ascend/app/","app/src/main/res/")
    private val forbidden= listOf("AndroidManifest.xml","SecretStore.kt","keystore","gradle.properties","local.properties")
    fun validate(proposal:UiChangeProposal):List<String> {
        val errors=mutableListOf<String>()
        if(proposal.title.isBlank() || proposal.title.length>120) errors+="Nieprawidłowy tytuł zmiany."
        if(proposal.description.isBlank() || proposal.description.length>2_000) errors+="Nieprawidłowy opis zmiany."
        if(proposal.files.isEmpty() || proposal.files.size>20) errors+="Zmiana musi wskazywać od 1 do 20 plików."
        proposal.files.forEach { path ->
            val normalized=path.replace('\\','/')
            if(normalized.startsWith("/") || normalized.split("/").any { it==".." }) errors+="Ścieżka poza dozwolonym zakresem: $path"
            else if(allowedRoots.none(normalized::startsWith)) errors+="Plik poza zakresem rozszerzeń UI/aplikacji: $path"
            if(forbidden.any { normalized.endsWith(it,ignoreCase=true) }) errors+="Plik krytyczny nie może być modyfikowany przez generator: $path"
        }
        if(!proposal.requiresApproval) errors+="Propozycje zmian AI muszą wymagać zatwierdzenia."
        return errors.distinct()
    }
}

data class ModelCandidate(
    val provider:String,
    val model:String,
    val supportsTools:Boolean,
    val available:Boolean=true,
    val estimatedLatencyMs:Long=Long.MAX_VALUE,
    val costRank:Int=5
)

object ModelSelectionPolicy {
    /** Selects only among explicitly configured, available candidates. No implicit provider/key switching. */
    fun choose(candidates:List<ModelCandidate>, requiresTools:Boolean, maxCostRank:Int=5):ModelCandidate? =
        candidates.filter { it.available && (!requiresTools || it.supportsTools) && it.costRank in 0..maxCostRank }
            .minWithOrNull(compareBy<ModelCandidate> { it.costRank }.thenBy { it.estimatedLatencyMs })
}
