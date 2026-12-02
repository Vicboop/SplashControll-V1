package com.example.splashcontrollv001.auth

import org.junit.Assert.*
import org.junit.Test

class TeamShareDataTest {
    @Test fun historyAndRecordsAreSharedWithoutProfileFields() {
        val athlete = AuthRepository.AthleteProfile(id = "a", name = "Ana", email = "private@example.com", birthDate = "private", photoBase64 = "privatephoto", bpm = "180",
            trainingHistory = listOf(AuthRepository.TrainingHistoryEntry(date = "27/10/2026", style = "Freestyle", distance = "100 m", time = "1:20.00", title = "Série", comment = "Viragem")),
            trainingFreestyle = listOf(AuthRepository.PerformanceEntry(distance = "100m", time = "1:20.00", date = "27/10/2026")),
            raceOpenWater = listOf(AuthRepository.PerformanceEntry(distance = "750m", time = "12:00.00")))
        val share = sharedAthlete(athlete)
        assertEquals("Ana", share.name)
        assertEquals(2, share.times.size)
        assertEquals("Viragem", share.times.first().comment)
        assertEquals("Open Water", share.times.last().style)
        assertEquals("race", share.times.last().kind)
        assertFalse(share.toString().contains("private"))
        assertFalse(share.toString().contains("180"))
    }
    @Test fun legacyTrainingRecordsWithoutHistoryAreIncluded() {
        val athlete = AuthRepository.AthleteProfile(id = "b", name = "Bia", email = "", trainingMedley = listOf(AuthRepository.PerformanceEntry(distance = "200m", time = "3:00.00")))
        assertEquals("Medley", sharedAthlete(athlete).times.single().style)
    }
    @Test fun individualExportDoesNotContainOtherAthletes() {
        val athletes = listOf(
            AuthRepository.AthleteProfile(id = "a", name = "Ana", email = ""),
            AuthRepository.AthleteProfile(id = "b", name = "Bia", email = "")
        )
        assertEquals(listOf("a", "b"), sharedAthletes(athletes, null).map { it.id })
        assertEquals(listOf("a"), sharedAthletes(athletes, "a").map { it.id })
        assertTrue(sharedAthletes(athletes, "deleted").isEmpty())
    }
    @Test fun groupExportIncludesOnlyCurrentMembers() {
        val athletes = listOf(
            AuthRepository.AthleteProfile(id = "a", name = "Ana", email = ""),
            AuthRepository.AthleteProfile(id = "b", name = "Bia", email = "")
        )
        assertEquals(listOf("a"), sharedAthletes(athletes, null, setOf("a", "foreign-id")).map { it.id })
        assertEquals(listOf("b"), sharedAthletes(athletes, null, setOf("b")).map { it.id })
        assertTrue(sharedAthletes(athletes, null, emptySet()).isEmpty())
    }
}
