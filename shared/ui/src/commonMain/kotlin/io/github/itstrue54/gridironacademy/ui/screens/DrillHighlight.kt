package io.github.itstrue54.gridironacademy.ui.screens

import io.github.itstrue54.gridironacademy.ui.resources.see_meaning
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.clickable
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.itstrue54.gridironacademy.engine.Highlights
import io.github.itstrue54.gridironacademy.model.GlossaryEntry
import io.github.itstrue54.gridironacademy.ui.app.LearnerAppState
import io.github.itstrue54.gridironacademy.ui.components.TermSheet
import io.github.itstrue54.gridironacademy.ui.field.FieldDiagram
import io.github.itstrue54.gridironacademy.ui.field.FilmPlayer
import io.github.itstrue54.gridironacademy.ui.lesson.spoken
import io.github.itstrue54.gridironacademy.ui.resources.Res
import io.github.itstrue54.gridironacademy.ui.resources.ideas_from_drill_adult
import io.github.itstrue54.gridironacademy.ui.resources.ideas_from_drill_kid
import io.github.itstrue54.gridironacademy.ui.theme.Gridiron
import io.github.itstrue54.gridironacademy.ui.theme.Voice
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

/**
 * The drill highlight (recall design 5.1): the drill's key play runs once on its done
 * screen, then the ideas it taught as chips that open their glossary line. Shown on a pass
 * and on a not-yet alike: it is a recap, not a reward.
 */
@Composable
fun DrillHighlight(state: LearnerAppState, levelId: String, lessonId: String, modifier: Modifier = Modifier) {
    val lesson = state.lesson(levelId, lessonId)
    val highlight = remember(lesson) { Highlights.of(lesson) }
    val ideas = remember(lesson) { Highlights.ideas(state.content, lesson) }
    // The ideas first, then the play: on a phone the chips must show without scrolling, and
    // the play, capped in width so it isn't taller than it needs to be, runs just below them.
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        if (ideas.isNotEmpty()) IdeaChips(ideas)
        if (highlight != null) {
            if (Gridiron.skin.primeTime) Box(Modifier.fillMaxWidth().height(1.dp).background(Gridiron.colors.gold))
            val field = Modifier.widthIn(max = MAX_FIELD_WIDTH).fillMaxWidth()
            if (highlight.moves) {
                FilmPlayer("done-${highlight.stepId}", highlight.diagram, field)
            } else {
                val d = highlight.diagram
                FieldDiagram(d, description = remember(d) { d.spoken() }, modifier = field)
            }
        }
    }
}

/** One chip per idea the drill taught; tapping one opens its [TermSheet]. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IdeaChips(ideas: List<GlossaryEntry>) {
    val c = Gridiron.colors
    val kid = Gridiron.skin.voice == Voice.KID
    var open by remember { mutableStateOf<GlossaryEntry?>(null) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(if (kid) Res.string.ideas_from_drill_kid else Res.string.ideas_from_drill_adult),
            style = Gridiron.type.label, color = c.inkDim, modifier = Modifier.semantics { heading() },
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ideas.forEachIndexed { i, entry -> IdeaChip(entry, i) { open = entry } }
        }
    }
    open?.let { TermSheet(it, onClose = { open = null }) }
}

@Composable
private fun IdeaChip(entry: GlossaryEntry, index: Int, onClick: () -> Unit) {
    val c = Gridiron.colors
    // Kid: each chip gives one small pop, a beat after the last, so the eye reads them in
    // order. They rest at full size, so a chip is never stuck small. Reduced motion, Prime Time: still.
    val bounce = Gridiron.skin.voice == Voice.KID && !Gridiron.reducedMotion
    val scale = remember { Animatable(1f) }
    LaunchedEffect(bounce) {
        if (!bounce) return@LaunchedEffect
        delay(CHIP_LEAD_MS + index * CHIP_STAGGER_MS)
        scale.animateTo(CHIP_POP, spring(stiffness = 800f))
        scale.animateTo(1f, spring(dampingRatio = 0.5f))
    }
    // A button that says what it does: TalkBack reads "Touchdown, button, double tap to see
    // what it means" (Surface's own onClick sets no role and no label).
    val action = stringResource(Res.string.see_meaning)
    Surface(
        shape = Gridiron.skin.chipShape,
        color = c.surfaceRaised,
        contentColor = c.ink,
        border = BorderStroke(1.5.dp, c.gold),
        modifier = Modifier.heightIn(min = Gridiron.skin.touchTarget)
            .graphicsLayer { scaleX = scale.value; scaleY = scale.value }
            .clip(Gridiron.skin.chipShape)
            .clickable(onClickLabel = action, role = Role.Button, onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
            Text(entry.term, style = Gridiron.type.answer)
        }
    }
}

private val MAX_FIELD_WIDTH = 280.dp
private const val CHIP_LEAD_MS = 600L
private const val CHIP_STAGGER_MS = 120L
private const val CHIP_POP = 1.12f
