package io.github.itstrue54.gridironacademy

import io.github.itstrue54.gridironacademy.content.*
import io.github.itstrue54.gridironacademy.engine.*
import io.github.itstrue54.gridironacademy.model.*
import kotlin.test.*

/** The drill highlight (recall design 5.1): which play a drill's done screen replays. */
class HighlightTest {
    private val content = ContentLoader.load(ClasspathContentSource())

    private val runner = DiagramPlayer("rb", "RB", Side.OFFENSE, 0f, -5f)
    private val moving = Diagram(players = listOf(runner), routes = listOf(DiagramRoute("rb", listOf(Pt(0f, 5f)), PathKind.RUN)))
    private val still = Diagram(players = listOf(runner))

    private fun learn(id: String, d: Diagram?, concept: String? = null) = Learn(id, "t", "b", d, concept)
    private fun tf(id: String, concept: String? = null) = TrueFalse(id, "s", true, "e", concept)
    private fun lesson(vararg steps: Step, highlight: String? = null) = Lesson("l", "L", steps = steps.toList(), highlight = highlight)

    @Test fun explicitHighlightWins() {
        val l = lesson(learn("a", moving), learn("b", moving), tf("c"), highlight = "a")
        assertEquals("a", Highlights.of(l)!!.stepId)
    }

    @Test fun fallsBackToLastMovingLearnCard() {
        val l = lesson(learn("a", moving), learn("b", moving), learn("c", still), tf("d"))
        val h = Highlights.of(l)!!
        assertEquals("b", h.stepId)
        assertTrue(h.moves)
    }

    @Test fun fallsBackToLastTeachingPictureStill() {
        val tap = DiagramTap("tap", "p", still, setOf("rb"), "e")
        val l = lesson(learn("a", still), tap, tf("c"))
        val h = Highlights.of(l)!!
        assertEquals("a", h.stepId)
        assertFalse(h.moves)
    }

    /** A quiz picture without its answer would re-show a missed question unsolved: not a recap. */
    @Test fun neverFallsBackToAQuizPicture() {
        val tap = DiagramTap("tap", "p", still, setOf("rb"), "e")
        val mc = MultipleChoice("mc", "p", listOf("a", "b"), 0, "e", diagram = still)
        assertNull(Highlights.of(lesson(learn("a", null), tap, mc)))
    }

    @Test fun aReadTheDefenseRevealCanBeTheStill() {
        val rd = ReadDefense("rd", "p", still, listOf("a", "b"), 0, still, "e")
        assertEquals("rd", Highlights.of(lesson(rd, tf("b")))!!.stepId)
    }

    @Test fun noPictureNoHighlight() {
        assertNull(Highlights.of(lesson(learn("a", null), tf("b"))))
    }

    @Test fun ideasAreFirstThreeConcepts() {
        val l = lesson(tf("a", "touchdown"), tf("b", "touchdown"), tf("c", "field-goal"), tf("d", "punt"), tf("e", "snap"))
        assertEquals(listOf("touchdown", "field-goal", "punt"), Highlights.ideas(content, l).map { it.id })
    }

    @Test fun validatorRejectsBadHighlight() {
        val glossary = content.glossary.entries.map { it.id }.toSet()
        val missing = CourseUnit("u", "U", listOf(lesson(learn("a", moving), tf("b"), highlight = "nope")))
        val noPic = CourseUnit("u", "U", listOf(lesson(learn("a", moving), tf("b"), highlight = "b")))
        val e1 = ContentValidator.validateUnit(missing, kid = false, glossaryIds = glossary)
        val e2 = ContentValidator.validateUnit(noPic, kid = false, glossaryIds = glossary)
        assertTrue(e1.any { "highlight nope is not a step of" in it }, "$e1")
        assertTrue(e2.any { "highlight b has no picture" in it }, "$e2")
    }

    @Test fun everyShippedLessonWithAMovingCardHighlightsIt() {
        val withPlay = content.lessons.filter { l -> l.steps.any { it is Learn && it.diagram?.moves() == true } }
        assertTrue(withPlay.size >= 40, "expected the ~47 lessons with moving plays, got ${withPlay.size}")
        withPlay.forEach { assertEquals(true, Highlights.of(it)?.moves, it.id) }
    }
}
