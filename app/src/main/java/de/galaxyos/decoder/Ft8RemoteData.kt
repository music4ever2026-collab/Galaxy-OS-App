package de.galaxyos.decoder

import java.util.Base64
import java.util.Locale

/** Published ATS Mini message, not a local signal estimate. */
internal data class Ft8Line(val text:String,val call:String,val country:String,
    val snr:Double,val audioHz:Double,val score:Int,val ldpc:Int,val slotId:String,
    val utc:Long,val utcValid:Boolean,val offset:Double){
    init{
        require(text.isNotBlank()&&text.length<=96&&text.none{it.isISOControl()})
        require(call.length<=15&&call.none{it.isISOControl()})
        require(country.isEmpty()||country.matches(Regex("[A-Z]{2}")))
        require(snr.isFinite()&&audioHz.isFinite()&&offset.isFinite()&&audioHz in 0.0..2000.0)
        require(score in 0..65535&&slotId.matches(Regex("[0-9]{1,20}"))&&utc>=0L)
    }
    val key get()="$slotId:$text:$audioHz"
    val countryName:String get()=if(country.isBlank())"Unbekannt" else
        Locale.Builder().setRegion(country).build().getDisplayCountry(Locale.GERMAN).ifBlank{country}
    val flag:String get()=if(country.length!=2)"" else country.map{
        String(Character.toChars(0x1F1E6+(it-'A')))
    }.joinToString("")
}
internal data class TextDecodeLine(val sequence:Long,val text:String,val audioHz:Int,val variant:String){
    init{require(sequence in 1L..4_294_967_295L&&text.isNotBlank()&&text.length<=255&&text.none{it.isISOControl()&&it!='\n'&&it!='\r'&&it!='\t'}&&audioHz in 0..4000&&variant in setOf("NORMAL","SLOW","FAST","TURBO","ULTRA","AUTO"))}
    val key get()="js8:$sequence"
}
internal fun mergeTextMessages(old:List<TextDecodeLine>,recent:List<TextDecodeLine>):List<TextDecodeLine> = (old+recent).distinctBy{it.sequence}.takeLast(64)
internal val pskModes=setOf("PSK31","PSK63","PSK125")
internal val oliviaModes=setOf("OLIVIA","CONTESTIA")
internal val navtexDialHz=setOf(489_000L,517_000L,4_209_000L)
internal val sstvModes=setOf("SSTV","SSTV_M1")
internal val sstvDialHz=setOf(3_735_000L,3_845_000L,7_165_000L,7_171_000L,14_230_000L,21_340_000L,28_680_000L)
internal val wefaxDialHz=setOf(3620600L,4197850L,5855600L,7393100L,7431600L,7793100L,7878100L,8410600L,8680100L,9163100L,9980600L,11028100L,12627350L,12784100L,13918100L,13986600L)
internal fun validRemoteDecoderHz(hz:Long,mode:String)=when(mode){"NAVTEX"->hz in navtexDialHz;"WEFAX"->hz in wefaxDialHz;in sstvModes->hz in sstvDialHz;else->hz in 1_800_000L..30_000_000L}
internal val legacyTextModes=setOf("CW","RTTY","NAVTEX")
internal val streamModes=pskModes+oliviaModes+legacyTextModes+setOf("HFAPRS")
internal val remoteDecoderModes=setOf("FT8","FT4","JS8","WSPR","FELDHELL","WEFAX")+streamModes+sstvModes
internal data class WefaxRemoteStatus(val state:Int,val revision:Long,val first:Long,val end:Long,val imageStart:Long,val droppedRows:Long,val ppm:Int,val measured:Int,val hasMeasured:Boolean,val offsetHz:Int){
    val rows get()=(end-first).toInt()
    val available get()=state==0&&rows>0
    val truncated get()=first>imageStart
    val label get()=when(state){0->if(rows>0)"Bild beendet · $rows Zeilen verfügbar" else "Warte auf Startton";1->"Startton";2->"Phasensynchronisation";else->"Bildempfang · $rows Zeilen"}
    init{require(state in 0..3&&revision in 0L..4_294_967_295L&&imageStart in 0L..first&&first in 0L..end&&end in 0L..4_294_967_295L&&end-first<=1200&&droppedRows in 0L..4_294_967_295L&&ppm in -5000..5000&&measured in -5000..5000&&offsetHz in -32768..32767)}
}
internal class WefaxRemoteImage(val status:WefaxRemoteStatus,val pixels:IntArray){
    init{require(status.available&&pixels.size==904*status.rows)}
}
internal fun decodeWefaxRows(hex:String,count:Int):IntArray{
    require(count in 1..8&&hex.length==904*2*count&&hex.all{it in '0'..'9'||it in 'a'..'f'})
    return IntArray(904*count){i->val grey=hex.substring(i*2,i*2+2).toInt(16);0xff000000.toInt() or (grey shl 16) or (grey shl 8) or grey}
}
internal data class SstvRemoteStatus(val state:Int,val mode:Int,val rows:Int,val generation:Long,val offsetHz:Int,val paused:Boolean){
    val height get()=if(mode==1)240 else 256
    val label get()=if(mode==1)"Robot36" else "Martin M1"
    val complete get()=state==3&&rows==height&&generation>0
    init{require(state in 0..3&&mode in 0..1&&rows in 0..height&&generation in 0L..4_294_967_295L&&offsetHz in -32768..32767)}
}
internal class SstvRemoteImage(val status:SstvRemoteStatus,val pixels:IntArray){
    init{require(status.complete&&pixels.size==320*status.height)}
}
internal fun decodeSstvRows(hex:String,count:Int):IntArray{
    require(count in 1..4&&hex.length==320*4*count&&hex.all{it in '0'..'9'||it in 'a'..'f'})
    return IntArray(320*count){i->
        val v=hex.substring(i*4,i*4+4).toInt(16)
        val r=(v shr 11) and 31;val g=(v shr 5) and 63;val b=v and 31
        0xff000000.toInt() or (((r shl 3) or (r shr 2)) shl 16) or (((g shl 2) or (g shr 4)) shl 8) or ((b shl 3) or (b shr 2))
    }
}
/** Exactly the Mini's bounded printer columns, no OCR or spectrum. */
internal data class HellRaster(val columns:Int,val rows:Int,val centerHz:Int,val level:Int,val activity:Boolean,val paused:Boolean,val hex:String){
    init{require(columns in 0..144&&rows==14&&centerHz in 400..1700&&level in 0..255&&hex.length==columns*30&&hex.all{it in '0'..'9'||it in 'a'..'f'})
        for(i in 0 until columns)require(hex.substring(i*30,i*30+2) in setOf("00","01"))
    }
    fun pixels():IntArray{
        val out=IntArray(144*28){0xff000000.toInt()}
        for(i in 0 until columns){
            val x=144-columns+i;val base=i*30
            val gap=hex.substring(base,base+2)=="01"
            for(row in 0 until 14){
                val ink=hex.substring(base+2+row*2,base+4+row*2).toInt(16)
                val color=if(gap)0xffffd740.toInt() else 0xff000000.toInt() or (ink shl 16) or (ink shl 8) or ink
                val y=13-row
                out[y*144+x]=color;out[(y+14)*144+x]=color
            }
        }
        return out
    }
}
internal data class DecoderTextStream(val text:String,val toneHz:Int?,val level:Int?,val locked:Boolean,val errorHz:Double?,val quality:Double?=null,val overflows:Long?=null,val packetSequence:Long?=null,val crcErrors:Long?=null,val wpm:Int?=null,val baud:Double?=null,val markHz:Double?=null,val spaceHz:Double?=null,val polarity:Int?=null,val navSynced:Boolean?=null,val navStation:String?=null,val navType:String?=null,val navSerial:Int?=null,val navOpen:Boolean?=null){
    init{require(text.length<=(if(baud!=null||navSynced!=null)512 else if(packetSequence!=null)416 else 384)&&(toneHz==null||toneHz in 300..2000)&&(level==null||level in 0..65535)&&(errorHz==null||errorHz.isFinite())&&(quality==null||quality.isFinite())&&(overflows==null||overflows in 0L..4_294_967_295L)&&(packetSequence==null||packetSequence in 0L..4_294_967_295L)&&(crcErrors==null||crcErrors in 0L..4_294_967_295L)&&(wpm==null||wpm in 0..1000)&&(baud==null||baud.isFinite()&&baud in 40.0..55.0)&&(markHz==null||markHz.isFinite()&&markHz in 0.0..3000.0)&&(spaceHz==null||spaceHz.isFinite()&&spaceHz in 0.0..3000.0)&&(polarity==null||polarity in 0..1)&&(navStation==null||navStation.matches(Regex("[A-Z-]")))&&(navType==null||navType.matches(Regex("[A-Z-]")))&&(navSerial==null||navSerial in 0..99))}
}
internal data class WsprSpot(val call:String,val grid:String,val utc:Long,val dbm:Int,val quality:Double,val audioHz:Double,val dt:Double,val sync:Double,val disagreements:Int){
    init{require(call.matches(Regex("[A-Z0-9]{2,6}"))&&normalizeLocator(grid)==grid&&grid.length==4&&utc in 1_700_000_000L..4_102_444_800L&&dbm in 0..60&&dbm%10 in setOf(0,3,7)&&quality.isFinite()&&audioHz.isFinite()&&audioHz in 0.0..3000.0&&dt.isFinite()&&sync.isFinite()&&disagreements in 0..255)}
    val key get()="wspr:$utc:$call:$grid:$audioHz"
}
internal data class WsprRemoteStatus(val stage:Int,val outcome:Int,val slotUtc:Long,val countdown:Long,val progress:Long,val work:Long,val aborted:Long){
    init{require(stage in 0..4&&outcome in 0..4&&slotUtc in 0L..4_102_444_800L&&countdown in 0..122L&&progress in 0..120L&&work in 0..4_294_967_295L&&aborted in 0..4_294_967_295L)}
    val label get()=when(stage){0->"Nächster Slot in $countdown s";1->"Empfang $progress / 120 s";2->"Analysiert ($work)";3->"Pausiert";else->"UTC ungültig"}
    val outcomeLabel get()=when(outcome){1->"Dekodiert";2->"Kein Ergebnis";3->"Slot wegen Audio-Lücke verworfen";4->"UTC geändert – Slot verworfen";else->"—"}
}
internal fun mergeWsprSpots(old:List<WsprSpot>,recent:List<WsprSpot>)=(old+recent).distinctBy{it.key}.takeLast(64)
internal data class Ft8RemoteStatus(val state:String,val reason:String,val engine:String,val hz:Long,
    val offline:Boolean,val completed:Long,val decoded:Long,val dropped:Long,val messages:List<Ft8Line>,
    val mode:String="FT8",val utcReady:Boolean?=null,val textLines:List<TextDecodeLine> = emptyList(),
    val textReceiving:Boolean=false,val textDecoding:Boolean=false,val textPrepared:Boolean=false,val textDictionary:Int=0,val stream:DecoderTextStream?=null,val wsprStatus:WsprRemoteStatus?=null,val wsprSpots:List<WsprSpot> = emptyList(),val gapsAvailable:Boolean=true,val hellRaster:HellRaster?=null,val sstvStatus:SstvRemoteStatus?=null,val sstvImage:SstvRemoteImage?=null,val wefaxStatus:WefaxRemoteStatus?=null,val wefaxImage:WefaxRemoteImage?=null){
    init{
        require(state in listOf("idle","queued","active","failed","stopping"))
        require(engine=="original"||engine=="fft")
        require(mode in remoteDecoderModes&&(mode !in setOf("FT4","WSPR")||engine=="original"&&!offline)&&(mode=="FT8"||engine=="original"))
        require(hz==0L||validRemoteDecoderHz(hz,mode))
        require(completed in 0L..4_294_967_295L&&decoded in 0L..4_294_967_295L&&dropped in 0L..4_294_967_295L)
        require(messages.size<=64&&textLines.size<=64&&wsprSpots.size<=64&&textDictionary in 0..6)
    }
    val fax get()=mode=="WEFAX"
    val sstv get()=mode in sstvModes
    val hell get()=mode=="FELDHELL"
    val psk get()=mode in pskModes
    val legacyText get()=mode in legacyTextModes
    val gapLabel get()=if(gapsAvailable&&!legacyText)dropped.toString()else "—"
    val wspr get()=mode=="WSPR"
    val aprs get()=mode=="HFAPRS"
    val streamMode get()=mode in streamModes
    val textMode get()=streamMode||mode=="JS8"||hell||sstv||fax
    val running get()=state=="active"
    val busy get()=state=="queued"||state=="active"||state=="stopping"
    val label get()=when(state){
        "active"->if(fax)wefaxStatus?.let{"WEFAX · ${it.label}"}?:"WEFAX · Empfänger startet …" else if(sstv){sstvStatus?.let{st->when(st.state){1->"SSTV · ${st.label} · Empfang ${st.rows}/${st.height}";2->"SSTV · Teilbild (${st.rows}/${st.height})";3->"SSTV · ${st.label} · vollständiges Bild";else->"SSTV · warte auf VIS"}}?:"SSTV · Empfänger startet …"} else if(hell){when{hellRaster==null->"Feld-Hell · Empfänger startet …";hellRaster.paused->"Feld-Hell · pausiert";hellRaster.activity->"● Feld-Hell LIVE · Signal erkannt";else->"● Feld-Hell LIVE · warte auf Signal"}} else if(wspr)wsprStatus?.let{"● WSPR LIVE · ${it.label}"}?:"WSPR · Empfänger startet …" else if(streamMode){if(stream==null)"$mode · Empfänger startet …" else if(stream.locked)"● $mode LIVE · Signal erkannt" else "● $mode LIVE · warte auf Signal"} else if(mode=="JS8")when{!textPrepared->"JS8 · Wörterbuch/Empfänger vorbereiten …";textDecoding->"● JS8 LIVE · Dekodiert";textReceiving->"● JS8 LIVE · NORMAL";else->"JS8 · Empfang startet …"} else "● $mode LIVE · "+if(engine=="fft")"FFT" else "Original"
        "queued"->"$mode-Start angefordert …"
        "stopping"->"$mode-Stopp angefordert …"
        "failed"->when(reason){
            "utc_required"->"UTC fehlt: Handy-Autozeit aktivieren oder Mini kurz mit WLAN/Internet synchronisieren."
            "receiver_busy"->"Empfänger am ATS Mini beschäftigt."
            "resources_timeout"->"Ressourcen konnten nicht rechtzeitig freigegeben werden."
            "preset_not_confirmed"->"Gewählte $mode-Frequenz nicht bestätigt."
            "decoder_start_failed"->"ATS Mini meldet fehlgeschlagenen $mode-Start."
            "decoder_ended"->"$mode am ATS Mini beendet."
            "connection_lost"->"Verbindung getrennt · letzte Empfangsdaten"
            "session_lost"->"$mode-Sitzung nicht mehr bestätigt"
            else->"$mode-Sitzung nicht bestätigt."
        }
        else->"$mode bereit"
    }
    companion object{
        fun queued(hz:Long,engine:String,mode:String="FT8")=Ft8RemoteStatus("queued","",engine,hz,false,0,0,0,emptyList(),mode)
    }
}
internal fun mergeFt8Messages(old:List<Ft8Line>,recent:List<Ft8Line>):List<Ft8Line> =
    (old+recent).distinctBy{it.key}.takeLast(64)

