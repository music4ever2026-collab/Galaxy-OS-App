package de.galaxyos.decoder

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.layout.ContentScale
import android.graphics.Bitmap
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun Ft8StartControls(preset:DecoderPreset?,live:GalaxyRadioState?,engine:String,
    onEngine:(String)->Unit,supported:Boolean,state:Ft8RemoteStatus?,busy:Boolean,
    appViewActive:Boolean,hint:String,onAction:(DecoderPreset?,String,Boolean)->Unit){
    HorizontalDivider(color=GridBlue)
    val mode=if(state?.busy==true)state.mode else preset?.mode?:"FT8"
    Text("$mode-Decoder am ATS Mini",color=Cyan,fontWeight=FontWeight.Bold)
    if(!supported){Text("Für $mode-Fernstart wird Galaxy OS Dev "+(when(mode){"FT4"->"#235";"JS8"->"mit JS8-App-Schnittstelle";in pskModes->"mit PSK-App-Schnittstelle";in oliviaModes->"mit Olivia/Contestia-App-Schnittstelle";"HFAPRS"->"mit HF-APRS-App-Schnittstelle";"WSPR"->"mit WSPR-App-Schnittstelle";"FELDHELL"->"mit Feld-Hell-App-Schnittstelle";in sstvModes->"mit SSTV-App-Schnittstelle";"WEFAX"->"mit WEFAX-App-Schnittstelle";"NAVTEX"->"mit NAVTEX-App-Schnittstelle";in legacyTextModes->"mit CW/RTTY-App-Schnittstelle";else->"#233"})+" benötigt.",color=Muted);return}
    val command=preset?.radioTune()
    val tuned=if(mode=="NAVTEX")preset?.navtexRemotePreset()==true&&live!=null else command!=null&&live?.hz==command.hz&&live?.mode==command.mode&&preset?.mode==mode
    val active=state?.busy==true
    if(mode=="FT8")Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
        FilterChip(selected=engine=="original",onClick={onEngine("original")},enabled=!active&&!busy,label={Text("FT8 Original")})
        FilterChip(selected=engine=="fft",onClick={onEngine("fft")},enabled=!active&&!busy,label={Text("FT8 FFT")})
    }
    if(mode in sstvModes)Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
        FilterChip(selected=if(active)mode=="SSTV" else engine!="sstv_m1",onClick={onEngine("original")},enabled=!active&&!busy,label={Text("Robot36")})
        FilterChip(selected=if(active)mode=="SSTV_M1" else engine=="sstv_m1",onClick={onEngine("sstv_m1")},enabled=!active&&!busy,label={Text("Martin M1")})
    }
    if(state!=null)Text(state.label,color=if(state.running)Cyan else Muted)
    if(active)Button(onClick={onAction(preset,engine,true)},enabled=!busy&&state?.state!="stopping",modifier=Modifier.fillMaxWidth()){Text("$mode stoppen")}
    else Button(onClick={onAction(preset,engine,false)},enabled=appViewActive&&tuned&&!busy,modifier=Modifier.fillMaxWidth()){Text("$mode starten")}
    if(!active&&!tuned)Text("Zuerst gewählte $mode-Frequenz und Modulation am ATS Mini bestätigen lassen.",color=Muted,style=MaterialTheme.typography.bodySmall)
    if(hint.isNotBlank())Text(hint,color=Cyan,style=MaterialTheme.typography.bodySmall)
    Text(when(mode){"FT4"->"FT4 braucht gültige UTC. Wenn die Uhr fehlt, versucht die App vor dem Start eine geprüfte Übernahme der automatischen Handyzeit.";"JS8"->"NORMAL · vorhandenes Wörterbuch im Mini, UTC falls vorhanden, sonst bestehende Offline-Suche. Kein Wasserfall.";in pskModes->"BPSK · vorhandener 1000-Hz-Empfangston. Keine UTC erforderlich, kein Wasserfall.";in oliviaModes->"8/250 · vorhandener 1500-Hz-Empfangston. Keine UTC erforderlich, kein Wasserfall.";"HFAPRS"->"300 Baud AX.25/APRS · 1700 Hz · keine UTC erforderlich. Kein Wasserfall.";"WSPR"->"WSPR · exakte UTC erforderlich, 120-s-Empfangsfenster. Handyzeit wird vor dem Start wie bei FT4 geprüft.";"CW"->"Morse · Original-Empfänger mit tatsächlicher WPM-Anzeige, kein Wasserfall.";"FELDHELL"->"Feld-Hell · echte Druckrasterspalten, 1500 Hz. Kein Wasserfall und keine Texterkennung.";in sstvModes->"SSTV · Originalempfänger. Nach vollständigem Bild gezielt laden und als PNG in Downloads speichern; kein Wasserfall.";"WEFAX"->"WEFAX · IOC 576 / 120 LPM. Automatische Synchronisation oder Bild manuell beginnen/beenden. Beendetes Empfangsraster laden & als PNG speichern.";"NAVTEX"->"SITOR-B · 100 Baud, 170 Hz Shift. Der eigene NAVTEX-Empfänger stellt den USB-Dial ein; kein Wasserfall.";"RTTY"->"RTTY · Original-Empfänger mit 45.45/50 Baud je Frequenz, automatischer BFO-Suche, kein Wasserfall.";else->"Der Mini nutzt unverändert seine vorhandene FT8-Routine und seine Offline-/UTC-Einstellung."},color=Muted,style=MaterialTheme.typography.bodySmall)
}

