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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.dp
import io.github.itstrue54.gridironacademy.ui.app.FilmStripController
import kotlin.test.Test
import kotlin.test.assertTrue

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
            onNode(hasText("Right spot", substring = true) or hasText("It goes", substring = true)).assertExists()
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

    private fun kidOn(stepId: String): LearnerAppState {
        val s = onDownsStrip()
        s.back()
        val kid1 = content.level("kid-1")
        s.startFilmStrip(kid1, s.stripDecks(kid1).first { it.stepId == stepId })
        return s
    }

    private fun FilmStripController.trueGap() = state.strip.count { it < state.deck.first() }

    /** A miss says where the card goes, out loud: the verdict is a polite live region. */
    @Test fun verdictSaysWhereAndIsAnnounced() = runComposeUiTest {
        val s = onDownsStrip()
        val c = s.filmStripControllerOrNull("kid-1", "k1-downs-07")!!
        setContent { GridironTheme(skin = s.skin, dark = false) { FilmStripScreen(s, "kid-1", "k1-downs-07") } }
        runOnIdle { c.place(if (c.trueGap() == 0) c.state.strip.size else 0) }
        val where = Regex("It goes (first|last|between card \\d and card \\d)")
        val verdict = onNode(SemanticsMatcher("verdict") { n -> n.config.getOrNull(SemanticsProperties.Text)?.any { where.matches(it.text) } == true })
        verdict.assertExists()
        verdict.assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
    }

    /** After the slide the strip scrolls to the card, so "It goes here" has the card in view. */
    @Test fun movedCardStaysInView() = runComposeUiTest {
        val s = kidOn("k1-field-06")
        val c = s.filmStripControllerOrNull("kid-1", "k1-field-06")!!
        while (c.state.deck.size > 1) { c.place(c.trueGap()); c.next() }
        val g = c.trueGap()
        setContent { Box(Modifier.size(360.dp, 760.dp)) { GridironTheme(skin = s.skin, dark = false) { FilmStripScreen(s, "kid-1", "k1-field-06") } } }
        runOnIdle { c.place(if (g < c.state.strip.size / 2) c.state.strip.size else 0) }
        waitForIdle()
        onNode(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Just placed")).assertIsDisplayed()
    }

    /** A landscape phone (720 x 360 dp): the frame keeps real room and Place stays on screen. */
    @Test fun fitsALandscapePhone() = runComposeUiTest {
        val s = kidOn(content.level("kid-1").let { lv -> onDownsStrip().stripDecks(lv).first { it is StripDeck.Play }.stepId })
        val at = s.screen as io.github.itstrue54.gridironacademy.ui.app.Screen.FilmStripPlay
        setContent { Box(Modifier.size(720.dp, 360.dp)) { GridironTheme(skin = s.skin, dark = false) { FilmStripScreen(s, at.levelId, at.stepId) } } }
        onNodeWithText("Place").assertIsDisplayed()
        val viewer = onNodeWithContentDescription("A moment from the play", substring = true).fetchSemanticsNode()
        assertTrue(viewer.size.height >= 120 * density.density, "viewer only ${viewer.size.height}px tall")
    }

    /** A blind learner gets evidence to reason from: where the ball is in each frame. */
    @Test fun framesSayWhereTheBallIs() = runComposeUiTest {
        val s = kidOn(content.level("kid-1").let { lv -> onDownsStrip().stripDecks(lv).first { it is StripDeck.Play }.stepId })
        val at = s.screen as io.github.itstrue54.gridironacademy.ui.app.Screen.FilmStripPlay
        // Past the first card, which also carries the whole play's description.
        s.filmStripControllerOrNull(at.levelId, at.stepId)!!.let { c -> c.place(c.trueGap()); c.next() }
        setContent { GridironTheme(skin = s.skin, dark = false) { FilmStripScreen(s, at.levelId, at.stepId) } }
        onNodeWithContentDescription("A moment from the play", substring = true)
            .assert(SemanticsMatcher("says where the ball is") { n -> n.config.getOrNull(SemanticsProperties.ContentDescription)?.any { "the ball" in it.lowercase() && "line" in it } == true })
    }
}
