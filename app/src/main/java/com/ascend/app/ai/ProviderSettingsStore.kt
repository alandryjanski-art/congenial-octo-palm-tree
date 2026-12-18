package com.ascend.app.ai

import android.content.Context

/** Stores provider routing preferences. API keys are deliberately handled by SecretStore instead. */
class ProviderSettingsStore(context:Context,private val registry:AiProviderRegistry=AiProviderRegistry()) {
    private val prefs=context.getSharedPreferences("ascend_provider_settings",Context.MODE_PRIVATE)
    fun configs():List<AiProviderConfig> = registry.builtIns().map { base ->
        val enabled=prefs.getBoolean(base.id+"_enabled",base.id=="openrouter")
        val model=prefs.getString(base.id+"_model",base.model) ?: base.model
        val endpoint=prefs.getString(base.id+"_endpoint",base.endpoint) ?: base.endpoint
        val priority=prefs.getInt(base.id+"_priority",base.priority)
        base.copy(enabled=enabled,model=model,endpoint=endpoint,priority=priority)
    }
    fun save(config:AiProviderConfig) {
        require(config.model.isNotBlank() && config.model.length<=180)
        require(config.displayName.isNotBlank() && config.displayName.length<=80)
        ProviderEndpointPolicy.validate(config.endpoint)
        require(config.id in registry.builtIns().map { it.id } || config.id=="custom")
        prefs.edit().putBoolean(config.id+"_enabled",config.enabled)
            .putString(config.id+"_model",config.model.trim()).putString(config.id+"_endpoint",config.endpoint.trim())
            .putInt(config.id+"_priority",config.priority.coerceIn(0,1000)).apply()
    }
    fun setEnabled(id:String,enabled:Boolean) {
        require(registry.builtIns().any { it.id==id })
        prefs.edit().putBoolean(id+"_enabled",enabled).apply()
    }
    fun enabledConfigs():List<AiProviderConfig> = configs().filter { it.enabled }
}