@Composable
private fun Ft8MessageCard(m:Ft8Line,own:GeoPoint?,modifier:Modifier=Modifier){
    val station=remember(m.text){decodeFt8Station(m.text)}
    Surface(color=Deep,shape=MaterialTheme.shapes.small,
        border=androidx.compose.foundation.BorderStroke(1.dp,GridBlue),modifier=modifier.fillMaxWidth()){
        Column(Modifier.padding(10.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                Text(station.flag.ifBlank{"🏴‍☠️"},fontSize=34.sp)
                Column(Modifier.weight(1f)){
                    Text(station.sender?:"—",color=Cyan,fontWeight=FontWeight.Bold,fontSize=20.sp)
                    Text(station.countryName,color=Muted,style=MaterialTheme.typography.bodySmall)
                }
                Text(String.format(Locale.US,"%+.1f dB",m.snr),color=Color(0xFF63E88B),fontWeight=FontWeight.Bold)
            }
            Text(m.text,fontSize=19.sp,fontWeight=FontWeight.Medium,color=Color.White)
            val utc=if(m.utcValid)runCatching{DateTimeFormatter.ofPattern("HH:mm:ss").withZone(ZoneOffset.UTC).format(Instant.ofEpochSecond(m.utc))+" UTC"}.getOrDefault("UTC —")
                    else "UTC nicht bestätigt"
            val km=station.km(own)
            if(station.locator!=null)Text("Locator: ${station.locator} · "+(km?.let{"≈ $it km"}?:"Entfernung —"),color=Cyan,style=MaterialTheme.typography.labelMedium)
            Text("$utc · "+String.format(Locale.US,"%.1f Hz",m.audioHz),color=Muted,style=MaterialTheme.typography.labelSmall)
            Text("Slot ${m.slotId} · Score ${m.score} · LDPC ${m.ldpc} · Δt "+String.format(Locale.US,"%+.2f s",m.offset),
                color=Muted,style=MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun TextMessageCard(m:TextDecodeLine){
    Surface(color=Deep,shape=MaterialTheme.shapes.small,border=androidx.compose.foundation.BorderStroke(1.dp,GridBlue),modifier=Modifier.fillMaxWidth()){
        Column(Modifier.padding(10.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
            Text("JS8 ${m.variant} · ${m.audioHz} Hz · #${m.sequence}",color=Cyan,fontWeight=FontWeight.Bold)
            Text(m.text,color=Color.White,fontSize=20.sp)
        }
    }
}
@Composable
private fun DecoderStreamCard(state:Ft8RemoteStatus){
    val stream=state.stream
    Surface(color=Deep,shape=MaterialTheme.shapes.small,border=androidx.compose.foundation.BorderStroke(1.dp,GridBlue),modifier=Modifier.fillMaxWidth()){
        Column(Modifier.padding(10.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
            val detail=when(state.mode){
                "CW"->stream?.wpm?.takeIf{it>0}?.let{"$it WPM"}?:"WPM —"
                "NAVTEX"->"100 Bd · SITOR-B"
                "RTTY"->stream?.baud?.let{"%.2f Bd".format(Locale.US,it)}?:"Baud —"
                else->"${stream?.toneHz?:"—"} Hz"
            }
            Text("${if(state.aprs)"HF APRS · 300 Bd" else state.mode} · $detail · "+(if(stream?.locked==true)"Signal erkannt" else "Suche"),color=Cyan,fontWeight=FontWeight.Bold)
            if(stream!=null){
                val metric=stream.level?.let{"Pegel $it (ADC)"}?:stream.quality?.let{"FEC-Qualität %.1f".format(Locale.US,it)}?:"—"
                if(state.mode=="CW")Text("$metric · Audio-Lücken nicht gemessen",color=Muted)
                else if(state.mode=="NAVTEX"){
                    Text((if(stream.navSynced==true)"SITOR-B synchron" else "Suche Synchronisation")+" · "+(if(stream.polarity==1)"Reverse" else "Normal"),color=Muted)
                    if(stream.navStation!=null&&stream.navStation!="-")Text("Senderkennung ${stream.navStation} · Typ ${stream.navType?:"—"} · Nr. ${stream.navSerial?.toString()?.padStart(2,'0')?:"—"} · "+(if(stream.navOpen==true)"Empfang läuft" else "Nachricht beendet"),color=Cyan)
                }else if(state.mode=="RTTY"){
                    val mark=stream.markHz?.takeIf{it>0}?.let{"%.1f Hz".format(Locale.US,it)}?:"—"
                    val space=stream.spaceHz?.takeIf{it>0}?.let{"%.1f Hz".format(Locale.US,it)}?:"—"
                    Text("$metric · Mark $mark · Space $space · "+(if(stream.polarity==1)"Reverse" else "Normal"),color=Muted)
                }else if(state.aprs)Text("$metric · Pakete ${stream.packetSequence?:0} · CRC-Fehler ${stream.crcErrors?:0} · Audio-Lücken ${state.gapLabel}",color=Muted)
                else Text("$metric · Tonabweichung "+(if(stream.locked&&stream.errorHz!=null)String.format(Locale.US,"%+.1f Hz",stream.errorHz)else "—")+" · Audio-Lücken ${state.gapLabel}"+(stream.overflows?.let{" · Überläufe $it"}?:""),color=Muted)
            }
            Text(stream?.text?.takeIf{it.isNotBlank()}?:"Warte auf dekodierten ${state.mode}-Text …",color=Color.White,fontSize=20.sp)
            Text(if(state.aprs)"Letztes CRC-geprüftes AX.25-Paket · Log speichert im Abfrageintervall sichtbare Pakete" else "Echter begrenzter Textausschnitt des Mini · Log speichert empfangene Ausschnitte",color=Muted,style=MaterialTheme.typography.labelSmall)
        }
    }
}
@Composable
private fun HellRasterCard(state:Ft8RemoteStatus){
    val raster=state.hellRaster
    Surface(color=Deep,shape=MaterialTheme.shapes.small,border=androidx.compose.foundation.BorderStroke(1.dp,GridBlue),modifier=Modifier.fillMaxWidth()){
        Column(Modifier.padding(10.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
            Text("FELD-HELL · EMPFANGSRASTER",color=Cyan,fontWeight=FontWeight.Bold)
            if(raster==null||raster.columns==0)Text("Warte auf echte Druckrasterspalten …",color=Muted)
            else{
                val image=remember(raster.hex){Bitmap.createBitmap(raster.pixels(),144,28,Bitmap.Config.ARGB_8888).asImageBitmap()}
                Image(image,"Empfangenes Feld-Hell Raster",modifier=Modifier.fillMaxWidth().aspectRatio(144f/28f).border(1.dp,GridBlue),contentScale=ContentScale.FillBounds,filterQuality=FilterQuality.None)
            }
            if(raster!=null)Text("Ton ${raster.centerHz} Hz · Pegel ${raster.level} · Audio-Lücken ${state.gapLabel} · ${raster.columns}/144 Spalten",color=Muted)
            Text("Originales Empfangsraster, vertikal wiederholt wie am Mini. Gelb = Unterbrechung. PNG speichert den sichtbaren Ausschnitt.",color=Muted,style=MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
internal fun WefaxCaptureControls(state:Ft8RemoteStatus,busy:Boolean,onFaxCapture:(Boolean)->Unit){
    if(!state.fax||!state.running)return
    val status=state.wefaxStatus
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
        OutlinedButton(onClick={onFaxCapture(true)},enabled=!busy&&status!=null&&status.state!=3,modifier=Modifier.weight(1f)){Text("Bild beginnen")}
        OutlinedButton(onClick={onFaxCapture(false)},enabled=!busy&&status?.state==3,modifier=Modifier.weight(1f)){Text("Bild beenden")}
    }
}
@Composable
private fun WefaxImageCard(state:Ft8RemoteStatus){
    val status=state.wefaxStatus;val image=state.wefaxImage
    Column(Modifier.fillMaxWidth().padding(6.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
        Text("WEFAX · WETTERFAX · IOC 576 / 120 LPM",color=Cyan,fontWeight=FontWeight.Bold)
        if(status!=null){
            Text(status.label,color=Cyan)
            Text("Zeilen ${status.rows} · Rasterverluste (Sitzung) ${status.droppedRows} · Offset ${status.offsetHz} Hz",color=Muted)
            Text("Schräglage ${status.ppm} ppm · Messwert "+(if(status.hasMeasured)"${status.measured} ppm" else "—"),color=Muted)
            if(status.truncated)Text("Bildanfang nicht mehr im Mini-Ringspeicher (max. 1200 Zeilen).",color=Muted)
            if(status.available)Text("Beendetes Raster verfügbar · Bild laden & speichern.",color=Cyan)
        }
        if(image!=null){
            val bmp=remember(image){Bitmap.createBitmap(image.pixels,904,image.status.rows,Bitmap.Config.ARGB_8888).asImageBitmap()}
            Text("Zuletzt geladen: ${image.status.rows} Zeilen"+if(image.status.truncated)" · Bildanfang fehlt" else "",color=Muted)
            Image(bmp,"Empfangenes Wetterfax",modifier=Modifier.fillMaxWidth().heightIn(max=300.dp).aspectRatio(904f/image.status.rows),contentScale=ContentScale.Fit,filterQuality=FilterQuality.None)
        }else Text("Noch kein beendetes Bild geladen.",color=Muted)
        Text("Echte graue Empfangszeilen; Teilbilder möglich. Kein gemessener Audio-Lücken-Zähler.",color=Muted,style=MaterialTheme.typography.labelSmall)
    }
}
@Composable
private fun SstvImageCard(state:Ft8RemoteStatus){
    val status=state.sstvStatus
    val image=state.sstvImage
    Column(Modifier.fillMaxWidth().padding(6.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
        Text("SSTV · "+(status?.label?:if(state.mode=="SSTV_M1")"Martin M1" else "Robot36"),color=Cyan,fontWeight=FontWeight.Bold)
        if(status!=null){
            Text("${status.rows}/${status.height} Zeilen · VIS-Offset ${status.offsetHz} Hz · Audio-Lücken ${state.gapLabel}",color=Muted)
            LinearProgressIndicator(progress={status.rows.toFloat()/status.height},modifier=Modifier.fillMaxWidth(),color=Cyan)
            if(status.state==2)Text("Teilbild am Mini; kein vollständiger Download.",color=Muted)
            if(status.complete)Text("Vollständiges Bild verfügbar · Bild laden & speichern.",color=Cyan)
        }
        if(image!=null){
            val bmp=remember(image){Bitmap.createBitmap(image.pixels,320,image.status.height,Bitmap.Config.ARGB_8888).asImageBitmap()}
            Text("Zuletzt geladenes Bild · ${image.status.label}",color=Muted)
            Image(bmp,"Empfangenes SSTV-Bild",modifier=Modifier.fillMaxWidth().heightIn(max=300.dp).aspectRatio(320f/image.status.height),contentScale=ContentScale.Fit,filterQuality=FilterQuality.None)
        }else Text("Noch kein vollständiges Bild geladen.",color=Muted)
    }
}
@Composable
private fun WsprStatusCard(state:Ft8RemoteStatus){
    val w=state.wsprStatus
    Text(w?.label?:"Warte auf WSPR-Slotstatus …",color=Cyan,fontWeight=FontWeight.Bold)
    if(w!=null){
        Text("Letzter Slot: ${w.outcomeLabel} · verworfen ${w.aborted} · Audio-Lücken ${state.gapLabel}",color=Muted)
        if(w.stage==1)LinearProgressIndicator(progress={w.progress.toFloat()/120f},modifier=Modifier.fillMaxWidth(),color=Cyan)
    }
}
@Composable
private fun WsprSpotCard(m:WsprSpot,own:GeoPoint?){
    val station=remember(m.call,m.grid){Ft8StationInfo(m.call,m.grid,countryForFt8Call(m.call))}
    Surface(color=Deep,shape=MaterialTheme.shapes.small,border=androidx.compose.foundation.BorderStroke(1.dp,GridBlue),modifier=Modifier.fillMaxWidth()){
        Column(Modifier.padding(8.dp),verticalArrangement=Arrangement.spacedBy(3.dp)){
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
                Text("${station.flag.ifBlank{"🏴‍☠️"}} ${m.call} · ${station.countryName}",color=Cyan,fontWeight=FontWeight.Bold,fontSize=18.sp)
                Text("${m.dbm} dBm TX",color=Color(0xFF63E88B),fontWeight=FontWeight.Bold)
            }
            Text("${m.grid} · "+(station.km(own)?.let{"≈ $it km"}?:"Entfernung —")+" · "+Instant.ofEpochSecond(m.utc).atOffset(ZoneOffset.UTC).format(DateTimeFormatter.ofPattern("HH:mm:ss"))+" UTC",color=Color.White)
            Text(String.format(Locale.US,"Audio %.1f Hz · Δt %+.2f s · Qualität %.2f · Sync %.2f",m.audioHz,m.dt,m.quality,m.sync),color=Muted,style=MaterialTheme.typography.bodySmall)
        }
    }
}
@Composable
internal fun Ft8DecodedMessages(state:Ft8RemoteStatus,own:GeoPoint?){
    Text(state.label,color=if(state.running)Cyan else Muted,style=MaterialTheme.typography.titleMedium)
    if(state.fax){WefaxImageCard(state);return}
    if(state.sstv){SstvImageCard(state);return}
    if(state.hell){HellRasterCard(state);return}
    if(state.wspr){WsprStatusCard(state);if(state.wsprSpots.isEmpty())Text("Warte auf echte WSPR-Empfangsmeldungen …",color=Muted) else state.wsprSpots.takeLast(4).asReversed().forEach{WsprSpotCard(it,own)};return}
    if(state.streamMode){DecoderStreamCard(state);return}
    if(state.mode=="JS8"){
        Text("Fenster ${state.completed} · Frames ${state.decoded} · Audio-Lücken ${state.gapLabel} · "+(if(state.offline)"Offline" else "UTC"),color=Muted,style=MaterialTheme.typography.bodySmall)
        if(state.textPrepared&&state.textDictionary!=1)Text("Wörterbuch fehlt oder ist nicht verfügbar; Text kann eingeschränkt sein.",color=Muted)
        if(state.textLines.isEmpty())Text("Warte auf echte JS8-Textnachrichten …",color=Muted) else state.textLines.takeLast(4).asReversed().forEach{TextMessageCard(it)}
        return
    }
    Text("Dekodierte Slots ${state.decoded} · abgeschlossen ${state.completed} · Audio-Lücken ${state.gapLabel}",color=Muted,style=MaterialTheme.typography.bodySmall)
    if(state.messages.isEmpty())Text("Warte auf tatsächlich dekodierte ${state.mode}-Nachrichten …",color=Muted)
    else state.messages.takeLast(4).asReversed().forEach{Ft8MessageCard(it,own)}
    Text("Land/Flagge nach Sende-Rufzeichen im erkannten Standardtelegramm; Entfernung aus Locator.",color=Muted,style=MaterialTheme.typography.labelSmall)
}

@Composable
internal fun Ft8Fullscreen(state:Ft8RemoteStatus?,live:GalaxyRadioState?,busy:Boolean,onStop:()->Unit,onClose:()->Unit,log:Ft8LogInfo,logBusy:Boolean,onLog:()->Unit,volume:Int?,volumeReady:Boolean,onVolume:(Int)->Unit,own:GeoPoint?,qth:String,onQth:()->Unit,onFaxCapture:(Boolean)->Unit={},faxHint:String=""){
    Column(Modifier.fillMaxSize().background(Deep).padding(10.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
            Column(Modifier.weight(1f)){
                Text("GALAXY OS · "+(state?.mode?:"FT8"),color=Cyan,style=MaterialTheme.typography.titleLarge)
                Text(state?.let{(if(it.hz>0)GalaxyControlMath.label(it.hz,GalaxyMode.USB)+" kHz · " else "")+it.label}?:"Warte auf echte FT8-Daten",color=if(state?.running==true&&live!=null)Cyan else Muted)
            }
            OutlinedButton(onClick=onStop,enabled=live!=null&&state?.busy==true&&!busy&&state.state!="stopping"){Text("Stopp")}
            OutlinedButton(onClick=onLog,enabled=!logBusy&&(if(state?.fax==true)state.running&&state.wefaxStatus?.available==true&&live!=null else if(state?.sstv==true)state.running&&state.sstvStatus?.complete==true&&live!=null else if(state?.hell==true)(state.hellRaster?.columns?:0)>0 else log.active||(live!=null&&state?.running==true))){Text(if(state?.sstv==true||state?.fax==true)if(logBusy)"Lade Bild …" else "Bild laden & speichern" else if(state?.hell==true)"Raster speichern" else if(log.active)"Log stoppen" else "Log starten")}
            OutlinedButton(onClick=onClose){Text("Zurück")}
        }
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
            Column(Modifier.weight(1f)){DecoderVolumeControl(volume,volumeReady,onVolume,compact=true)}
            if(state?.textMode!=true)OutlinedButton(onClick=onQth){Text("QTH "+qth.ifBlank{"setzen"})}
        }
        if(log.message.isNotBlank())Text(log.message,color=Muted,style=MaterialTheme.typography.labelSmall)
        DecoderReceptionInfo(live,state,compact=true)
        if(live==null&&state?.messages?.isNotEmpty()==true)Text("Keine aktuelle Geräteverbindung · gespeicherter Empfangsverlauf",color=Muted,style=MaterialTheme.typography.labelSmall)
        if(state?.fax==true){
            WefaxCaptureControls(state,busy||logBusy||live==null,onFaxCapture)
            if(faxHint.isNotBlank())Text(faxHint,color=Muted,style=MaterialTheme.typography.labelSmall)
            LazyColumn(Modifier.weight(1f).fillMaxWidth()){item{WefaxImageCard(state)}}
        }else if(state?.sstv==true){
            LazyColumn(Modifier.weight(1f).fillMaxWidth()){item{SstvImageCard(state)}}
        }else if(state?.hell==true){
            LazyColumn(Modifier.weight(1f).fillMaxWidth()){item{HellRasterCard(state)}}
        }else if(state?.wspr==true){
            WsprStatusCard(state)
            LazyColumn(Modifier.weight(1f).fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(5.dp)){
                if(state.wsprSpots.isEmpty())item{Text("Warte auf echte WSPR-Empfangsmeldungen …",color=Muted)}
                items(state.wsprSpots.asReversed(),key={it.key}){WsprSpotCard(it,own)}
            }
            Text("TX-Leistung aus empfangener Meldung · Entfernung ≈ Locator-Mittelpunkt · Qualität ist kein SNR",color=Muted,style=MaterialTheme.typography.labelSmall)
        }else if(state?.streamMode==true){
            LazyColumn(Modifier.weight(1f).fillMaxWidth()){item{DecoderStreamCard(state)}}
        }else if(state?.mode=="JS8"){
            LazyColumn(Modifier.weight(1f).fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(5.dp)){
                if(state.textLines.isEmpty())item{Text("Warte auf echte JS8-Textnachrichten …",color=Muted)}
                items(state.textLines.asReversed(),key={it.sequence}){TextMessageCard(it)}
            }
            Text("Echte ATS-Textnachrichten · keine erfundenen FT8-Messwerte",color=Muted,style=MaterialTheme.typography.labelSmall)
        }else{
            Ft8MessageTable(state?.messages.orEmpty(),own,Modifier.weight(1f))
            Text("Echte ATS-Ergebnisse · ≈ Locator-Feldmittelpunkt · 🏴‍☠️ Land unbekannt",color=Muted,style=MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
internal fun Ft8LogControls(state:Ft8RemoteStatus,log:Ft8LogInfo,busy:Boolean,onLog:()->Unit){
    OutlinedButton(onClick=onLog,enabled=!busy&&(if(state.fax)state.running&&state.wefaxStatus?.available==true else if(state.sstv)state.running&&state.sstvStatus?.complete==true else if(state.hell)(state.hellRaster?.columns?:0)>0 else log.active||state.running),modifier=Modifier.fillMaxWidth()){
        Text(if(state.sstv||state.fax)if(busy)"Bild wird geladen …" else "Bild laden & als PNG speichern · Downloads" else if(state.hell)"Raster als PNG speichern · Downloads" else if(log.active)"● ${state.mode}-Log stoppen" else "${state.mode}-Log starten · Downloads")
    }
    if(log.message.isNotBlank())Text(log.message,color=if(log.active)Cyan else Muted,style=MaterialTheme.typography.labelSmall)
}

@Composable
internal fun DecoderVolumeControl(confirmed:Int?,enabled:Boolean,onVolume:(Int)->Unit,compact:Boolean=false){
    var level by remember{mutableStateOf((confirmed?:0).toFloat())}
    LaunchedEffect(confirmed,enabled){level=(confirmed?:0).toFloat()}
    if(compact){
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
            Text("VOL ${confirmed?.toString()?:"—"} / 63",color=Muted,style=MaterialTheme.typography.labelMedium)
            Slider(value=level,onValueChange={level=it},modifier=Modifier.weight(1f),valueRange=0f..63f,steps=62,enabled=enabled,
                onValueChangeFinished={if(enabled)onVolume(level.toInt().coerceIn(0,63))})
        }
    }else{
        Text("Lautstärke ${confirmed?.toString()?:"—"} / 63",color=Muted)
        Slider(value=level,onValueChange={level=it},modifier=Modifier.fillMaxWidth(),valueRange=0f..63f,steps=62,enabled=enabled,
            onValueChangeFinished={if(enabled)onVolume(level.toInt().coerceIn(0,63))})
    }
}

@Composable
internal fun DecoderReceptionInfo(live:GalaxyRadioState?,state:Ft8RemoteStatus?,compact:Boolean=false){
    val signal=live?.rssi?.takeIf{it>=0}?.let{"$it dBµV"}?:"—"
    val tunerSnr=live?.snr?.takeIf{it>=0}?.let{"$it dB"}?:"—"
    val showFt8=state?.wspr!=true&&state?.textMode!=true&&(state?.running==true||state?.messages?.isNotEmpty()==true)
    val snr=if(showFt8)state?.messages?.lastOrNull()?.let{String.format(Locale.US,"%+.1f dB",it.snr)}?:"—" else tunerSnr
    val snrLabel=if(showFt8)(state?.mode?:"FT8")+" SNR zuletzt" else "Tuner-SNR"
    if(compact){
        Row(Modifier.fillMaxWidth().border(1.dp,GridBlue).padding(horizontal=8.dp,vertical=5.dp),
            horizontalArrangement=Arrangement.SpaceBetween){
            Text("${live?.band?:"—"} · ${live?.mode?.name?:"—"}",color=Cyan,style=MaterialTheme.typography.labelMedium)
            Text("RSSI $signal · $snrLabel $snr",color=Muted,style=MaterialTheme.typography.labelMedium)
            Text(if(state?.fax==true)"Zeilen ${state.wefaxStatus?.rows?:"—"} · Rasterverluste ${state.wefaxStatus?.droppedRows?:"—"}" else (if(state?.sstv==true)"Zeilen ${state.sstvStatus?.rows?:"—"} · " else if(state?.wspr==true)"WSPR ${state.wsprSpots.size} · " else if(state?.streamMode==true||state?.hell==true)"" else "DEC ${state?.decoded?:"—"} · ")+"Audio-Lücken ${state?.gapLabel?:"—"}",color=Muted,style=MaterialTheme.typography.labelMedium)
        }
    }else{
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
            DecoderMetric("BAND / MODUS","${live?.band?:"—"} · ${live?.mode?.name?:"—"}",Modifier.weight(1f))
            DecoderMetric("RSSI",signal,Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
            DecoderMetric(snrLabel,snr,Modifier.weight(1f))
            DecoderMetric(if(state?.fax==true)"RASTERVERLUSTE" else "AUDIO-LÜCKEN",if(state?.fax==true)state.wefaxStatus?.droppedRows?.toString()?:"—" else state?.gapLabel?:"—",Modifier.weight(1f))
        }
        if(state!=null&&!state.streamMode&&!state.wspr&&!state.hell&&!state.fax&&!state.sstv){
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                DecoderMetric("DEKODIERTE SLOTS",state.decoded.toString(),Modifier.weight(1f))
                DecoderMetric("ABGESCHLOSSEN",state.completed.toString(),Modifier.weight(1f))
            }
            Text(if(state.offline)"${state.mode} Offline-Synchronisation" else "${state.mode} UTC-Synchronisation"+(if(state.utcReady==true)" · UTC bereit" else ""),color=Muted,style=MaterialTheme.typography.labelSmall)
        }
    }
}
@Composable
private fun DecoderMetric(label:String,value:String,modifier:Modifier=Modifier){
    Column(modifier.border(1.dp,GridBlue).padding(10.dp),verticalArrangement=Arrangement.spacedBy(3.dp)){
        Text(label,color=Muted,style=MaterialTheme.typography.labelSmall)
        Text(value,color=Cyan,style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold)
    }
}

@Composable
private fun Ft8MessageTable(messages:List<Ft8Line>,own:GeoPoint?,modifier:Modifier=Modifier){
    val rows=messages.asReversed()
    val scroll=rememberLazyListState()
    Column(modifier.fillMaxWidth().border(1.dp,ScreenBlue).padding(5.dp)){
        Row(Modifier.fillMaxWidth().background(Color(0xFF0B2547)).padding(horizontal=6.dp,vertical=5.dp),
            verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
            Text("LAND / CALL",Modifier.weight(1.55f),color=Cyan,style=MaterialTheme.typography.labelMedium)
            Text("TELEGRAMM · LOCATOR",Modifier.weight(2.7f),color=Cyan,style=MaterialTheme.typography.labelMedium)
            Text("SNR",Modifier.weight(.65f),color=Cyan,style=MaterialTheme.typography.labelMedium)
            Text("Hz",Modifier.weight(.65f),color=Cyan,style=MaterialTheme.typography.labelMedium)
            Text("KM",Modifier.weight(.72f),color=Cyan,style=MaterialTheme.typography.labelMedium)
            Text("UTC / Δt",Modifier.weight(.95f),color=Cyan,style=MaterialTheme.typography.labelMedium)
        }
        if(rows.isEmpty())Text("Warte auf tatsächlich dekodierte Nachrichten …",Modifier.padding(10.dp),color=Muted)
        else Box(Modifier.fillMaxWidth().weight(1f)){
            LazyColumn(state=scroll,modifier=Modifier.fillMaxSize().padding(end=7.dp),verticalArrangement=Arrangement.spacedBy(2.dp)){
                items(rows,key={it.key}){m->
                    val station=remember(m.text){decodeFt8Station(m.text)}
                    val km=station.km(own)
                    val utc=if(m.utcValid)runCatching{DateTimeFormatter.ofPattern("HH:mm:ss").withZone(ZoneOffset.UTC).format(Instant.ofEpochSecond(m.utc))}.getOrDefault("—") else "—"
                    Row(Modifier.fillMaxWidth().background(Color(0xFF071525)).padding(horizontal=6.dp,vertical=5.dp),
                        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
                        Row(Modifier.weight(1.55f),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)){
                            Text(station.flag.ifBlank{"🏴‍☠️"},fontSize=23.sp)
                            Column(Modifier.weight(1f)){
                                Text(station.sender?:"—",color=Cyan,fontWeight=FontWeight.Bold,maxLines=1,overflow=TextOverflow.Ellipsis)
                                Text(station.countryName,color=Muted,fontSize=11.sp,maxLines=2,overflow=TextOverflow.Ellipsis)
                            }
                        }
                        Column(Modifier.weight(2.7f)){
                            Text(m.text,color=Color.White,fontWeight=FontWeight.Medium,fontSize=16.sp)
                            Text((station.locator?.let{"$it · "}?:"")+"Score ${m.score} · LDPC ${m.ldpc}",color=Muted,fontSize=11.sp)
                        }
                        Text(String.format(Locale.US,"%+.1f",m.snr),Modifier.weight(.65f),color=Color(0xFF63E88B),fontWeight=FontWeight.Bold,fontSize=14.sp)
                        Text(String.format(Locale.US,"%.0f",m.audioHz),Modifier.weight(.65f),color=Muted,fontSize=13.sp)
                        Text(km?.let{"≈$it"}?:"—",Modifier.weight(.72f),color=if(km!=null)Color(0xFFF9CF65)else Muted,fontWeight=FontWeight.Bold,fontSize=13.sp)
                        Column(Modifier.weight(.95f)){
                            Text(utc,color=Muted,fontSize=12.sp)
                            Text(String.format(Locale.US,"%+.2f s",m.offset),color=Muted,fontSize=11.sp)
                        }
                    }
                }
            }
            Canvas(Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(4.dp)){
                val layout=scroll.layoutInfo
                val visible=layout.visibleItemsInfo.size
                val total=layout.totalItemsCount
                if(total>visible&&visible>0){
                    val h=(size.height*visible.toFloat()/total).coerceIn(minOf(12.dp.toPx(),size.height),size.height)
                    val top=(size.height-h)*scroll.firstVisibleItemIndex.toFloat()/(total-visible).coerceAtLeast(1)
                    drawRoundRect(GridBlue,cornerRadius=CornerRadius(size.width/2))
                    drawRoundRect(ScreenBlue,topLeft=Offset(0f,top.coerceIn(0f,size.height-h)),size=Size(size.width,h),cornerRadius=CornerRadius(size.width/2))
                }
            }
        }
        Text("${rows.size} empfangene Meldungen im aktuellen Verlauf",color=Muted,style=MaterialTheme.typography.labelSmall,modifier=Modifier.padding(5.dp))
    }
}

@Composable
internal fun Ft8QthDialog(qth:String,onSave:(String)->Unit,onClose:()->Unit){
    var draft by remember(qth){mutableStateOf(qth)}
    val valid=normalizeLocator(draft)
    AlertDialog(onDismissRequest=onClose,title={Text("Eigener QTH-Locator")},text={
        Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
            Text("Maidenhead mit 4 oder 6 Zeichen, z. B. JO31 oder JO31AA. Bleibt lokal auf diesem Gerät.",color=Muted)
            OutlinedTextField(value=draft,onValueChange={draft=it.take(6).uppercase(Locale.ROOT)},singleLine=true,
                label={Text("QTH")},isError=draft.isNotBlank()&&valid==null,modifier=Modifier.fillMaxWidth())
            Text("Leer speichern entfernt den eigenen QTH. Ohne QTH keine Kilometerangabe.",color=Muted,style=MaterialTheme.typography.bodySmall)
        }
    },confirmButton={TextButton(onClick={onSave(valid.orEmpty())},enabled=draft.isBlank()||valid!=null){Text("Speichern")}},
        dismissButton={TextButton(onClick=onClose){Text("Abbrechen")}})
}
