package de.galaxyos.decoder

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.os.SystemClock
import android.util.Base64
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Proxy
import java.net.Socket
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume

internal open class GalaxyLocalError(message:String):Exception(message)
internal class GalaxyLoginRequired:GalaxyLocalError("Galaxy OS verlangt die Web-Anmeldung. Zugangsdaten prüfen.")
private data class GalaxyRoute(val network:Network?,val local:InetAddress?)

private fun sameGalaxySubnet(a:ByteArray,b:ByteArray,prefix:Int):Boolean{
    if(a.size!=4||b.size!=4||prefix !in 1..32||a.contentEquals(b))return false
    for(i in 0 until prefix){
        val mask=1 shl(7-i%8)
        if((a[i/8].toInt() and mask)!=(b[i/8].toInt() and mask))return false
    }
    return true
}
private fun galaxyRoute(context:Context,ip:String):GalaxyRoute?{
    if(privateGalaxyIp(ip)!=ip)return null
    val target=InetAddress.getByName(ip)
    val cm=context.getSystemService(ConnectivityManager::class.java)?:return null
    cm.allNetworks.forEach{network->
        val caps=cm.getNetworkCapabilities(network)
        if(caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)==true||
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)==true){
            val link=cm.getLinkProperties(network)?.linkAddresses?.firstOrNull{sameGalaxySubnet(it.address.address,target.address,it.prefixLength)}
            if(link!=null)return GalaxyRoute(network,link.address)
        }
    }
    // A Samsung hotspot is generally not represented by a client WIFI Network.
    // Bind only a matching local LAN adapter, never a mobile-data or VPN interface.
    val interfaces=NetworkInterface.getNetworkInterfaces()?:return null
    for(iface in java.util.Collections.list(interfaces)){
        val name=iface.name.lowercase(Locale.ROOT)
        if(!iface.isUp||iface.isLoopback||!(name.startsWith("wlan")||name.startsWith("swlan")||name.startsWith("ap")||
                name.startsWith("softap")||name.startsWith("eth")||name.startsWith("rndis")||name.startsWith("wifi")))continue
        val link=iface.interfaceAddresses.firstOrNull{sameGalaxySubnet(it.address.address,target.address,it.networkPrefixLength.toInt())}
        if(link!=null)return GalaxyRoute(null,link.address)
    }
    return null
}

@Suppress("DEPRECATION")
internal suspend fun discoverGalaxy(context:Context):String?=withTimeoutOrNull(8_000){
    suspendCancellableCoroutine{continuation->
        val manager=context.getSystemService(NsdManager::class.java)
        if(manager==null){continuation.resume(null);return@suspendCancellableCoroutine}
        val wifi=context.applicationContext.getSystemService(WifiManager::class.java)
        val lock=runCatching{wifi?.createMulticastLock("GalaxyOS:Local")?.apply{setReferenceCounted(false);acquire()}}.getOrNull()
        val finished=AtomicBoolean(false);val resolving=AtomicBoolean(false)
        lateinit var listener:NsdManager.DiscoveryListener
        fun close(){
            runCatching{manager.stopServiceDiscovery(listener)}
            runCatching{if(lock?.isHeld==true)lock.release()}
        }
        fun complete(ip:String?){
            if(finished.compareAndSet(false,true)){
                close()
                if(continuation.isActive)continuation.resume(ip)
            }
        }
        listener=object:NsdManager.DiscoveryListener{
            override fun onDiscoveryStarted(type:String){}
            override fun onDiscoveryStopped(type:String){}
            override fun onStartDiscoveryFailed(type:String,error:Int){complete(null)}
            override fun onStopDiscoveryFailed(type:String,error:Int){complete(null)}
            override fun onServiceLost(service:NsdServiceInfo){}
            override fun onServiceFound(service:NsdServiceInfo){
                val name=service.serviceName.lowercase(Locale.ROOT)
                // Only the specific HTTP service published by Galaxy OS, not arbitrary devices.
                if(finished.get()||!Regex("galaxy[- ]?os(?: \\([0-9]+\\))?").matches(name)||!resolving.compareAndSet(false,true))return
                runCatching{manager.resolveService(service,object:NsdManager.ResolveListener{
                    override fun onResolveFailed(serviceInfo:NsdServiceInfo,errorCode:Int){resolving.set(false)}
                    override fun onServiceResolved(serviceInfo:NsdServiceInfo){
                        val ip=serviceInfo.host?.hostAddress.orEmpty()
                        if(serviceInfo.port==80&&privateGalaxyIp(ip)==ip&&runCatching{galaxyRoute(context,ip)}.getOrNull()!=null)complete(ip)
                        else resolving.set(false)
                    }
                })}.onFailure{resolving.set(false)}
            }
        }
        continuation.invokeOnCancellation{if(finished.compareAndSet(false,true))close()}
        if(continuation.isActive)runCatching{manager.discoverServices("_http._tcp.",NsdManager.PROTOCOL_DNS_SD,listener)}.onFailure{complete(null)}
    }
}

