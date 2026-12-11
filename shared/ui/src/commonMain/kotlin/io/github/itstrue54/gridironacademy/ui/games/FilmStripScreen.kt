package io.github.itstrue54.gridironacademy.ui.games

import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.BoxWithConstraints
import io.github.itstrue54.gridironacademy.ui.resources.ball_behind
import io.github.itstrue54.gridironacademy.ui.resources.ball_past
import io.github.itstrue54.gridironacademy.ui.resources.ball_at_line
import io.github.itstrue54.gridironacademy.ui.resources.just_placed
import io.github.itstrue54.gridironacademy.ui.resources.goes_between
import io.github.itstrue54.gridironacademy.ui.resources.goes_last
import io.github.itstrue54.gridironacademy.ui.resources.goes_first
import org.jetbrains.compose.resources.pluralStringResource
import kotlin.math.roundToInt
import kotlin.math.abs
import io.github.itstrue54.gridironacademy.ui.field.FilmFrames
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.itstrue54.gridironacademy.engine.StripDeck
import io.github.itstrue54.gridironacademy.ui.app.FilmStripController
import io.github.itstrue54.gridironacademy.ui.app.LearnerAppState
import io.github.itstrue54.gridironacademy.ui.components.Glyph
import io.github.itstrue54.gridironacademy.ui.components.GlyphIcon
import io.github.itstrue54.gridironacademy.ui.components.IconAction
import io.github.itstrue54.gridironacademy.ui.components.PrimaryButton
import io.github.itstrue54.gridironacademy.ui.components.SecondaryButton
import io.github.itstrue54.gridironacademy.ui.theme.screenBackground
import io.github.itstrue54.gridironacademy.ui.field.FILM_TO_REVEAL
import io.github.itstrue54.gridironacademy.ui.field.FieldDiagram
import io.github.itstrue54.gridironacademy.ui.field.FieldGeometry
import io.github.itstrue54.gridironacademy.ui.lesson.spoken
import io.github.itstrue54.gridironacademy.ui.resources.Res
import io.github.itstrue54.gridironacademy.ui.resources.card_n_of_m
import io.github.itstrue54.gridironacademy.ui.resources.close_game
import io.github.itstrue54.gridironacademy.ui.resources.done
import io.github.itstrue54.gridironacademy.ui.resources.moment_dealt
import io.github.itstrue54.gridironacademy.ui.resources.moment_early
import io.github.itstrue54.gridironacademy.ui.resources.moment_end
import io.github.itstrue54.gridironacademy.ui.resources.moment_late
import io.github.itstrue54.gridironacademy.ui.resources.moment_middle
import io.github.itstrue54.gridironacademy.ui.resources.moment_snap
import io.github.itstrue54.gridironacademy.ui.resources.next_card
import io.github.itstrue54.gridironacademy.ui.resources.place
import io.github.itstrue54.gridironacademy.ui.resources.play_another
import io.github.itstrue54.gridironacademy.ui.resources.put_between
import io.github.itstrue54.gridironacademy.ui.resources.put_first
import io.github.itstrue54.gridironacademy.ui.resources.put_in_order
import io.github.itstrue54.gridironacademy.ui.resources.put_last
import io.github.itstrue54.gridironacademy.ui.resources.right_spot
import io.github.itstrue54.gridironacademy.ui.resources.see_result
import io.github.itstrue54.gridironacademy.ui.resources.strip_hint
import io.github.itstrue54.gridironacademy.ui.resources.strip_result
import io.github.itstrue54.gridironacademy.ui.theme.Gridiron
import androidx.compose.runtime.withFrameNanos
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Film Strip (recall design 5.2): put a play's frames, or an ordering step's words, in order.
 * One card is dealt at a time; the learner taps a gap on the strip and Place. A card put in
 * the wrong gap drops there, then slides to where it goes, and the play runs between its
 * neighbours so the learner sees why. Nothing is scored or saved (ADR-016).
 */
@Composable
fun FilmStripScreen(state: LearnerAppState, levelId: String, stepId: String) {
    val controller = state.filmStripControllerOrNull(levelId, stepId) ?: return
    val c = Gridiron.colors
    val s = controller.state
    val showingResult = s.done && !controller.reviewing
    Column(Modifier.fillMaxSize().screenBackground().safeDrawingPadding()) {
        Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconAction(Glyph.CLOSE, stringResource(Res.string.close_game), onClick = { state.requestBack() })
            Text(
                stringResource(Res.string.put_in_order), style = Gridiron.type.title, color = c.ink,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            val current = if (s.done) controller.cards else s.placements.size + if (controller.reviewing) 1 else 2
            Text(stringResource(Res.string.card_n_of_m, current, controller.cards), style = Gridiron.type.label, color = c.inkDim, modifier = Modifier.padding(end = 16.dp))
        }
        if (showingResult) ResultView(state, controller, levelId, stepId) else RoundView(controller)
    }
}

