package de.galaxyos.decoder

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

internal val Deep = Color(0xFF010916)
internal val Panel = Deep
internal val ScreenBlue = Color(0xFF1988FF)
internal val Cyan = Color(0xFF45DFFF)
internal val GridBlue = Color(0xFF183D76)
internal val Muted = Color(0xFFA8BBD2)
private val GalaxyColors = darkColorScheme(
    primary = ScreenBlue, onPrimary = Color.White, secondary = Cyan,
    background = Deep, onBackground = Color(0xFFEAF2FF),
    surface = Deep, onSurface = Color(0xFFEAF2FF), outline = ScreenBlue,
    surfaceVariant = Deep, onSurfaceVariant = Muted, surfaceTint = Color.Transparent,
    surfaceContainerLowest = Deep, surfaceContainerLow = Deep,
    surfaceContainer = Deep, surfaceContainerHigh = Deep, surfaceContainerHighest = Deep,
    secondaryContainer = Color(0xFF0B2547), onSecondaryContainer = Cyan,
    primaryContainer = Color(0xFF0B2547), onPrimaryContainer = Cyan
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
    var presetId by rememberSaveable { mutableStateOf<String?>(null) }
    var europe by rememberSaveable { mutableStateOf(false) }
    Box(
        Modifier.fillMaxSize().background(Deep).safeDrawingPadding()
            .border(1.dp, ScreenBlue).padding(1.dp)
    ) {
        Scaffold(
            containerColor = Deep,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                NavigationBar(
                    containerColor = Deep,
                    modifier = Modifier.border(1.dp, ScreenBlue),
                    windowInsets = WindowInsets(0, 0, 0, 0)
                ) {
                    listOf("Radio", "Dekoder", "Map").forEachIndexed { index, label ->
                        NavigationBarItem(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            icon = { Text(listOf("◉", "▤", "◎")[index], color = if (selectedTab == index) Cyan else Muted) },
                            label = { Text(label) },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = Color(0xFF0B2547),
                                selectedTextColor = Cyan,
                                unselectedTextColor = Muted
                            )
                        )
                    }
                }
            }
        ) { insets ->
            Column(Modifier.fillMaxSize().padding(insets)) {
                Surface(
                    color = Deep,
                    modifier = Modifier.fillMaxWidth().border(1.dp, ScreenBlue)
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("GALAXY OS", style = MaterialTheme.typography.headlineSmall)
                            Text("Decoder-App · Nicht verbunden", color = Muted, style = MaterialTheme.typography.labelMedium)
                        }
                        // Offline preview: position reserved for the real local connection action.
                        OutlinedButton(
                            onClick = {}, enabled = false,
                            border = androidx.compose.foundation.BorderStroke(1.dp, ScreenBlue),
                            colors = ButtonDefaults.outlinedButtonColors(disabledContentColor = Muted),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) { Text("Verbinden") }
                    }
                }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    when (selectedTab) {
                        0 -> RadioPanel()
                        1 -> DecoderPanel(presetId, onPreset = { presetId = it })
                        2 -> MapPanel(europe, onEurope = { europe = it })
                    }
                }
            }
        }
    }
}
