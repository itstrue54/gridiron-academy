package io.github.itstrue54.gridironacademy.ui

import io.github.itstrue54.gridironacademy.content.ClasspathContentSource
import io.github.itstrue54.gridironacademy.content.ContentLoader
import io.github.itstrue54.gridironacademy.engine.FilmStripRules
import io.github.itstrue54.gridironacademy.engine.moves
import io.github.itstrue54.gridironacademy.model.Diagram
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

    @Test fun reportShippedPlays() {
        val byLevel = content.curriculum.levels.associateWith { lv ->
            content.unitsOf(lv).flatMap { it.lessons }.flatMap { it.steps }
                .filterIsInstance<Learn>().mapNotNull { it.diagram }.filter(Diagram::moves)
        }
        val all = byLevel.values.flatten()
        val kid3 = all.count { FilmFrames.qualifies(it, FilmStripRules.KID_FRAMES) }
        val adult4 = all.count { FilmFrames.qualifies(it, FilmStripRules.ADULT_FRAMES) }
        println("Film Strip: ${all.size} moving plays; $kid3 qualify at 3 frames, $adult4 at 4")
        assertTrue(kid3 * 2 >= all.size, "fewer than half the plays qualify at 3 frames ($kid3 of ${all.size})")
        byLevel.filter { (lv, ds) -> lv.track.name == "KID" && ds.isNotEmpty() }.forEach { (lv, ds) ->
            assertTrue(ds.any { FilmFrames.qualifies(it, FilmStripRules.KID_FRAMES) }, "${lv.id} has no qualifying play")
        }
    }
}
