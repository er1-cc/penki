package lt.penki

import lt.penki.data.ScorePalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Balų spalvos turi likti įskaitomos: baltas skaičius ant jų – bent 4.5:1. */
class ScorePaletteTest {

    private val white = 0xFFFFFFFF.toInt()

    @Test
    fun `every score color has AA contrast with white`() {
        for (score in 1..5) {
            val ratio = ScorePalette.contrastRatio(ScorePalette.colorFor(score), white)
            assertTrue("balas $score kontrastas $ratio", ratio >= 4.5)
        }
    }

    @Test
    fun `unknown scores fall back to the range`() {
        assertEquals(ScorePalette.colorFor(1), ScorePalette.colorFor(-3))
        assertEquals(ScorePalette.colorFor(5), ScorePalette.colorFor(99))
    }

    @Test
    fun `contrast ratio of black and white is 21`() {
        assertEquals(21.0, ScorePalette.contrastRatio(0xFF000000.toInt(), white), 0.01)
    }
}
