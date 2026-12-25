package com.xp2z.backbeat

/**
 * Pure 25x25 frame renderer for the Nothing Phone (3) circular Glyph Matrix.
 * Raw hardware LED brightness values range from 0 (off) to [MAX_BRIGHTNESS] (4095).
 */
object MatrixRenderer {

    const val MATRIX_SIZE = 25
    const val MATRIX_CELL_COUNT = MATRIX_SIZE * MATRIX_SIZE
    const val MAX_BRIGHTNESS = 4095

    private const val CENTER = MATRIX_SIZE / 2
    private const val CIRCLE_RADIUS_SQUARED = 156 // 12.5^2 = 156.25 -> 489 active circular LEDs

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

    fun isWithinCircle(row: Int, col: Int): Boolean {
        if ((row !in 0 until MATRIX_SIZE) || (col !in 0 until MATRIX_SIZE)) return false
        val dr = row - CENTER
        val dc = col - CENTER
        return (dr * dr) + (dc * dc) <= CIRCLE_RADIUS_SQUARED
    }

    fun renderIdleIcon(brightness: Int = MAX_BRIGHTNESS): IntArray {
        val clamped = brightness.coerceIn(0, MAX_BRIGHTNESS)
        val frame = IntArray(MATRIX_CELL_COUNT)
        for (r in IDLE_NOTE_GLYPH.indices) {
            val line = IDLE_NOTE_GLYPH[r]
            for (c in line.indices) {
                if (line[c] == '#') {
                    setPixel(frame, ICON_OFFSET + r, ICON_OFFSET + c, clamped)
                }
            }
        }
        return frame
    }

    private fun setPixel(frame: IntArray, row: Int, col: Int, brightness: Int) {
        if (isWithinCircle(row, col)) {
            frame[(row * MATRIX_SIZE) + col] = brightness
        }
    }
}
