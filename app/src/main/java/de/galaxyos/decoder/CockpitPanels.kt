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
                        busy:Boolean,commandStatus:String,onRemote:(Boolean)->Unit,onCommand:(GalaxyCommand)->Boolean,
                        readReady:Boolean,memories:List<GalaxyMemory>?,onLoadMemories:()->Unit,
                        fmResult:GalaxySweepResult?,hfResult:GalaxySweepResult?,activeSweep:GalaxySweepSpec?,
                        scanSeconds:Int,scanNotice:String,onScan:(GalaxySweepSpec)->Unit,onStopViewing:()->Unit,
                        info:GalaxyDeviceInfo?,onLoadInfo:()->Unit,onOriginal:()->Unit,readStatus:String) {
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
    fun tune(hz:Long,m:GalaxyMode){
        if(ready&&GalaxyControlMath.valid(hz,m)&&onCommand(GalaxyCommand.Tune(hz,m)))frequencyEdited=false
    }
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
                if(scanNotice.isNotBlank())Text(scanNotice,color=Cyan,style=MaterialTheme.typography.bodySmall)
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
        item {
            CockpitCard("Senderspeicher"){
                GalaxyMemoryPanel(memories,readReady,ready,onLoadMemories,{hz,m->tune(hz,m)})
                if(readStatus.isNotBlank())Text(readStatus,color=Muted,style=MaterialTheme.typography.bodySmall)
            }
        }
        item {
            var expanded by rememberSaveable { mutableStateOf(false) }
            CockpitCard("Frequenzsammlung · ${radioGuide.sumOf{it.entries.size}}") {
                OutlinedButton(onClick={expanded=!expanded},modifier=Modifier.fillMaxWidth()){Text(if(expanded)"Einklappen ▲" else "Anzeigen ▼")}
                if(expanded)radioGuide.forEach{ group ->
                    Text(group.label,color=Cyan)
                    Selector("Frequenz auswählen",group.entries,{it.label+" · "+it.kHz+" kHz"},{entry -> freq=entry.kHz;mode=entry.mode;frequencyEdited=true})
                }
                Text("Auswahl übernimmt die Frequenzvorgabe. Bei freigegebener Steuerung direkt abstimmen.",color=Muted)
                if(expanded)OutlinedButton(onClick={tuneHz?.let{tune(it,selectedMode)}},enabled=ready&&tuneHz!=null,modifier=Modifier.fillMaxWidth()){
                    Text("Vorgabe abstimmen"+(tuneHz?.let{" · "+GalaxyControlMath.label(it,selectedMode)+" "+selectedMode.unit}?:""))
                }
            }
        }
        item {
            CockpitCard{
                GalaxySweepPanel(true,ready,busy,activeSweep?.fm==true,fmResult,scanSeconds,onScan,{hz,m->tune(hz,m)},onStopViewing)
                if(scanNotice.isNotBlank())Text(scanNotice,color=Muted,style=MaterialTheme.typography.bodySmall)
            }
        }
        item {
            CockpitCard{
                GalaxySweepPanel(false,ready,busy,activeSweep?.fm==false,hfResult,scanSeconds,onScan,{hz,m->tune(hz,m)},onStopViewing)
                if(scanNotice.isNotBlank())Text(scanNotice,color=Muted,style=MaterialTheme.typography.bodySmall)
            }
        }
        item {
            CockpitCard("Geräteinformationen") {
                GalaxyInfoPanel(info,readReady,onLoadInfo,onOriginal)
                if(readStatus.isNotBlank())Text(readStatus,color=Muted,style=MaterialTheme.typography.bodySmall)
            }
        }
    }
}

