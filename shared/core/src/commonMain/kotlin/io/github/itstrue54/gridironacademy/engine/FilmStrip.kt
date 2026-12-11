package io.github.itstrue54.gridironacademy.engine

import io.github.itstrue54.gridironacademy.content.Content
import io.github.itstrue54.gridironacademy.model.Diagram
import io.github.itstrue54.gridironacademy.model.Learn
import io.github.itstrue54.gridironacademy.model.Level
import io.github.itstrue54.gridironacademy.model.Order

/** Film Strip's numbers (recall design 5.2). */
object FilmStripRules {
    /** Frames cut from one play: the snap, the middle, the end. */
    const val KID_FRAMES = 3
    /** The snap, two moments between, the end. */
    const val ADULT_FRAMES = 4
    /**
     * Between two neighbouring frames the players and the ball must move at least this far in
     * all (yards), or two cards would look the same. Checked in the UI module, where the
     * play's motion maths lives (`FilmFrames`).
     */
    const val MIN_FRAME_MOVE_YARDS = 3f
}

/** One card put down: where the learner put it, and where it really goes. */
data class Placement(val card: Int, val chosenGap: Int, val trueGap: Int) {
    val right: Boolean get() = chosenGap == trueGap
}

/**
 * A round of Film Strip. Cards are their true order, 0 until n. [strip] is the cards put down
 * so far, always in true order (a card put in the wrong gap lands in its true one); [deck]
 * is the cards still to deal, the next one first.
 */
data class FilmStripState(val strip: List<Int>, val deck: List<Int>, val placements: List<Placement>) {
    val done: Boolean get() = deck.isEmpty()
    /** Cards put in the right gap on the first go. */
    val rightFirstTime: Int get() = placements.count { it.right }
    /** Every card dealt after the first: the round's "out of". */
    val toPlace: Int get() = placements.size + deck.size
}

object FilmStrip {
    /** The dealt order of [cards] cards from [rng]: the first goes straight onto the strip. */
    fun start(cards: Int, rng: Rng): FilmStripState {
        require(cards >= 2) { "a strip needs two cards or more" }
        val order = rng.shuffled((0 until cards).toList())
        return FilmStripState(strip = listOf(order.first()), deck = order.drop(1), placements = emptyList())
    }

    /** Puts the next dealt card in [gap] (0 = before the first card, strip.size = after the last). */
    fun place(s: FilmStripState, gap: Int): FilmStripState {
        require(!s.done) { "nothing left to place" }
        require(gap in 0..s.strip.size) { "gap $gap is not on a strip of ${s.strip.size}" }
        val card = s.deck.first()
        val trueGap = s.strip.count { it < card }
        val strip = s.strip.toMutableList().apply { add(trueGap, card) }
        return FilmStripState(strip, s.deck.drop(1), s.placements + Placement(card, gap, trueGap))
    }

    /** Evenly spaced moments of a play, 0 (the snap) to 1 (the end), for [frames] cards. */
    fun frameTimes(frames: Int): List<Float> {
        require(frames >= 2)
        return List(frames) { it / (frames - 1).toFloat() }
    }
}

/** What a Film Strip round is cut from. */
sealed interface StripDeck {
    val stepId: String

    /** Frames of a signed moving play. */
    data class Play(override val stepId: String, val diagram: Diagram) : StripDeck

    /** The items of a signed `order` step, in their right order. */
    data class Words(override val stepId: String, val items: List<String>) : StripDeck
}

object StripDecks {
    /**
     * Everything on [level] a Film Strip can be cut from, in course order, from lessons the
     * learner has passed: moving teaching cards, and ordering steps. Whether a play's frames
     * look different enough is the UI's check (`FilmFrames`).
     */
    fun candidates(content: Content, level: Level, passed: (lessonId: String) -> Boolean): List<StripDeck> =
        content.unitsOf(level).flatMap { it.lessons }.filter { passed(it.id) }.flatMap { lesson ->
            lesson.steps.mapNotNull { step ->
                when {
                    step is Learn && step.diagram?.moves() == true -> StripDeck.Play(step.id, step.diagram)
                    step is Order && step.items.size >= 2 -> StripDeck.Words(step.id, step.items)
                    else -> null
                }
            }
        }
}