internal class GalaxyLocalClient(private val context:Context,private val ip:String,private val user:String,private val password:String){
    private val mutex=Mutex()
    private var authenticated=false
    private var verified=false
    @Volatile private var appToken:String?=null
    private val appViewAttempted=AtomicBoolean(false)
    @Volatile var ft8Supported=false
        private set
    @Volatile var ft8Status:Ft8RemoteStatus?=null
        private set
    private val ft8Log=Ft8DownloadLog(context)
    val ft8LogInfo get()=ft8Log.info
    fun finishFt8Log()=ft8Log.stop()
    suspend fun toggleFt8Log(allowed:()->Boolean={true}):Ft8LogInfo{
        if(ft8Status?.fax==true)return loadWefax(allowed)
        if(ft8Status?.sstv==true)return loadSstv(allowed)
        return mutex.withLock{
        withContext(Dispatchers.IO){
            if(ft8Log.info.active)ft8Log.stop()
            else ft8Status?.let{if(it.hell)ft8Log.saveHell(it) else if(it.running&&appViewActive)ft8Log.start(it)}
            ft8Log.info
        }
    }
    }
    @Volatile var wefaxSupported=false
        private set
    @Volatile var sstvSupported=false
        private set
    @Volatile var ft4Supported=false
    @Volatile var js8Supported=false
        private set
    @Volatile var pskSupported=false
    @Volatile var oliviaSupported=false
    @Volatile var aprsSupported=false
    @Volatile var wsprSupported=false
    @Volatile var cwRttySupported=false
    @Volatile var feldHellSupported=false
        private set
    @Volatile var navtexSupported=false
        private set
    private var phoneClockSupported=false
    @Volatile var ft8VolumeSupported=false
        private set
    private var ft8Checked=false
    private var ft8StopPending=false
    @Volatile var appViewActive=false
        private set
    @Volatile var appViewStatus=""
        private set
    // Explicit, fixed GET and POST allowlists; no generic URL or remote decoder control.
    private fun request(path:String,body:String?=null,sendCredentials:Boolean=false,allowed:()->Boolean={true}):GalaxyHttpResponse =
        requestWithBody(path,body?.let{value->{value}},sendCredentials,allowed)
    private fun requestWithBody(path:String,body:(()->String)?,sendCredentials:Boolean,allowed:()->Boolean):GalaxyHttpResponse{
        val imagePath=Regex("/app/sstv-row\\.json\\?generation=[0-9]{1,10}&row=[0-9]{1,3}").matches(path)
        val faxPath=Regex("/app/wefax-row\\.json\\?revision=[0-9]{1,10}&first=[0-9]{1,10}&end=[0-9]{1,10}&row=[0-9]{1,10}").matches(path)
        val readOnly=imagePath||faxPath||path in setOf("/","/rds.json","/radio/tune-status.json","/memories.json","/spectrum.json","/all-spectrum.json","/app/session.json","/app/ft8.json")
        val writeOnly=path in setOf("/radio/tune","/radio/step","/radio/volume","/spectrum/start","/all-spectrum/start","/app/session","/app/ft8")
        require((readOnly&&body==null)||(writeOnly&&body!=null))
        if(!allowed())throw GalaxyLocalError("Fernsteuerung nicht freigegeben.")
        val route=galaxyRoute(context,ip)?:throw GalaxyLocalError("Keine direkte WLAN-/Hotspot-Verbindung zum ATS Mini.")
        val socket=route.network?.socketFactory?.createSocket()?:Socket(Proxy.NO_PROXY)
        socket.use{sock->
            if(route.network==null)sock.bind(InetSocketAddress(route.local,0))
            sock.connect(InetSocketAddress(InetAddress.getByName(ip),80),1800)
            sock.soTimeout=2500
            val form=body?.invoke()?.toByteArray(Charsets.US_ASCII)
            val headers=buildString{
                append(if(form==null)"GET" else "POST")
                append(" $path HTTP/1.0\r\nHost: $ip\r\nConnection: close\r\n")
                append(if(path=="/")"Accept: text/html\r\n" else "Accept: application/json\r\n")
                append("Cache-Control: no-store\r\n")
                appToken?.let{token->
                    append("X-Galaxy-App-Session: $token\r\n")
                    append("X-Galaxy-App-FFT: 0\r\n")
                }
                if(sendCredentials){
                    val token=Base64.encodeToString("$user:$password".toByteArray(Charsets.UTF_8),Base64.NO_WRAP)
                    append("Authorization: Basic $token\r\n")
                }
                if(form!=null)append("Content-Type: application/x-www-form-urlencoded\r\nContent-Length: ${form.size}\r\n")
                append("\r\n")
            }
            if(!allowed())throw GalaxyLocalError("Fernsteuerung nicht mehr freigegeben.")
            sock.getOutputStream().apply{write(headers.toByteArray(Charsets.US_ASCII));if(form!=null)write(form);flush()}
            // Bound the entire read, not only the gap between incoming bytes.
            val deadline=SystemClock.elapsedRealtime()+2500
            val bounded=object:java.io.FilterInputStream(sock.getInputStream()){
                private fun remaining(){
                    val ms=deadline-SystemClock.elapsedRealtime()
                    if(ms<=0)throw java.net.SocketTimeoutException("Antwortzeit überschritten")
                    sock.soTimeout=ms.toInt()
                }
                override fun read():Int {remaining();return super.read()}
                override fun read(b:ByteArray,off:Int,len:Int):Int {remaining();return super.read(b,off,len)}
            }
            return GalaxyHttpWire.read(bounded.buffered(),when(path){"/"->160_000;else->16_384})
        }
    }
    private fun get(path:String):JSONObject{
        var response=request(path,sendCredentials=authenticated)
        if(response.code==401){
            val realm=response.headers["www-authenticate"].orEmpty()
            if(!realm.contains("Basic",ignoreCase=true)||!realm.contains("Galaxy OS",ignoreCase=true))
                throw GalaxyLocalError("Keine bestätigte Galaxy-OS-Anmeldung.")
            if(authenticated||user.isBlank()||password.isBlank()){
                authenticated=false;throw GalaxyLoginRequired()
            }
            // Only after a matching challenge, never to an arbitrary or redirected address.
            response=request(path,sendCredentials=true)
            if(response.code==200)authenticated=true
            else if(response.code==401)throw GalaxyLoginRequired()
        }
        if(response.code!=200)throw GalaxyLocalError("Galaxy OS antwortet mit HTTP ${response.code}.")
        return JSONObject(response.body)
    }
    private fun state():GalaxyRadioState{
        val j=get("/rds.json")
        val mode=GalaxyMode.fromWire(j.getInt("actual_mode"))?:error("Unbekannter Modus")
        val hz=j.getLong("actual_hz")
        val volume=j.getInt("volume")
        val rssi=j.getInt("rssi");val snr=j.getInt("snr")
        require(validLiveRadio(hz,mode,volume,rssi,snr))
        fun text(key:String,max:Int):String {
            require(!j.isNull(key))
            return j.getString(key).filterNot{it.isISOControl()}.take(max)
        }
        return GalaxyRadioState(hz,mode,text("station",120),text("text",256),text("pty",40),text("band",40),
            j.getBoolean("stereo"),rssi,snr,volume)
    }
    suspend fun readState():GalaxyRadioState=mutex.withLock{
        withContext(Dispatchers.IO){
            val live=state()
            ensureActive()
            if(!verified){
                val status=get("/radio/tune-status.json")
                require(status.getLong("request_id") in 0L..4_294_967_295L &&
                    status.getLong("completed_id") in 0L..4_294_967_295L && status.getInt("result") in -255..255 &&
                    status.getLong("actual_hz") in 99_000L..108_100_000L &&
                    GalaxyMode.fromWire(status.getInt("actual_mode"))!=null && status.getInt("phase") in 0..255)
                verified=true
            }
            if(appViewActive){
                try{
                    val view=get("/app/session.json")
                    require(view.getInt("version")==1)
                    if(!view.getBoolean("active")) {
                        appViewActive=false;appToken=null
                        appViewStatus="Lokales Layout wiederhergestellt. Neu verbinden für App-Ansicht."
                    }
                }catch(cancelled:CancellationException){throw cancelled}
                catch(_:Exception){
                    appViewActive=false;appToken=null
                    appViewStatus="App-Ansicht nicht mehr bestätigt. Sie endet am Mini automatisch."
                }
            }
            refreshFt8()
            live
        }
    }
    suspend fun startAppView(allowed:()->Boolean)=mutex.withLock{
        withContext(Dispatchers.IO){
            if(!verified||!allowed()||!isActive||!appViewAttempted.compareAndSet(false,true))return@withContext
            appToken=UUID.randomUUID().toString().replace("-","")
            try{
                val response=request("/app/session","action=start",authenticated,{allowed()&&isActive})
                if(response.code==404){
                    appViewStatus="Live-FFT und App-Ansicht brauchen die neue Galaxy OS Firmware."
                    appToken=null
                }else if(response.code==409){
                    appViewStatus="App-Ansicht momentan nicht verfügbar. Lokales Menü oder aktive Sitzung prüfen."
                    appToken=null
                }else{
                    require(response.code==200)
                    val value=JSONObject(response.body)
                    require(value.getInt("version")==1&&value.getBoolean("active"))
                    ensureActive()
                    appViewActive=true;appViewStatus="Mini · CONNECTED-Ansicht aktiv"
                }
            }catch(cancelled:CancellationException){throw cancelled}
            catch(_:Exception){
                // If acceptance was lost, do not renew; the device lease expires.
                appViewActive=false;appToken=null
                appViewStatus="App-Ansicht nicht bestätigt. Radio-Steuerung bleibt separat verfügbar."
            }
        }
    }
    suspend fun stopAppView()=mutex.withLock{
        withContext(Dispatchers.IO){
            try{
                if(appToken!=null)request("/app/session","action=stop",authenticated)
            }catch(cancelled:CancellationException){throw cancelled}
            catch(_:Exception){/* bounded lease ends itself */}
            finally{appViewActive=false;appToken=null;ft8Log.stop()}
        }
    }
    private fun refreshFt8(){
        if(!appViewActive){
            ft8Log.stop()
            if(ft8Status?.busy==true)ft8Status=ft8Status?.copy(state="failed",reason="session_lost")
            return
        }
        if(ft8Checked&&(!ft8Supported||ft8Status?.busy!=true))return
        try{
            val response=request("/app/ft8.json",sendCredentials=authenticated)
            if(response.code==404){ft8Checked=true;ft8Supported=false;return}
            require(response.code==200)
            val j=JSONObject(response.body)
            require(j.getInt("version")==1)
            val rows=j.getJSONArray("messages")
            require(rows.length()<=8)
            val lines=List(rows.length()){i->
                val m=rows.getJSONObject(i)
                Ft8Line(m.getString("text"),m.getString("call"),m.getString("country"),
                    m.getDouble("snr_db"),m.getDouble("audio_hz"),m.getInt("score"),m.getInt("ldpc"),
                    m.getString("slot_id"),m.getLong("utc"),m.getBoolean("utc_valid"),m.getDouble("offset_s"))
            }
            ft8VolumeSupported=j.optBoolean("volume_control",false)
            ft4Supported=j.optBoolean("remote_ft4",false)
            js8Supported=j.optBoolean("remote_js8",false)
            pskSupported=j.optBoolean("remote_psk",false)
            oliviaSupported=j.optBoolean("remote_olivia",false)
            aprsSupported=j.optBoolean("remote_aprs",false)
            wsprSupported=j.optBoolean("remote_wspr",false)
            cwRttySupported=j.optBoolean("remote_cw_rtty",false)
            navtexSupported=j.optBoolean("remote_navtex",false)
            feldHellSupported=j.optBoolean("remote_feldhell",false)
            sstvSupported=j.optBoolean("remote_sstv",false)
            wefaxSupported=j.optBoolean("remote_wefax",false)
            phoneClockSupported=j.optBoolean("phone_clock",false)
            val state=j.getString("state")
            val resolved=if(ft8StopPending&&(state=="active"||state=="queued"))"stopping" else state
            if(resolved=="idle"||resolved=="failed")ft8StopPending=false
            val mode=j.optString("mode","FT8")
            val textRows=j.optJSONArray("text_lines")
            require((textRows?.length()?:0)<=6)
            val textLines=(0 until (textRows?.length()?:0)).mapNotNull{i->runCatching{
                val m=textRows!!.getJSONObject(i)
                TextDecodeLine(m.getLong("sequence"),m.getString("text"),m.getInt("audio_hz"),m.getString("variant"))
            }.getOrNull()}
            val old=ft8Status?.takeIf{it.mode==mode}?.messages.orEmpty()
            val oldText=ft8Status?.takeIf{it.mode==mode}?.textLines.orEmpty()
            val receivedStream=j.optJSONObject("stream")?.let{data->
                DecoderTextStream(data.getString("text"),if(data.has("tone_hz"))data.getInt("tone_hz")else null,if(data.has("level"))data.getInt("level")else null,data.getBoolean("locked"),if(data.has("error_hz"))data.getDouble("error_hz")else null,if(data.has("quality"))data.getDouble("quality")else null,if(data.has("overflows"))data.getLong("overflows")else null,if(data.has("packet_sequence"))data.getLong("packet_sequence")else null,if(data.has("crc_errors"))data.getLong("crc_errors")else null,if(data.has("wpm"))data.getInt("wpm")else null,if(data.has("baud"))data.getDouble("baud")else null,if(data.has("mark_hz"))data.getDouble("mark_hz")else null,if(data.has("space_hz"))data.getDouble("space_hz")else null,if(data.has("polarity"))data.getInt("polarity")else null,if(data.has("nav_synced"))data.getBoolean("nav_synced")else null,if(data.has("nav_station"))data.getString("nav_station")else null,if(data.has("nav_type"))data.getString("nav_type")else null,if(data.has("nav_serial"))data.getInt("nav_serial")else null,if(data.has("nav_open"))data.getBoolean("nav_open")else null)
            }
            val stream=receivedStream?:ft8Status?.takeIf{it.mode==mode}?.stream?.takeIf{resolved=="idle"||resolved=="failed"||resolved=="stopping"}
            val receivedHell=j.optJSONObject("hell")?.let{HellRaster(it.getInt("columns"),it.getInt("rows"),it.getInt("center_hz"),it.getInt("level"),it.getBoolean("activity"),it.getBoolean("paused"),it.getString("hex"))}
            val hell=receivedHell?:ft8Status?.takeIf{it.mode==mode}?.hellRaster?.takeIf{resolved=="idle"||resolved=="failed"||resolved=="stopping"}
            val incomingSstv=j.optJSONObject("sstv")?.let{SstvRemoteStatus(it.getInt("state"),it.getInt("mode"),it.getInt("rows"),it.getLong("generation"),it.getInt("offset_hz"),it.getBoolean("paused"))}
            val sstv= incomingSstv?:ft8Status?.takeIf{it.mode==mode}?.sstvStatus?.takeIf{resolved=="idle"||resolved=="failed"||resolved=="stopping"}
            val lastImage=ft8Status?.takeIf{it.mode==mode}?.sstvImage
            val incomingFax=j.optJSONObject("wefax")?.let{WefaxRemoteStatus(it.getInt("state"),it.getLong("revision"),it.getLong("first"),it.getLong("end"),it.getLong("image_start"),it.getLong("dropped_rows"),it.getInt("ppm"),it.getInt("measured"),it.getBoolean("has_measured"),it.getInt("offset_hz"))}
            val fax=incomingFax?:ft8Status?.takeIf{it.mode==mode}?.wefaxStatus?.takeIf{resolved=="idle"||resolved=="failed"||resolved=="stopping"}
            val faxImage=ft8Status?.takeIf{it.mode==mode}?.wefaxImage
            val wspr=j.optJSONObject("wspr")
            val wsprStatus=wspr?.let{WsprRemoteStatus(it.getInt("stage"),it.getInt("outcome"),it.getLong("slot_utc"),it.getLong("countdown"),it.getLong("progress"),it.getLong("work"),it.getLong("aborted"))}
            val spot=wspr?.optJSONObject("result")?.let{runCatching{WsprSpot(it.getString("call"),it.getString("grid"),it.getLong("utc"),it.getInt("dbm"),it.getDouble("quality"),it.getDouble("audio_hz"),it.getDouble("dt"),it.getDouble("sync"),it.getInt("disagreements"))}.getOrNull()}
            val spots=mergeWsprSpots(ft8Status?.takeIf{it.mode==mode}?.wsprSpots.orEmpty(),listOfNotNull(spot))
            ft8Status=Ft8RemoteStatus(resolved,j.getString("reason").take(40),j.getString("engine"),
                j.getLong("hz"),j.getBoolean("offline"),j.getLong("completed_slots"),j.getLong("decoded_slots"),
                j.getLong("dropped_blocks"),mergeFt8Messages(old,lines),mode,
                if(j.has("utc_valid"))j.getBoolean("utc_valid") else null,mergeTextMessages(oldText,textLines),
                j.optBoolean("text_receiving"),j.optBoolean("text_decoding"),j.optBoolean("text_prepared"),j.optInt("text_dictionary",0),stream,wsprStatus,spots,j.optBoolean("gaps_available",true),hell,sstv,lastImage,fax,faxImage)
            ft8Checked=true;ft8Supported=true
            ft8Status?.let{ft8Log.append(it,lines);ft8Log.appendText(it,textLines);if(receivedStream!=null)ft8Log.appendStream(it,receivedStream);ft8Log.appendWspr(it,listOfNotNull(spot))}
            if(resolved=="idle"||resolved=="failed")ft8Log.stop()
        }catch(error:Exception){
            // Loss of an FT8 status is not a new successful start. Never
            // repeat commands; the existing lease controls decoder cleanup.
            if(ft8Status?.busy==true)throw GalaxyLocalError("FT8-Status nicht bestätigt. Verbindung prüfen.")
            ft8Supported=false;ft8Checked=true
        }
    }
    private data class ClockProbe(val json:JSONObject,val startWall:Long,val endWall:Long,val elapsed:Long)
    private fun clockProbe(allowed:()->Boolean):ClockProbe{
        val wall=System.currentTimeMillis();val start=SystemClock.elapsedRealtime()
        val response=request("/app/ft8.json",sendCredentials=authenticated,allowed=allowed)
        val elapsed=SystemClock.elapsedRealtime()-start;val end=System.currentTimeMillis()
        if(response.code!=200)throw GalaxyLocalError("UTC-Prüfung am Mini nicht verfügbar.")
        val j=JSONObject(response.body)
        require(j.getInt("version")==1)
        return ClockProbe(j,wall,end,elapsed)
    }
    private fun ensureTimedDecoderUtc(allowed:()->Boolean){
        if(!phoneClockSupported)throw GalaxyLocalError("Neuere Firmware mit UTC-Zeitprüfung erforderlich.")
        val auto=runCatching{android.provider.Settings.Global.getInt(context.contentResolver,android.provider.Settings.Global.AUTO_TIME,0)==1}.getOrDefault(false)
        val first=clockProbe(allowed)
        if(first.json.optBoolean("utc_valid")){
            if(!auto)return // existing device UTC may have been set via NTP or manually
            if(!remoteUtcClose(first.startWall,first.endWall,first.elapsed,first.json.optLong("utc_ms",0L)))
                throw GalaxyLocalError("UTC am Mini nicht ausreichend bestätigt. Bitte Mini per WLAN/Internet synchronisieren oder Funkverbindung prüfen.")
            return
        }
        if(!auto)throw GalaxyLocalError("UTC fehlt: Bitte automatische Uhrzeit am Handy aktivieren oder Mini mit WLAN/Internet synchronisieren.")
        if(!phoneUtcProbeValid(first.startWall,first.endWall,first.elapsed))
            throw GalaxyLocalError("Handy-UTC: Übertragungsverzögerung zu hoch. Bitte erneut versuchen oder Mini per WLAN synchronisieren.")
        if(!allowed())throw GalaxyLocalError("Verbindung nicht mehr freigegeben.")
        val response=requestWithBody("/app/ft8",{
            val epoch=System.currentTimeMillis()+first.elapsed/2
            "action=clock&utc_ms=$epoch"
        },authenticated,allowed)
        if(response.code!=200&&response.code!=409)
            throw GalaxyLocalError("Handy-UTC nicht angenommen. Mini per WLAN synchronisieren.")
        // A fresh device timestamp confirms the transfer; no decoder starts otherwise.
        val checked=clockProbe(allowed)
        if(!checked.json.optBoolean("utc_valid")||
           !remoteUtcClose(checked.startWall,checked.endWall,checked.elapsed,checked.json.optLong("utc_ms",0L)))
            throw GalaxyLocalError("Handy-UTC nicht sicher bestätigt. Bitte Mini per WLAN/Internet synchronisieren.")
    }
    suspend fun faxCapture(start:Boolean,allowed:()->Boolean)=mutex.withLock{
        withContext(Dispatchers.IO){
            if(!verified||!appViewActive||!wefaxSupported||ft8Status?.fax!=true||ft8Status?.running!=true||!allowed()||!isActive)
                throw GalaxyLocalError("WEFAX-Bildsteuerung nicht freigegeben.")
            val response=request("/app/ft8","action="+(if(start)"fax_start" else "fax_stop"),authenticated,{allowed()&&isActive&&appViewActive})
            if(response.code!=202||JSONObject(response.body).getString("state")!="queued")throw GalaxyLocalError("WEFAX-Bildsteuerung nicht angenommen.")
        }
    }
    private suspend fun loadWefax(allowed:()->Boolean):Ft8LogInfo=withContext(Dispatchers.IO){
        val initial=ft8Status
        val status=initial?.wefaxStatus
        if(initial==null||status==null||!initial.running||!status.available||!appViewActive||!allowed())return@withContext ft8Log.imageNotice("Warte auf das Bildende oder beende den Bildempfang separat.")
        // Maximum retained 1200 rows in the original Mini history, up to 150
        // eight-row reads; verify the exact stopped revision and range.
        val pixels=IntArray(904*status.rows)
        val deadline=SystemClock.elapsedRealtime()+180_000L
        try{
            var row=status.first
            val token=appToken
            while(row<status.end){
                currentCoroutineContext().ensureActive()
                val count=minOf(8L,status.end-row).toInt()
                val chunk=mutex.withLock{
                    fun permitted()=allowed()&&isActive&&appViewActive&&appToken==token&&ft8Status?.running==true&&ft8Status?.fax==true&&ft8Status?.wefaxStatus?.revision==status.revision
                    if(!permitted()||SystemClock.elapsedRealtime()>deadline)throw GalaxyLocalError("Wetterfax-Übertragung abgebrochen.")
                    val response=request("/app/wefax-row.json?revision=${status.revision}&first=${status.first}&end=${status.end}&row=$row",sendCredentials=authenticated,allowed={permitted()})
                    if(response.code!=200)throw GalaxyLocalError("Bild geändert oder nicht mehr verfügbar. Kein unvollständiger Download gespeichert.")
                    val j=JSONObject(response.body)
                    require(j.getInt("version")==1&&j.getBoolean("valid")&&j.getLong("revision")==status.revision&&j.getLong("first")==status.first&&j.getLong("end")==status.end&&j.getLong("row")==row&&j.getInt("count")==count)
                    decodeWefaxRows(j.getString("hex"),count)
                }
                chunk.copyInto(pixels,(row-status.first).toInt()*904);row+=count
                delay(75)
            }
            mutex.withLock{
                if(!allowed()||!isActive||!appViewActive||appToken!=token||ft8Status?.fax!=true||ft8Status?.running!=true)throw GalaxyLocalError("Wetterfax-Übertragung abgebrochen.")
                val image=WefaxRemoteImage(status,pixels)
                ft8Status=ft8Status?.copy(wefaxImage=image)
                ft8Log.saveWefax(initial.hz,image)
            }
        }catch(cancelled:CancellationException){throw cancelled}
        catch(error:Exception){ft8Log.imageNotice(if(error is GalaxyLocalError)error.message.orEmpty() else "Wetterfax-Übertragung unterbrochen. Kein unvollständiger Download gespeichert.")}
    }
    private suspend fun loadSstv(allowed:()->Boolean):Ft8LogInfo=withContext(Dispatchers.IO){
        val initial=ft8Status
        val status=initial?.sstvStatus
        if(initial==null||status==null||!initial.running||!status.complete||!appViewActive||!allowed())return@withContext ft8Log.imageNotice("Nur ein vollständig empfangenes Bild kann geladen werden.")
        // One explicit user request, at most 64 small row requests; release mutex
        // between chunks so normal polling/stop remains possible. No retry loop.
        val pixels=IntArray(320*status.height)
        val deadline=SystemClock.elapsedRealtime()+90_000L
        try{
            var row=0
            val sessionToken=appToken
            while(row<status.height){
                currentCoroutineContext().ensureActive()
                val count=minOf(4,status.height-row)
                val chunk=mutex.withLock{
                    fun permitted()=allowed()&&isActive&&appViewActive&&appToken==sessionToken&&ft8Status?.running==true&&ft8Status?.mode==initial.mode&&ft8Status?.sstvStatus?.generation==status.generation
                    if(!permitted()||SystemClock.elapsedRealtime()>deadline)throw GalaxyLocalError("Bildübertragung abgebrochen.")
                    val response=request("/app/sstv-row.json?generation=${status.generation}&row=$row",sendCredentials=authenticated,allowed={permitted()})
                    if(response.code!=200)throw GalaxyLocalError("Bild nicht mehr vollständig verfügbar. Bitte auf ein neues Bild warten.")
                    val j=JSONObject(response.body)
                    require(j.getInt("version")==1&&j.getBoolean("valid")&&j.getLong("generation")==status.generation&&j.getInt("mode")==status.mode&&j.getInt("row")==row&&j.getInt("count")==count)
                    decodeSstvRows(j.getString("hex"),count)
                }
                chunk.copyInto(pixels,row*320);row+=count
                delay(75)
            }
            mutex.withLock{
                if(!allowed()||!isActive||!appViewActive||appToken!=sessionToken||ft8Status?.mode!=initial.mode||ft8Status?.running!=true)throw GalaxyLocalError("Bildübertragung abgebrochen.")
                val image=SstvRemoteImage(status,pixels)
                ft8Status=ft8Status?.copy(sstvImage=image)
                ft8Log.saveSstv(initial.hz,image)
            }
        }catch(cancelled:CancellationException){throw cancelled}
        catch(error:Exception){ft8Log.imageNotice(if(error is GalaxyLocalError)error.message.orEmpty() else "Bildübertragung nicht vollständig oder unterbrochen. Kein Teilbild gespeichert.")}
    }
    suspend fun startFt8(hz:Long,engine:String,mode:String="FT8",allowed:()->Boolean)=mutex.withLock{
        withContext(Dispatchers.IO){
            require(engine=="original"||engine=="fft")
            require(mode in remoteDecoderModes&&(mode=="FT8"||engine=="original"))
            require(validRemoteDecoderHz(hz,mode))
            if(!verified||!appViewActive||!ft8Supported||ft8Status?.busy==true||!allowed()||!isActive)
                throw GalaxyLocalError("FT8-Start nicht freigegeben.")
            if(mode=="FT4"||mode=="WSPR"){
                if(mode=="FT4"&&!ft4Supported)throw GalaxyLocalError("FT4 benötigt Galaxy OS Firmware #235 oder neuer.")
                if(mode=="WSPR"&&!wsprSupported)throw GalaxyLocalError("WSPR benötigt neuere Galaxy OS Firmware.")
                try{ensureTimedDecoderUtc{allowed()&&isActive&&appViewActive}}
                catch(cancelled:CancellationException){throw cancelled}
                catch(error:Exception){ft8Status=Ft8RemoteStatus.queued(hz,engine,mode).copy(state="failed",reason="utc_required");throw error}
            }
            if(mode=="JS8"&&!js8Supported)throw GalaxyLocalError("JS8 benötigt neuere Galaxy OS Firmware.")
            if(mode=="WEFAX"&&!wefaxSupported)throw GalaxyLocalError("WEFAX benötigt neuere Galaxy OS Firmware.")
            if(mode in sstvModes&&!sstvSupported)throw GalaxyLocalError("SSTV benötigt neuere Galaxy OS Firmware.")
            if(mode=="FELDHELL"&&!feldHellSupported)throw GalaxyLocalError("Feld-Hell benötigt neuere Galaxy OS Firmware.")
            if(mode=="NAVTEX"&&!navtexSupported)throw GalaxyLocalError("NAVTEX benötigt neuere Galaxy OS Firmware.")
            if(mode in setOf("CW","RTTY")&&!cwRttySupported)throw GalaxyLocalError("CW/RTTY benötigt neuere Galaxy OS Firmware.")
            if(mode=="HFAPRS"&&!aprsSupported)throw GalaxyLocalError("HF APRS benötigt neuere Galaxy OS Firmware.")
            if(mode in oliviaModes&&!oliviaSupported)throw GalaxyLocalError("Olivia/Contestia benötigt neuere Galaxy OS Firmware.")
            if(mode in pskModes&&!pskSupported)throw GalaxyLocalError("PSK benötigt neuere Galaxy OS Firmware.")
            ft8Log.stop();ft8Status=Ft8RemoteStatus.queued(hz,engine,mode);ft8StopPending=false
            val response=request("/app/ft8","action=start&freq=$hz&engine=$engine&mode=$mode",authenticated,{allowed()&&isActive&&appViewActive})
            if(response.code!=202){
                ft8Status=ft8Status?.copy(state="failed",reason=if(response.code==409)"receiver_busy" else "start_rejected")
                throw GalaxyLocalError("FT8-Start nicht angenommen (HTTP ${response.code}).")
            }
            require(JSONObject(response.body).getString("state")=="queued")
        }
    }
    suspend fun stopFt8(allowed:()->Boolean)=mutex.withLock{
        withContext(Dispatchers.IO){
            if(!verified||!appViewActive||ft8Status?.busy!=true||!allowed()||!isActive)
                throw GalaxyLocalError("Keine aktive FT8-Sitzung.")
            val response=request("/app/ft8","action=stop",authenticated,{allowed()&&isActive&&appViewActive})
            if(response.code!=202)throw GalaxyLocalError("FT8-Stopp nicht bestätigt.")
            ft8StopPending=true;ft8Status=ft8Status?.copy(state="stopping")
        }
    }
    suspend fun controlFt8Volume(value:Int,allowed:()->Boolean):GalaxyRadioState=mutex.withLock{
        withContext(Dispatchers.IO){
            require(value in 0..63)
            if(!verified||!appViewActive||!ft8VolumeSupported||ft8Status?.running!=true||!allowed()||!isActive)
                throw GalaxyLocalError("FT8-Lautstärke nicht freigegeben.")
            val response=request("/app/ft8","action=volume&volume=$value",authenticated,
                {allowed()&&isActive&&appViewActive&&ft8Status?.running==true})
            if(response.code!=202)throw GalaxyLocalError("FT8-Lautstärke nicht angenommen (HTTP ${response.code}).")
            val id=JSONObject(response.body).getLong("volume_request_id")
            require(id in 1L..4_294_967_295L)
            val deadline=SystemClock.elapsedRealtime()+8000L
            while(SystemClock.elapsedRealtime()<deadline&&isActive&&allowed()){
                delay(300)
                if(!allowed()||!isActive)break
                val reply=request("/app/ft8.json",sendCredentials=authenticated)
                require(reply.code==200)
                val j=JSONObject(reply.body)
                require(j.getInt("version")==1&&j.optBoolean("volume_control"))
                if(j.getLong("volume_completed_id")==id){
                    if(j.getInt("volume_result")!=1)throw GalaxyLocalError("FT8-Lautstärke nicht ausgeführt.")
                    ensureActive()
                    if(!allowed())break
                    val live=state()
                    if(live.volume!=value)throw GalaxyLocalError("ATS Mini meldet abweichende Lautstärke.")
                    return@withContext live
                }
                if(j.getString("state")!="active"||j.getLong("volume_request_id")!=id)break
            }
            throw GalaxyLocalError("FT8-Lautstärke nicht bestätigt. Nicht erneut gesendet.")
        }
    }

