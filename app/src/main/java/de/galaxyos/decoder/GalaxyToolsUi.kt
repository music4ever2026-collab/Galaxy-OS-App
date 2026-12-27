package de.galaxyos.decoder

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

@Composable
internal fun GalaxyMemoryPanel(memories:List<GalaxyMemory>?,readReady:Boolean,tuneReady:Boolean,onLoad:()->Unit,onTune:(Long,GalaxyMode)->Unit){
    var expanded by rememberSaveable{mutableStateOf(false)}
    OutlinedButton(onClick={
        expanded=!expanded
        // Read only when the user explicitly selects the load button.
    },modifier=Modifier.fillMaxWidth()){
        Text((if(expanded)"▾ " else "▸ ")+"Speicher · "+(memories?.size?.let{"$it benannt"}?:"schnell abstimmen"))
    }
    if(expanded){
        OutlinedButton(enabled=readReady,onClick=onLoad,modifier=Modifier.fillMaxWidth()){Text("Speicher vom ATS Mini lesen")}
        if(memories!=null&&memories.isEmpty())Text("Keine benannten Speicher gemeldet.",style=MaterialTheme.typography.bodySmall)
        memories.orEmpty().forEach{m->
            OutlinedButton(enabled=tuneReady,onClick={onTune(m.hz,m.mode)},modifier=Modifier.fillMaxWidth()){
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
                    Column(Modifier.weight(1f)){
                        Text(m.name,fontWeight=FontWeight.Bold)
                        Text(GalaxyControlMath.label(m.hz,m.mode)+" "+m.mode.unit+" · "+m.mode.name,style=MaterialTheme.typography.bodySmall)
                    }
                    Text("#${m.slot+1}",style=MaterialTheme.typography.labelSmall)
                }
            }
        }
        Text("Nur lesen und direkt abstimmen; keine Speicheränderung.",style=MaterialTheme.typography.labelSmall)
    }
}

