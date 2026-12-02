package com.example.splashcontrollv001.auth

import com.example.splashcontrollv001.auth.AuthRepository.PerformanceEntry
import com.example.splashcontrollv001.auth.AuthRepository.TrainingHistoryEntry
import org.junit.Assert.assertEquals
import org.junit.Test

class TimeEntryDataTest {
    @Test
    fun legacyDocumentsLoadWithoutNotes() {
        val legacy = listOf(mapOf("date" to "27/10/2026", "style" to "Freestyle", "distance" to "100m", "time" to "1:12.34"))
        val history = parseTrainingHistory(legacy).single()
        val record = parsePerformanceList(legacy).single()
        assertEquals("", history.title)
        assertEquals("", history.comment)
        assertEquals("", record.title)
        assertEquals("", record.comment)
        assertEquals("1:12.34", history.time)
    }

    @Test
    fun notesSurviveFirestoreSerializationIncludingMultilineText() {
        val title = "Torneio de outono"
        val comment = "Boa partida.\nMelhorar a viragem."
        val history = TrainingHistoryEntry("27/10/2026", "Freestyle", "100m", "1:12.34", title, comment)
        val record = PerformanceEntry(distance = "100m", time = history.time, lactate = "3.2", date = history.date, title = title, comment = comment)
        assertEquals(listOf(history), parseTrainingHistory(listOf(trainingHistoryEntryToMap(history))))
        assertEquals(listOf(record), parsePerformanceList(listOf(performanceEntryToMap(record))))
    }

    @Test
    fun fasterTimeReplacesRecordNotesAndPreservesPhysiology() {
        val old = PerformanceEntry(distance = "100m", time = "1:12.34", lactate = "3.2", title = "Anterior", comment = "Antigo")
        val faster = PerformanceEntry(distance = "100m", time = "1:10.00", date = "27/10/2026", title = "Novo recorde", comment = "Boa viragem")
        val merged = mergeBestTrainingEntry(listOf(old), faster).single()
        assertEquals(faster.time, merged.time)
        assertEquals(faster.date, merged.date)
        assertEquals(faster.title, merged.title)
        assertEquals(faster.comment, merged.comment)
        assertEquals(old.lactate, merged.lactate)
    }

    @Test
    fun slowerOrEqualTimeKeepsOriginalRecordAndNotes() {
        val old = PerformanceEntry(distance = "100m", time = "1:10.00", title = "Recorde", comment = "Prova")
        for (time in listOf("1:12.34", "1:10.00")) {
            val candidate = old.copy(time = time, title = "Treino", comment = "Fadiga")
            assertEquals(listOf(old), mergeBestTrainingEntry(listOf(old), candidate))
        }
    }

    @Test
    fun clearingNotesAndAddingAnotherDistanceKeepOtherRecords() {
        val old = PerformanceEntry(distance = "100m", time = "1:12.34", title = "Recorde", comment = "Prova")
        val cleared = old.copy(title = "", comment = "")
        assertEquals(listOf(cleared), parsePerformanceList(listOf(performanceEntryToMap(cleared))))
        val other = PerformanceEntry(distance = "200m", time = "2:30.00", title = "Resistência", comment = "Ritmo constante")
        assertEquals(listOf(old, other), mergeBestTrainingEntry(listOf(old), other))
    }

    @Test
    fun lapsSurviveSerializationAndLegacyEntriesHaveNone() {
        val laps = listOf("Lap 1: split 00:32.10 @ 00:32.10", "Lap 2: split 00:34.00 @ 01:06.10")
        val history = TrainingHistoryEntry("27/10/2026", "Freestyle", "100m", "01:06.10", laps = laps)
        assertEquals(listOf(history), parseTrainingHistory(listOf(trainingHistoryEntryToMap(history))))
        val noLaps = history.copy(laps = emptyList())
        assertEquals(false, trainingHistoryEntryToMap(noLaps).containsKey("laps"))
    }

    @Test
    fun deletingTimerResultRemovesOnlyFirstMatchingEntry() {
        val rep = TrainingHistoryEntry("27/10/2026", "Freestyle", "100m", "01:10.00")
        val other = rep.copy(time = "01:12.00")
        val history = listOf(rep, other, rep)
        assertEquals(listOf(other, rep), removeFirstMatchingHistory(history, "27/10/2026", "freestyle", "100m ", "01:10.00"))
        assertEquals(history, removeFirstMatchingHistory(history, "28/10/2026", "Freestyle", "100m", "01:10.00"))
    }
}
