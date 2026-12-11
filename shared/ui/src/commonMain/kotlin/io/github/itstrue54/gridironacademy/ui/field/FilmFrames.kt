package io.github.itstrue54.gridironacademy.ui.field

import io.github.itstrue54.gridironacademy.engine.FilmStrip
import io.github.itstrue54.gridironacademy.engine.FilmStripRules
import io.github.itstrue54.gridironacademy.model.Diagram
import io.github.itstrue54.gridironacademy.model.Pt
import kotlin.math.hypot

/**
 * Film Strip frames (recall design 5.2): where everyone is at a moment of the play, worked
 * out exactly as [FieldDiagram] draws film (every path kind, no stagger), and whether a
 * play's frames look different enough from their neighbours to put in order.
 */
object FilmFrames {
    /** Each player's spot, and the ball's ("ball"), at moment [t] of the play. */
    fun spots(d: Diagram, t: Float): Map<String, Pt> {
        val trips = d.routes.filter { it.kind in FieldGeometry.FILM_KINDS }.groupBy { it.playerId }
            .mapValues { (_, rs) -> rs.flatMap { it.points } }
        val byId = d.players.associateBy { it.id }
        fun at(id: String, time: Float): Pt? {
            val p = byId[id] ?: return null
            val trip = trips[id] ?: return Pt(p.x, p.y)
            return FieldGeometry.along(p.x, p.y, trip, time.coerceIn(0f, 1f))
        }
        val players = d.players.associate { it.id to at(it.id, t)!! }
        val ball = FieldGeometry.ballAt(d.ball, t, ::at)
        return if (ball == null) players else players + (BALL to ball)
    }

    /** Yards moved in all, players and ball, between moments [from] and [to]. */
    fun movement(d: Diagram, from: Float, to: Float): Float {
        val a = spots(d, from)
        val b = spots(d, to)
        return a.keys.sumOf { k -> b[k]?.let { hypot(it.x - a.getValue(k).x, it.y - a.getValue(k).y).toDouble() } ?: 0.0 }.toFloat()
    }

    /** True when every pair of neighbouring frames, of [frames] in all, moves enough to tell apart. */
    fun qualifies(d: Diagram, frames: Int): Boolean =
        FilmStrip.frameTimes(frames).zipWithNext().all { (a, b) -> movement(d, a, b) >= FilmStripRules.MIN_FRAME_MOVE_YARDS }

    private const val BALL = "\u0000ball"
}
