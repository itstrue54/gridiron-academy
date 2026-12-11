package io.github.itstrue54.gridironacademy.ui

import androidx.compose.ui.test.*
import io.github.itstrue54.gridironacademy.content.ClasspathContentSource
import io.github.itstrue54.gridironacademy.content.ContentLoader
import io.github.itstrue54.gridironacademy.engine.Answer
import io.github.itstrue54.gridironacademy.engine.Highlights
import io.github.itstrue54.gridironacademy.model.Learn
import io.github.itstrue54.gridironacademy.progress.AgeBand
import io.github.itstrue54.gridironacademy.ui.app.InMemoryLearnerStore
import io.github.itstrue54.gridironacademy.ui.app.LearnerApp
import io.github.itstrue54.gridironacademy.ui.app.LearnerAppState
import io.github.itstrue54.gridironacademy.ui.app.LessonController
import io.github.itstrue54.gridironacademy.ui.lesson.spoken
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

/** The drill done screen replays the drill's key play and names its ideas (recall design 5.1). */
@OptIn(ExperimentalTestApi::class)
class DrillHighlightUiTest {
    private val content = ContentLoader.load(ClasspathContentSource())
    private val glossary = content.glossary.entries.associateBy { it.id }

    /** A kid profile that has just finished [lessonId] on kid-1, answering everything wrong. */
    private fun doneWith(lessonId: String): LearnerAppState {
        val s = LearnerAppState(content, InMemoryLearnerStore()) { 500 }.also { it.createProfile("Leo", AgeBand.AGE_8_9) }
        val level = content.level("kid-1")
        val lesson = s.lesson(level.id, lessonId)
        s.openLevel(level)
        s.startLesson(level, lesson)
        val c = LessonController(lesson.steps)
        while (!c.finished) { c.submit(Answer.Seen.takeIf { c.step is Learn } ?: Answer.Choice(-1)); if (!c.finished && c.grade != null) c.next() }
        s.finishLesson(level.id, lesson.id, c.result)
        return s
    }

    @Test fun showsHighlightAndIdeas() = runComposeUiTest {
        val s = doneWith("k1-scoring")
        val play = Highlights.of(s.lesson("kid-1", "k1-scoring"))!!.diagram.spoken()
        setContent { LearnerApp(s, dark = false) }
        onNode(hasContentDescription(play, substring = true)).assertExists()
        onNodeWithText(glossary.getValue("touchdown").term).assertExists()
    }

    @Test fun textOnlyDrillShowsIdeasOnly() = runComposeUiTest {
        val s = doneWith("k1-flag")
        setContent { LearnerApp(s, dark = false) }
        onNodeWithText(glossary.getValue("flag-football").term).assertExists()
        onAllNodes(hasContentDescription("The ball", substring = true)).assertCountEquals(0)
    }

    @Test fun chipOpensTermSheet() = runComposeUiTest {
        val s = doneWith("k1-flag")
        setContent { LearnerApp(s, dark = false) }
        onNodeWithText(glossary.getValue("tackle").term).performScrollTo().performClick()
        onNodeWithText(glossary.getValue("tackle").kid).assertExists()
    }

    /** TalkBack hears a button that says what it does, not a plain label. */
    @Test fun chipsAreButtonsThatSayTheyOpenTheMeaning() = runComposeUiTest {
        val s = doneWith("k1-flag")
        setContent { LearnerApp(s, dark = false) }
        val chip = onNode(hasText(glossary.getValue("tackle").term) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
        chip.assertExists()
        assertEquals("See what it means", chip.fetchSemanticsNode().config[SemanticsActions.OnClick].label)
    }

    /** On an ordinary phone (360 x 760 dp) the ideas are on screen without scrolling. */
    @Test fun ideasShowWithoutScrollingOnAPhone() = runComposeUiTest {
        val s = doneWith("k1-scoring")
        setContent { Box(Modifier.size(360.dp, 760.dp)) { LearnerApp(s, dark = false) } }
        onNodeWithText(glossary.getValue("touchdown").term).assertIsDisplayed()
        onNodeWithText(glossary.getValue("field-goal").term).assertIsDisplayed()
    }
}
