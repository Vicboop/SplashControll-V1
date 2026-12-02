package com.example.splashcontrollv001.auth

import org.junit.Assert.*
import org.junit.Test

class NumericInputFormattingTest {
    @Test fun dateSeparatorsAppearWithoutBeingPartOfTheEditableDigits() {
        assertEquals("", numericEntryDisplay("", NumericEntryKind.Date).text)
        assertEquals("27", numericEntryDisplay("27", NumericEntryKind.Date).text)
        assertEquals("27/1", numericEntryDisplay("271", NumericEntryKind.Date).text)
        assertEquals("27/10/2026", numericEntryDisplay("27102026", NumericEntryKind.Date).text)
        assertEquals("27/10", numericEntryDisplay("2710", NumericEntryKind.Date).text)
    }
    @Test fun timeDigitsRepresentMinutesSecondsAndHundredths() {
        assertEquals("0:00.01", numericEntryDisplay("1", NumericEntryKind.SwimTime).text)
        assertEquals("0:35.67", numericEntryDisplay("3567", NumericEntryKind.SwimTime).text)
        assertEquals("1:23.45", numericEntryDisplay("12345", NumericEntryKind.SwimTime).text)
        assertEquals("120:00.00", numericEntryDisplay("1200000", NumericEntryKind.SwimTime).text)
        assertEquals("", numericEntryDisplay("", NumericEntryKind.SwimTime).text)
    }
    @Test fun existingTimesAndFormattedPastesPreserveTheirValue() {
        for (time in listOf("1:23.45", "35.67", "35.6", "1:23", "120:00.00", "0:00.01")) {
            val rendered = numericEntryDisplay(numericEntryDigits(time, NumericEntryKind.SwimTime), NumericEntryKind.SwimTime).text
            assertEquals(time, parseSwimTimeMillis(time), parseSwimTimeMillis(rendered))
        }
        assertEquals("3567", numericEntryDigits("35,67", NumericEntryKind.SwimTime))
    }
    @Test fun datePastesAcceptBothStoredAndIsoDates() {
        assertEquals("27102026", numericEntryDigits("27/10/2026", NumericEntryKind.Date))
        assertEquals("27102026", numericEntryDigits("2026-10-27", NumericEntryKind.Date))
        assertEquals("01022026", numericEntryDigits("1/2/2026", NumericEntryKind.Date))
    }
    @Test fun schedulesUseHoursAndMinutesRatherThanStopwatchNotation() {
        assertEquals("06:30", numericEntryDisplay("0630", NumericEntryKind.Clock).text)
        assertEquals("0630", numericEntryDigits("6:30", NumericEntryKind.Clock))
        assertEquals("23:59", numericEntryDisplay("2359", NumericEntryKind.Clock).text)
    }
    @Test fun offsetMappingsAllowEditingAndDeletionAtEveryPosition() {
        for (kind in NumericEntryKind.values()) {
            val limit = minOf(kind.limit, 8)
            for (length in 0..limit) {
                val raw = "27102026".take(length)
                val display = numericEntryDisplay(raw, kind)
                for (offset in 0..raw.length) {
                    val mapped = display.originalToDisplay(offset)
                    assertTrue(mapped in 0..display.text.length)
                    assertEquals("$kind $raw offset $offset", offset, display.displayToOriginal(mapped))
                }
                for (offset in 0..display.text.length) assertTrue(display.displayToOriginal(offset) in 0..raw.length)
                assertEquals("", numericEntryDisplay(raw.take(0), kind).text)
            }
        }
    }
    @Test fun invalidCalendarDatesAndPartialDatesAreRejected() {
        assertTrue(isValidCalendarInput("29/02/2024"))
        assertFalse(isValidCalendarInput("29/02/2025"))
        assertFalse(isValidCalendarInput("31/04/2026"))
        assertFalse(isValidCalendarInput("00/10/2026"))
        assertFalse(isValidCalendarInput("27/10/20"))
        assertFalse(isValidCalendarInput("1/2/2026"))
    }
    @Test fun yearOnlyIsAnExplicitBirthDateMode() {
        assertTrue(isValidCalendarInput("2008", allowYearOnly = true))
        assertFalse(isValidCalendarInput("2008"))
        assertFalse(isValidCalendarInput("0000", allowYearOnly = true))
        assertEquals("2008", numericEntryDisplay("2008", NumericEntryKind.Year).text)
    }
}
