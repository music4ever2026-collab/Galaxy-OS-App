package de.galaxyos.decoder

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

internal val Panel = Color(0xFF101D30)
internal val Deep = Color(0xFF050A12)
internal val ScreenBlue = Color(0xFF1988FF)
internal val Cyan = Color(0xFF45DFFF)
internal val GridBlue = Color(0xFF183D76)
internal val Muted = Color(0xFFA8BBD2)
private val GalaxyColors = darkColorScheme(
    primary = ScreenBlue, onPrimary = Color.White, secondary = Cyan,
    background = Deep, onBackground = Color(0xFFEAF2FF),
    surface = Panel, onSurface = Color(0xFFEAF2FF), outline = GridBlue
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { MaterialTheme(colorScheme = GalaxyColors) { GalaxyCockpit() } }
    }
}

@Composable
private fun GalaxyCockpit() {
    var selectedTab by rememberSaveable { mutableStateOf(0) }
    var selectedBand by rememberSaveable { mutableStateOf("fw-1") }
    var presetId by rememberSaveable { mutableStateOf<String?>(null) }
    var europe by rememberSaveable { mutableStateOf(false) }
    Scaffold(
        containerColor = Deep,
        bottomBar = {
            NavigationBar(containerColor = Panel) {
                listOf("Radio", "Dekoder", "Map").forEachIndexed { index, label ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Text(listOf("◉", "▤", "◎")[index], color = if (selectedTab == index) Cyan else Muted) },
                        label = { Text(label) }
                    )
                }
            }
        }
    ) { insets ->
        Column(Modifier.fillMaxSize().padding(insets)) {
            Surface(color = Panel) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Text("GALAXY OS", style = MaterialTheme.typography.headlineSmall)
                    Text("Decoder-App · Nicht verbunden", color = Muted, style = MaterialTheme.typography.labelMedium)
                }
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (selectedTab) {
                    0 -> RadioPanel()
                    1 -> DecoderPanel(selectedBand, presetId,
                        onBand = { selectedBand = it; presetId = null },
                        onPreset = { presetId = it })
                    2 -> MapPanel(europe, onEurope = { europe = it })
                }
            }
        }
    }
}
