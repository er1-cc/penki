package lt.penki.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

private data class GuidePage(val title: String, val body: String)

private val pages = listOf(
    GuidePage(
        title = "Viena pamoka – vienas balas",
        body = "penki padeda po kiekvienos pamokos greitai užrašyti klasės elgesį. " +
            "Vienas balas nuo 1 iki 5 ir, jei nori, trumpa pastaba."
    ),
    GuidePage(
        title = "Kaip įvertinti",
        body = "Sąraše pasirink pamoką, tada balą. Klasė pasiūloma pagal tvarkaraštį. " +
            "Tą pačią pamoką galima įvertinti iš naujo – įrašas atnaujinamas, ne dubliuojamas. " +
            "Be interneto vertinimas lieka telefone ir išsiunčiamas automatiškai."
    ),
    GuidePage(
        title = "Kur keliauja duomenys",
        body = "Vertinimai saugomi mokyklos serveryje (Supabase). Juos mato tavo administratorius, " +
            "kiti mokytojai – ne. Telefone lieka prisijungimas, pamokų laikai ir tvarkaraščio kopija " +
            "priminimams. Programėlė nerenka jokios kitos informacijos."
    )
)

/** Trys trumpi ekranai pirmą kartą prisijungus. */
@Composable
fun OnboardingScreen(onDone: () -> Unit) {
    var step by remember { mutableIntStateOf(0) }
    val page = pages[step.coerceIn(0, pages.lastIndex)]
    val scheme = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(48.dp))
        BrandHeader("Trumpas supažindinimas")
        Spacer(modifier = Modifier.height(28.dp))

        GlassPanel(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(30.dp),
            contentPadding = PaddingValues(22.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(ForestGradient),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${step + 1}",
                        color = PenkiPalette.Cream,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.size(10.dp))
                Text(
                    text = "Žingsnis ${step + 1} iš ${pages.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(page.title, style = MaterialTheme.typography.headlineSmall)
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = page.body,
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(18.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            repeat(pages.size) { index ->
                Box(
                    modifier = Modifier
                        .height(6.dp)
                        .weight(1f)
                        .clip(RoundedCornerShape(3.dp))
                        .background(
                            if (index <= step) scheme.primary
                            else scheme.outlineVariant.copy(alpha = 0.6f)
                        )
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        ForestButton(
            text = if (step == pages.lastIndex) "Pradėti" else "Toliau",
            onClick = {
                if (step == pages.lastIndex) onDone() else step++
            },
            modifier = Modifier.fillMaxWidth()
        )
        if (step < pages.lastIndex) {
            Spacer(modifier = Modifier.height(8.dp))
            GhostButton(
                text = "Praleisti",
                onClick = onDone,
                modifier = Modifier.fillMaxWidth()
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Šį tekstą vėliau rasite Nustatymuose.",
            style = MaterialTheme.typography.labelSmall,
            color = scheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(32.dp))
    }
}

/** Privatumo santrauka nustatymuose. */
@Composable
fun PrivacyCard() {
    val scheme = MaterialTheme.colorScheme
    GlassPanel(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(28.dp),
        contentPadding = PaddingValues(18.dp)
    ) {
        Text("Ką programa saugo", style = MaterialTheme.typography.titleSmall)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Serveryje: tavo vardas, el. paštas, vaidmuo, klasės ir vertinimai " +
                "(data, pamoka, balas, pastaba). Juos mato tik administratorius.\n\n" +
                "Telefone: prisijungimo raktas, pamokų laikai, tvarkaraščio kopija " +
                "priminimams ir dar neišsiųsti vertinimai. Programėlė nenaudoja vietos " +
                "nustatymo, kameros ar kontaktų.",
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant
        )
    }
}
