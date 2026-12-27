package de.galaxyos.decoder

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

@Composable
internal fun CockpitCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Surface(Modifier.fillMaxWidth(),color=Panel,shape=MaterialTheme.shapes.medium) {
        Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
            Text(title,color=Cyan,style=MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
private fun <T> Selector(label: String, options: List<T>, name: (T) -> String, choose: (T) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxWidth()) {
        OutlinedButton(onClick={open=true},enabled=options.isNotEmpty(),modifier=Modifier.fillMaxWidth()) {
            Text(label,modifier=Modifier.weight(1f)); Text("▼")
        }
        DropdownMenu(expanded=open,onDismissRequest={open=false},modifier=Modifier.heightIn(max=360.dp)) {
            options.forEach { option ->
                DropdownMenuItem(text={Text(name(option))},onClick={open=false;choose(option)})
            }
        }
    }
}

@Composable
internal fun RadioPanel() {
    var freq by rememberSaveable { mutableStateOf("") }
    var mode by rememberSaveable { mutableStateOf("USB") }
    var radioBand by rememberSaveable { mutableStateOf("fw-1") }
    LazyColumn(
        Modifier.fillMaxSize(),contentPadding=PaddingValues(12.dp),
        verticalArrangement=Arrangement.spacedBy(12.dp)
    ) {
        item {
            CockpitCard("VFO · EMPFANG") {
                OutlinedButton(onClick={},enabled=false,modifier=Modifier.fillMaxWidth()){Text("ATS Mini verbinden")}
                AnalogSignalMeter(null)
                LcdFrequency(null,null)
                Text("Band —  ·  Modus —  ·  Stereo —",color=Muted)
                Text("RDS / Sendername —",color=Cyan)
                Text("Radiotext —",color=Muted)
                Text("RSSI — dBµV  ·  SNR — dB  ·  PTY —",color=Muted)
            }
        }
        item {
            CockpitCard("Frequenz & Modulation") {
                Selector("Band: "+(receiverBands.firstOrNull{it.id==radioBand}?.label?:"ALL"),receiverBands,{it.label+" · "+it.minKHz+"–"+it.maxKHz+" kHz"},{radioBand=it.id})
                OutlinedTextField(freq,{freq=it.take(16)},label={Text(if(mode=="FM")"Frequenz MHz" else "Frequenz kHz")},
                    singleLine=true,modifier=Modifier.fillMaxWidth(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
                Selector("Modulation: $mode",listOf("FM","AM","USB","LSB"),{it},{mode=it})
                Button(onClick={},enabled=false,modifier=Modifier.fillMaxWidth()){Text("Frequenz einstellen")}
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    OutlinedButton(onClick={},enabled=false,modifier=Modifier.weight(1f)){Text("− Step")}
                    OutlinedButton(onClick={},enabled=false,modifier=Modifier.weight(1f)){Text("+ Step")}
                }
                Text("Lautstärke — / 63")
                Slider(value=0f,onValueChange={},enabled=false,valueRange=0f..63f)
                Text("Bedienung erst nach bestätigter Geräteverbindung.",color=Muted,style=MaterialTheme.typography.bodySmall)
            }
        }
        item { ExpandableRadioSection("Senderspeicher","Noch keine Speicher vom ATS Mini geladen.") }
        item {
            var expanded by rememberSaveable { mutableStateOf(false) }
            CockpitCard("Frequenzsammlung · ${radioGuide.sumOf{it.entries.size}}") {
                OutlinedButton(onClick={expanded=!expanded},modifier=Modifier.fillMaxWidth()){Text(if(expanded)"Einklappen ▲" else "Anzeigen ▼")}
                if(expanded)radioGuide.forEach{ group ->
                    Text(group.label,color=Cyan)
                    Selector("Frequenz auswählen",group.entries,{it.label+" · "+it.kHz+" kHz"},{entry -> freq=entry.kHz;mode=entry.mode})
                }
                Text("Auswahl übernimmt nur die Frequenzvorgabe oben.",color=Muted)
            }
        }
        item { ScannerPanel("UKW-Spektrumscanner",true) }
        item { ScannerPanel("Allband-Spektrumscanner",false) }
        item {
            CockpitCard("Geräteinformationen") {
                Text("Akku —  ·  UTC —")
                Text("Firmware —  ·  WLAN / IP —")
                Text("Konfiguration, Speicherverwaltung, Updates und Patches verbleiben im Original-Webcontroller.",color=Muted)
                OutlinedButton(onClick={},enabled=false,modifier=Modifier.fillMaxWidth()){Text("Original-Webcontroller öffnen")}
            }
        }
    }
}

@Composable
private fun ExpandableRadioSection(title:String,detail:String) {
    var expanded by rememberSaveable(title) { mutableStateOf(false) }
    CockpitCard(title) {
        OutlinedButton(onClick={expanded=!expanded},modifier=Modifier.fillMaxWidth()){Text(if(expanded)"Einklappen ▲" else "Anzeigen ▼")}
        if(expanded)Text(detail,color=Muted)
    }
}

@Composable
private fun ScannerPanel(title: String,fm: Boolean) {
    var start by rememberSaveable { mutableStateOf("") }
    var end by rememberSaveable { mutableStateOf("") }
    var step by rememberSaveable { mutableStateOf(if(fm)"100" else "5") }
    var mode by rememberSaveable { mutableStateOf(if(fm)"FM" else "AM") }
    val unit=if(fm)"MHz" else "kHz"
    CockpitCard(title) {
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
            OutlinedTextField(start,{start=it.take(12)},label={Text("Start $unit")},singleLine=true,
                modifier=Modifier.weight(1f),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
            OutlinedTextField(end,{end=it.take(12)},label={Text("Ende $unit")},singleLine=true,
                modifier=Modifier.weight(1f),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
        }
        if(!fm)Selector("Modus: $mode",listOf("AM","USB","LSB"),{it},{mode=it})
        Selector("Schrittweite: $step kHz",if(fm)listOf("100") else listOf("5","10","25","50","100","250","500","1000"),{it},{step=it})
        Button(onClick={},enabled=false,modifier=Modifier.fillMaxWidth()){Text("Scan starten")}
        EmptySignalPlot("Keine Scan-Messwerte",140)
    }
}

@Composable
internal fun DecoderPanel(bandId:String,presetId:String?,onBand:(String)->Unit,onPreset:(String)->Unit) {
    val band=receiverBands.firstOrNull{it.id==bandId}?:receiverBands.first{it.id=="fw-1"}
    val options=remember(band){presetsFor(band)}
    val selected=options.firstOrNull{it.id==presetId}
    LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(12.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
        item {
            CockpitCard("Band und Decoderfrequenz") {
                Selector("Band: ${band.label}",receiverBands,{it.label+" · "+it.minKHz+"–"+it.maxKHz+" kHz"},{onBand(it.id)})
                Text("${options.size} Decoder-Frequenzpunkte · Galaxy OS #231",color=Muted)
                Selector(selected?.let{it.label+" · "+it.displayFrequency}?:"Frequenz auswählen",options,{it.label+" · "+it.displayFrequency},{onPreset(it.id)})
                if(options.isEmpty())Text("Keine passenden Decoder-Presets in diesem Band.",color=Muted)
                if(selected!=null) {
                    Text("Auswahl: ${selected.mode} · ${selected.modulation}",color=Cyan)
                    Text("Vorgabe: ${selected.kHz} kHz · BFO ${selected.bfoHz} Hz",color=Muted)
                    if(selected.baud!=null)Text("Baud: ${selected.baud}",color=Muted)
                }
                Text("Auswahl ist lokal. Automatischer Decoderstart folgt mit der Firmware-Schnittstelle.",color=Muted,style=MaterialTheme.typography.bodySmall)
            }
        }
        item {
            CockpitCard(selected?.mode ?: "LIVE-WATERFALL") {
                LcdFrequency(null,null)
                EmptySignalPlot("Warte auf echte FFT-Daten",260)
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
                    Text("Audio-Spektrum",color=Muted);Text("Kein Empfang",color=Muted)
                }
            }
        }
        item {
            CockpitCard("Dekodierte Daten") {
                Text("Noch keine dekodierten Daten vorhanden.",color=Muted)
                Text("Darstellung von Nachrichten, Text, Raster und Bildern passend zum Decoder.",style=MaterialTheme.typography.bodySmall,color=Muted)
                OutlinedButton(onClick={},enabled=false,modifier=Modifier.fillMaxWidth()){Text("Decoder stoppen")}
            }
        }
    }
}

@Composable
internal fun EmptySignalPlot(message:String,height:Int) {
    Box(Modifier.fillMaxWidth().height(height.dp).border(1.dp,GridBlue).background(Color(0xFF020812)),
        contentAlignment=Alignment.Center){
        Canvas(Modifier.matchParentSize()){
            for(i in 1 until 10){
                val x=size.width*i/10f
                drawLine(GridBlue.copy(alpha=.45f),Offset(x,0f),Offset(x,size.height))
            }
            for(i in 1 until 8){
                val y=size.height*i/8f
                drawLine(GridBlue.copy(alpha=.35f),Offset(0f,y),Offset(size.width,y))
            }
        }
        Surface(color=Deep.copy(alpha=.92f)){Text(message,Modifier.padding(10.dp),color=Muted)}
    }
}
