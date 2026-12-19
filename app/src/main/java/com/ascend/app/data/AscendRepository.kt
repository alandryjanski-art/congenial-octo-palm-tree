package com.ascend.app.data
import android.content.Context
import com.ascend.app.ai.AiProviderRouter
import com.ascend.app.ai.OpenRouterClient
import com.ascend.app.ai.ProviderSettingsStore
import com.ascend.app.core.CoreMemoryStore
import com.ascend.app.core.CoreOrchestrator
import com.ascend.app.core.ProfileDateParser
import com.ascend.app.core.ToolCatalog
import com.ascend.app.core.ModelRouter
import com.ascend.app.core.ToolExecutor
import com.ascend.app.core.ToolPermissionsStore
import com.ascend.app.core.UserProfileStore
import com.ascend.app.core.WorkflowStore
import com.ascend.app.core.AppChangeStore
import com.ascend.app.security.SecretStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AscendRepository(context:Context) {
    val db=AscendDatabase(context)
    val secrets=SecretStore(context)
    val memory=CoreMemoryStore(context)
    val profile=UserProfileStore(context)
    val preferences=AscendPreferences(context)
    val providerSettings=ProviderSettingsStore(context)
    val workflows=WorkflowStore(context)
    val appChanges=AppChangeStore(context)
    val workspace=WorkspaceStore(context)
    val permissions=ToolPermissionsStore(context)
    private val ai=OpenRouterClient()
    private val providerRouter=AiProviderRouter()
    private val orchestrator=CoreOrchestrator(memory,profile)
    private val toolExecutor=ToolExecutor(context.applicationContext,memory,workspace,permissions)

    fun closeStoresForRestore() {
        db.close();memory.close();workspace.close();workflows.close();appChanges.close();toolExecutor.closeStores()
    }

    suspend fun ask(message:String,model:String,userInstructions:String="",conversationId:Long,onDelta:(String)->Unit={}):String {
        val (decision,basePrompt)=withContext(Dispatchers.IO) { orchestrator.buildContext(message,preferences.historicalMentorId()) }
        val selectedModel=ModelRouter.select(decision.agent,model,preferences)
        val agentStages=if(com.ascend.app.core.AgentExecutionCoordinator.shouldRun(message)) {
            val key=secrets.apiKey() ?: throw IllegalStateException("Agenci wymagają klucza OpenRouter. Dodaj go w Ustawieniach.")
            withContext(Dispatchers.IO) { com.ascend.app.core.AgentExecutionCoordinator.run(key,message,selectedModel,preferences,ai) }
        } else emptyList()
        val agentContext=if(agentStages.isEmpty()) "" else "\n\nANALIZA AGENTÓW ASCEND (wyniki robocze, wymagają weryfikacji):\n"+agentStages.joinToString("\n\n") { "ETAP "+it.role.uppercase()+" ["+it.model+"]:\n"+it.output }
        val customPrompt=userInstructions.trim().take(2_000).let { custom ->
            if(custom.isBlank()) basePrompt+agentContext else basePrompt+"\n\nDodatkowe preferencje użytkownika (uwzględniaj, jeśli są bezpieczne i pasują do prośby):\n"+custom+agentContext
        }
        val history=withContext(Dispatchers.IO) {
            val selected=mutableListOf<Pair<String,String>>();var budget=preferences.historyCharacters()
            val savedBirthday = profile.dateOfBirth()
            db.chat(conversationId).asReversed().take(preferences.historyMessages()).forEach { item ->
                if(budget>0) {
                    val safeMessage = ProfileDateParser.redactBirthdayMessage(item.message, savedBirthday)
                    val content=safeMessage.take(budget)
                    if(content.isNotBlank()) { selected.add(item.role to content);budget-=content.length }
                }
            }
            selected.asReversed()
        }
        val messages=listOf("system" to customPrompt.take(16_000))+history
        val enabled=providerSettings.enabledConfigs()
        if(enabled.size==1 && enabled.first().id=="openrouter") {
            val key=secrets.apiKey() ?: throw IllegalStateException("Dodaj klucz OpenRouter w Ustawieniach.")
            return ai.streamWithTools(key,selectedModel,messages,ToolCatalog.definitions,
                temperature=preferences.temperature(),maxTokens=preferences.responseTokens(),
                executeTool={ name,args -> toolExecutor.execute(name,args,message) },
                onDelta={ delta -> withContext(Dispatchers.Main.immediate) { onDelta(delta) } })
        }
        val answer=withContext(Dispatchers.IO) {
            providerRouter.complete(enabled,secrets::providerKey,messages).text
        }
        withContext(Dispatchers.Main.immediate) { onDelta(answer) }
        return answer
    }

    suspend fun askStandalone(message:String,model:String):String=withContext(Dispatchers.IO) {
        val (_,systemPrompt)=orchestrator.buildContext(message,preferences.historicalMentorId())
        val enabled=providerSettings.enabledConfigs()
        providerRouter.complete(enabled,secrets::providerKey,listOf("system" to systemPrompt,"user" to message))
            .text.ifBlank { "Model zwrócił pustą odpowiedź." }
    }
}