@Composable
private fun RoundView(controller: FilmStripController) {
    val c = Gridiron.colors
    val reduced = Gridiron.reducedMotion
    val s = controller.state
    val last = s.placements.lastOrNull()
    val reviewing = controller.reviewing && last != null
    var gap by remember(controller.placed, controller.state) { mutableStateOf<Int?>(null) }
    // A wrong card drops where it was put, then slides to where it goes.
    var settled by remember(controller.placed) { mutableStateOf(reduced || last?.right != false) }
    val film = remember(controller.placed) { Animatable(last?.let { controller.timeOf(it.card) } ?: 0f) }
    val shown: List<Int> = if (reviewing && !settled) {
        s.strip.filter { it != last!!.card }.toMutableList().apply { add(last!!.chosenGap, last.card) }
    } else s.strip
    val filmMillis = Gridiron.skin.revealMillis * FILM_TO_REVEAL
    LaunchedEffect(controller.placed) {
        if (!reviewing) return@LaunchedEffect
        if (!settled) { framePause(DROP_MS); settled = true; framePause(SLIDE_MS.toLong()) }
        // In a play, the two frames either side of the placed one run as film.
        if (!reduced && controller.deck is StripDeck.Play) {
            val i = s.strip.indexOf(last!!.card)
            val from = controller.timeOf(s.strip[(i - 1).coerceAtLeast(0)])
            val to = controller.timeOf(s.strip[(i + 1).coerceAtMost(s.strip.lastIndex)])
            val millis = (filmMillis * (to - from)).toInt()
            film.snapTo(from)
            if (millis > 0) film.animateTo(to, tween(millis, easing = LinearEasing))
        }
    }

    ViewerAndControls(viewer = { m ->
        // The big viewer: the dealt card, or after a placement the play between its neighbours.
        Box(m, contentAlignment = Alignment.Center) {
            val card = if (reviewing) last!!.card else s.deck.firstOrNull()
            if (card != null) {
                when (val deck = controller.deck) {
                    is StripDeck.Play -> {
                        val spoken = remember(deck) { deck.diagram.spoken() }
                        val dealt = stringResource(Res.string.moment_dealt)
                        val moment = momentOf(card, controller.cards)?.let { stringResource(it) }
                        // The play's own description is read once, with the first card dealt;
                        // a dealt card never says its moment, which would give it away.
                        val t = controller.timeOf(card)
                        val ball = ballLine(deck, t)
                        val description = when {
                            reviewing -> listOfNotNull(moment ?: dealt, ball).joinToString(". ")
                            s.placements.isEmpty() -> listOfNotNull(spoken, dealt, ball).joinToString(". ")
                            else -> listOfNotNull(dealt, ball).joinToString(". ")
                        }
                        FieldDiagram(
                            deck.diagram, description = description,
                            modifier = Modifier.widthIn(max = VIEWER_MAX_WIDTH).fillMaxHeight(),
                            fitToCard = false,
                            motion = if (reviewing) film::value else ({ t }),
                            motionKinds = FieldGeometry.FILM_KINDS, motionStaggerMs = 0, controls = false,
                        )
                    }
                    is StripDeck.Words -> WordCard(deck.items[card], big = true)
                }
            }
        }
    }) {
        Strip(controller, shown, numbered = reduced, outlined = if (reviewing) last!!.card else null, gap = gap.takeIf { !reviewing }, onGap = { gap = it })
        if (reviewing) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlyphIcon(if (last!!.right) Glyph.CHECK else Glyph.DASH, if (last.right) c.correct else c.gold, size = 22.dp)
                // Says where, so "here" needs no eyes; read out as it appears (focus left with Place).
                val i = s.strip.indexOf(last.card)
                val verdict = when {
                    last.right -> stringResource(Res.string.right_spot)
                    i == 0 -> stringResource(Res.string.goes_first)
                    i == s.strip.lastIndex -> stringResource(Res.string.goes_last)
                    else -> stringResource(Res.string.goes_between, i, i + 2)
                }
                Text(verdict, style = Gridiron.type.title, color = c.ink, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            }
            PrimaryButton(
                stringResource(if (s.done) Res.string.see_result else Res.string.next_card),
                onClick = { controller.next() }, modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            )
        } else {
            Text(stringResource(Res.string.strip_hint), style = Gridiron.type.label, color = c.inkDim)
            PrimaryButton(
                stringResource(Res.string.place), enabled = gap != null,
                onClick = { gap?.let { controller.place(it) } }, modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            )
        }
    }
}

private sealed interface StripItem {
    val key: String
    data class Card(val card: Int, val position: Int) : StripItem { override val key = "card-$card" }
    data class Gap(val index: Int, val before: Int?) : StripItem { override val key = "gap-${before ?: "end"}" }
}

