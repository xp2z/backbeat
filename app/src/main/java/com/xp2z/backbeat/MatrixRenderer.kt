package com.xp2z.backbeat

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * Pure 25x25 frame renderer for the Nothing Phone (3) circular Glyph Matrix.
 * Raw hardware LED brightness values range from 0 (off) to [MAX_BRIGHTNESS] (4095).
 * No playback logic lives here.
 */
object MatrixRenderer {

    /**
     * Progress ring look. [progress] is 0..1. [pulse] 0..1 makes the comet head
     * breathe while playing; null draws it static (paused). [comet] false draws a
     * plain solid ring instead of the comet trail.
     */
    data class Ring(val progress: Float, val pulse: Float? = null, val comet: Boolean = true)

    const val MATRIX_SIZE = 25
    const val MATRIX_CELL_COUNT = MATRIX_SIZE * MATRIX_SIZE
    const val MAX_BRIGHTNESS = 4095

    /** Dim brightness for the unplayed part of the progress ring. */
    const val RING_TRACK_BRIGHTNESS = 220
    /** Brightness at the start of the played trail; it ramps up towards the head. */
    const val RING_TAIL_BRIGHTNESS = 1000
    /** Number of LEDs behind the head that form the bright, breathing comet. */
    private const val COMET_LENGTH = 4

    /** The cover is sampled into a COVER_SIZE x COVER_SIZE square centred on the matrix. */
    const val COVER_SIZE = 21

    private const val CENTER = MATRIX_SIZE / 2
    private const val CIRCLE_RADIUS_SQUARED = 156 // 12.5^2 = 156.25 -> 489 active circular LEDs
    /** Inner content (cover, icons, text) stays inside radius 10, leaving a gap before the ring. */
    private const val INNER_RADIUS_SQUARED = 100
    private const val COVER_OFFSET = CENTER - COVER_SIZE / 2
    private val COVER_LEVELS = intArrayOf(0, 900, 2000, 3400)

    private const val TEXT_TOP = CENTER - MatrixFont.HEIGHT / 2

    // Centered 13x13 beamed eighth-notes icon placed at (rowOffset = 6, colOffset = 6),
    // keeping at least a 4-LED margin away from the round matrix perimeter.
    private const val ICON_OFFSET = 6
    private val IDLE_NOTE_GLYPH = arrayOf(
        "........#####",
        "....#########",
        "...######..##",
        "...##......##",
        "...##......##",
        "...##......##",
        "...##......##",
        "...##......##",
        "...##....####",
        ".####...#####",
        "#####...#####",
        "#####....###.",
        ".###.........",
    )

    /** Outer perimeter LEDs of the round matrix, clockwise from 12 o'clock. */
    val RING: List<Int> = buildRing()

    fun isWithinCircle(row: Int, col: Int): Boolean {
        if ((row !in 0 until MATRIX_SIZE) || (col !in 0 until MATRIX_SIZE)) return false
        val dr = row - CENTER
        val dc = col - CENTER
        return (dr * dr) + (dc * dc) <= CIRCLE_RADIUS_SQUARED
    }

    fun isInner(row: Int, col: Int): Boolean {
        val dr = row - CENTER
        val dc = col - CENTER
        return (dr * dr) + (dc * dc) <= INNER_RADIUS_SQUARED
    }

    fun renderIdleIcon(brightness: Int = MAX_BRIGHTNESS): IntArray {
        val frame = IntArray(MATRIX_CELL_COUNT)
        drawNote(frame, brightness.coerceIn(0, MAX_BRIGHTNESS))
        return frame
    }

    /** Playing without a usable cover: note icon inside the progress ring. */
    fun renderNoteWithRing(ring: Ring?): IntArray {
        val frame = IntArray(MATRIX_CELL_COUNT)
        drawNote(frame, MAX_BRIGHTNESS)
        drawRing(frame, ring)
        return frame
    }

