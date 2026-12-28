package de.galaxyos.decoder

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

internal data class Ft8LogInfo(val active:Boolean=false,val message:String="")

/** Explicitly enabled local text log. No file permissions or network access.
 * All storage operations are called on the client's IO dispatcher. */
internal class Ft8DownloadLog(context:Context){
    private val app=context.applicationContext
    @Volatile var info=Ft8LogInfo()
        private set
    private var uri:Uri?=null
    private var name=""
    private val seen=LinkedHashSet<String>()
    private var lastStreamText:String?=null
    private var lastPacketSequence:Long?=null

    @Synchronized fun imageNotice(message:String):Ft8LogInfo{info=Ft8LogInfo(false,message);return info}
    @Synchronized fun saveWefax(hz:Long,image:WefaxRemoteImage):Ft8LogInfo{
        if(Build.VERSION.SDK_INT<29)return imageNotice("PNG in Downloads benötigt Android 10 oder neuer.")
        val fileName="Galaxy-OS-WEFAX-${hz}Hz-"+DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss",Locale.ROOT)
            .withZone(ZoneOffset.UTC).format(Instant.now())+"-"+UUID.randomUUID().toString().take(6)+".png"
        val resolver=app.contentResolver;var created:Uri?=null
        try{
            val values=ContentValues().apply{put(MediaStore.MediaColumns.DISPLAY_NAME,fileName);put(MediaStore.MediaColumns.MIME_TYPE,"image/png");put(MediaStore.MediaColumns.RELATIVE_PATH,Environment.DIRECTORY_DOWNLOADS+"/");put(MediaStore.MediaColumns.IS_PENDING,1)}
            val target=resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,values)?:error("Datei nicht erstellt")
            created=target
            val bmp=android.graphics.Bitmap.createBitmap(image.pixels,904,image.status.rows,android.graphics.Bitmap.Config.ARGB_8888)
            try{resolver.openOutputStream(target,"w")?.use{check(bmp.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it))}?:error("Datei nicht geöffnet")}
            finally{bmp.recycle()}
            check(resolver.update(target,ContentValues().apply{put(MediaStore.MediaColumns.IS_PENDING,0)},null,null)>0)
            return imageNotice("Gespeichert: Downloads/$fileName · ${image.status.rows} empfangene Zeilen")
        }catch(_:Exception){created?.let{runCatching{resolver.delete(it,null,null)}};return imageNotice("Wetterfax geladen, PNG konnte nicht gespeichert werden.")}
    }

    @Synchronized fun saveSstv(hz:Long,image:SstvRemoteImage):Ft8LogInfo{
        if(Build.VERSION.SDK_INT<29)return imageNotice("PNG in Downloads benötigt Android 10 oder neuer.")
        val fileName="Galaxy-OS-SSTV-${if(image.status.mode==1)"R36" else "M1"}-${hz}Hz-"+DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss",Locale.ROOT)
            .withZone(ZoneOffset.UTC).format(Instant.now())+"-"+UUID.randomUUID().toString().take(6)+".png"
        val resolver=app.contentResolver;var created:Uri?=null
        try{
            val values=ContentValues().apply{put(MediaStore.MediaColumns.DISPLAY_NAME,fileName);put(MediaStore.MediaColumns.MIME_TYPE,"image/png");put(MediaStore.MediaColumns.RELATIVE_PATH,Environment.DIRECTORY_DOWNLOADS+"/");put(MediaStore.MediaColumns.IS_PENDING,1)}
            val target=resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,values)?:error("Datei nicht erstellt")
            created=target
            val bmp=android.graphics.Bitmap.createBitmap(image.pixels,320,image.status.height,android.graphics.Bitmap.Config.ARGB_8888)
            try{resolver.openOutputStream(target,"w")?.use{check(bmp.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it))}?:error("Datei nicht geöffnet")}
            finally{bmp.recycle()}
            check(resolver.update(target,ContentValues().apply{put(MediaStore.MediaColumns.IS_PENDING,0)},null,null)>0)
            return imageNotice("Gespeichert: Downloads/$fileName")
        }catch(_:Exception){created?.let{runCatching{resolver.delete(it,null,null)}};return imageNotice("Bild empfangen, PNG konnte nicht gespeichert werden.")}
    }

    @Synchronized fun saveHell(state:Ft8RemoteStatus){
        val raster=state.hellRaster?:return
        if(!state.hell||raster.columns==0)return
        if(Build.VERSION.SDK_INT<29){info=Ft8LogInfo(false,"PNG in Downloads benötigt Android 10 oder neuer.");return}
        val fileName="Galaxy-OS-Feld-Hell-${state.hz}Hz-"+DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss",Locale.ROOT)
            .withZone(ZoneOffset.UTC).format(Instant.now())+"-"+UUID.randomUUID().toString().take(6)+".png"
        val resolver=app.contentResolver;var created:Uri?=null
        try{
            val values=ContentValues().apply{put(MediaStore.MediaColumns.DISPLAY_NAME,fileName);put(MediaStore.MediaColumns.MIME_TYPE,"image/png");put(MediaStore.MediaColumns.RELATIVE_PATH,Environment.DIRECTORY_DOWNLOADS+"/");put(MediaStore.MediaColumns.IS_PENDING,1)}
            val target=resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,values)?:error("Datei nicht erstellt")
            created=target
            val bmp=android.graphics.Bitmap.createBitmap(raster.pixels(),144,28,android.graphics.Bitmap.Config.ARGB_8888)
            val scaled=android.graphics.Bitmap.createScaledBitmap(bmp,576,112,false)
            try{resolver.openOutputStream(target,"w")?.use{check(scaled.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it))}?:error("Datei nicht geöffnet")}
            finally{scaled.recycle();bmp.recycle()}
            check(resolver.update(target,ContentValues().apply{put(MediaStore.MediaColumns.IS_PENDING,0)},null,null)>0)
            info=Ft8LogInfo(false,"Gespeichert: Downloads/$fileName")
        }catch(_:Exception){created?.let{runCatching{resolver.delete(it,null,null)}};info=Ft8LogInfo(false,"Raster konnte nicht gespeichert werden.")}
    }

    @Synchronized fun start(state:Ft8RemoteStatus){
        if(info.active||!state.running)return
        if(Build.VERSION.SDK_INT<29){info=Ft8LogInfo(false,"Downloads-Log benötigt Android 10 oder neuer.");return}
        name="Galaxy-OS-${state.mode}-"+DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss",Locale.ROOT)
            .withZone(ZoneOffset.UTC).format(Instant.now())+"-"+UUID.randomUUID().toString().take(6)+".txt"
        val resolver=app.contentResolver
        var created:Uri?=null
        try{
            val values=ContentValues().apply{
                put(MediaStore.MediaColumns.DISPLAY_NAME,name)
                put(MediaStore.MediaColumns.MIME_TYPE,"text/plain")
                put(MediaStore.MediaColumns.RELATIVE_PATH,Environment.DIRECTORY_DOWNLOADS+"/")
                put(MediaStore.MediaColumns.IS_PENDING,1)
            }
            val file=resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,values)?:error("Datei nicht erstellt")
            created=file
            val header=if(state.mode=="NAVTEX")"Galaxy OS · NAVTEX Empfangslog\nEmpfangszeit Handy (UTC) | USB-Dial Hz | SITOR-B Sync | Senderkennung | Typ | Nr. | Nachricht offen | Polarität | Textausschnitt (überlappend, kein vollständiger Zeichenstrom; Audio-Lücken nicht gemessen)\n" else if(state.legacyText)"Galaxy OS · ${state.mode} Textempfang\nEmpfangszeit Handy (UTC) | Hz | Pegel (ADC) | WPM | Baud | Mark Hz | Space Hz | Polarität | Textausschnitt (überlappend, kein vollständiger Zeichenstrom; Audio-Lücken nicht gemessen)\n" else if(state.wspr)"Galaxy OS · WSPR Empfangslog\nEmpfangszeit Handy (UTC) | Slot UTC | Hz | Rufzeichen | Locator | TX dBm (gemeldet) | Audio Hz | DT s | Qualität | Sync | Abweichungen\n" else if(state.aprs)"Galaxy OS · HF APRS Empfangslog\nEmpfangszeit Handy (UTC) | Hz | Ton Hz | Pegel (ADC) | Paketnummer | CRC-Fehler | Lücken | Pakettext (nur beobachtete Pakete)\n" else if(state.streamMode)"Galaxy OS · ${state.mode} Textempfang\nEmpfangszeit Handy (UTC) | Hz | Ton Hz | Pegel (ADC) | FEC-Qualität | Lücken | Überläufe | Textausschnitt (überlappend, kein vollständiger Zeichenstrom)\n" else if(state.mode=="JS8")"Galaxy OS · JS8 Empfangslog\nEmpfangszeit Handy (UTC) | Hz | Variante | Audio Hz | Sequenz | Dekodierter Text\n" else "Galaxy OS · ${state.mode} Empfangslog\nEmpfangszeit Handy (UTC) | ATS UTC (falls bestätigt) | Hz | Engine | SNR dB | Audio Hz | Score | LDPC | Sende-Rufzeichen (Standardformat) | Land (Prefix) | Locator im Telegramm | Meldung\n"
            resolver.openOutputStream(file,"w")?.bufferedWriter(Charsets.UTF_8)?.use{it.write(header)}
                ?:error("Datei nicht geöffnet")
            check(resolver.update(file,ContentValues().apply{put(MediaStore.MediaColumns.IS_PENDING,0)},null,null)>0)
            uri=file;seen.clear();lastStreamText=null;lastPacketSequence=null
            info=Ft8LogInfo(true,"Downloads/$name")
            append(state,state.messages)
            appendText(state,state.textLines)
            appendWspr(state,state.wsprSpots)
            state.stream?.let{appendStream(state,it)}
        }catch(_:Exception){
            created?.let{runCatching{resolver.delete(it,null,null)}}
            uri=null;seen.clear();info=Ft8LogInfo(false,"FT8-Log konnte nicht erstellt werden.")
        }
    }

    @Synchronized fun append(state:Ft8RemoteStatus,lines:List<Ft8Line>){
        val target=uri?:return
        if(!info.active)return
        val fresh=lines.filter{it.key !in seen}.distinctBy{it.key}
        if(fresh.isEmpty())return
        try{
            val received=Instant.now().toString()
            val block=buildString{
                for(m in fresh){
                    val utc=if(m.utcValid)runCatching{Instant.ofEpochSecond(m.utc).toString()}.getOrDefault("unbestätigt") else "unbestätigt"
                    append(received).append(" | ").append(utc).append(" | ").append(state.hz).append(" | ").append(state.engine)
                    append(" | ").append(String.format(Locale.US,"%.1f",m.snr))
                    append(" | ").append(String.format(Locale.US,"%.1f",m.audioHz))
                    val station=decodeFt8Station(m.text)
                    append(" | ").append(m.score).append(" | ").append(m.ldpc).append(" | ").append(station.sender.orEmpty())
                    append(" | ").append(station.country).append(" | ").append(station.locator.orEmpty()).append(" | ").append(m.text).append('\n')
                }
            }
            app.contentResolver.openOutputStream(target,"wa")?.bufferedWriter(Charsets.UTF_8)?.use{it.write(block)}
                ?:error("Datei nicht geöffnet")
            fresh.forEach{seen.add(it.key)}
            // ATS returns only 8 recent rows. Keep a generous bounded dedup window.
            while(seen.size>256)seen.remove(seen.first())
        }catch(_:Exception){
            uri=null;seen.clear();info=Ft8LogInfo(false,"FT8-Log Schreibfehler · Downloads/$name")
        }
    }

    @Synchronized fun appendText(state:Ft8RemoteStatus,lines:List<TextDecodeLine>){
        val target=uri?:return
        if(!info.active||state.mode!="JS8")return
        val fresh=lines.filter{it.key !in seen}.distinctBy{it.key}
        if(fresh.isEmpty())return
        try{
            val received=Instant.now().toString()
            val block=buildString{for(m in fresh){append(received).append(" | ").append(state.hz).append(" | ").append(m.variant).append(" | ").append(m.audioHz).append(" | ").append(m.sequence).append(" | ").append(m.text.replace("\r"," ").replace("\n"," ")).append('\n')}}
            app.contentResolver.openOutputStream(target,"wa")?.bufferedWriter(Charsets.UTF_8)?.use{it.write(block)}?:error("Datei nicht geöffnet")
            fresh.forEach{seen.add(it.key)};while(seen.size>256)seen.remove(seen.first())
        }catch(_:Exception){uri=null;seen.clear();info=Ft8LogInfo(false,"JS8-Log Schreibfehler · Downloads/$name")}
    }
    @Synchronized fun appendWspr(state:Ft8RemoteStatus,spots:List<WsprSpot>){
        val target=uri?:return
        if(!info.active||!state.wspr)return
        val fresh=spots.distinctBy{it.key}.filter{it.key !in seen}
        if(fresh.isEmpty())return
        try{
            val block=buildString{for(m in fresh){append(Instant.now()).append(" | ").append(Instant.ofEpochSecond(m.utc)).append(" | ").append(state.hz).append(" | ").append(m.call).append(" | ").append(m.grid).append(" | ").append(m.dbm).append(" | ").append(m.audioHz).append(" | ").append(m.dt).append(" | ").append(m.quality).append(" | ").append(m.sync).append(" | ").append(m.disagreements).append('\n')}}
            app.contentResolver.openOutputStream(target,"wa")?.bufferedWriter(Charsets.UTF_8)?.use{it.write(block)}?:error("Datei nicht geöffnet")
            fresh.forEach{seen.add(it.key)};while(seen.size>256)seen.remove(seen.first())
        }catch(_:Exception){uri=null;seen.clear();info=Ft8LogInfo(false,"WSPR-Log Schreibfehler · Downloads/$name")}
    }
    @Synchronized fun appendStream(state:Ft8RemoteStatus,stream:DecoderTextStream){
        val target=uri?:return
        if(!info.active||!state.streamMode||stream.text.isBlank()||(if(state.aprs)stream.packetSequence==null||stream.packetSequence==0L||stream.packetSequence==lastPacketSequence else lastStreamText==stream.text))return
        try{
            val text=stream.text.replace("\r"," ").replace("\n"," ")
            val line=if(state.mode=="NAVTEX")"${Instant.now()} | ${state.hz} | ${stream.navSynced?:""} | ${stream.navStation?:""} | ${stream.navType?:""} | ${stream.navSerial?:""} | ${stream.navOpen?:""} | ${stream.polarity?:""} | $text\n" else if(state.legacyText)"${Instant.now()} | ${state.hz} | ${stream.level?:""} | ${stream.wpm?:""} | ${stream.baud?:""} | ${stream.markHz?:""} | ${stream.spaceHz?:""} | ${stream.polarity?:""} | $text\n" else if(state.aprs)"${Instant.now()} | ${state.hz} | ${stream.toneHz} | ${stream.level?:""} | ${stream.packetSequence} | ${stream.crcErrors?:""} | ${state.dropped} | $text\n" else "${Instant.now()} | ${state.hz} | ${stream.toneHz} | ${stream.level?:""} | ${stream.quality?:""} | ${state.dropped} | ${stream.overflows?:""} | $text\n"
            app.contentResolver.openOutputStream(target,"wa")?.bufferedWriter(Charsets.UTF_8)?.use{it.write(line)}?:error("Datei nicht geöffnet")
            lastStreamText=stream.text;lastPacketSequence=stream.packetSequence
        }catch(_:Exception){uri=null;seen.clear();lastStreamText=null;lastPacketSequence=null;info=Ft8LogInfo(false,"Text-Log Schreibfehler · Downloads/$name")}
    }
    @Synchronized fun stop(){
        if(info.active)info=Ft8LogInfo(false,"Gespeichert: Downloads/$name")
        uri=null;seen.clear();lastStreamText=null;lastPacketSequence=null
    }
}