/**
 * The strip: the placed cards in order, scrolling sideways, with a gap button before, between
 * and after them while a card waits to be placed. Gap buttons are full touch targets with
 * labels, so the game plays without dragging or seeing.
 */
@Composable
private fun Strip(controller: FilmStripController, shown: List<Int>, numbered: Boolean, outlined: Int?, gap: Int?, onGap: (Int) -> Unit) {
    val reduced = Gridiron.reducedMotion
    val placing = !controller.reviewing && !controller.state.done
    val items = buildList {
        shown.forEachIndexed { i, card ->
            if (placing) add(StripItem.Gap(i, card))
            add(StripItem.Card(card, i))
        }
        if (placing) add(StripItem.Gap(shown.size, null))
    }
    val list = rememberLazyListState()
    // Again once the card has slid to where it goes: it can land off screen on a long strip.
    LaunchedEffect(controller.placed, outlined, shown) {
        val i = items.indexOfFirst { it is StripItem.Card && it.card == outlined }
        if (i >= 0) { if (reduced) list.scrollToItem((i - 1).coerceAtLeast(0)) else list.animateScrollToItem((i - 1).coerceAtLeast(0)) }
    }
    LazyRow(
        Modifier.fillMaxWidth().height(STRIP_HEIGHT),
        state = list,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(items, key = { it.key }) { item ->
            val anim = Modifier.animateItem(fadeInSpec = null, placementSpec = if (reduced) null else tween(SLIDE_MS), fadeOutSpec = null)
            when (item) {
                is StripItem.Gap -> GapButton(item.index, shown.size, selected = gap == item.index, onClick = { onGap(item.index) }, modifier = anim)
                is StripItem.Card -> StripCard(controller, item.card, number = if (numbered) item.position + 1 else null, outlined = item.card == outlined, modifier = anim)
            }
        }
    }
}

@Composable
private fun GapButton(index: Int, cards: Int, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val c = Gridiron.colors
    val label = when (index) {
        0 -> stringResource(Res.string.put_first)
        cards -> stringResource(Res.string.put_last)
        else -> stringResource(Res.string.put_between, index, index + 1)
    }
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier.width(Gridiron.skin.touchTarget).fillMaxHeight()
            .clip(shape)
            .background(if (selected) c.gold.copy(alpha = 0.22f) else c.surfaceRaised.copy(alpha = 0f))
            .border(BorderStroke(if (selected) 2.dp else 1.dp, if (selected) c.gold else c.line), shape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label; this.selected = selected },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.width(if (selected) 6.dp else 3.dp).fillMaxHeight(0.6f).clip(CircleShape).background(if (selected) c.gold else c.line))
    }
}

@Composable
private fun StripCard(controller: FilmStripController, card: Int, number: Int?, outlined: Boolean, modifier: Modifier) {
    val c = Gridiron.colors
    val shape = RoundedCornerShape(10.dp)
    val justPlaced = stringResource(Res.string.just_placed)
    Box(
        modifier.width(CARD_WIDTH).fillMaxHeight().clip(shape)
            .border(BorderStroke(if (outlined) 2.dp else 1.dp, if (outlined) c.gold else c.line), shape)
            .then(if (outlined) Modifier.semantics(mergeDescendants = true) { stateDescription = justPlaced } else Modifier),
    ) {
        when (val deck = controller.deck) {
            is StripDeck.Play -> {
                val t = controller.timeOf(card)
                val moment = listOfNotNull(momentOf(card, controller.cards)?.let { stringResource(it) }, ballLine(deck, t)).joinToString(". ")
                // Zone names would cover most of a thumbnail; the big viewer keeps them.
                val thumb = remember(deck) { deck.diagram.copy(zones = deck.diagram.zones.map { it.copy(label = "") }) }
                FieldDiagram(
                    thumb, description = moment, modifier = Modifier.fillMaxSize(), fitToCard = false,
                    motion = { t }, motionKinds = FieldGeometry.FILM_KINDS, motionStaggerMs = 0, controls = false,
                )
            }
            is StripDeck.Words -> WordCard(deck.items[card], big = false)
        }
        if (number != null) {
            Box(
                Modifier.padding(4.dp).size(24.dp).clip(CircleShape).background(c.gold),
                contentAlignment = Alignment.Center,
            ) { Text(number.toString(), style = Gridiron.type.label, color = c.onGold) }
        }
    }
}

