package io.github.itstrue54.gridironacademy

import io.github.itstrue54.gridironacademy.content.*
import io.github.itstrue54.gridironacademy.engine.*
import kotlin.test.*

/** Film Strip (recall design 5.2): deal, place, and every card ends in its true spot. */
class FilmStripTest {
    private val content = ContentLoader.load(ClasspathContentSource())

    /** Places every dealt card in its true gap. */
    private fun perfect(s0: FilmStripState): FilmStripState {
        var s = s0
        while (!s.done) s = FilmStrip.place(s, s.strip.count { it < s.deck.first() })
        return s
    }

    @Test fun startPutsOneCardDownAndDealsTheRest() {
        val s = FilmStrip.start(4, Rng(1))
        assertEquals(1, s.strip.size)
        assertEquals(3, s.deck.size)
        assertEquals(listOf(0, 1, 2, 3), (s.strip + s.deck).sorted())
        assertEquals(3, s.toPlace)
        assertFalse(s.done)
    }

    @Test fun sameSeedSameDeal() {
        assertEquals(FilmStrip.start(5, Rng(9)), FilmStrip.start(5, Rng(9)))
        val deals = (1L..20L).map { FilmStrip.start(5, Rng(it)).let { s -> s.strip + s.deck } }.toSet()
        assertTrue(deals.size > 1, "different seeds should give different deals")
    }

    @Test fun rightGapCounts() {
        val s = FilmStrip.start(4, Rng(3))
        val card = s.deck.first()
        val next = FilmStrip.place(s, s.strip.count { it < card })
        assertTrue(next.placements.single().right)
        assertEquals(1, next.rightFirstTime)
        assertEquals(next.strip.sorted(), next.strip)
        assertEquals(card, next.placements.single().card)
    }

    @Test fun wrongGapLandsInTrueSpot() {
        val s = FilmStrip.start(4, Rng(3))
        val card = s.deck.first()
        val trueGap = s.strip.count { it < card }
        val wrong = if (trueGap == 0) 1 else 0
        val next = FilmStrip.place(s, wrong)
        val p = next.placements.single()
        assertFalse(p.right)
        assertEquals(wrong, p.chosenGap)
        assertEquals(trueGap, p.trueGap)
        assertEquals(next.strip.sorted(), next.strip)
        assertEquals(0, next.rightFirstTime)
    }

    @Test fun gapOutOfRangeThrows() {
        val s = FilmStrip.start(3, Rng(2))
        assertFailsWith<IllegalArgumentException> { FilmStrip.place(s, -1) }
        assertFailsWith<IllegalArgumentException> { FilmStrip.place(s, s.strip.size + 1) }
    }

    @Test fun doneWhenDeckEmpty() {
        val end = perfect(FilmStrip.start(4, Rng(5)))
        assertTrue(end.done)
        assertEquals(listOf(0, 1, 2, 3), end.strip)
        assertEquals(3, end.rightFirstTime)
        assertEquals(3, end.toPlace)
        assertFailsWith<IllegalArgumentException> { FilmStrip.place(end, 0) }
    }

    @Test fun frameTimes() {
        assertEquals(listOf(0f, .5f, 1f), FilmStrip.frameTimes(3))
        assertEquals(listOf(0f, 1 / 3f, 2 / 3f, 1f), FilmStrip.frameTimes(4))
    }

    @Test fun candidatesOnlyFromPassedLessons() {
        val kid1 = content.level("kid-1")
        val decks = StripDecks.candidates(content, kid1) { it == "k1-moving" }
        assertTrue(decks.isNotEmpty())
        val moving = content.lesson("k1-moving")!!.steps.map { it.id }.toSet()
        decks.forEach { assertTrue(it.stepId in moving, it.stepId) }
        assertTrue(decks.all { it is StripDeck.Play })
    }

    @Test fun wordsDeckFromOrderStep() {
        val kid1 = content.level("kid-1")
        val decks = StripDecks.candidates(content, kid1) { it == "k1-downs" }
        assertTrue(StripDeck.Words("k1-downs-07", listOf("1st down", "2nd down", "3rd down", "4th down")) in decks, "$decks")
    }

    @Test fun nothingPassedNothingToPlay() {
        assertEquals(emptyList(), StripDecks.candidates(content, content.level("kid-1")) { false })
    }
}
