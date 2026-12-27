package de.galaxyos.decoder

import androidx.compose.foundation.BorderStroke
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
import kotlin.math.roundToInt

@Composable
internal fun CockpitCard(title: String? = null, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(), color = Deep,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, ScreenBlue)
    ) {
        Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
            if (title != null) Text(title,color=Cyan,style=MaterialTheme.typography.titleMedium)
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
        DropdownMenu(expanded=open,onDismissRequest={open=false},modifier=Modifier.heightIn(max=360.dp).border(1.dp,ScreenBlue,MaterialTheme.shapes.extraSmall)) {
            options.forEach { option ->
                DropdownMenuItem(text={Text(name(option))},onClick={open=false;choose(option)})
            }
        }
    }
}

@Composable
internal fun RadioPanel(live:GalaxyRadioState?, ip:String?, remote:Boolean, ready:Boolean,
                        busy:Boolean,commandStatus:String,onRemote:(Boolean)->Unit,onCommand:(GalaxyCommand)->Boolean) {
    var freq by rememberSaveable { mutableStateOf("") }
    var mode by rememberSaveable { mutableStateOf("USB") }
    var radioBand by rememberSaveable { mutableStateOf("fw-1") }
    var frequencyEdited by rememberSaveable { mutableStateOf(false) }
    var volumeDraft by remember { mutableStateOf<Float?>(null) }
    LaunchedEffect(ip){frequencyEdited=false;volumeDraft=null}
    LaunchedEffect(live?.hz,live?.mode,frequencyEdited){
        if(live!=null&&!frequencyEdited){
            freq=GalaxyControlMath.label(live.hz,live.mode)
            mode=live.mode.name
        }
    }
    LaunchedEffect(remote,busy){if(!remote||busy)volumeDraft=null}
    val selectedMode=GalaxyMode.valueOf(mode)
    val tuneHz=GalaxyControlMath.parse(freq,selectedMode)
    LazyColumn(
        Modifier.fillMaxSize(),contentPadding=PaddingValues(12.dp),
        verticalArrangement=Arrangement.spacedBy(12.dp)
    ) {
        item {
            CockpitCard {
                AnalogSignalMeter(live?.rssi?.takeIf{it>=0}?.toFloat(), connected=live!=null)
                LcdFrequency(live?.let{GalaxyControlMath.label(it.hz,it.mode)},live?.mode?.unit)
                Text("Band ${live?.band?.ifBlank{"—"}?:"—"}  ·  Modus ${live?.mode?.name?:"—"}  ·  ${if(live?.mode==GalaxyMode.FM)if(live?.stereo==true)"Stereo" else "Mono" else "Stereo —"}",color=Muted)
                Text("RDS / Sendername ${live?.station?.ifBlank{"—"}?:"—"}",color=Cyan)
                Text("Radiotext ${live?.radioText?.ifBlank{"—"}?:"—"}",color=Muted)
                Text("RSSI ${live?.rssi?.takeIf{it>=0}?.toString()?:"—"} dBµV  ·  SNR ${live?.snr?.takeIf{it>=0}?.toString()?:"—"} dB  ·  PTY ${live?.pty?.ifBlank{"—"}?:"—"}",color=Muted)
                if(ip!=null)Text(if(busy)"Letzter Messwert · ATS Mini $ip" else "● LIVE · ATS Mini $ip",color=Cyan,style=MaterialTheme.typography.labelMedium)
            }
        }
        item {
            CockpitCard("Frequenz & Modulation") {
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
                    Text("ATS Mini-Fernsteuerung",color=Cyan,modifier=Modifier.weight(1f))
                    Switch(checked=remote,onCheckedChange=onRemote,enabled=live!=null)
                }
                Text("Nur dein lokaler ATS Mini. Befehle werden erst nach Rückmeldung als bestätigt angezeigt.",color=Muted,style=MaterialTheme.typography.bodySmall)
                Selector("Band: "+(receiverBands.firstOrNull{it.id==radioBand}?.label?:"ALL"),receiverBands,{it.label+" · "+it.minKHz+"–"+it.maxKHz+" kHz"},{radioBand=it.id})
                Text("Bandübersicht; die Frequenz wird erst mit dem Einstellknopf gesendet.",color=Muted,style=MaterialTheme.typography.bodySmall)
                OutlinedTextField(freq,{freq=it.take(16);frequencyEdited=true},label={Text(if(mode=="FM")"Frequenz MHz" else "Frequenz kHz")},
                    singleLine=true,enabled=!busy,modifier=Modifier.fillMaxWidth(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
                Selector("Modulation: $mode",listOf("FM","AM","USB","LSB"),{it},{next->
                    if(next!=mode){
                        if((next=="FM")!=(mode=="FM"))freq=""
                        frequencyEdited=true
                        mode=next
                    }
                })
                Button(onClick={
                    tuneHz?.let{ if(onCommand(GalaxyCommand.Tune(it,selectedMode)))frequencyEdited=false }
                },enabled=ready&&tuneHz!=null,modifier=Modifier.fillMaxWidth()){Text("Frequenz einstellen")}
                if(freq.isNotBlank()&&tuneHz==null)Text("Frequenz außerhalb des zulässigen Bereichs oder ungültige Schrittweite.",color=Muted,style=MaterialTheme.typography.bodySmall)
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    OutlinedButton(onClick={if(onCommand(GalaxyCommand.Step(false)))frequencyEdited=false},enabled=ready,modifier=Modifier.weight(1f)){Text("− Step")}
                    OutlinedButton(onClick={if(onCommand(GalaxyCommand.Step(true)))frequencyEdited=false},enabled=ready,modifier=Modifier.weight(1f)){Text("+ Step")}
                }
                Text("Step verwendet die am ATS Mini eingestellte Schrittweite.",color=Muted,style=MaterialTheme.typography.bodySmall)
                Text("Lautstärke ${live?.volume?.toString()?:"—"} / 63"+(volumeDraft?.let{" · Vorgabe ${it.roundToInt()}"}?:""))
                Slider(value=volumeDraft?:live?.volume?.toFloat()?:0f,onValueChange={if(ready)volumeDraft=it},
                    onValueChangeFinished={
                        val requested=volumeDraft?.roundToInt()
                        volumeDraft=null
                        if(requested!=null&&requested!=live?.volume)onCommand(GalaxyCommand.Volume(requested))
                    },enabled=ready,valueRange=0f..63f)
                if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())
                if(commandStatus.isNotBlank())Text(commandStatus,color=Cyan,style=MaterialTheme.typography.bodySmall)
            }
        }
        item { ExpandableRadioSection("Senderspeicher","Noch keine Speicher vom ATS Mini geladen.") }
        item {
            var expanded by rememberSaveable { mutableStateOf(false) }
            CockpitCard("Frequenzsammlung · ${radioGuide.sumOf{it.entries.size}}") {
                OutlinedButton(onClick={expanded=!expanded},modifier=Modifier.fillMaxWidth()){Text(if(expanded)"Einklappen ▲" else "Anzeigen ▼")}
                if(expanded)radioGuide.forEach{ group ->
                    Text(group.label,color=Cyan)
                    Selector("Frequenz auswählen",group.entries,{it.label+" · "+it.kHz+" kHz"},{entry -> freq=entry.kHz;mode=entry.mode;frequencyEdited=true})
                }
                Text("Auswahl übernimmt nur die Frequenzvorgabe oben.",color=Muted)
            }
        }
        item { ScannerPanel("UKW-Spektrumscanner",true) }
        item { ScannerPanel("Allband-Spektrumscanner",false) }
        item {
            CockpitCard("Geräteinformationen") {
                Text("Akku —  ·  UTC —")
                Text("Firmware —  ·  WLAN / IP ${ip?:"—"}")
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

/** One scrollable list with decoder headings. Preset IDs remain unchanged. */
@Composable
private fun DecoderFrequencySelector(selected:DecoderPreset?,onPreset:(String)->Unit) {
    var open by remember { mutableStateOf(false) }
    val groups = remember { decoderPresetGroups() }
    Box(Modifier.fillMaxWidth()) {
        OutlinedButton(onClick={open=true},modifier=Modifier.fillMaxWidth()) {
            Text(selected?.let{it.label+" · "+it.displayFrequency}?:"Frequenz auswählen",
                modifier=Modifier.weight(1f))
            Text("▼")
        }
        DropdownMenu(
            expanded=open, onDismissRequest={open=false},
            modifier=Modifier.heightIn(max=420.dp).border(1.dp,ScreenBlue,MaterialTheme.shapes.extraSmall)
        ) {
            groups.forEachIndexed { index, (category, presets) ->
                if(index>0)HorizontalDivider(color=GridBlue)
                Text("$category · ${presets.size}",color=Cyan,
                    style=MaterialTheme.typography.titleSmall,
                    modifier=Modifier.padding(horizontal=16.dp,vertical=8.dp))
                presets.forEach { preset ->
                    DropdownMenuItem(
                        text={Text(preset.label+" · "+preset.displayFrequency)},
                        onClick={open=false;onPreset(preset.id)}
                    )
                }
            }
        }
    }
}

@Composable
internal fun DecoderPanel(presetId:String?,onPreset:(String)->Unit,live:GalaxyRadioState?=null) {
    val selected=decoderPresets.firstOrNull{it.id==presetId}
    LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(12.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
        item {
            CockpitCard("Decoderfrequenz") {
                DecoderFrequencySelector(selected, onPreset)
                Text("${decoderPresets.size} Frequenzpunkte · Galaxy OS #231",color=Muted)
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
                LcdFrequency(live?.let{GalaxyControlMath.label(it.hz,it.mode)},live?.mode?.unit)
                EmptySignalPlot("Warte auf echte FFT-Daten",260)
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
                    Text("Audio-Spektrum",color=Muted);Text(if(live!=null)"Noch kein FFT-Datenstrom" else "Nicht verbunden",color=Muted)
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
    Box(Modifier.fillMaxWidth().height(height.dp).border(1.dp,ScreenBlue).background(Deep),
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
