package com.ascend.app.core

import com.ascend.app.data.AscendPreferences

/**
 * User-configurable per-agent model choice. Provider candidates are selected only
 * when explicitly configured; the current network client is OpenRouter-backed.
 */
object ModelRouter {
    fun select(agent: AgentKind, defaultModel: String, preferences: AscendPreferences): String =
        preferences.modelForAgent(agent.name, defaultModel).trim().take(180).ifBlank { defaultModel }

    fun selectCandidate(candidates:List<ModelCandidate>, requiresTools:Boolean, maxCostRank:Int=5):ModelCandidate? =
        ModelSelectionPolicy.choose(candidates,requiresTools,maxCostRank)
}
