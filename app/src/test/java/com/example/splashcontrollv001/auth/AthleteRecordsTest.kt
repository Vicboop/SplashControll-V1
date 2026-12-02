package com.example.splashcontrollv001.auth
import com.example.splashcontrollv001.auth.AuthRepository.PerformanceEntry
import org.junit.Assert.*
import org.junit.Test
class AthleteRecordsTest {
    @Test fun distanceRulesSeparatePoolMedleyAndOpenWater() {
        for (race in listOf(false, true)) {
            for (style in recordStyles.take(4)) assertEquals(listOf(25, 50, 100, 200, 400), recordDistances(style, race))
            assertEquals(listOf(100, 200, 400), recordDistances("Medley", race))
        }
        assertTrue(recordDistances("Open Water", false).isEmpty())
        assertEquals(listOf(750, 1500, 1900, 3200, 5000), recordDistances("Open Water", true))
    }
    @Test fun fastestNumericTimeWinsAcrossLegacyDistanceFormats() {
        val records = bestRecords(listOf(
            PerformanceEntry(distance = "100 m", time = "10:00.00"),
            PerformanceEntry(distance = "100m", time = "9:59.99", title = "Recorde"),
            PerformanceEntry(distance = "50", time = "30.00"),
            PerformanceEntry(distance = "200", time = "invalid"),
            PerformanceEntry(distance = "400", time = "0:00.00"),
            PerformanceEntry(distance = "800", time = "9:00.00")
        ), "Freestyle", false)
        assertEquals(listOf(50, 100), records.map { it.first })
        assertEquals("Recorde", records.last().second.title)
    }
    @Test fun onlyApplicableRecordsAppear() {
        val entries = listOf(PerformanceEntry(distance = "50", time = "30.00"), PerformanceEntry(distance = "100", time = "1:00.00"))
        assertEquals(listOf(100), bestRecords(entries, "Medley", true).map { it.first })
        assertTrue(bestRecords(entries, "Open Water", true).isEmpty())
        val water = listOf(PerformanceEntry(distance = "750m", time = "12:00.00"))
        assertTrue(bestRecords(water, "Open Water", false).isEmpty())
        assertEquals(750, bestRecords(water, "Open Water", true).single().first)
    }
    @Test
    fun groupsRaceStylesAndRetainsResultsForTheSameDistanceAcrossSeasons() {
        val xira = AuthRepository.PerformanceEntry("50m", "32.00", date = "03/04/2026", title = "XIRA 2026 · 03/04/2026")
        val future = AuthRepository.PerformanceEntry("50", "34.00", date = "01/09/2026")
        val previous = AuthRepository.PerformanceEntry("50", "35.00", title = "24/25")
        val athlete = AuthRepository.AthleteProfile(
            id = "1", name = "Atleta", email = "",
            raceFreestyle = listOf(xira, future, previous),
            raceButterfly = listOf(xira.copy(time = "37.00"))
        )
        val seasons = athlete.raceResultsBySeason()
        assertEquals(listOf("26/27", "25/26", "24/25"), seasons.map { it.first })
        assertEquals(setOf("Freestyle", "Butterfly"), seasons[1].second.keys)
        assertEquals(listOf(future), seasons.first().second["Freestyle"])
        assertEquals("25/26", raceSeason(future.copy(date = "31/08/2026")))
        assertEquals("Sem época", raceSeason(future.copy(date = "")))
    }
    @Test
    fun findsRaceStyleEvenWhenTheAthletesPrimaryStyleIsUnset() {
        val athlete = AuthRepository.AthleteProfile(
            id = "1", name = "Atleta", email = "",
            raceFreestyle = listOf(AuthRepository.PerformanceEntry("50m", "32.00")),
            trainingButterfly = listOf(AuthRepository.PerformanceEntry("50m", "37.00"))
        )
        assertEquals(true, athlete.hasRaceResult("Freestyle"))
        assertEquals(false, athlete.hasRaceResult("Butterfly"))
    }
    @Test
    fun personalBestUsesBothRaceAndTrainingAndMatchesOnlyTheRequestedDistanceAndStyle() {
        val athlete = AuthRepository.AthleteProfile(
            id = "1", name = "Atleta", email = "",
            raceFreestyle = listOf(AuthRepository.PerformanceEntry("50 m", "31.99")),
            trainingFreestyle = listOf(
                AuthRepository.PerformanceEntry("50", "32.00"),
                AuthRepository.PerformanceEntry("25m", "15.00")
            ),
            raceButterfly = listOf(AuthRepository.PerformanceEntry("50", "31.00"))
        )

        assertEquals(31_990L, athlete.personalBestMillis("Freestyle", 50))
        assertEquals(31_000L, athlete.personalBestMillis("Butterfly", 50))
        assertEquals(null, athlete.personalBestMillis("Freestyle", 100))
    }
}
