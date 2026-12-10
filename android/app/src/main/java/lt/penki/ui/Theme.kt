package lt.penki.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * „penki“ paletė Material You (Material 3) tonaliniais atspalviais:
 * gili tamsiai miško žalia – pagrindinė spalva, šiltas smėlis (beige) –
 * paviršiai ir fonas, žalvarinė (brass) – trečioji spalva akcentams.
 *
 * Spalvos išdėstytos tonais: 10 (tamsiausia) … 95 (šviesiausia), todėl
 * šviesi ir tamsi temos naudoja tuos pačius tonus, tik skirtingus žingsnius.
 */
object PenkiPalette {
    // Smėlio / neutralūs tonai
    val Cream = Color(0xFFFDF8EF)      // 99
    val Paper = Color(0xFFF8F1E3)      // 96
    val Beige = Color(0xFFF2E9D8)      // 94
    val BeigeDeep = Color(0xFFE8DCC5)  // 90
    val Sand = Color(0xFFD9C7A8)       // 80
    val SandDeep = Color(0xFFC2AC85)   // 70

    // Žalvaris (tertiary)
    val Brass = Color(0xFF8A6A34)      // 40
    val BrassSoft = Color(0xFFE3C79A)  // 80

    // Miško žalia (primary)
    val Forest = Color(0xFF10352A)     // 20
    val ForestMid = Color(0xFF1F4D3A)  // 30
    val ForestSoft = Color(0xFF34705A) // 45
    val Moss = Color(0xFF6E9A84)       // 60
    val Jade = Color(0xFFA5D4B9)       // 80
    val Mist = Color(0xFFC9E8D5)       // 90

    val Ink = Color(0xFF171E18)
    val InkSoft = Color(0xFF46524B)
    val Error = Color(0xFF8C2F2F)
    val ErrorInk = Color(0xFF5A1616)

    // Tamsūs tonai
    val Night = Color(0xFF08150F)
    val NightSurface = Color(0xFF0E2017)
    val NightLine = Color(0xFF2A4434)
}

/** Pagrindinė žalia – branduolio ženkle, mygtukuose ir aktyviuose elementuose. */
val ForestGradient: Brush = Brush.linearGradient(
    listOf(PenkiPalette.ForestSoft, PenkiPalette.ForestMid)
)

/**
 * Šviesi tema: dramblio kaulo smėlis paviršiuose, miško žalia – primary tone,
 * žalvaris – trečiasis akcentas. surfaceContainer* tonai naudojami kortelėms.
 */
private val LightColors = lightColorScheme(
    primary = PenkiPalette.ForestMid,
    onPrimary = PenkiPalette.Cream,
    primaryContainer = PenkiPalette.Mist,
    onPrimaryContainer = Color(0xFF07281B),
    secondary = Color(0xFF4F6B59),
    onSecondary = PenkiPalette.Cream,
    secondaryContainer = Color(0xFFDCE9DF),
    onSecondaryContainer = Color(0xFF0D2418),
    tertiary = PenkiPalette.Brass,
    onTertiary = PenkiPalette.Cream,
    tertiaryContainer = Color(0xFFF0DFC0),
    onTertiaryContainer = Color(0xFF2A1E05),
    background = Color(0xFFF5EDDD),
    onBackground = PenkiPalette.Ink,
    surface = PenkiPalette.Cream,
    onSurface = PenkiPalette.Ink,
    surfaceVariant = PenkiPalette.BeigeDeep,
    onSurfaceVariant = PenkiPalette.InkSoft,
    surfaceTint = PenkiPalette.ForestMid,
    surfaceDim = Color(0xFFDCCFB7),
    surfaceBright = Color(0xFFFFFCF6),
    surfaceContainerLowest = Color(0xFFFFFDF8),
    surfaceContainerLow = PenkiPalette.Paper,
    surfaceContainer = Color(0xFFF3EAD9),
    surfaceContainerHigh = Color(0xFFEEE3CF),
    surfaceContainerHighest = PenkiPalette.BeigeDeep,
    outline = Color(0xFF7C8474),
    outlineVariant = Color(0xFFD3C7AF),
    inverseSurface = Color(0xFF22302A),
    inverseOnSurface = Color(0xFFF3F0E4),
    inversePrimary = PenkiPalette.Jade,
    error = PenkiPalette.Error,
    onError = PenkiPalette.Cream,
    errorContainer = Color(0xFFF7DED6),
    onErrorContainer = PenkiPalette.ErrorInk
)

/**
 * Tamsi tema: naktinė miško žalia fone, šviesus alyvuogių žalias primary
 * tonas, kad tekstas ir mygtukai liktų įskaitomi.
 */
