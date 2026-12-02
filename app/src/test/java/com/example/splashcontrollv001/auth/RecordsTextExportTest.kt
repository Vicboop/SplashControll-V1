package com.example.splashcontrollv001.auth

import org.junit.Assert.*
import org.junit.Test

class RecordsTextExportTest {
    @Test fun shareChoosesNumericBestAndKeepsTrainingSeparateFromRace() {
        val athlete = AuthRepository.AthleteProfile(id = "a", name = "Ana", email = "hidden@example.com", photoBase64 = "hidden-photo",
            trainingFreestyle = listOf(
                AuthRepository.PerformanceEntry(distance = "100 m", time = "10:00.00"),
                AuthRepository.PerformanceEntry(distance = "100m", time = "9:59.99", title = "Melhor série", comment = "Boa partida.\nMelhorar viragem.")
            ), raceFreestyle = listOf(AuthRepository.PerformanceEntry(distance = "100", time = "1:10.00")))
        val text = athleteRecordsText(athlete, "27/10/2026 17:00")
        assertFalse(text.contains("10:00.00"))
        assertTrue(text.contains("100 m — 9:59.99"))
        assertTrue(text.contains("100 m — 1:10.00"))
        assertTrue(text.indexOf("TREINO") < text.indexOf("9:59.99"))
        assertTrue(text.indexOf("PROVA") < text.indexOf("1:10.00"))
        assertTrue(text.contains("Boa partida.\nMelhorar viragem."))
        assertFalse(text.contains("hidden"))
    }
    @Test fun historyCanSupplyAFasterTimeAndEventRulesStillApply() {
        val athlete = AuthRepository.AthleteProfile(id = "a", name = "Ana", email = "",
            trainingFreestyle = listOf(AuthRepository.PerformanceEntry(distance = "50", time = "40.00")),
            trainingHistory = listOf(AuthRepository.TrainingHistoryEntry(style = "Freestyle", distance = "50 m", time = "35.00")),
            raceMedley = listOf(AuthRepository.PerformanceEntry(distance = "50", time = "30.00"), AuthRepository.PerformanceEntry(distance = "100", time = "1:15.00")),
            raceOpenWater = listOf(AuthRepository.PerformanceEntry(distance = "750m", time = "12:00.00")))
        val text = athleteRecordsText(athlete, "now")
        assertTrue(text.contains("50 m — 35.00"))
        assertFalse(text.contains("40.00"))
        assertFalse(text.contains("30.00"))
        assertTrue(text.contains("Estilos (Medley)"))
        assertTrue(text.contains("750 m — 12:00.00"))
    }
    @Test fun backupPreservesEveryStoredRecordAndItsNotesIncludingLegacyDistances() {
        val a = AuthRepository.AthleteProfile(id = "a", name = "Ana", email = "private-email",
            trainingFreestyle = listOf(
                AuthRepository.PerformanceEntry(distance = "800 m", time = "12:00.00", title = "Título com acentos", comment = "Linha 1\nLinha 2", date = "27/10/2026", lactate = "3.4", bpmAvg = "140", bpmMax = "170"),
                AuthRepository.PerformanceEntry(distance = "800m", time = "13:00.00")
            ), raceMedley = listOf(AuthRepository.PerformanceEntry(distance = "50m", time = "30.00")))
        val b = AuthRepository.AthleteProfile(id = "b", name = "Bia", email = "private-email")
        val text = teamRecordsBackupText(listOf(b, a), "now")
        assertTrue(text.indexOf("ATLETA: Ana") < text.indexOf("ATLETA: Bia"))
        for (expected in listOf("800 m", "800m", "12:00.00", "13:00.00", "50m", "30.00", "Título com acentos", "Linha 1\nLinha 2", "27/10/2026", "Lactato: 3.4", "FC média: 140", "FC máxima: 170")) assertTrue(expected, text.contains(expected))
        assertFalse(text.contains("private-email"))
        assertTrue(text.contains("Atletas: 2"))
    }
    @Test fun emptyAthletesHaveClearMessagesWithoutInventedRecords() {
        val a = AuthRepository.AthleteProfile(id = "a", name = "Ana", email = "")
        assertEquals(2, Regex("Sem tempos registados").findAll(athleteRecordsText(a, "now")).count())
        assertEquals(2, Regex("Sem recordes registados").findAll(teamRecordsBackupText(listOf(a), "now")).count())
    }
}
