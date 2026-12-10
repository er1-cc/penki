package lt.penki.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import lt.penki.data.WeekAverage
import java.util.Locale
import kotlin.math.abs
import kotlin.math.round

private fun Double.scoreBucket(): Int = round(this).toInt().coerceIn(1, 5)

private fun oneDecimal(value: Double): String =
    String.format(Locale.US, "%.1f", abs(value))

/**
 * Keturių savaičių stulpeliai: aukštis parodo vidurkį (1–5), spalva – balą.
 * Savaitė be įrašų lieka plona pilka linija.
 */
@Composable
fun WeekBars(
    weeks: List<WeekAverage>,
    modifier: Modifier = Modifier,
    height: Dp = 40.dp,
    barWidth: Dp = 10.dp
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier.height(height),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        weeks.forEach { week ->
            val fraction = if (week.count == 0) {
                0.10f
            } else {
                ((week.average - 1.0) / 4.0).toFloat().coerceIn(0.18f, 1f)
            }
            val color = if (week.count == 0) {
                scheme.outlineVariant.copy(alpha = 0.55f)
            } else {
                scoreAccent(week.average.scoreBucket())
            }
            Box(
                modifier = Modifier
                    .width(barWidth)
                    .fillMaxHeight(fraction)
                    .clip(RoundedCornerShape(4.dp))
                    .background(color)
            )
        }
    }
}

/** Rodyklė su skirtumu tarp paskutinių dviejų savaičių. */
@Composable
fun TrendBadge(delta: Double?, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val (text, color) = when {
        delta == null -> "–" to scheme.onSurfaceVariant
        delta >= 0.15 -> "▲ +" + oneDecimal(delta) to scheme.primary
        delta <= -0.15 -> "▼ −" + oneDecimal(delta) to scheme.error
        else -> "≈ 0" to scheme.onSurfaceVariant
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(color.copy(alpha = 0.10f))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = color
        )
    }
}

/** Paaiškinimas po diagrama. */
@Composable
fun TrendHint(modifier: Modifier = Modifier) {
    Text(
        text = "Stulpeliai – paskutinės 4 savaitės (sena kairėje). Rodyklė lygina paskutines dvi savaites.",
        modifier = modifier,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}