@Composable
internal fun GalaxySweepPanel(fm:Boolean,ready:Boolean,busy:Boolean,scanning:Boolean,result:GalaxySweepResult?,
    progress:Int,onStart:(GalaxySweepSpec)->Unit,onTune:(Long,GalaxyMode)->Unit,onStopViewing:()->Unit){
    var expanded by rememberSaveable{mutableStateOf(false)}
    var from by rememberSaveable{mutableStateOf(if(fm)"87.50" else "7000")}
    var to by rememberSaveable{mutableStateOf(if(fm)"108.00" else "7200")}
    var mode by rememberSaveable{mutableStateOf(if(fm)GalaxyMode.FM else GalaxyMode.AM)}
    var step by rememberSaveable{mutableIntStateOf(if(fm)100 else 5)}
    OutlinedButton(onClick={expanded=!expanded},modifier=Modifier.fillMaxWidth()){
        Text((if(expanded)"▾ " else "▸ ")+(if(fm)"UKW-Spektrumscanner" else "Allband-Scanner")+(if(scanning)" · läuft" else if(result!=null)" · ${result.samples.size} Messpunkte" else ""))
    }
    if(!expanded)return
    Column(Modifier.fillMaxWidth().background(Deep).border(1.dp,GridBlue).padding(8.dp),
        verticalArrangement=Arrangement.spacedBy(8.dp)){
        Text(if(fm)"FM · 100 kHz Raster" else "AM / USB / LSB · Bereich bis 1000 kHz",fontWeight=FontWeight.Bold,color=Cyan)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
            OutlinedTextField(from,{from=it.replace(',','.').take(14)},enabled=!busy,label={Text("Start "+mode.unit)},singleLine=true,
                modifier=Modifier.weight(1f),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
            OutlinedTextField(to,{to=it.replace(',','.').take(14)},enabled=!busy,label={Text("Ende "+mode.unit)},singleLine=true,
                modifier=Modifier.weight(1f),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
        }
        if(!fm){
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)){
                listOf(GalaxyMode.AM,GalaxyMode.USB,GalaxyMode.LSB).forEach{m->
                    FilterChip(selected=mode==m,enabled=!busy,onClick={mode=m},label={Text(m.name)})
                }
            }
            Text("Schrittweite",style=MaterialTheme.typography.labelMedium)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(4.dp)){
                GalaxySweepSpec.hfSteps.forEach{k->
                    FilterChip(selected=step==k,enabled=!busy,onClick={step=k},label={Text("$k kHz")})
                }
            }
        }
        val spec=GalaxySweepSpec.parse(mode,from,to,step)
        Button(enabled=ready&&spec!=null,onClick={spec?.let(onStart)},modifier=Modifier.fillMaxWidth()){
            Text(if(fm)"UKW-Bereich messen" else "HF-Bereich messen")
        }
        if(spec==null)Text(if(fm) "Gültiger Bereich, durch 100 kHz teilbar." else "Bereich und Schritt prüfen (max. 1000 kHz und 201 Messpunkte).",style=MaterialTheme.typography.labelSmall)
        else Text("${spec.count} Messpunkte",color=Muted,style=MaterialTheme.typography.labelSmall)
        if(scanning){
            LinearProgressIndicator(Modifier.fillMaxWidth())
            Text("Warte auf Scan-Ergebnis · $progress s",color=Cyan)
            OutlinedButton(onClick=onStopViewing,modifier=Modifier.fillMaxWidth()){Text("Anzeige beenden")}
        }
        if(result==null&&!scanning)EmptySignalPlot("Keine Scan-Messwerte",170)
        if(result!=null){
            Text("${result.samples.size}/${result.spec.count} tatsächliche RSSI-Messpunkte · ${result.spec.mode.name}",fontWeight=FontWeight.Bold)
            if(result.samples.size<result.spec.count)Text("Nicht alle Messpunkte verfügbar; Lücken bleiben sichtbar.",color=Muted,style=MaterialTheme.typography.bodySmall)
            if(result.samples.isNotEmpty()){
                GalaxySpectrumPlot(result,ready,onTune)
                Text("Messpunkt oder Signalspitze antippen zum Abstimmen; keine bestätigten Sender.",style=MaterialTheme.typography.labelSmall)
                result.peaks().take(12).forEach{peak->
                    OutlinedButton(enabled=ready,onClick={onTune(peak.hz,result.spec.mode)},modifier=Modifier.fillMaxWidth()){
                        Text(GalaxyControlMath.label(peak.hz,result.spec.mode)+" "+result.spec.mode.unit+" · "+peak.rssi+" dBµV · SNR "+peak.snr+" dB")
                    }
                }
            }else Text("Keine gültigen Messpunkte erhalten.",style=MaterialTheme.typography.bodySmall)
        }
        Text("Der ATS Mini misst und stellt bei erfolgreichem Abschluss den ursprünglichen Empfang wieder her. Keine Web-Stoppfunktion; bei Bedarf direkt am Radio abbrechen.",style=MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun GalaxySpectrumPlot(result:GalaxySweepResult,ready:Boolean,onTune:(Long,GalaxyMode)->Unit){
    val samples=result.samples
    val currentTune by rememberUpdatedState(onTune)
    val lowest=0
    val highest=(((samples.maxOfOrNull{it.rssi}?:0)+19)/20*20).coerceAtLeast(60)
    val range=(result.spec.last-result.spec.first).coerceAtLeast(1L).toFloat()
    val peaks=remember(result){result.peaks().take(12).map{it.hz}.toSet()}
    val background=Deep
    Canvas(Modifier.fillMaxWidth().height(210.dp).background(background).border(1.dp,GridBlue)
        .pointerInput(result,ready){
            detectTapGestures{point->
                if(ready&&samples.isNotEmpty()&&size.width>0){
                    val peak=result.nearest((point.x/size.width).coerceIn(0f,1f))
                    if(peak!=null)currentTune(peak.hz,result.spec.mode)
                }
            }
        }){
        if(size.width<=0f||size.height<=0f)return@Canvas
        for(i in 0..4){
            val y=i*size.height/4f
            drawLine(GridBlue,Offset(0f,y),Offset(size.width,y),strokeWidth=1f)
        }
        for(i in 0..10){
            val x=i*size.width/10f
            drawLine(GridBlue.copy(alpha=.45f),Offset(x,0f),Offset(x,size.height),strokeWidth=1f)
        }
        var previous:GalaxySpectrumPoint?=null
        var last:Offset?=null
        samples.forEach{sample->
            val x=(sample.hz-result.spec.first)/range*size.width
            val y=size.height-(sample.rssi-lowest).toFloat()/(highest-lowest)*size.height
            val point=Offset(x,y.coerceIn(0f,size.height))
            drawLine(ScreenBlue,Offset(x,size.height),point,strokeWidth=2f)
            if(previous?.let{sample.hz-it.hz==result.spec.step}==true)last?.let{drawLine(Cyan,it,point,strokeWidth=2f)}
            if(sample.hz in peaks)drawCircle(Color(0xFFFFCC47),radius=4f,center=point)
            previous=sample;last=point
        }
    }
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
        Text(GalaxyControlMath.label(result.spec.first,result.spec.mode)+" "+result.spec.mode.unit,style=MaterialTheme.typography.labelSmall)
        Text("$lowest–$highest dBµV",style=MaterialTheme.typography.labelSmall,color=Cyan)
        Text(GalaxyControlMath.label(result.spec.last,result.spec.mode)+" "+result.spec.mode.unit,style=MaterialTheme.typography.labelSmall)
    }
}

@Composable
internal fun GalaxyInfoPanel(info:GalaxyDeviceInfo?,readReady:Boolean,onLoad:()->Unit,onOriginal:()->Unit){
    var expanded by rememberSaveable{mutableStateOf(false)}
    OutlinedButton(onClick={expanded=!expanded},modifier=Modifier.fillMaxWidth()){Text((if(expanded)"▾ " else "▸ ")+"Geräte- und Verbindungsinfos")}
    if(expanded){
        OutlinedButton(enabled=readReady,onClick=onLoad,modifier=Modifier.fillMaxWidth()){Text("Infos vom Radio lesen")}
        info?.let{
            listOf("Akku" to it.battery,"Geräteuhr" to it.clock,"Netzwerk" to it.network,"Radio-IP" to it.ip,"MAC" to it.mac,"Firmware" to it.firmware)
                .forEach{(label,value)->Text("$label: ${value.ifBlank{"—"}}",style=MaterialTheme.typography.bodySmall)}
        }
        Text("Informationen von der lokalen Controller-Hauptseite. Nicht gespeichert oder hochgeladen.",style=MaterialTheme.typography.labelSmall)
        OutlinedButton(enabled=readReady,onClick=onOriginal,modifier=Modifier.fillMaxWidth()){Text("Original-Webcontroller öffnen")}
        Text("Speicher bearbeiten, Konfiguration, Firmware und Patches bleiben im Originalcontroller.",style=MaterialTheme.typography.labelSmall)
    }
}
