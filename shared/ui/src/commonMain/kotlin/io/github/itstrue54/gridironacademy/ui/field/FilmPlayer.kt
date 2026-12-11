package io.github.itstrue54.gridironacademy.ui.field

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.itstrue54.gridironacademy.model.Diagram
import io.github.itstrue54.gridironacademy.ui.components.ReplayChip
import io.github.itstrue54.gridironacademy.ui.lesson.spoken
import io.github.itstrue54.gridironacademy.ui.resources.Res
import io.github.itstrue54.gridironacademy.ui.resources.watch_again
import io.github.itstrue54.gridironacademy.ui.theme.Gridiron
import kotlinx.coroutines.delay

/**
 * Film mode (DESIGN 7.8), on a teaching card or a drill's done screen: the play runs once, a beat after the card
 * appears, and Watch again runs it again. The drawn paths stay as the guide; a faint ghost marks
 * where each player started. Reduced motion keeps the still picture, paths and all.
 */
@Composable
fun FilmPlayer(key: String, diagram: Diagram, modifier: Modifier = Modifier) {
    val reduced = Gridiron.reducedMotion
    val millis = Gridiron.skin.revealMillis * FILM_TO_REVEAL
    val spoken = remember(diagram) { diagram.spoken() }
    val progress = remember(key) { Animatable(0f) }
    var plays by remember(key) { mutableStateOf(0) }
    LaunchedEffect(plays, reduced) {
        if (reduced) return@LaunchedEffect
        if (plays == 0) delay(FILM_LEAD_MS)
        progress.snapTo(0f)
        progress.animateTo(1f, tween(millis, easing = LinearOutSlowInEasing))
    }
    // Under the field, not on it: any corner of the field can be where the play ends.
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FieldDiagram(
            diagram, description = spoken, modifier = Modifier.fillMaxWidth(),
            motion = if (reduced) null else progress::value,
            motionKinds = FieldGeometry.FILM_KINDS, motionStaggerMs = 0,
        )
        if (!reduced) ReplayChip(onClick = { plays++ }, modifier = Modifier, label = Res.string.watch_again)
    }
}

/** A play runs this many reveals long (2.7 s Kid, 1.9 s Adult); it waits this long after the card appears. */
internal const val FILM_TO_REVEAL = 3
internal const val FILM_LEAD_MS = 500L
