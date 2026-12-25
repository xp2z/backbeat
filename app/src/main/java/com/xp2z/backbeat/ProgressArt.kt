package com.xp2z.backbeat

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * How song progress is shown. Ring styles draw around the cover; the others take
 * over the whole matrix. [tickMs] is how often the frame can change while playing.
 */
enum class ProgressStyle(val wholeMatrix: Boolean, val tickMs: Long) {
    COMET(false, 100),
    RING(false, 500),
    LIQUID(true, 100),
    SWEEP(true, 250),
    RIPPLE(true, 100),
    DISSOLVE(true, 100),
    ;

    companion object {
        val DEFAULT = COMET
    }
}

/** Pure whole-matrix progress animations. [timeMs] drives motion; same inputs, same frame. */
object ProgressArt {

    private const val N = MatrixRenderer.MATRIX_SIZE
    private const val C = N / 2
    private const val MAX = MatrixRenderer.MAX_BRIGHTNESS
    private const val TWO_PI = 2 * PI

    /** Frame for a whole-matrix [style]. Ring styles return an empty frame. */
    fun render(style: ProgressStyle, progress: Float, timeMs: Long): IntArray {
        val p = progress.coerceIn(0f, 1f)
        val frame = IntArray(MatrixRenderer.MATRIX_CELL_COUNT)
        for (row in 0 until N) for (col in 0 until N) {
            if (!MatrixRenderer.isWithinCircle(row, col)) continue
            val b = when (style) {
                ProgressStyle.LIQUID -> liquid(row, col, p, timeMs)
                ProgressStyle.SWEEP -> sweep(row, col, p)
                ProgressStyle.RIPPLE -> ripple(row, col, p, timeMs)
                ProgressStyle.DISSOLVE -> dissolve(row, col, p, timeMs)
                ProgressStyle.COMET, ProgressStyle.RING -> 0
            }
            frame[row * N + col] = b.coerceIn(0, MAX)
        }
        return frame
    }

    /** Water rising from the bottom with a travelling wave on its surface. */
    private fun liquid(row: Int, col: Int, p: Float, t: Long): Int {
        // Calm surface when nearly empty or full, so the extremes look clean.
        val amp = 0.9 * min(1.0, min(p * 8.0, (1 - p) * 8.0))
        val wave = amp * sin(TWO_PI * (col / 9.0 - t / 2200.0))
        val surface = (N - 0.5) - p * N + wave
        val depth = row + 0.5 - surface
        return when {
            depth <= 0 -> 0
            depth < 1 -> (MAX * depth).roundToInt() // anti-aliased surface
            depth < 2 -> 3300 // bright meniscus line
            else -> (1500 + 380 * sin(TWO_PI * t / 2600.0 + row * 0.9 + col * 0.55)).roundToInt()
        }
    }

    /** A clock hand sweeping clockwise from 12, leaving a fading afterglow. */
    private fun sweep(row: Int, col: Int, p: Float): Int {
        if (p <= 0f) return 0
        val dr = (row - C).toDouble()
        val dc = (col - C).toDouble()
        val d = sqrt(dr * dr + dc * dc)
        if (d < 0.5) return MAX
        var theta = atan2(dc, -dr)
        if (theta < 0) theta += TWO_PI
        val hand = p * TWO_PI
        val behind = hand - theta
        val arc = behind * d // distance behind the hand, in pixels
        return when {
            p >= 1f -> 2600
            arc < -1 -> 0
            arc < 0 -> (MAX * (1 + arc)).roundToInt() // anti-aliased leading edge
            arc < 1 -> MAX
            else -> (650 + 2900 * exp(-behind / 0.85)).roundToInt()
        }
    }

    /** A disc growing from the centre (area matches progress) with ripples running outward. */
    private fun ripple(row: Int, col: Int, p: Float, t: Long): Int {
        val dr = (row - C).toDouble()
        val dc = (col - C).toDouble()
        val d = sqrt(dr * dr + dc * dc)
        val radius = sqrt(p.toDouble()) * 12.6
        val edge = radius - d
        return when {
            edge < -1 -> 0
            edge < 0 -> (MAX * 0.55 * (1 + edge)).roundToInt()
            edge < 1 -> MAX
            else -> {
                val w = 0.5 + 0.5 * sin(TWO_PI * (d / 4.5 - t / 1800.0))
                (850 + 1800 * w * w).roundToInt()
            }
        }
    }

