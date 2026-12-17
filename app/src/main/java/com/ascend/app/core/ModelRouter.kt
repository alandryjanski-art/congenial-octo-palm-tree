package com.ascend.app.core

import com.ascend.app.data.AscendPreferences

/**
 * User-configurable specialist routing. An empty override falls back to the main model.
 */
object ModelRouter {
    fun select(agent: AgentKind, defaultModel: String, preferences: AscendPreferences): String =
        preferences.modelForAgent(agent.name, defaultModel)
}
