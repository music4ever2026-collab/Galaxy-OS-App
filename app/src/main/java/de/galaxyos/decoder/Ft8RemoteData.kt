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
internal data class Ft8RemoteStatus(val state:String,val reason:String,val engine:String,val hz:Long,
    val offline:Boolean,val completed:Long,val decoded:Long,val dropped:Long,val messages:List<Ft8Line>){
    init{
        require(state in listOf("idle","queued","active","failed","stopping"))
        require(engine=="original"||engine=="fft")
        require(hz==0L||hz in 1_800_000L..30_000_000L)
        require(completed in 0L..4_294_967_295L&&decoded in 0L..4_294_967_295L&&dropped in 0L..4_294_967_295L)
        require(messages.size<=64)
    }
    val running get()=state=="active"
    val busy get()=state=="queued"||state=="active"||state=="stopping"
    val label get()=when(state){
        "active"->"● FT8 LIVE · "+if(engine=="fft")"FFT" else "Original"
        "queued"->"FT8-Start angefordert …"
        "stopping"->"FT8-Stopp angefordert …"
        "failed"->when(reason){
            "utc_required"->"UTC am ATS Mini noch nicht synchronisiert."
            "receiver_busy"->"Empfänger am ATS Mini beschäftigt."
            "resources_timeout"->"Ressourcen konnten nicht rechtzeitig freigegeben werden."
            "preset_not_confirmed"->"Gewählte FT8-Frequenz nicht bestätigt."
            "decoder_start_failed"->"ATS Mini meldet fehlgeschlagenen FT8-Start."
            "decoder_ended"->"FT8 am ATS Mini beendet."
            else->"FT8-Sitzung nicht bestätigt."
        }
        else->"FT8 bereit"
    }
    companion object{
        fun queued(hz:Long,engine:String)=Ft8RemoteStatus("queued","",engine,hz,false,0,0,0,emptyList())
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
/** Exact Amberwave ATS RGB565 contrast palette, converted for Android. */
internal fun ft8Color(v:Int):Int{
    val n=v.coerceIn(0,255)
    val color=when{
        n>=224->0xffff
        n>=192->0xf800 or (0x07e0 and ((n-192) shl 3))
        n<48->(n shr 2) and 0x1f
        n<112->{val x=n-48;((x shr 1) shl 11) or ((x shr 1) shl 5) or 0x001f}
        else->0xf800 or (((n-112) shr 1) shl 5)
    }
    val red=((color shr 11) and 31)*255/31
    val green=((color shr 5) and 63)*255/63
    val blue=(color and 31)*255/31
    return (0xff shl 24) or (red shl 16) or (green shl 8) or blue
}
