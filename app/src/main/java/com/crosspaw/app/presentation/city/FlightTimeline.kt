package com.crosspaw.app.presentation.city

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin

/** What the flight scene shows at one moment. Lengths are in map units; [zoom] is design units per map unit. */
data class FlightFrame(
    val plane: MapPoint,
    /** Direction of travel in degrees, 0 = up. */
    val heading: Float,
    /** Travelled share of the route, 0..1. */
    val travelled: Float,
    /** Height above ground, 0 on the ground, 1 at the middle of the way. */
    val height: Float,
    val zoom: Float,
    /** Map point shown at the horizontal middle, [cameraY] design units from the top. */
    val camera: MapPoint,
    val cameraY: Float,
    val planeScale: Float,
    val stampScale: Float,
    val stampAlpha: Float,
    /** 0 = above the screen, 1 = in place (may overshoot a little). */
    val title: Float,
    /** Arrival highlight of the new city, 0..1. */
    val arrival: Float,
    val pinScale: Float,
    /** 0 = below the screen, 1 = in place (may overshoot a little). */
    val card: Float,
)

/**
 * Timing and path of one flight (approved "Yeni şehre uçuş" scene): stamp, title, take-off, a
 * camera that follows the plane, landing, and the card of the new city. Times are in milliseconds.
 */
class FlightTimeline(val from: MapPoint, target: MapPoint) {
    /** The target, moved one map width when the way across the map edge is shorter. */
    val to: MapPoint = when {
        target.x - from.x > WorldMap.WIDTH / 2 -> target.copy(x = target.x - WorldMap.WIDTH)
        from.x - target.x > WorldMap.WIDTH / 2 -> target.copy(x = target.x + WorldMap.WIDTH)
        else -> target
    }
    private val distance = hypot(to.x - from.x, to.y - from.y).coerceAtLeast(1f)

    /** Control point of the curved route. */
    val bend = MapPoint(
        (from.x + to.x) / 2 + (to.y - from.y) * BEND,
        (from.y + to.y) / 2 - abs(to.x - from.x) * BEND - 20f,
    )
    val flightMs = (1500f + distance * 0.9f).coerceIn(2000f, 4200f)
    val totalMs = TAKE_OFF_MS + flightMs + LANDING_MS
    private val groundZoom = (620f / distance).coerceIn(1.7f, 3f)
    private val airZoom = (820f / distance).coerceIn(0.62f, 2.2f)

    /**
     * The time after a frame that took [frameMs]. A long gap (a slow start, or the app was in the
     * background) counts as one short frame, so no part of the flight is skipped.
     */
    fun advance(ms: Float, frameMs: Float): Float = (ms + frameMs.coerceIn(0f, MAX_FRAME_MS)).coerceAtMost(totalMs)

    fun at(ms: Float): FlightFrame {
        val f = easeInOut(((ms - TAKE_OFF_MS) / flightMs).coerceIn(0f, 1f))
        val v = 1 - f
        val x = v * v * from.x + 2 * v * f * bend.x + f * f * to.x
        val y = v * v * from.y + 2 * v * f * bend.y + f * f * to.y
        val dx = 2 * v * (bend.x - from.x) + 2 * f * (to.x - bend.x)
        val dy = 2 * v * (bend.y - from.y) + 2 * f * (to.y - bend.y)
        val height = sin(PI * f).toFloat().coerceAtLeast(0f)
        val landed = ms - TAKE_OFF_MS - flightMs
        val settle = easeOut((landed / 700f).coerceIn(0f, 1f))
        val follow = height * 0.55f
        val stampIn = (ms / 260f).coerceIn(0f, 1f)
        val stampOut = ((ms - 900f) / 350f).coerceIn(0f, 1f)
        val arrival = (landed / 450f).coerceIn(0f, 1f)
        return FlightFrame(
            plane = MapPoint(x, y),
            heading = (atan2(dy, dx) * 180 / PI).toFloat() + 90f,
            travelled = f,
            height = height,
            zoom = mix(mix(groundZoom, airZoom, height), groundZoom * 1.12f, settle),
            camera = MapPoint(mix(x, (from.x + to.x) / 2, follow), mix(y, (from.y + to.y) / 2, follow)),
            cameraY = mix(1180f, 930f, settle),
            planeScale = (0.75f + 0.55f * height) * ((ms - 1150f) / 300f).coerceIn(0f, 1f) * (1 - ((landed - 100f) / 300f).coerceIn(0f, 1f)),
            stampScale = mix(2.4f, 1f, easeOut(stampIn)) * (1 - stampOut * 0.6f),
            stampAlpha = stampIn * (1 - stampOut),
            title = overshoot(((ms - 1000f) / 450f).coerceIn(0f, 1f)),
            arrival = arrival,
            pinScale = mix(SMALL_PIN, 1.35f, if (arrival > 0f) overshoot(arrival) else 0f),
            card = overshoot(((landed - 350f) / 600f).coerceIn(0f, 1f)),
        )
    }

    companion object {
        const val TAKE_OFF_MS = 1500f
        const val LANDING_MS = 1000f
        const val MAX_FRAME_MS = 50f
        const val SMALL_PIN = 0.75f
        private const val BEND = 0.18f

        private fun mix(a: Float, b: Float, t: Float) = a + (b - a) * t
        private fun easeInOut(t: Float) = if (t < 0.5f) 4 * t * t * t else 1 - (-2 * t + 2).pow(3) / 2
        private fun easeOut(t: Float) = 1 - (1 - t).pow(3)
        private fun overshoot(t: Float) = 1 + 2.7f * (t - 1).pow(3) + 1.7f * (t - 1).pow(2)
    }
}