@Composable
private fun WordCard(text: String, big: Boolean) {
    val c = Gridiron.colors
    Surface(
        color = c.surfaceRaised, contentColor = c.ink, shape = RoundedCornerShape(12.dp),
        border = if (big) BorderStroke(1.5.dp, c.gold) else null,
        modifier = if (big) Modifier.widthIn(max = 320.dp).fillMaxWidth() else Modifier.fillMaxSize(),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(if (big) 28.dp else 8.dp)) {
            Text(text, style = if (big) Gridiron.type.headline else Gridiron.type.body, color = c.ink, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun ResultView(state: LearnerAppState, controller: FilmStripController, levelId: String, stepId: String) {
    val c = Gridiron.colors
    val s = controller.state
    val result = stringResource(Res.string.strip_result, s.rightFirstTime, s.toPlace)
    ViewerAndControls(viewer = { m ->
        Box(m.clipToBounds(), contentAlignment = Alignment.Center) {
            when (val deck = controller.deck) {
                // The whole play, once, now that its moments are in order.
                is StripDeck.Play -> WholePlay(deck, Modifier.widthIn(max = VIEWER_MAX_WIDTH).fillMaxHeight())
                is StripDeck.Words -> Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    s.strip.forEachIndexed { i, card ->
                        Text("${i + 1}. ${deck.items[card]}", style = Gridiron.type.body, color = c.ink)
                    }
                }
            }
        }
    }, top = {
        Text(
            result, style = Gridiron.type.title, color = c.ink, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp).semantics { heading() },
        )
    }) {
        if (controller.deck is StripDeck.Play) Strip(controller, s.strip, numbered = true, outlined = null, gap = null, onGap = {})
        PrimaryButton(stringResource(Res.string.play_another), onClick = { state.playAnotherStrip(levelId, stepId) }, modifier = Modifier.fillMaxWidth())
        SecondaryButton(stringResource(Res.string.done), onClick = { state.back() }, modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp))
    }
}

/** The play from snap to end, once (still under reduced motion), sized to the space it has. */
@Composable
private fun WholePlay(deck: StripDeck.Play, modifier: Modifier) {
    val reduced = Gridiron.reducedMotion
    val millis = Gridiron.skin.revealMillis * FILM_TO_REVEAL
    val progress = remember(deck) { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(deck, reduced) {
        if (!reduced) progress.animateTo(1f, tween(millis, easing = LinearEasing))
    }
    val spoken = remember(deck) { deck.diagram.spoken() }
    FieldDiagram(
        deck.diagram, description = spoken, modifier = modifier, fitToCard = false,
        motion = progress::value, motionKinds = FieldGeometry.FILM_KINDS, motionStaggerMs = 0, controls = false,
    )
}

/**
 * The viewer and the controls under it; on a short, wide screen (a landscape phone) side by
 * side, the controls scrolling, so the picture keeps real room and the buttons stay reachable.
 * [top] sits above the viewer when stacked, and heads the controls when side by side.
 */
@Composable
private fun ViewerAndControls(
    viewer: @Composable (Modifier) -> Unit,
    top: (@Composable () -> Unit)? = null,
    controls: @Composable ColumnScope.() -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = Gridiron.skin.gutter)) {
        if (maxHeight < SHORT_SCREEN && maxWidth > maxHeight) {
            Row(Modifier.fillMaxSize().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                viewer(Modifier.weight(1f).fillMaxHeight())
                Column(
                    Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    top?.invoke()
                    controls()
                }
            }
        } else {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                top?.invoke()
                viewer(Modifier.weight(1f).fillMaxWidth())
                controls()
            }
        }
    }
}

/** Where the ball is at [t], said against the line: evidence for ordering, not the answer. */
@Composable
private fun ballLine(deck: StripDeck.Play, t: Float): String? {
    val yards = FilmFrames.ballYards(deck.diagram, t) ?: return null
    val n = abs(yards).roundToInt()
    return when {
        n == 0 -> stringResource(Res.string.ball_at_line)
        yards > 0 -> pluralStringResource(Res.plurals.ball_past, n, n)
        else -> pluralStringResource(Res.plurals.ball_behind, n, n)
    }
}

/** A frame's moment, by its place in a play of [frames] frames. */
private fun momentOf(card: Int, frames: Int): StringResource? = when {
    card == 0 -> Res.string.moment_snap
    card == frames - 1 -> Res.string.moment_end
    frames == 3 -> Res.string.moment_middle
    card <= (frames - 1) / 2 -> Res.string.moment_early
    else -> Res.string.moment_late
}

/**
 * Waits [ms] on the frame clock rather than the wall clock, so the drop and slide keep step
 * with the animations around them (and with test and render clocks).
 */
private suspend fun framePause(ms: Long) {
    val start = withFrameNanos { it }
    while (withFrameNanos { it } - start < ms * 1_000_000) Unit
}

private const val DROP_MS = 350L
private const val SLIDE_MS = 220
private val CARD_WIDTH = 112.dp
private val STRIP_HEIGHT = 136.dp
private val VIEWER_MAX_WIDTH = 360.dp
/** Below this height, with room across, the viewer goes beside the controls. */
private val SHORT_SCREEN = 480.dp