    suspend fun control(command:GalaxyCommand,startAllowed:()->Boolean,allowed:()->Boolean):GalaxyRadioState=mutex.withLock{
        withContext(Dispatchers.IO){
            if(!verified||!startAllowed()||!allowed()||!isActive)throw GalaxyLocalError("Fernsteuerung nicht freigegeben.")
            val response=request(command.path,command.body(),authenticated,{startAllowed()&&allowed()&&isActive})
            if(response.code!=202){
                if(response.code==409)throw GalaxyLocalError("ATS Mini beschäftigt. Bitte am Radio prüfen.")
                if(response.code==422)throw GalaxyLocalError("Frequenz oder Befehl für den aktuellen Empfängerbereich ungültig.")
                throw GalaxyLocalError("Radio-Befehl nicht angenommen (HTTP ${response.code}).")
            }
            val id=JSONObject(response.body).getLong("request_id")
            require(id in 1L..4_294_967_295L)
            val until=SystemClock.elapsedRealtime()+18_000L
            while(SystemClock.elapsedRealtime()<until&&isActive&&allowed()){
                delay(400)
                if(!allowed()||!isActive)break
                val status=get("/radio/tune-status.json")
                if(status.getLong("completed_id")==id){
                    if(status.getInt("result")!=1)throw GalaxyLocalError("ATS Mini meldet fehlgeschlagenen Befehl.")
                    ensureActive()
                    if(!allowed())throw GalaxyLocalError("Fernsteuerung beendet, keine Bestätigung ausgewertet.")
                    val live=state()
                    if(command is GalaxyCommand.Tune&&(live.hz!=command.hz||live.mode!=command.mode))
                        throw GalaxyLocalError("Radio meldet eine andere Frequenz bzw. Betriebsart.")
                    if(command is GalaxyCommand.Volume&&live.volume!=command.value)
                        throw GalaxyLocalError("Radio meldet eine andere Lautstärke.")
                    return@withContext live
                }
                if(status.getLong("request_id")!=id)throw GalaxyLocalError("Ein anderer Radio-Befehl ist aktiv. Keine Wiederholung.")
            }
            throw GalaxyLocalError("Keine Bestätigung vom ATS Mini. Nicht erneut gesendet.")
        }
    }