/** One scrollable list with decoder headings. Preset IDs remain unchanged. */
@Composable
private fun DecoderFrequencySelector(selected:DecoderPreset?,onPreset:(String)->Unit,enabled:Boolean) {
    var open by remember { mutableStateOf(false) }
    val groups = remember { decoderPresetGroups() }
    Box(Modifier.fillMaxWidth()) {
        OutlinedButton(onClick={open=true},enabled=enabled,modifier=Modifier.fillMaxWidth()) {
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
internal fun DecoderPanel(presetId:String?,onPreset:(String)->Unit,live:GalaxyRadioState?=null,
    waterfall:LiveWaterfallHistory?=null,waterfallStatus:String="",appViewActive:Boolean=false,
    tuneReady:Boolean=false,busy:Boolean=false,tuneStatus:String="",foreground:Boolean=true,
    ft8Supported:Boolean=false,ft8State:Ft8RemoteStatus?=null,ft8Waterfall:Ft8Waterfall?=null,
    ft8Hint:String="",onFt8:(DecoderPreset?,String,Boolean)->Unit={_,_,_->},onFullscreen:()->Unit={},
    ft8LogInfo:Ft8LogInfo=Ft8LogInfo(),ft8LogBusy:Boolean=false,onFt8Log:()->Unit={},volumeReady:Boolean=false,onVolume:(Int)->Unit={}) {
    val selected=decoderPresets.firstOrNull{it.id==presetId}
    var engine by rememberSaveable{mutableStateOf("original")}
    LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(12.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
        item {
            CockpitCard("Decoderfrequenz") {
                DecoderFrequencySelector(selected,onPreset,enabled=!busy&&ft8State?.busy!=true)
                Text("${decoderPresets.size} Frequenzpunkte · Galaxy OS #231",color=Muted)
                if(selected!=null) {
                    Text("Auswahl: ${selected.mode} · ${selected.modulation}",color=Cyan)
                    Text("Vorgabe: ${selected.kHz} kHz · BFO ${selected.bfoHz} Hz",color=Muted)
                    if(selected.baud!=null)Text("Baud: ${selected.baud}",color=Muted)
                }
                if(selected!=null) {
                    val command=selected.radioTune()
                    OutlinedButton(onClick={onPreset(selected.id)},enabled=tuneReady&&command!=null,modifier=Modifier.fillMaxWidth()){
                        Text("Vorgabe abstimmen")
                    }
                    if(command==null)Text("Diese Decoderfrequenz benötigt noch die separate Firmware-Schnittstelle.",color=Muted,style=MaterialTheme.typography.bodySmall)
                }
                if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())
                DecoderVolumeControl(live?.volume,volumeReady,onVolume)
                if(ft8State?.running==true&&!volumeReady&&!busy)Text("Lautstärke bei aktivem FT8 benötigt eine bestätigte kompatible Firmware-Verbindung.",color=Muted,style=MaterialTheme.typography.labelSmall)
                if(tuneStatus.isNotBlank())Text(tuneStatus,color=Cyan,style=MaterialTheme.typography.bodySmall)
                Text("Verbunden: Auswahl stimmt direkt Frequenz und Modulation ab.",color=Muted,style=MaterialTheme.typography.bodySmall)
                if(selected?.mode=="FT8"||ft8State?.busy==true){
                    Ft8StartControls(selected,live,engine,{engine=it},ft8Supported,ft8State,busy,appViewActive,ft8Hint,onFt8)
                    OutlinedButton(onClick=onFullscreen,enabled=ft8Supported,modifier=Modifier.fillMaxWidth()){Text("FT8 Vollbild · Querformat")}
                }
            }
        }
        item {
            CockpitCard(selected?.mode ?: "LIVE-WATERFALL") {
                Text("Tatsächlicher Empfang",color=Muted,style=MaterialTheme.typography.labelSmall)
                LcdFrequency(waterfall?.let{GalaxyControlMath.label(it.hz,it.mode)}?:live?.let{GalaxyControlMath.label(it.hz,it.mode)},waterfall?.mode?.unit?:live?.mode?.unit)
                if(ft8State?.running==true){
                    Ft8DecoderWaterfall(ft8Waterfall)
                }else {
                    LiveAudioWaterfall(waterfall,waterfallStatus.ifBlank{
                    if(appViewActive)"Warte auf echte FFT-Daten" else if(live!=null)"Neue Firmware / App-Ansicht erforderlich" else "Nicht verbunden"
                },foreground=foreground)
                Text("Audio-FFT · 0–2 kHz · relative Intensität",color=Muted,style=MaterialTheme.typography.bodySmall)
                }
                Text("Der ATS Mini liefert echte Messzeilen.",color=Muted,style=MaterialTheme.typography.bodySmall)
            }
        }
        item {
            CockpitCard("Dekodierte Daten") {
                if(ft8State!=null&&(ft8State.busy||ft8State.messages.isNotEmpty())){
                    Ft8LogControls(ft8State,ft8LogInfo,ft8LogBusy,onFt8Log)
                    Ft8DecodedMessages(ft8State)
                    OutlinedButton(onClick={onFt8(selected,engine,true)},enabled=ft8State.busy&&!busy&&ft8State.state!="stopping",modifier=Modifier.fillMaxWidth()){Text("FT8 stoppen")}
                }else{
                    Text("Noch keine dekodierten Daten vorhanden.",color=Muted)
                    Text("FT8 ist der erste angebundene Decoder. Weitere Decoder folgen.",style=MaterialTheme.typography.bodySmall,color=Muted)
                }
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
