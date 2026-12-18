package com.ascend.app

import com.ascend.app.ai.ToolCallBatchValidator
import com.ascend.app.core.FileIntelligence
import com.ascend.app.core.MemoryIntelligence
import com.ascend.app.data.DocumentItem
import org.junit.Assert.*
import org.junit.Test

class StabilityRegressionTest {
    @Test fun explicitPolishMemoryRequestsAreRecognized() {
        assertTrue(MemoryIntelligence.explicitMemoryRequest("Zapamiętaj, że wolę naukę rano."))
        assertTrue(MemoryIntelligence.explicitMemoryRequest("Dodaj do pamięci: pracuję nad projektem."))
        assertTrue(MemoryIntelligence.explicitMemoryRequest("Zapisz w pamięci tę decyzję."))
        assertTrue(MemoryIntelligence.explicitMemoryRequest("Zapisz to w pamięci."))
    }

    @Test fun ordinaryConversationIsNotAnExplicitMemoryRequest() {
        assertFalse(MemoryIntelligence.explicitMemoryRequest("Lubię uczyć się rano."))
        assertFalse(MemoryIntelligence.explicitMemoryRequest("Opowiedz coś o historii."))
    }

    @Test fun secretsAndContactDetailsAreRejected() {
        assertTrue(MemoryIntelligence.containsSensitive("Dane", "Mój API key jest tutaj."))
        assertTrue(MemoryIntelligence.containsSensitive("Kontakt", "jan.kowalski@example.com"))
        assertTrue(MemoryIntelligence.containsSensitive("Dokument", "1234 5678 9012 3456"))
        assertTrue(MemoryIntelligence.containsSensitive("Profil", "Moja diagnoza i leki"))
    }

    @Test fun ordinaryGoalsAndPreferencesAreNotSecretData() {
        assertFalse(MemoryIntelligence.containsSensitive("Cel", "Chcę uczyć się programowania."))
        assertFalse(MemoryIntelligence.containsSensitive("Notatka", "Moja opinia o literaturze jest pozytywna."))
    }

    @Test fun memoryAssessmentFlagsSensitiveInformation() {
        val assessment = MemoryIntelligence.assess("Dane", "Mój API key")
        assertTrue(assessment.requiresConfirmation)
        assertEquals(0.0, assessment.confidence, 0.0)
    }

    @Test fun toolCallIdsMustBeUniqueAndBounded() {
        ToolCallBatchValidator.validateIds(listOf("call_1", "call_2"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun toolCallValidatorRejectsMissingIds() {
        ToolCallBatchValidator.validateIds(listOf("call_1", ""))
    }

    @Test(expected = IllegalArgumentException::class)
    fun toolCallValidatorRejectsDuplicateIds() {
        ToolCallBatchValidator.validateIds(listOf("call_1", "call_1"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun toolCallValidatorRejectsMoreThanEightCalls() {
        ToolCallBatchValidator.validateIds((1..9).map { "call_$it" })
    }

    @Test(expected = IllegalArgumentException::class)
    fun toolCallValidatorRejectsOversizedIds() {
        ToolCallBatchValidator.validateIds(listOf("x".repeat(129)))
    }

    @Test fun emptyDocumentsProduceNoChunks() {
        assertTrue(FileIntelligence.chunks("  ").isEmpty())
    }

    @Test fun fileChunksStayWithinTheConfiguredLimit() {
        val chunks = FileIntelligence.chunks("A".repeat(12_000))
        assertTrue(chunks.isNotEmpty())
        assertTrue(chunks.all { it.text.length <= 1_800 })
        assertTrue(chunks.size <= 500)
        assertEquals(1, chunks.first().index)
    }

    @Test fun chunkSearchReturnsTraceableFragmentNumbers() {
        val document = DocumentItem(7, "historia.txt", "text/plain", "Początek. Ważne słowo: konstytucja. Koniec.", 0L)
        val result = FileIntelligence.searchChunks(document, "konstytucja")
        assertTrue(result.contains("DOKUMENT: historia.txt"))
        assertTrue(result.contains("FRAGMENT 1"))
    }
}
