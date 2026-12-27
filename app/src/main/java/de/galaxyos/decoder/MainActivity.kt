package de.galaxyos.decoder

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                DecoderApp()
            }
        }
    }
}

@Composable
private fun DecoderApp() {
    var selection by rememberSaveable { mutableStateOf<String?>(null) }
    val decoder = DecoderKind.fromId(selection)
    BackHandler(enabled = decoder != null) { selection = null }

    Scaffold { insets ->
        Column(
            modifier = Modifier.fillMaxSize().padding(insets).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
            Text(stringResource(R.string.development_status))
            Text(stringResource(R.string.connection_status))
            if (decoder == null) {
                Text(stringResource(R.string.decoder_catalog), style = MaterialTheme.typography.titleLarge)
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(DecoderKind.entries, key = { it.id }) { entry ->
                        OutlinedButton(
                            onClick = { selection = entry.id },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(entry.label) }
                    }
                }
            } else {
                Column(
                    Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(decoder.label, style = MaterialTheme.typography.headlineSmall)
                    Text(stringResource(R.string.planned_detail))
                    Text(stringResource(R.string.no_data))
                    Button(onClick = { selection = null }) {
                        Text(stringResource(R.string.back_to_catalog))
                    }
                }
            }
        }
    }
}
