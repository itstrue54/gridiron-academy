package io.github.itstrue54.gridironacademy.engine

import io.github.itstrue54.gridironacademy.content.Content
import io.github.itstrue54.gridironacademy.model.*

/** The field picture a step shows, if any: a read-the-defense step shows its reveal. */
fun Step.picture(): Diagram? = when (this) {
    is Learn -> diagram
    is MultipleChoice -> diagram
    is DiagramTap -> diagram
    is ReadDefense -> reveal
    else -> null
}

/** True when the play runs in film mode (DESIGN 7.8): someone has a path, or the ball moves. */
fun Diagram.moves(): Boolean = routes.isNotEmpty() || ball.size > 1

/** The play a drill's done screen replays (recall design 5.1). */
data class Highlight(val stepId: String, val diagram: Diagram, val moves: Boolean)

object Highlights {
    /** At most this many idea chips under the highlight. */
    const val MAX_IDEAS = 3

    /**
     * The lesson's `highlight` when set; else its last teaching card whose play moves; else
     * its last teaching picture or read-the-defense reveal, shown still; else none. A quiz
     * picture is never picked on its own: without its answer it would re-show a missed
     * question unsolved, which is no recap.
     */
    fun of(lesson: Lesson): Highlight? {
        val chosen = lesson.highlight?.let { id -> lesson.steps.firstOrNull { it.id == id } }
            ?: lesson.steps.lastOrNull { it is Learn && it.diagram?.moves() == true }
            ?: lesson.steps.lastOrNull { (it is Learn || it is ReadDefense) && it.picture() != null }
            ?: return null
        val d = chosen.picture() ?: return null
        return Highlight(chosen.id, d, d.moves())
    }

    /** The glossary entries of the ideas the drill taught, in the order they first appear. */
    fun ideas(content: Content, lesson: Lesson): List<GlossaryEntry> {
        val byId = content.glossary.entries.associateBy { it.id }
        return content.conceptsOf(lesson).mapNotNull { byId[it] }.take(MAX_IDEAS)
    }
}