    /** Two pause bars, plus the ring frozen at the paused position. */
    fun renderPause(ring: Ring?): IntArray {
        val frame = IntArray(MATRIX_CELL_COUNT)
        drawPauseBars(frame)
        drawRing(frame, ring)
        return frame
    }

    /** Pause bars on top of a whole-matrix [background], with a dark outline so they read clearly. */
    fun overlayPause(background: IntArray): IntArray {
        val frame = background.copyOf()
        for (row in 7..17) for (col in 7..17) frame[row * MATRIX_SIZE + col] = 0
        drawPauseBars(frame)
        return frame
    }

    /** Title text on top of a whole-matrix [background], outlined by a 1-LED dark halo. */
    fun overlayText(background: IntArray, normalizedText: String, offset: Int): IntArray {
        val text = renderText(normalizedText, offset, null)
        val frame = background.copyOf()
        for (i in text.indices) {
            if (text[i] == 0) continue
            val row = i / MATRIX_SIZE
            val col = i % MATRIX_SIZE
            for (r in row - 1..row + 1) for (c in col - 1..col + 1) {
                if (r in 0 until MATRIX_SIZE && c in 0 until MATRIX_SIZE) frame[r * MATRIX_SIZE + c] = 0
            }
        }
        for (i in text.indices) if (text[i] > 0) frame[i] = text[i]
        return frame
    }

    private fun drawPauseBars(frame: IntArray) {
        for (row in 8..16) {
            for (col in 8..10) setPixel(frame, row, col, MAX_BRIGHTNESS)
            for (col in 14..16) setPixel(frame, row, col, MAX_BRIGHTNESS)
        }
    }

    /**
     * Cover inside the progress ring. [luminance] is COVER_SIZE^2 values in 0..255,
     * row-major. It is contrast-stretched and quantized to a few levels so it
     * reads as shapes instead of noise.
     */
    fun renderCover(luminance: IntArray, ring: Ring?): IntArray {
        val frame = IntArray(MATRIX_CELL_COUNT)
        val levels = simplifyCover(luminance)
        for (r in 0 until COVER_SIZE) {
            for (c in 0 until COVER_SIZE) {
                val row = COVER_OFFSET + r
                val col = COVER_OFFSET + c
                if (isInner(row, col)) frame[row * MATRIX_SIZE + col] = levels[r * COVER_SIZE + c]
            }
        }
        drawRing(frame, ring)
        return frame
    }

    /** One step of the title scroll: text enters at the right edge when [offset] is 0. */
    fun renderText(normalizedText: String, offset: Int, ring: Ring?): IntArray {
        val frame = IntArray(MATRIX_CELL_COUNT)
        for (y in 0 until MatrixFont.HEIGHT) {
            val row = TEXT_TOP + y
            for (col in 0 until MATRIX_SIZE) {
                val x = col - MATRIX_SIZE + offset
                if (isInner(row, col) && MatrixFont.isLit(normalizedText, x, y)) {
                    frame[row * MATRIX_SIZE + col] = MAX_BRIGHTNESS
                }
            }
        }
        drawRing(frame, ring)
        return frame
    }

    /** Number of scroll steps (in pixels) until the text has fully left on the left. */
    fun scrollLength(normalizedText: String): Int = MATRIX_SIZE + MatrixFont.widthOf(normalizedText)

