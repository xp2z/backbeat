package com.xp2z.backbeat

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.roundToInt

/**
 * Pure 25x25 frame renderer for the Nothing Phone (3) circular Glyph Matrix.
 * Raw hardware LED brightness values range from 0 (off) to [MAX_BRIGHTNESS] (4095).
 * No playback logic lives here.
 */
object MatrixRenderer {

    const val MATRIX_SIZE = 25
    const val MATRIX_CELL_COUNT = MATRIX_SIZE * MATRIX_SIZE
    const val MAX_BRIGHTNESS = 4095

    /** Dim brightness for the unplayed part of the progress ring. */
    const val RING_TRACK_BRIGHTNESS = 300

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
    fun renderNoteWithRing(progress: Float?): IntArray {
        val frame = IntArray(MATRIX_CELL_COUNT)
        drawNote(frame, MAX_BRIGHTNESS)
        drawRing(frame, progress)
        return frame
    }

    /** Two pause bars, plus the ring frozen at the paused position. */
    fun renderPause(progress: Float?): IntArray {
        val frame = IntArray(MATRIX_CELL_COUNT)
        for (row in 8..16) {
            for (col in 8..10) setPixel(frame, row, col, MAX_BRIGHTNESS)
            for (col in 14..16) setPixel(frame, row, col, MAX_BRIGHTNESS)
        }
        drawRing(frame, progress)
        return frame
    }

    /**
     * Cover inside the progress ring. [luminance] is COVER_SIZE^2 values in 0..255,
     * row-major. It is contrast-stretched and quantized to a few levels so it
     * reads as shapes instead of noise.
     */
    fun renderCover(luminance: IntArray, progress: Float?): IntArray {
        val frame = IntArray(MATRIX_CELL_COUNT)
        val levels = simplifyCover(luminance)
        for (r in 0 until COVER_SIZE) {
            for (c in 0 until COVER_SIZE) {
                val row = COVER_OFFSET + r
                val col = COVER_OFFSET + c
                if (isInner(row, col)) frame[row * MATRIX_SIZE + col] = levels[r * COVER_SIZE + c]
            }
        }
        drawRing(frame, progress)
        return frame
    }

    /** One step of the title scroll: text enters at the right edge when [offset] is 0. */
    fun renderText(normalizedText: String, offset: Int, progress: Float?): IntArray {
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
        drawRing(frame, progress)
        return frame
    }

    /** Number of scroll steps (in pixels) until the text has fully left on the left. */
    fun scrollLength(normalizedText: String): Int = MATRIX_SIZE + MatrixFont.widthOf(normalizedText)

    /** How many ring LEDs to light for [progress] in 0..1. */
    fun litRingCount(progress: Float): Int =
        (progress.coerceIn(0f, 1f) * RING.size).roundToInt()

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

    private fun drawRing(frame: IntArray, progress: Float?) {
        if (progress == null) return
        val lit = litRingCount(progress)
        RING.forEachIndexed { i, index ->
            frame[index] = if (i < lit) MAX_BRIGHTNESS else RING_TRACK_BRIGHTNESS
        }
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
