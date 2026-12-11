package io.github.itstrue54.gridironacademy.ui.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.itstrue54.gridironacademy.engine.FilmStrip
import io.github.itstrue54.gridironacademy.engine.FilmStripState
import io.github.itstrue54.gridironacademy.engine.Rng
import io.github.itstrue54.gridironacademy.engine.StripDeck

/**
 * One Film Strip round on screen (recall design 5.2). Nothing it does is recorded: recall
 * games never gate, score or save (ADR-016).
 */
class FilmStripController(val deck: StripDeck, val frames: Int, private val rng: Rng) {
    /** How many cards this round has: a play's frames, or an ordering step's items. */
    val cards: Int = when (deck) {
        is StripDeck.Play -> frames
        is StripDeck.Words -> deck.items.size
    }

    var state: FilmStripState by mutableStateOf(FilmStrip.start(cards, rng))
        private set

    /** Bumped by every placement, so the screen can animate the latest one. */
    var placed: Int by mutableStateOf(0)
        private set

    /** True from a placement until [next]: the placed card and its verdict are on screen. */
    var reviewing: Boolean by mutableStateOf(false)
        private set

    fun place(gap: Int) {
        state = FilmStrip.place(state, gap)
        placed++
        reviewing = true
    }

    /** On to the next card, or the result once every card is down. */
    fun next() { reviewing = false }

    /** Where [card] falls in the play, 0 at the snap to 1 at the end (play decks). */
    fun timeOf(card: Int): Float = FilmStrip.frameTimes(cards)[card]

    /** A new deal of the same cards, from the same seeded [Rng]. */
    fun again() {
        state = FilmStrip.start(cards, rng)
        placed = 0
        reviewing = false
    }
}