    /** Ring LED brightness at [index] for [ring]. Public for tests and the in-app preview. */
    fun ringBrightness(ring: Ring, index: Int): Int {
        val n = RING.size
        val head = ring.progress.coerceIn(0f, 1f) * n
        val full = floor(head).toInt()
        val frac = head - full
        val breath = ring.pulse?.let { 0.72f + 0.28f * it.coerceIn(0f, 1f) } ?: 1f
        if (!ring.comet) {
            return when {
                index < full -> MAX_BRIGHTNESS
                index == full && full < n ->
                    (RING_TRACK_BRIGHTNESS + frac * (MAX_BRIGHTNESS - RING_TRACK_BRIGHTNESS)).roundToInt()
                else -> RING_TRACK_BRIGHTNESS
            }
        }
        return when {
            index < full -> trail(index, full, breath)
            index == full && full < n -> {
                // Sub-pixel head: the next LED fades in as the song advances, so the
                // ring grows smoothly instead of jumping one LED every few seconds.
                val peak = trail(index, full + 1, breath)
                (RING_TRACK_BRIGHTNESS + frac * (peak - RING_TRACK_BRIGHTNESS)).roundToInt()
            }
            else -> RING_TRACK_BRIGHTNESS
        }
    }

    /** Comet trail: dim at the start, rising to full brightness at the head. */
    private fun trail(index: Int, lit: Int, breath: Float): Int {
        val fromHead = lit - 1 - index
        if (fromHead < COMET_LENGTH) {
            val glow = 1f - fromHead * 0.12f
            return (MAX_BRIGHTNESS * glow * breath).roundToInt().coerceIn(0, MAX_BRIGHTNESS)
        }
        val t = (index + 1f) / lit
        return (RING_TAIL_BRIGHTNESS + (TRAIL_TOP - RING_TAIL_BRIGHTNESS) * t * t).roundToInt()
    }

    private const val TRAIL_TOP = 2600

    internal fun simplifyCover(luminance: IntArray): IntArray {
        require(luminance.size == COVER_SIZE * COVER_SIZE)
        var min = 255
        var max = 0
        for (r in 0 until COVER_SIZE) for (c in 0 until COVER_SIZE) {
            if (!isInner(COVER_OFFSET + r, COVER_OFFSET + c)) continue
            val v = luminance[r * COVER_SIZE + c].coerceIn(0, 255)
            if (v < min) min = v
            if (v > max) max = v
        }
        val range = max - min
        val top = COVER_LEVELS.size - 1
        return IntArray(luminance.size) { i ->
            if (range < MIN_COVER_CONTRAST) {
                COVER_LEVELS[if (max > 127) top else 1]
            } else {
                val n = (luminance[i].coerceIn(min, max) - min).toFloat() / range
                COVER_LEVELS[(n * top).roundToInt()]
            }
        }
    }

    private const val MIN_COVER_CONTRAST = 24

    private fun drawRing(frame: IntArray, ring: Ring?) {
        if (ring == null) return
        RING.forEachIndexed { i, index -> frame[index] = ringBrightness(ring, i) }
    }

    private fun drawNote(frame: IntArray, brightness: Int) {
        for (r in IDLE_NOTE_GLYPH.indices) {
            val line = IDLE_NOTE_GLYPH[r]
            for (c in line.indices) {
                if (line[c] == '#') setPixel(frame, ICON_OFFSET + r, ICON_OFFSET + c, brightness)
            }
        }
    }

    private fun setPixel(frame: IntArray, row: Int, col: Int, brightness: Int) {
        if (isWithinCircle(row, col)) {
            frame[(row * MATRIX_SIZE) + col] = brightness
        }
    }

    private fun buildRing(): List<Int> {
        val cells = mutableListOf<Pair<Int, Double>>()
        for (row in 0 until MATRIX_SIZE) for (col in 0 until MATRIX_SIZE) {
            if (!isWithinCircle(row, col)) continue
            val onEdge = !isWithinCircle(row - 1, col) || !isWithinCircle(row + 1, col) ||
                !isWithinCircle(row, col - 1) || !isWithinCircle(row, col + 1)
            if (!onEdge) continue
            // 0 at 12 o'clock, increasing clockwise (rows grow downward).
            var angle = atan2((col - CENTER).toDouble(), (CENTER - row).toDouble())
            if (angle < 0) angle += 2 * PI
            cells += (row * MATRIX_SIZE + col) to angle
        }
        return cells.sortedBy { it.second }.map { it.first }
    }
}
