package com.example.splashcontrollv001.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.io.File

class HtmlTimesImporterTest {
    @Test
    fun preservesExplicitMeetDateAndStillAcceptsSeasonLabels() {
        assertEquals("25/01/2026", seasonToHistoryDate("XIRA 2026 · 25/01/2026"))
        assertEquals("15/06/2026", seasonToHistoryDate("Fim 25/26"))
    }
    @Test
    fun parsesAthleteCardsPoolEventsAndOpenWaterFromHtml() {
        val sample = """
            <article class="card">
              <div class="card-head">
                <div><div class="nick">Danilo</div><div class="full">Danilo Matviychuk</div></div>
              </div>
              <blockquote class="note"><p>Parabéns, campeão.</p><cite>— O teu treinador</cite></blockquote>
              <div class="events">
                <div class="ev"><div class="name">25<small>Mariposa</small></div><div class="track"><div class="cell empty"><small>24/25</small>—</div><div class="cell"><small>Fim 25/26</small>16</div><div class="cell best"><small>26/27</small>15</div></div><div class="gain">−1 s</div></div>
                <div class="ev"><div class="name">50<small>Livres</small></div><div class="track"><div class="cell"><small>Início 25/26</small>32.19</div><div class="cell best"><small>26/27</small>29.59</div></div><div class="gain">−2.6 s</div></div>
                <div class="ev"><div class="name">100<small>Estilos</small></div><div class="track"><div class="cell"><small>24/25</small>1:29</div><div class="cell best"><small>Fim 25/26</small>1:22.65</div></div><div class="gain">−6.35 s</div></div>
              </div>
              <div class="aa"><h3>Águas abertas</h3><ul><li>340L 5:18<span>24/25</span></li><li>340L 4:38.37<span>Fim 25/26</span></li></ul></div>
            </article>
        """.trimIndent()

        val cards = parseHtmlEvolutionSheet(sample)
        assertEquals(1, cards.size)
        val card = cards.single()
        assertEquals("Danilo", card.nickname)
        assertEquals("Danilo Matviychuk", card.fullName)
        assertEquals("Parabéns, campeão.", card.coachNote)
        assertEquals(8, card.times.size)
        assertEquals(ImportedSwimTime("Butterfly", "25m", "0:15.00", "26/27", false), card.times[1])
        assertEquals(ImportedSwimTime("Medley", "100m", "1:22.65", "Fim 25/26", false), card.times[5])
        assertEquals(ImportedSwimTime("Open Water", "340m", "4:38.37", "Fim 25/26", true), card.times[7])
    }

    @Test
    fun matchesAthleteByFullNameNicknameOrFirstAndLastName() {
        val athletes = listOf(
            AuthRepository.AthleteProfile(id = "1", name = "Benedita Leitão", email = ""),
            AuthRepository.AthleteProfile(id = "2", name = "Laura Marques", email = ""),
            AuthRepository.AthleteProfile(id = "3", name = "Tiago", email = "")
        )
        assertEquals("1", matchAthleteProfile(ImportedAthleteCard("Beni", "Benedita Leitão"), athletes)?.id)
        assertEquals("2", matchAthleteProfile(ImportedAthleteCard("Laurinha", "Laura Casquinha Marques"), athletes)?.id)
        assertEquals("3", matchAthleteProfile(ImportedAthleteCard("Tiago", "Tiago Conceição"), athletes)?.id)
    }

    @Test
    fun parsesFullCalhausNauticosFileWhenPresentOnMachine() {
        val file = File("C:/Users/vicen/Downloads/Calhaus Náuticos 💜.html")
        if (!file.exists()) return
        val cards = parseHtmlEvolutionSheet(file.readText(Charsets.UTF_8))
        assertEquals(16, cards.size)
        val vi = cards.firstOrNull { it.nickname == "Vi" }
        assertNotNull(vi)
        assertEquals("Vicente Hilário Mateus", vi!!.fullName)
    }
}