internal data class Ft8Waterfall(val hz:Long,val rows:Int,val bins:Int,val data:ByteArray){
    init{require(hz in 1_800_000L..30_000_000L&&rows in 1..96&&bins==160&&data.size==rows*bins)}
    companion object{
        fun decode(hz:Long,rows:Int,bins:Int,base64:String):Ft8Waterfall{
            require(rows in 1..96&&bins==160&&base64.length<=20480)
            return Ft8Waterfall(hz,rows,bins,Base64.getDecoder().decode(base64))
        }
    }
}
/** Contrast only for display. Underlying ATS magnitudes remain unchanged. */
internal fun ft8Color(v:Int,floor:Int=0):Int{
    val low=floor.coerceIn(0,240)
    // The usual weak-noise floor stays dark. Signals 40+ magnitude
    // levels above the floor progress to yellow/white.
    return waterfallColor(((v-low)*255/48).coerceIn(0,255))
}
internal fun ft8NoiseFloor(data:ByteArray):Int{
    val counts=IntArray(256)
    data.forEach{counts[it.toInt() and 255]++}
    val goal=(data.size*2/5).coerceAtLeast(1)
    var count=0
    for(i in counts.indices){count+=counts[i];if(count>=goal)return (i+3).coerceAtMost(240)}
    return 0
}
/** Chronological snapshots from the ATS contain genuine rows only. Preserve
 * the longest exact overlap. A slot restart has no shared prefix/suffix;
 * append received new rows and mark the discontinuity, not a guessed loss. */
