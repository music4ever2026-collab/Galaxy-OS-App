package de.galaxyos.decoder

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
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
    Text("FT8-Decoder am ATS Mini",color=Cyan,fontWeight=FontWeight.Bold)
    if(!supported){Text("Für FT8-Fernstart wird Galaxy OS Dev #233 benötigt.",color=Muted);return}
    val command=preset?.radioTune()
    val tuned=command!=null&&live?.hz==command.hz&&live?.mode==command.mode&&preset?.mode=="FT8"
    val active=state?.busy==true
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
        FilterChip(selected=engine=="original",onClick={onEngine("original")},enabled=!active&&!busy,label={Text("FT8 Original")})
        FilterChip(selected=engine=="fft",onClick={onEngine("fft")},enabled=!active&&!busy,label={Text("FT8 FFT")})
    }
    if(state!=null)Text(state.label,color=if(state.running)Cyan else Muted)
    if(active)Button(onClick={onAction(preset,engine,true)},enabled=!busy&&state?.state!="stopping",modifier=Modifier.fillMaxWidth()){Text("FT8 stoppen")}
    else Button(onClick={onAction(preset,engine,false)},enabled=appViewActive&&tuned&&!busy,modifier=Modifier.fillMaxWidth()){Text("FT8 starten")}
    if(!active&&!tuned)Text("Zuerst gewählte FT8-Frequenz und USB am ATS Mini bestätigen lassen.",color=Muted,style=MaterialTheme.typography.bodySmall)
    if(hint.isNotBlank())Text(hint,color=Cyan,style=MaterialTheme.typography.bodySmall)
    Text("Der Mini nutzt unverändert seine vorhandene FT8-Routine und seine Offline-/UTC-Einstellung.",color=Muted,style=MaterialTheme.typography.bodySmall)
}

@Composable
internal fun Ft8DecoderWaterfall(wf:Ft8Waterfall?,height:Int=210){
    if(wf==null){
        EmptySignalPlot("Warte auf echten FT8-Waterfall",height)
    }else{
        val palette=remember{IntArray(256){ft8Color(it)}}
        val image=remember(wf){
            Bitmap.createBitmap(IntArray(wf.data.size){palette[wf.data[it].toInt() and 255]},
                wf.bins,wf.rows,Bitmap.Config.ARGB_8888).asImageBitmap()
        }
        Image(image,contentDescription="Originale FT8 FFT-Messzeilen vom ATS Mini",
            modifier=Modifier.fillMaxWidth().height(height.dp).border(1.dp,ScreenBlue),contentScale=ContentScale.FillBounds)
    }
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
        listOf("250","500","1000","1500","1750 Hz").forEach{Text(it,color=Muted,style=MaterialTheme.typography.labelSmall)}
    }
    Text("FT8 Decoder-Spektrum · echte ATS-Magnituden",color=Muted,style=MaterialTheme.typography.labelSmall)
}

@Composable
private fun Ft8MessageCard(m:Ft8Line){
    Surface(color=Deep,shape=MaterialTheme.shapes.small,
        border=androidx.compose.foundation.BorderStroke(1.dp,GridBlue),modifier=Modifier.fillMaxWidth()){
        Column(Modifier.padding(10.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                Text(m.flag.ifBlank{"🌐"},fontSize=34.sp)
                Column(Modifier.weight(1f)){
                    Text(m.call.ifBlank{"—"},color=Cyan,fontWeight=FontWeight.Bold,fontSize=20.sp)
                    Text(m.countryName,color=Muted,style=MaterialTheme.typography.bodySmall)
                }
                Text(String.format(Locale.US,"%+.1f dB",m.snr),color=Color(0xFF63E88B),fontWeight=FontWeight.Bold)
            }
            Text(m.text,fontSize=19.sp,fontWeight=FontWeight.Medium,color=Color.White)
            val utc=if(m.utcValid)runCatching{DateTimeFormatter.ofPattern("HH:mm:ss").withZone(ZoneOffset.UTC).format(Instant.ofEpochSecond(m.utc))+" UTC"}.getOrDefault("UTC —")
                    else "UTC nicht bestätigt"
            Text("$utc · "+String.format(Locale.US,"%.1f Hz",m.audioHz)+" · Score ${m.score} · LDPC ${m.ldpc}",color=Muted,style=MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
internal fun Ft8DecodedMessages(state:Ft8RemoteStatus){
    Text(state.label,color=if(state.running)Cyan else Muted,style=MaterialTheme.typography.titleMedium)
    Text("Dekodierte Slots ${state.decoded} · abgeschlossen ${state.completed} · Audio-Lücken ${state.dropped}",color=Muted,style=MaterialTheme.typography.bodySmall)
    if(state.messages.isEmpty())Text("Warte auf tatsächlich dekodierte FT8-Nachrichten …",color=Muted)
    else state.messages.takeLast(16).asReversed().forEach{Ft8MessageCard(it)}
    Text("Land/Flagge: vorhandene ATS-Rufzeichen-Zuordnung (Prefix, kein genauer Standort).",color=Muted,style=MaterialTheme.typography.labelSmall)
}

@Composable
internal fun Ft8Fullscreen(state:Ft8RemoteStatus?,wf:Ft8Waterfall?,busy:Boolean,onStop:()->Unit,onClose:()->Unit){
    val h=(LocalConfiguration.current.screenHeightDp*.33f).toInt().coerceIn(90,240)
    Column(Modifier.fillMaxSize().background(Deep).padding(10.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
            Column(Modifier.weight(1f)){
                Text("GALAXY OS · FT8",color=Cyan,style=MaterialTheme.typography.titleLarge)
                Text(state?.let{(if(it.hz>0)GalaxyControlMath.label(it.hz,GalaxyMode.USB)+" kHz · " else "")+it.label}?:"Warte auf echte FT8-Daten",color=Muted)
            }
            OutlinedButton(onClick=onStop,enabled=state?.busy==true&&!busy&&state.state!="stopping"){Text("Stopp")}
            OutlinedButton(onClick=onClose){Text("Zurück")}
        }
        Ft8DecoderWaterfall(wf,h)
        LazyColumn(Modifier.fillMaxWidth().weight(1f),verticalArrangement=Arrangement.spacedBy(6.dp)){
            if(state==null||state.messages.isEmpty())item{Text("Noch keine dekodierten Nachrichten.",color=Muted)}
            else items(state.messages.asReversed(),key={it.key}){Ft8MessageCard(it)}
        }
        Text("Echte ATS-Ergebnisse · Länder nach Rufzeichen-Präfix",color=Muted,style=MaterialTheme.typography.labelSmall)
    }
}
