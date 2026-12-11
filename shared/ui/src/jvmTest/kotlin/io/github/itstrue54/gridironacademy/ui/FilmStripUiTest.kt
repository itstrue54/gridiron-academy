package io.github.itstrue54.gridironacademy.ui

import androidx.compose.ui.test.*
import io.github.itstrue54.gridironacademy.content.ClasspathContentSource
import io.github.itstrue54.gridironacademy.content.ContentLoader
import io.github.itstrue54.gridironacademy.engine.Answer
import io.github.itstrue54.gridironacademy.engine.StripDeck
import io.github.itstrue54.gridironacademy.model.*
import io.github.itstrue54.gridironacademy.progress.AgeBand
import io.github.itstrue54.gridironacademy.ui.app.InMemoryLearnerStore
import io.github.itstrue54.gridironacademy.ui.app.LearnerAppState
import io.github.itstrue54.gridironacademy.ui.games.FilmStripScreen
import io.github.itstrue54.gridironacademy.ui.theme.GridironTheme
import kotlin.test.Test

/** Film Strip (recall design 5.2) plays by labelled buttons alone, and reads without motion. */
@OptIn(ExperimentalTestApi::class)
class FilmStripUiTest {
    private val content = ContentLoader.load(ClasspathContentSource())

    private fun perfect(step: Step): Answer = when (step) {
        is Learn -> Answer.Seen
        is MultipleChoice -> Answer.Choice(step.answer)
        is ReadDefense -> Answer.Choice(step.answer)
        is TrueFalse -> Answer.Bool(step.answer)
        is Match -> Answer.Matches(step.pairs.associate { it.left to it.right })
        is Order -> Answer.Ordering(step.items)
        is DiagramTap -> Answer.Taps(step.targets)
        is Situation -> Answer.Choice(step.options.indexOfFirst { it.quality == Quality.BEST })
    }

    /** A kid who has passed every kid-1 drill, on Film Strip with the 1st-to-4th-down words. */
    private fun onDownsStrip(): LearnerAppState {
        val s = LearnerAppState(content, InMemoryLearnerStore()) { 500 }.also { it.createProfile("Leo", AgeBand.AGE_8_9) }
        val kid1 = content.level("kid-1")
        content.unitsOf(kid1).flatMap { it.lessons }.forEach { lesson ->
            s.startLesson(kid1, lesson)
            val c = s.lessonController(kid1.id, lesson.id)
            while (!c.finished) { c.submit(perfect(c.step!!)); if (!c.finished && c.grade != null) c.next() }
            s.finishLesson(kid1.id, lesson.id, c.result)
            s.back()
        }
        s.openLevel(kid1)
        s.startFilmStrip(kid1, s.stripDecks(kid1).first { it.stepId == "k1-downs-07" })
        return s
    }

    @Test fun playableByLabelsAlone() = runComposeUiTest {
        val s = onDownsStrip()
        setContent { GridironTheme(skin = s.skin, dark = false) { FilmStripScreen(s, "kid-1", "k1-downs-07") } }
        repeat(3) {
            onNodeWithContentDescription("Put it first").performClick()
            onNodeWithText("Place").performClick()
            onNode(hasText("Right spot", substring = true) or hasText("It goes here", substring = true)).assertExists()
            onNodeWithText(if (it < 2) "Next card" else "See how you did").performClick()
        }
        onNodeWithText("in the right place first time", substring = true).assertExists()
        onNodeWithText("Play another").assertExists()
    }

    @Test fun reducedMotionNumbersTheStrip() = runComposeUiTest {
        val s = onDownsStrip()
        setContent { GridironTheme(skin = s.skin, dark = false, reducedMotion = true) { FilmStripScreen(s, "kid-1", "k1-downs-07") } }
        onNodeWithContentDescription("Put it last").performClick()
        onNodeWithText("Place").performClick()
        onNodeWithText("1").assertExists()
        onNodeWithText("2").assertExists()
    }

    @Test fun theDealtFrameDoesNotGiveItsMomentAway() = runComposeUiTest {
        val s = LearnerAppState(content, InMemoryLearnerStore()) { 500 }.also { it.createProfile("Sam", AgeBand.AGE_18_PLUS) }
        val a1 = content.level("adult-1")
        val lesson = s.lesson(a1.id, "a1-downs")
        s.startLesson(a1, lesson)
        val c = s.lessonController(a1.id, lesson.id)
        while (!c.finished) { c.submit(perfect(c.step!!)); if (!c.finished && c.grade != null) c.next() }
        s.finishLesson(a1.id, lesson.id, c.result)
        s.back()
        val deck = s.stripDecks(a1).first { it is StripDeck.Play }
        s.startFilmStrip(a1, deck)
        setContent { GridironTheme(skin = s.skin, dark = true) { FilmStripScreen(s, a1.id, deck.stepId) } }
        onNodeWithContentDescription("A moment from the play", substring = true).assertExists()
    }
}
