package com.ascend.app

import com.ascend.app.core.HistoricalMentorEngine
import com.ascend.app.core.LifeExecutionEngine
import org.junit.Assert.*
import org.junit.Test

class HistoricalMentorEngineTest {
    @Test fun catalogContainsDistinctHistoricalMentors() {
        val mentors = HistoricalMentorEngine.all()
        assertTrue(mentors.size >= 15)
        assertEquals("none", mentors.first().id)
        assertEquals(mentors.size, mentors.map { it.id }.toSet().size)
        assertTrue(HistoricalMentorEngine.isKnown("kazimierz_wielki"))
        assertTrue(HistoricalMentorEngine.isKnown("ada_lovelace"))
        assertTrue(HistoricalMentorEngine.isKnown("nikola_tesla"))
        assertTrue(HistoricalMentorEngine.isKnown("confucius"))
        assertTrue(HistoricalMentorEngine.isKnown("frederick_douglass"))
        assertTrue(HistoricalMentorEngine.isKnown("ignacy_paderewski"))
    }

    @Test fun unknownMentorFallsBackToNeutralAssistant() {
        assertEquals("none", HistoricalMentorEngine.find("not-a-real-mentor").id)
        assertFalse(HistoricalMentorEngine.isKnown("not-a-real-mentor"))
        assertEquals("", HistoricalMentorEngine.systemInstruction("not-a-real-mentor"))
    }

    @Test fun selectedMentorUsesNaturalHistoricallyGroundedSimulation() {
        val prompt = HistoricalMentorEngine.systemInstruction("pilsudski")
        assertTrue(prompt.contains("Józef Piłsudski"))
        assertTrue(prompt.contains("naturalnej, czytelnej polszczyzny"))
        assertTrue(prompt.contains("Nie wymyślaj cytatów"))
        assertTrue(prompt.contains("zamachu majowego"))
        assertTrue(prompt.contains("nigdy nie twierdź, że jesteś prawdziwą osobą"))
        assertTrue(prompt.contains("osobą niepełnoletnią"))
    }

    @Test fun allMentorsHaveHistoricalLimitsAndDistinctGuidance() {
        HistoricalMentorEngine.all().filter { it.id != "none" }.forEach { mentor ->
            assertTrue(mentor.name.isNotBlank())
            assertTrue(mentor.era.isNotBlank())
            assertTrue(mentor.principles.isNotBlank())
            assertTrue(mentor.limitations.isNotBlank())
            assertTrue(HistoricalMentorEngine.systemInstruction(mentor.id).isNotBlank())
        }
    }

    @Test fun lifeExecutionGuidanceIsPracticalAndSustainable() {
        val prompt = LifeExecutionEngine.systemInstruction()
        assertTrue(prompt.contains("maksymalnie trzy priorytety"))
        assertTrue(prompt.contains("15–25 minut"))
        assertTrue(prompt.contains("Nie promuj skrajnych harmonogramów"))
        assertTrue(prompt.contains("Nie twórz ani nie zmieniaj"))
        assertTrue(prompt.contains("daily_briefing"))
        assertTrue(prompt.contains("nie przechowuje historii dat ukończenia"))
    }
}
