package io.github.itstrue54.gridironacademy.ui

import io.github.itstrue54.gridironacademy.content.ClasspathContentSource
import io.github.itstrue54.gridironacademy.content.ContentLoader
import io.github.itstrue54.gridironacademy.engine.FilmStrip
import io.github.itstrue54.gridironacademy.engine.FilmStripRules
import io.github.itstrue54.gridironacademy.engine.moves
import io.github.itstrue54.gridironacademy.model.*
import io.github.itstrue54.gridironacademy.model.Learn
import io.github.itstrue54.gridironacademy.ui.field.FilmFrames
import kotlin.test.*

/** Film Strip frames must look different from their neighbours (recall design 5.2). */
class FilmFramesTest {
    private val content = ContentLoader.load(ClasspathContentSource())
    private fun learn(id: String) = content.lessons.flatMap { it.steps }.first { it.id == id } as Learn

    @Test fun stillDiagramNeverQualifies() {
        val still = learn("k1-moving-02").diagram!!.copy(routes = emptyList(), ball = emptyList())
        assertEquals(0f, FilmFrames.movement(still, 0f, 1f))
        assertFalse(FilmFrames.qualifies(still, FilmStripRules.KID_FRAMES))
    }

    @Test fun aRunningPlayQualifies() {
        val d = learn("k1-moving-02").diagram!!
        assertTrue(FilmFrames.movement(d, 0f, 1f) > FilmStripRules.MIN_FRAME_MOVE_YARDS)
        assertTrue(FilmFrames.qualifies(d, FilmStripRules.KID_FRAMES))
    }

    @Test fun movementIsSymmetricAndZeroForTheSameMoment() {
        val d = learn("k1-moving-02").diagram!!
        assertEquals(0f, FilmFrames.movement(d, .4f, .4f))
        assertEquals(FilmFrames.movement(d, .2f, .7f), FilmFrames.movement(d, .7f, .2f), 1e-4f)
    }

    /** A carried ball moves with its carrier: one runner's 2 yards are 2 yards, not 4. */
    @Test fun aCarriedBallCountsOnce() {
        val rb = DiagramPlayer("rb", "RB", Side.OFFENSE, 0f, -5f)
        val d = Diagram(players = listOf(rb), routes = listOf(DiagramRoute("rb", listOf(Pt(0f, -3f)), PathKind.RUN)), ball = listOf(BallSpot("rb", 0f)))
        assertEquals(2f, FilmFrames.movement(d, 0f, 1f), 1e-3f)
    }

    /** The biggest single move, not a sum: eleven players shuffling a yard each don't make a new picture. */
    @Test fun manySmallMovesDoNotAddUp() {
        val ps = (0 until 11).map { DiagramPlayer("p$it", "P", Side.OFFENSE, it * 3f, 0f) }
        val d = Diagram(players = ps, routes = ps.map { DiagramRoute(it.id, listOf(Pt(it.x, 1f)), PathKind.BLOCK) })
        assertEquals(1f, FilmFrames.movement(d, 0f, 1f), 1e-3f)
        assertFalse(FilmFrames.qualifies(d, FilmStripRules.KID_FRAMES))
    }

    /** Where the ball is, against the line of scrimmage: evidence for a frame, not its answer. */
    @Test fun ballYardsTrackTheBall() {
        val d = learn("k1-scoring-01").diagram!!
        assertTrue(FilmFrames.ballYards(d, 0f)!! <= 0f, "at the snap the ball is at or behind the line")
        assertTrue(FilmFrames.ballYards(d, 1f)!! > 5f, "a touchdown run ends well past the line")
        assertNull(FilmFrames.ballYards(d.copy(ball = emptyList()), .5f))
    }

    @Test fun reportShippedPlays() {
        val byLevel = content.curriculum.levels.associateWith { lv ->
            content.unitsOf(lv).flatMap { it.lessons }.flatMap { it.steps }
                .filterIsInstance<Learn>().mapNotNull { it.diagram }.filter(Diagram::moves)
        }
        val all = byLevel.values.flatten()
        val kid3 = all.count { FilmFrames.qualifies(it, FilmStripRules.KID_FRAMES) }
        val adult4 = all.count { FilmFrames.qualifies(it, FilmStripRules.ADULT_FRAMES) }
        println("Film Strip: ${all.size} moving plays; $kid3 qualify at 3 frames, $adult4 at 4")
        // The weakest qualifying plays, to look at in renders before trusting the threshold.
        fun weakest(d: Diagram) = FilmStrip.frameTimes(FilmStripRules.KID_FRAMES).zipWithNext().minOf { (a, b) -> FilmFrames.movement(d, a, b) }
        all.filter { FilmFrames.qualifies(it, FilmStripRules.KID_FRAMES) }.sortedBy(::weakest).take(5).forEach {
            println("  weakest: %.1f yd  %s".format(weakest(it), it.caption))
        }
        assertTrue(kid3 * 2 >= all.size, "fewer than half the plays qualify at 3 frames ($kid3 of ${all.size})")
        byLevel.filter { (lv, ds) -> lv.track.name == "KID" && ds.isNotEmpty() }.forEach { (lv, ds) ->
            assertTrue(ds.any { FilmFrames.qualifies(it, FilmStripRules.KID_FRAMES) }, "${lv.id} has no qualifying play")
        }
    }
}
