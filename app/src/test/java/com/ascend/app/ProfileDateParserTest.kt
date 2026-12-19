package com.ascend.app

import com.ascend.app.core.ProfileDateParser
import com.ascend.app.core.ProfileFactPolicy
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class ProfileDateParserTest {
    @Test fun parsesPolishWrittenBirthday() {
        assertEquals(LocalDate.of(2013, 5, 14), ProfileDateParser.parseExplicit("14 maja 2013"))
    }

    @Test fun parsesPolishNumericAndIsoDates() {
        assertEquals(LocalDate.of(2013, 5, 14), ProfileDateParser.parseExplicit("14.05.2013"))
        assertEquals(LocalDate.of(2013, 5, 14), ProfileDateParser.parseExplicit("2013-05-14"))
    }

    @Test fun savedBirthdayIsRedactedFromLaterHistory() {
        val birthday = LocalDate.of(2013, 5, 14)
        val message = "Moje urodziny to 14 maja 2013"
        assertTrue(ProfileDateParser.redactBirthdayMessage(message, birthday).contains("pominięta"))
        assertEquals(message, ProfileDateParser.redactBirthdayMessage(message, LocalDate.of(2012, 5, 14)))
        assertTrue(ProfileDateParser.redactBirthdayMessage("Sprawdzian 2 czerwca 2027, urodziny 14 maja 2013", birthday).contains("pominięta"))
    }

    @Test fun invalidDatesAreRejected() {
        assertNull(ProfileDateParser.parseExplicit("31 lutego 2013"))
        assertNull(ProfileDateParser.parseExplicit("kiedyś w maju"))
    }

    @Test fun profileInterviewRejectsHighlyPrivateDetails() {
        assertFalse(ProfileFactPolicy.isAllowed("Mój numer telefonu to 123456789"))
        assertFalse(ProfileFactPolicy.isAllowed("Mieszkam przy ul. Długiej 12"))
        assertFalse(ProfileFactPolicy.isAllowed("14 maja 2013"))
        assertTrue(ProfileFactPolicy.isAllowed("Najbardziej lubię historię i geografię."))
    }
}