internal data class Ft8DisplayHistory(val snapshot:Ft8Waterfall,val rows:List<ByteArray?>,val sequence:Long){
    companion object{
        const val capacity=96
        fun from(wf:Ft8Waterfall):Ft8DisplayHistory = Ft8DisplayHistory(wf,List(wf.rows){i->wf.data.copyOfRange(i*wf.bins,(i+1)*wf.bins)},wf.rows.toLong())
    }
    fun append(next:Ft8Waterfall):Ft8DisplayHistory{
        if(next.hz!=snapshot.hz||next.bins!=snapshot.bins)return from(next)
        if(next.rows==snapshot.rows&&next.data.contentEquals(snapshot.data))return this
        val before=snapshot.data
        val after=next.data
        val stride=next.bins
        val overlap=(minOf(snapshot.rows,next.rows) downTo 1).firstOrNull{n->
            val start=before.size-n*stride
            (0 until n*stride).all{i->before[start+i]==after[i]}
        }?:0
        val newRows=(overlap until next.rows).map{i->after.copyOfRange(i*stride,(i+1)*stride)}
        val added=if(overlap==0)listOf<ByteArray?>(null)+newRows else newRows
        return Ft8DisplayHistory(next,(rows+added).takeLast(capacity),sequence+added.size)
    }
}

/** Phone and Mini timestamps bound by a local round trip; never claim NTP accuracy. */
internal fun phoneUtcProbeValid(startWall:Long,endWall:Long,elapsed:Long):Boolean =
    startWall in 1_700_000_000_000L until 4_102_444_800_000L&&elapsed in 0L..350L&&kotlin.math.abs((endWall-startWall)-elapsed)<=100L
internal fun remoteUtcClose(startWall:Long,endWall:Long,elapsed:Long,mini:Long):Boolean =
    phoneUtcProbeValid(startWall,endWall,elapsed)&&mini>0&&kotlin.math.abs(mini-(startWall+(endWall-startWall)/2))<=500L
