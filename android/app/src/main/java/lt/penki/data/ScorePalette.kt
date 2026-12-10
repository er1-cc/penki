package lt.penki.data

import kotlin.math.pow

/**
 * Balų spalvos kaip ARGB skaičiai – be Compose, kad būtų galima patikrinti
 * kontrastą paprastu testu (JVM).
 *
 * Tonai parinkti taip, kad baltas skaičius ant jų turėtų bent 4.5:1 kontrastą
 * (WCAG AA).
 */
object ScorePalette {

    private val colors = listOf(
        0xFF8C2F2F.toInt(), // 1 – plytų raudona
        0xFFA8582F.toInt(), // 2 – oranžinė ruda
        0xFF8A6A2A.toInt(), // 3 – alyvuogių
        0xFF43795E.toInt(), // 4 – žalia
        0xFF1F4D3A.toInt()  // 5 – miško žalia
    )

    fun colorFor(score: Int): Int = colors[(score - 1).coerceIn(0, colors.lastIndex)]

    fun all(): List<Int> = colors

    /** WCAG kontrasto santykis tarp dviejų ARGB spalvų (1…21). */
    fun contrastRatio(first: Int, second: Int): Double {
        val a = luminance(first)
        val b = luminance(second)
        return (maxOf(a, b) + 0.05) / (minOf(a, b) + 0.05)
    }

    /** Santykinis spalvos šviesumas pagal WCAG 2.1. */
    fun luminance(argb: Int): Double {
        fun channel(value: Int): Double {
            val v = (value and 0xFF) / 255.0
            return if (v <= 0.03928) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
        }
        val r = channel(argb shr 16)
        val g = channel(argb shr 8)
        val b = channel(argb)
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }
}