    suspend fun memories():List<GalaxyMemory> = mutex.withLock{
        withContext(Dispatchers.IO){
            if(!verified)throw GalaxyLocalError("Galaxy OS nicht verbunden.")
            val rows=get("/memories.json").getJSONArray("memories")
            require(rows.length()<=99)
            val result=mutableListOf<GalaxyMemory>()
            for(i in 0 until rows.length()){
                val row=rows.getJSONObject(i)
                val mode=runCatching{GalaxyMode.valueOf(row.getString("mode"))}.getOrNull()?:continue
                val hz=row.getLong("freq");val slot=row.getInt("slot")
                val name=row.getString("name").filterNot{it.isISOControl()}.trim().take(120)
                if(slot in 0..98&&name.isNotBlank()&&GalaxyControlMath.valid(hz,mode))result+=GalaxyMemory(slot,name,hz,mode)
            }
            result.distinctBy{it.slot}
        }
    }
    suspend fun deviceInfo():GalaxyDeviceInfo = mutex.withLock{
        withContext(Dispatchers.IO){
            if(!verified)throw GalaxyLocalError("Galaxy OS nicht verbunden.")
            val response=request("/",sendCredentials=authenticated)
            if(response.code!=200)throw GalaxyLocalError("Geräteinfos nicht verfügbar (HTTP ${response.code}).")
            GalaxyDeviceInfoParser.parse(response.body)?:throw GalaxyLocalError("Geräteinfos nicht erkannt.")
        }
    }
    suspend fun sweep(spec:GalaxySweepSpec,startAllowed:()->Boolean,allowed:()->Boolean,
                      onProgress:(Int)->Unit):Pair<GalaxySweepResult,GalaxyRadioState> = mutex.withLock{
        withContext(Dispatchers.IO){
            if(!verified||!startAllowed()||!allowed()||!isActive)throw GalaxyLocalError("Fernsteuerung nicht freigegeben.")
            val response=request(spec.startPath,spec.form(),authenticated,{startAllowed()&&allowed()&&isActive})
            if(response.code!=202){
                if(response.code==409)throw GalaxyLocalError("ATS Mini beschäftigt.")
                if(response.code==422)throw GalaxyLocalError("Scanbereich für das Gerät ungültig.")
                throw GalaxyLocalError("Scan nicht angenommen (HTTP ${response.code}).")
            }
            require(!JSONObject(response.body).getBoolean("ready"))
            // Firmware resets the selected result at acceptance; ready means restoration completed.
            // No remote cancel endpoint or scan ID in 1.1. Never repeat a start.
            val started=SystemClock.elapsedRealtime()
            while(SystemClock.elapsedRealtime()-started<210_000L&&isActive&&allowed()){
                delay(1_000)
                if(!allowed()||!isActive)break
                val data=get(spec.resultPath)
                ensureActive()
                if(!allowed())break
                withContext(Dispatchers.Main){if(allowed())onProgress(((SystemClock.elapsedRealtime()-started)/1000).toInt())}
                if(!data.getBoolean("ready"))continue
                require(data.getBoolean("fm")==spec.fm&&data.getString("mode")==spec.mode.name)
                val rows=data.getJSONArray("samples")
                require(rows.length()<=spec.count)
                val samples=ArrayList<GalaxySpectrumPoint>(rows.length())
                for(i in 0 until rows.length()){
                    val row=rows.getJSONObject(i)
                    val f=row.getLong("f")
                    require(f in 0L..30_000L)
                    val hz=f*(if(spec.fm)10_000L else 1000L)
                    val r=row.getInt("r");val snr=row.getInt("s")
                    require(spec.accepts(hz)&&r in 0..254&&snr in 0..255)
                    samples+=GalaxySpectrumPoint(hz,r,snr)
                }
                val result=GalaxySweepResult(spec,samples.sortedBy{it.hz})
                ensureActive()
                if(!allowed())break
                return@withContext result to state()
            }
            throw GalaxyLocalError("Keine abgeschlossene Scan-Bestätigung. Gerät prüfen.")
        }
    }
    fun originalControllerUrl():String? =
        if(verified&&runCatching{galaxyRoute(context,ip)}.getOrNull()!=null)"http://$ip/" else null
}
