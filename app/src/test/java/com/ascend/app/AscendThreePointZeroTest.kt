package com.ascend.app

import com.ascend.app.ai.AiProviderRegistry
import com.ascend.app.ai.ProviderEndpointPolicy
import com.ascend.app.core.*
import org.junit.Assert.*
import org.junit.Test

class AscendThreePointZeroTest {
    @Test fun providerRegistryContainsCompatibleAdapters() {
        val providers=AiProviderRegistry().builtIns()
        assertTrue(providers.any { it.id=="openrouter" })
        assertTrue(providers.any { it.id=="openai" })
        assertTrue(providers.any { it.id=="groq" })
        assertTrue(providers.any { it.id=="deepseek" })
        assertTrue(providers.all { it.endpoint.startsWith("https://") })
    }

    @Test fun providerEndpointRejectsInsecureTransportAndUnexpectedPaths() {
        assertThrows(IllegalArgumentException::class.java) {
            ProviderEndpointPolicy.validate("http://example.com/v1/chat/completions")
        }
        assertThrows(IllegalArgumentException::class.java) {
            ProviderEndpointPolicy.validate("https://example.com/v1/models")
        }
    }

    @Test fun memoryCategoriesAreExplicitAndStable() {
        assertEquals(MemoryCategory.PROFILE,MemoryCategory.valueOf("PROFILE"))
        assertEquals(MemoryCategory.PROJECT,MemoryCategory.valueOf("PROJECT"))
        assertEquals(MemoryCategory.LEARNING,MemoryCategory.valueOf("LEARNING"))
    }

    @Test fun appChangePolicyRejectsUnscopedAndUnapprovedChanges() {
        val safe=UiChangeProposal("Motyw","Dodaj wariant motywu.",UiChangeType.THEME,
            listOf("app/src/main/java/com/ascend/app/Theme.kt"),true)
        assertTrue(AppChangePolicy.validate(safe).isEmpty())
        val unsafe=safe.copy(files=listOf("../../local.properties"))
        assertTrue(AppChangePolicy.validate(unsafe).isNotEmpty())
        assertTrue(AppChangePolicy.validate(safe.copy(requiresApproval=false)).isNotEmpty())
    }

    @Test fun workflowBudgetsRemainBounded() {
        assertEquals(4,WorkflowBudget().validated().maxAgentCalls)
        assertThrows(IllegalArgumentException::class.java) {
            WorkflowBudget(maxAgentCalls=1000).validated()
        }
    }
}