private val DarkColors = darkColorScheme(
    primary = PenkiPalette.Jade,
    onPrimary = Color(0xFF06231A),
    primaryContainer = Color(0xFF24503C),
    onPrimaryContainer = PenkiPalette.Mist,
    secondary = Color(0xFFB4CBBB),
    onSecondary = Color(0xFF10241A),
    secondaryContainer = Color(0xFF2B4536),
    onSecondaryContainer = Color(0xFFD6E8DA),
    tertiary = PenkiPalette.BrassSoft,
    onTertiary = Color(0xFF2A1E05),
    tertiaryContainer = Color(0xFF574224),
    onTertiaryContainer = Color(0xFFF7E2BE),
    background = PenkiPalette.Night,
    onBackground = Color(0xFFE8EFE6),
    surface = PenkiPalette.NightSurface,
    onSurface = Color(0xFFE8EFE6),
    surfaceVariant = PenkiPalette.NightLine,
    onSurfaceVariant = Color(0xFFC0D2C5),
    surfaceTint = PenkiPalette.Jade,
    surfaceDim = PenkiPalette.Night,
    surfaceBright = Color(0xFF243D2D),
    surfaceContainerLowest = Color(0xFF050F0A),
    surfaceContainerLow = Color(0xFF0E1F16),
    surfaceContainer = Color(0xFF12271C),
    surfaceContainerHigh = Color(0xFF173023),
    surfaceContainerHighest = Color(0xFF1D3929),
    outline = Color(0xFF6F8A7C),
    outlineVariant = PenkiPalette.NightLine,
    inverseSurface = Color(0xFFE8EFE6),
    inverseOnSurface = Color(0xFF10241A),
    inversePrimary = PenkiPalette.ForestMid,
    error = Color(0xFFE9A8A8),
    onError = Color(0xFF3B0B0B),
    errorContainer = Color(0xFF4A2020),
    onErrorContainer = Color(0xFFFFDAD6)
)

/** Material You formos: švelniai užapvalinti kampai, kortelėms – 24–28 dp. */
private val PenkiShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

/**
 * Serifinė šeima antraštėms – suteikia šiltą charakterį, o tekstas ir sąsaja
 * lieka sausiški ir lengvai skaitomi.
 */
private val Display = FontFamily.Serif

private val PenkiTypography = Typography(
    displayMedium = TextStyle(
        fontFamily = Display,
        fontWeight = FontWeight.Normal,
        fontSize = 46.sp,
        lineHeight = 52.sp,
        letterSpacing = (-0.8).sp
    ),
    displaySmall = TextStyle(
        fontFamily = Display,
        fontWeight = FontWeight.Normal,
        fontSize = 38.sp,
        lineHeight = 44.sp,
        letterSpacing = (-0.6).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = Display,
        fontWeight = FontWeight.Normal,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.4).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = Display,
        fontWeight = FontWeight.Medium,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.2).sp
    ),
    titleLarge = TextStyle(
        fontFamily = Display,
        fontWeight = FontWeight.Medium,
        fontSize = 21.sp,
        lineHeight = 27.sp
    ),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 19.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 13.sp, letterSpacing = 0.3.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 11.5.sp, letterSpacing = 0.6.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 10.5.sp, letterSpacing = 1.2.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontSize = 12.5.sp, lineHeight = 18.sp)
)

@Composable
fun PenkiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = PenkiTypography,
        shapes = PenkiShapes,
        content = content
    )
}

/**
 * Fonas: vientisas tonalinis pagrindas su švelnia žalia juosta viršuje
 * (primaryContainer tonas). Be sulietų dėmių – taip, kaip Material You
 * apibrėžia tonalinius paviršius.
 */
@Composable
fun PenkiBackground(content: @Composable BoxScope.() -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.background.luminance() < 0.5f

    // Surface nustato numatytą teksto spalvą (LocalContentColor), todėl tekstas
    // be savo spalvos lieka įskaitomas ir šviesioje, ir tamsioje temoje.
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = scheme.background,
        contentColor = scheme.onBackground
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(360.dp)
                    .background(
                        Brush.verticalGradient(
                            0f to if (dark) scheme.primaryContainer.copy(alpha = 0.45f)
                            else scheme.primaryContainer.copy(alpha = 0.55f),
                            1f to Color.Transparent
                        )
                    )
            )
            content()
        }
    }
}

/**
 * Material You kortelė (tonalinis paviršius): surfaceContainerLow fonas,
 * plonas outlineVariant rėmelis ir labai švelnus šešėlis. Pavadinimas paliktas
 * senas, kad nereikėtų keisti visų ekranų.
 */
@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    contentPadding: PaddingValues = PaddingValues(18.dp),
    tint: Color? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val container = tint ?: scheme.surfaceContainerLow
    val border = if (tint == scheme.primary || tint == scheme.primaryContainer) {
        Color.Transparent
    } else {
        scheme.outlineVariant.copy(alpha = 0.7f)
    }

    Box(
        modifier = modifier
            .shadow(elevation = 2.dp, shape = shape, clip = false)
            .clip(shape)
            .background(container)
            .border(1.dp, border, shape)
    ) {
        // Kortelėse numatytoji teksto spalva – onSurface, ne juoda.
        CompositionLocalProvider(LocalContentColor provides scheme.onSurface) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    }
}

/** Ta pati [GlassPanel], tik su mažesniu vidiniu tarpu – sąrašų kortelėms. */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    GlassPanel(
        modifier = modifier,
        shape = shape,
        contentPadding = contentPadding,
        content = content
    )
}