    /** LEDs light up in a fixed scattered order; new ones flash in, settled ones twinkle. */
    private fun dissolve(row: Int, col: Int, p: Float, t: Long): Int {
        val k = DISSOLVE_RANK[row * N + col]
        val lit = p * DISSOLVE_ORDER.size
        val full = floor(lit).toInt()
        return when {
            k > full -> 0
            k == full -> (MAX * (lit - full)).roundToInt()
            else -> {
                val age = lit - k
                if (age < FLASH_LEDS) {
                    (SETTLED + (MAX - SETTLED) * (1 - age / FLASH_LEDS)).roundToInt()
                } else {
                    val phase = (k * 2.399963) % TWO_PI // golden-angle spread of phases
                    val speed = 0.6 + (k % 7) * 0.11
                    val s = max(0.0, sin(t / 700.0 * speed + phase)).pow(14)
                    (SETTLED + 2200 * s).roundToInt()
                }
            }
        }
    }

    private const val SETTLED = 1600
    private const val FLASH_LEDS = 14f

    /** All circle LEDs in a deterministic shuffled order. */
    internal val DISSOLVE_ORDER: List<Int> = run {
        val cells = (0 until MatrixRenderer.MATRIX_CELL_COUNT)
            .filter { MatrixRenderer.isWithinCircle(it / N, it % N) }
            .toMutableList()
        var seed = 0x2545F491L
        for (i in cells.size - 1 downTo 1) {
            seed = (seed * 6364136223846793005L + 1442695040888963407L)
            val j = ((seed ushr 33) % (i + 1)).toInt()
            val tmp = cells[i]; cells[i] = cells[j]; cells[j] = tmp
        }
        cells
    }

    private val DISSOLVE_RANK: IntArray = IntArray(MatrixRenderer.MATRIX_CELL_COUNT) { Int.MAX_VALUE }
        .also { rank -> DISSOLVE_ORDER.forEachIndexed { k, cell -> rank[cell] = k } }

    /**
     * Frame while a song is loaded. [progress] null means the duration is unknown.
     * [paused] shows the pause icon; pass a frozen [timeMs] to stop the motion.
     * [cover] is optional cover luminance for ring styles.
     */
    fun songFrame(style: ProgressStyle, progress: Float?, timeMs: Long, paused: Boolean, cover: IntArray?): IntArray {
        if (progress == null || !style.wholeMatrix) {
            val ring = ring(style, progress, timeMs, paused)
            if (paused) return MatrixRenderer.renderPause(ring)
            return cover?.let { MatrixRenderer.renderCover(it, ring) } ?: MatrixRenderer.renderNoteWithRing(ring)
        }
        val art = render(style, progress, timeMs)
        return if (paused) MatrixRenderer.overlayPause(dim(art, PAUSED_DIM)) else art
    }

    /** One step of the title scroll on top of the current progress style. */
    fun textFrame(style: ProgressStyle, progress: Float?, timeMs: Long, text: String, offset: Int): IntArray {
        if (progress == null || !style.wholeMatrix) {
            return MatrixRenderer.renderText(text, offset, ring(style, progress, timeMs, paused = false))
        }
        return MatrixRenderer.overlayText(dim(render(style, progress, timeMs), TEXT_DIM), text, offset)
    }

    private fun ring(style: ProgressStyle, progress: Float?, timeMs: Long, paused: Boolean) =
        progress?.let {
            val comet = style != ProgressStyle.RING
            MatrixRenderer.Ring(it, if (paused || !comet) null else pulse(timeMs), comet)
        }

    /** 0..1 slow sine breath for the comet head. */
    fun pulse(timeMs: Long): Float =
        (0.5 + 0.5 * sin(TWO_PI * (timeMs % PULSE_PERIOD_MS) / PULSE_PERIOD_MS)).toFloat()

    private const val PULSE_PERIOD_MS = 2_400L
    private const val PAUSED_DIM = 0.35f
    private const val TEXT_DIM = 0.3f

    /** Scales every LED, e.g. to push the animation into the background behind text. */
    fun dim(frame: IntArray, factor: Float): IntArray =
        IntArray(frame.size) { (frame[it] * factor).roundToInt() }
}
