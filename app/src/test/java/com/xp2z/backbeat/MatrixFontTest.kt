package com.xp2z.backbeat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MatrixFontTest {

    @Test
    fun everyGlyphIs5x7() {
        MatrixFont.GLYPHS.forEach { (ch, rows) ->
            assertEquals("rows of '$ch'", MatrixFont.HEIGHT, rows.size)
            rows.forEach { assertEquals("width of '$ch'", MatrixFont.WIDTH, it.length) }
        }
    }

    @Test
    fun coversLettersAndDigits() {
        (('A'..'Z') + ('0'..'9')).forEach { assertTrue("missing $it", it in MatrixFont.GLYPHS) }
    }

    @Test
    fun normalizeUppercasesAndFoldsAccents() {
        assertEquals("BEYONCE - DEJA VU", MatrixFont.normalize("Beyoncé – Déjà Vu"))
        assertEquals("STRASSE", MatrixFont.normalize("Straße"))
        assertEquals("DON'T STOP", MatrixFont.normalize("Don’t Stop"))
    }

    @Test
    fun normalizeReplacesUnknownCharacters() {
        assertEquals("??", MatrixFont.normalize("夜曲"))
        assertEquals("A?B", MatrixFont.normalize("A#B"))
    }

    @Test
    fun widthAccountsForSpacing() {
        assertEquals(0, MatrixFont.widthOf(""))
        assertEquals(5, MatrixFont.widthOf("A"))
        assertEquals(11, MatrixFont.widthOf("AB"))
    }

    @Test
    fun textPixelsMapToCharacters() {
        // 'I' has its top bar at x = 1..3.
        assertTrue(MatrixFont.isLit("I", 2, 0))
        assertFalse(MatrixFont.isLit("I", 0, 0))
        // Spacing column between characters is dark.
        assertFalse(MatrixFont.isLit("II", 5, 0))
        assertTrue(MatrixFont.isLit("II", 8, 0))
        assertFalse(MatrixFont.isLit("I", -1, 0))
        assertFalse(MatrixFont.isLit("I", 6, 0))
    }
}
