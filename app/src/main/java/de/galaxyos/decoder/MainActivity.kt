package de.galaxyos.decoder

import android.os.Bundle
import android.content.Intent
import android.content.pm.ActivityInfo
import androidx.activity.compose.BackHandler
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import android.net.Uri
import android.os.SystemClock
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

internal val Deep = Color(0xFF010916)
internal val Panel = Deep
internal val ScreenBlue = Color(0xFF1988FF)
internal val Cyan = Color(0xFF45DFFF)
internal val GridBlue = Color(0xFF183D76)
internal val Muted = Color(0xFFA8BBD2)
private val GalaxyColors = darkColorScheme(
    primary = ScreenBlue, onPrimary = Color.White, secondary = Cyan,
    background = Deep, onBackground = Color(0xFFEAF2FF),
    surface = Deep, onSurface = Color(0xFFEAF2FF), outline = ScreenBlue,
    surfaceVariant = Deep, onSurfaceVariant = Muted, surfaceTint = Color.Transparent,
    surfaceContainerLowest = Deep, surfaceContainerLow = Deep,
    surfaceContainer = Deep, surfaceContainerHigh = Deep, surfaceContainerHighest = Deep,
    secondaryContainer = Color(0xFF0B2547), onSecondaryContainer = Cyan,
    primaryContainer = Color(0xFF0B2547), onPrimaryContainer = Cyan
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { MaterialTheme(colorScheme = GalaxyColors) { GalaxyCockpit(this@MainActivity) } }
    }
    override fun onDestroy(){
        if(isFinishing)GalaxyBackgroundLink.detach()
        super.onDestroy()
    }
}

@Composable
private fun GalaxyCockpit(owner:LifecycleOwner) {
    var selectedTab by rememberSaveable { mutableStateOf(0) }
    var presetId by rememberSaveable { mutableStateOf<String?>(null) }
    var europe by rememberSaveable { mutableStateOf(false) }
    var ft8Fullscreen by rememberSaveable{mutableStateOf(false)}
    val context=LocalContext.current.applicationContext
    val scope=rememberCoroutineScope()
    val adopted=remember{GalaxyBackgroundLink.current}
    var foreground by remember{mutableStateOf(owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))}
    var keptLink by remember{mutableStateOf(adopted!=null)}
    var keepNotice by remember{mutableStateOf("")}
    var ipInput by rememberSaveable { mutableStateOf(adopted?.ip.orEmpty()) }
    var user by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var askLogin by remember { mutableStateOf(false) }
    var dialog by remember { mutableStateOf(false) }
    var discovering by remember { mutableStateOf(false) }
    var discovery by remember { mutableStateOf<Job?>(null) }
    var client by remember { mutableStateOf<GalaxyLocalClient?>(adopted?.client) }
    var live by remember { mutableStateOf<GalaxyRadioState?>(adopted?.live) }
    var status by remember { mutableStateOf("") }
    val armed = remember { AtomicBoolean(false) }
    val controlEpoch = remember { AtomicLong(0L) }
    val receivedAt = remember { AtomicLong(adopted?.receivedAt?:0L) }
    var remote by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var commandStatus by remember { mutableStateOf("") }
    var decoderTuneStatus by remember { mutableStateOf("") }
    var operation by remember { mutableStateOf<Job?>(null) }

    var memories by remember { mutableStateOf<List<GalaxyMemory>?>(null) }
    var info by remember { mutableStateOf<GalaxyDeviceInfo?>(null) }
    var fmResult by remember { mutableStateOf<GalaxySweepResult?>(null) }
    var hfResult by remember { mutableStateOf<GalaxySweepResult?>(null) }
    var activeSweep by remember { mutableStateOf<GalaxySweepSpec?>(null) }
    var scanSeconds by remember { mutableIntStateOf(0) }
    var scanNotice by remember { mutableStateOf("") }
    var readStatus by remember { mutableStateOf("") }
    val connectionEpoch=remember{AtomicLong(0L)}
    var appViewActive by remember{mutableStateOf(adopted?.client?.appViewActive==true)}
    var appViewStatus by remember{mutableStateOf(adopted?.client?.appViewStatus.orEmpty())}
    var waterfall by remember{mutableStateOf<LiveWaterfallHistory?>(adopted?.waterfall)}
    var waterfallStatus by remember{mutableStateOf("")}
    var ft8Supported by remember{mutableStateOf(adopted?.client?.ft8Supported==true)}
    var ft8State by remember{mutableStateOf<Ft8RemoteStatus?>(adopted?.client?.ft8Status)}
    var ft8Waterfall by remember{mutableStateOf<Ft8Waterfall?>(adopted?.client?.ft8Waterfall)}
    var ft8Hint by remember{mutableStateOf("")}
    var ft8LogInfo by remember{mutableStateOf(adopted?.client?.ft8LogInfo?:Ft8LogInfo())}
    var ft8LogBusy by remember{mutableStateOf(false)}
    fun toggleFt8Log(){
        val current=client?:return
        if(ft8LogBusy||!foreground||ft8State?.running!=true&& !ft8LogInfo.active)return
        ft8LogBusy=true
        scope.launch{
            try{val info=current.toggleFt8Log();if(client===current)ft8LogInfo=info}
            finally{ft8LogBusy=false}
        }
    }

    fun fresh():Boolean = SystemClock.elapsedRealtime()-receivedAt.get() in 0L..6_000L && receivedAt.get()!=0L
    fun disarm(){
        val wasBusy=busy
        if(wasBusy&&selectedTab==1)decoderTuneStatus="Abstimmung nicht mehr bestätigt. Am ATS Mini prüfen."
        if(activeSweep!=null)scanNotice="Scan-Anzeige beendet. Der ATS Mini kann weiter messen; bei Bedarf direkt am Radio abbrechen."
        activeSweep=null
        if(readStatus.startsWith("Lese "))readStatus="Lesen abgebrochen."
        armed.set(false);controlEpoch.incrementAndGet();remote=false
        operation?.cancel();operation=null;busy=false
        commandStatus=if(wasBusy)"Fernsteuerung beendet. Ein bereits gesendeter Befehl kann am ATS Mini noch ausgeführt werden." else ""
    }
    fun setRemote(value:Boolean){
        if(!value){disarm();return}
        if(client==null||live==null||!fresh()||busy||selectedTab!=0||ft8State?.busy==true)return
        controlEpoch.incrementAndGet();armed.set(true);remote=true
        commandStatus="Fernsteuerung freigegeben."
    }
    fun sendCommand(command:GalaxyCommand,decoderAction:Boolean=false):Boolean{
        val current=client?:return false
        val decoderVolume=decoderAction&&command is GalaxyCommand.Volume
        val remoteFt8=current.ft8Status?.busy==true||ft8State?.busy==true
        val ft8Volume=decoderVolume&&current.ft8Status?.running==true&&current.ft8VolumeSupported
        if(busy||live==null||!fresh()||(remoteFt8&&!ft8Volume))return false
        // Explicit decoder dropdown choice authorises exactly one receive-only
        // tune, not wider remote control or decoder start.
        if(decoderAction){
            if(selectedTab!=1||(command !is GalaxyCommand.Tune&&command !is GalaxyCommand.Volume))return false
            controlEpoch.incrementAndGet();armed.set(true);remote=false
            if(command is GalaxyCommand.Tune){waterfall=null;waterfallStatus="Warte auf bestätigte Frequenz …"}
        }else if(!remote||!armed.get()||selectedTab!=0)return false
        val epoch=controlEpoch.get()
        fun permitted():Boolean=armed.get()&&controlEpoch.get()==epoch
        busy=true;commandStatus="Warte auf Bestätigung vom ATS Mini …"
        if(decoderAction)decoderTuneStatus=commandStatus
        operation=scope.launch{
            try{
                val actual=if(ft8Volume&&command is GalaxyCommand.Volume)current.controlFt8Volume(command.value){permitted()}
                    else current.control(command,{permitted()&&fresh()},{permitted()})
                ensureActive()
                if(permitted()&&client===current){
                    live=actual;receivedAt.set(SystemClock.elapsedRealtime())
                    commandStatus="Vom ATS Mini bestätigt: "+GalaxyControlMath.label(actual.hz,actual.mode)+" "+actual.mode.unit+" · "+actual.mode.name+" · Vol "+actual.volume
                    if(decoderAction)decoderTuneStatus=commandStatus
                }
            }catch(cancelled:CancellationException){throw cancelled}
            catch(error:Exception){
                if(permitted()&&client===current){
                    armed.set(false);remote=false
                    commandStatus=(if(error is GalaxyLocalError)error.message.orEmpty() else "Keine gültige Befehlsbestätigung.")+" Fernsteuerung aus; nicht erneut gesendet."
                    if(decoderAction)decoderTuneStatus=commandStatus
                }
            }finally{
                if(controlEpoch.get()==epoch){
                    if(decoderAction){armed.set(false);remote=false}
                    busy=false;operation=null
                }
            }
        }
        return true
    }

    fun tunePreset(id:String){
        val preset=decoderPresets.firstOrNull{it.id==id}?:return
        presetId=id
        val command=preset.radioTune()
        if(command==null){
            decoderTuneStatus="Diese Frequenz ist über die bestehende Radio-API noch nicht abstimmbar."
            return
        }
        val state=live
        if(state==null||client==null){
            decoderTuneStatus="Nur Vorwahl. Verbinde zuerst den ATS Mini."
            return
        }
        if(!busy&&fresh()&&state.hz==command.hz&&state.mode==command.mode){
            decoderTuneStatus="ATS Mini bereits auf ${GalaxyControlMath.label(state.hz,state.mode)} ${state.mode.unit} · ${state.mode.name}"
            return
        }
        if(!sendCommand(command,decoderAction=true))decoderTuneStatus="Noch nicht abgestimmt. Verbindung prüfen und erneut antippen."
    }

    fun startOrStopFt8(preset:DecoderPreset?,engine:String,stop:Boolean){
        val current=client?:return
        if(!foreground||selectedTab!=1||busy||!appViewActive||!ft8Supported||(!stop&&!fresh()))return
        val command=preset?.radioTune()
        if(!stop&&(preset?.mode!="FT8"||command==null||live?.hz!=command.hz||live?.mode!=command.mode||
                ft8State?.busy==true||current.ft8Status?.busy==true)){
            ft8Hint="Bitte erst die gewählte FT8-Frequenz vom ATS Mini bestätigen lassen."
            return
        }
        if(stop&&current.ft8Status?.busy!=true)return
        controlEpoch.incrementAndGet();val epoch=controlEpoch.get();armed.set(true);remote=false
        fun allowed()=armed.get()&&controlEpoch.get()==epoch
        busy=true
        ft8Hint=if(stop)"Sende FT8-Stopp …" else "Fordere vorhandenen ATS-FT8-Decoder an …"
        waterfall=null;ft8Waterfall=null
        operation=scope.launch{
            try{
                if(stop)current.stopFt8{allowed()}
                else current.startFt8(command!!.hz,engine){allowed()&&fresh()}
                ensureActive()
                if(allowed()&&client===current){
                    ft8State=current.ft8Status;ft8Hint=if(stop)"Warte auf Stopp-Bestätigung …" else "Warte auf Decoder-Bestätigung …"
                }
            }catch(cancelled:CancellationException){throw cancelled}
            catch(error:Exception){
                if(allowed()&&client===current){
                    ft8State=current.ft8Status
                    ft8Hint=(if(error is GalaxyLocalError)error.message.orEmpty() else "FT8 nicht bestätigt.")+" Nicht erneut gesendet."
                }
            }finally{
                if(controlEpoch.get()==epoch){armed.set(false);busy=false;operation=null}
            }
        }
    }

    fun startSweep(spec:GalaxySweepSpec){
        val current=client?:return
        if(!remote||!armed.get()||busy||live==null||!fresh()||selectedTab!=0||ft8State?.busy==true)return
        val epoch=controlEpoch.get()
        fun permitted():Boolean=armed.get()&&controlEpoch.get()==epoch
        if(spec.fm)fmResult=null else hfResult=null
        activeSweep=spec;scanSeconds=0;busy=true
        scanNotice="Scan wird angefordert: ${spec.count} Messpunkte."
        commandStatus=scanNotice
        operation=scope.launch{
            try{
                val (result,actual)=current.sweep(spec,{permitted()&&fresh()},{permitted()}){seconds->
                    if(permitted()&&client===current){
                        scanSeconds=seconds
                        scanNotice="Warte auf abgeschlossenen Scan · $seconds s"
                    }
                }
                ensureActive()
                if(permitted()&&client===current){
                    if(spec.fm)fmResult=result else hfResult=result
                    live=actual;receivedAt.set(SystemClock.elapsedRealtime())
                    scanNotice="Scan abgeschlossen · ${result.samples.size}/${spec.count} gemeldete Messpunkte. Empfang vom ATS Mini bestätigt."
                    commandStatus=scanNotice
                }
            }catch(cancelled:CancellationException){throw cancelled}
            catch(error:Exception){
                if(permitted()&&client===current){
                    armed.set(false);remote=false
                    val reason=if(error is GalaxyLocalError)error.message.orEmpty() else "Keine gültigen Scan-Daten."
                    scanNotice="$reason Fernsteuerung aus. Ein gestarteter Scan kann am ATS Mini noch weiterlaufen."
                    commandStatus=scanNotice
                }
            }finally{
                if(controlEpoch.get()==epoch){activeSweep=null;busy=false;operation=null}
            }
        }
    }

    fun loadTools(readMemories:Boolean){
        val current=client?:return
        if(busy||live==null||!fresh()||selectedTab!=0)return
        val epoch=controlEpoch.get()
        busy=true
        readStatus=if(readMemories)"Lese Senderspeicher …" else "Lese Geräteinformationen …"
        if(readMemories)memories=null else info=null
        operation=scope.launch{
            try{
                if(readMemories){
                    val value=current.memories()
                    ensureActive()
                    if(controlEpoch.get()==epoch&&client===current){memories=value;readStatus="${value.size} benannte Speicher gelesen."}
                }else{
                    val value=current.deviceInfo()
                    ensureActive()
                    if(controlEpoch.get()==epoch&&client===current){info=value;readStatus="Geräteinformationen gelesen."}
                }
            }catch(cancelled:CancellationException){throw cancelled}
            catch(error:Exception){
                if(controlEpoch.get()==epoch&&client===current){
                    readStatus=if(error is GalaxyLocalError)error.message.orEmpty() else "Keine gültigen Web-Daten empfangen."
                }
            }finally{
                if(controlEpoch.get()==epoch){busy=false;operation=null}
            }
        }
    }

    fun openOriginal(){
        val current=client?:return
        if(busy||live==null||!fresh()||selectedTab!=0)return
        val url=current.originalControllerUrl()?:return
        disarm()
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }catch(_:Exception){readStatus="Kein Browser verfügbar."}
    }

    fun disconnect(){
        ft8Fullscreen=false
        connectionEpoch.incrementAndGet()
        val prior=client
        if(prior!=null){GalaxyBackgroundLink.detach(prior);prior.finishFt8Log();ft8LogInfo=prior.ft8LogInfo}
        keptLink=false;keepNotice=""
        prior?.setFftRequested(false)
        if(prior!=null)scope.launch{prior.stopAppView()}
        appViewActive=false;appViewStatus="";waterfall=null;waterfallStatus="";decoderTuneStatus="";ft8Supported=false;ft8State=null;ft8Waterfall=null;ft8Hint=""
        disarm();receivedAt.set(0L)
        discovery?.cancel();discovery=null;discovering=false
        client=null;live=null;dialog=false;askLogin=false
        memories=null;info=null;fmResult=null;hfResult=null;readStatus="";if(scanNotice.startsWith("Scan abgeschlossen"))scanNotice=""
        user="";password="";status=""
    }
    fun connect(){
        val ip=privateGalaxyIp(ipInput)
        if(ip==null){status="Bitte eine private IPv4-Adresse des ATS Mini eingeben.";return}
        if(askLogin&&(user.isBlank()||password.isBlank()||user.contains(':'))){
            status="Benutzer und Passwort für die Web-Anmeldung eingeben.";return
        }
        connectionEpoch.incrementAndGet()
        disarm();receivedAt.set(0L)
        appViewActive=false;appViewStatus="";waterfall=null;waterfallStatus=""
        memories=null;info=null;fmResult=null;hfResult=null;readStatus=""
        live=null;status="Verbinde …";dialog=false
        client=GalaxyLocalClient(context,ip,if(askLogin)user else "",if(askLogin)password else "")
        user="";password=""
    }
    fun find(){
        if(discovering||client!=null)return
        dialog=true;askLogin=false;user="";password=""
        discovering=true;status="Suche Galaxy OS im eigenen WLAN …"
        discovery=scope.launch{
            try{
                val found=discoverGalaxy(context)
                if(found==null)status="Nicht gefunden. WLAN am ATS Mini aktivieren oder IP manuell eingeben."
                else{ipInput=found;connect()}
            }catch(cancelled:CancellationException){throw cancelled}
            catch(_:Exception){status="Automatische Erkennung nicht verfügbar. Bitte IP eingeben."}
            finally{discovering=false}
        }
    }
    // Foreground service continues local reads only when the UI is paused.
    DisposableEffect(owner){
        val observer=LifecycleEventObserver{_,event->
            if(event==Lifecycle.Event.ON_PAUSE||event==Lifecycle.Event.ON_STOP){
                if(foreground){
                    foreground=false
                    disarm()
                    val link=GalaxyBackgroundLink.current
                    if(link!=null&&link.client===client){
                        live?.let{link.live=it};link.receivedAt=receivedAt.get()
                        link.waterfall=waterfall
                        link.fftWanted=selectedTab==1&&appViewActive
                        link.foreground=false
                    }else disconnect()
                }
            }
            if(event==Lifecycle.Event.ON_RESUME){
                val link=GalaxyBackgroundLink.current
                if(link!=null&&link.client===client){
                    link.foreground=true
                    live=link.live;receivedAt.set(link.receivedAt)
                    appViewActive=link.client.appViewActive;appViewStatus=link.client.appViewStatus
                    ft8Supported=link.client.ft8Supported;ft8State=link.client.ft8Status;ft8Waterfall=link.client.ft8Waterfall;ft8LogInfo=link.client.ft8LogInfo
                    waterfall=link.waterfall
                }else if(keptLink&&client!=null)disconnect()
                foreground=true
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose{owner.lifecycle.removeObserver(observer);armed.set(false);controlEpoch.incrementAndGet();connectionEpoch.incrementAndGet();operation?.cancel();GalaxyBackgroundLink.current?.takeIf{it.client===client}?.foreground=false}
    }
    LaunchedEffect(client,foreground){
        val current=client?:return@LaunchedEffect
        if(!foreground)return@LaunchedEffect
        val sessionEpoch=connectionEpoch.get()
        var first=true
        while(isActive&&client===current&&foreground){
            if(keptLink&&GalaxyBackgroundLink.current?.client!==current){disconnect();break}
            if(busy){delay(250);continue}
            try{
                val value=current.readState()
                ensureActive()
                if(first){
                    first=false
                    current.startAppView{connectionEpoch.get()==sessionEpoch}
                    ensureActive()
                    if(foreground&&GalaxyBackgroundLink.current?.client!==current){
                        keptLink=GalaxyBackgroundLink.attach(context,current,privateGalaxyIp(ipInput)?:ipInput,value)
                        keepNotice=if(keptLink)"" else "Hintergrundverbindung nicht verfügbar."
                    }
                }
                if(appViewActive&&!current.appViewActive)disarm()
                appViewActive=current.appViewActive;appViewStatus=current.appViewStatus
                ft8Supported=current.ft8Supported;ft8State=current.ft8Status;ft8LogInfo=current.ft8LogInfo
                if(ft8State?.running==true){ft8Waterfall=current.ft8Waterfall;ft8Hint=""}
                else if(ft8State?.busy!=true){ft8Waterfall=null;if(ft8State?.state=="idle"||ft8State?.state=="failed")ft8Hint=""}
                if(client===current&&!busy){
                    live=value
                    receivedAt.set(SystemClock.elapsedRealtime())
                    askLogin=false
                    status="Galaxy OS verbunden"
                    GalaxyBackgroundLink.current?.takeIf{it.client===current}?.let{it.live=value;it.receivedAt=receivedAt.get()}
                }
            }catch(cancelled:CancellationException){throw cancelled}
            catch(error:Exception){
                if(client===current){
                    disarm();receivedAt.set(0L)
                    connectionEpoch.incrementAndGet();GalaxyBackgroundLink.detach(current);keptLink=false;keepNotice="";current.setFftRequested(false)
                    current.finishFt8Log();ft8LogInfo=current.ft8LogInfo
                    scope.launch{current.stopAppView()}
                    appViewActive=false;appViewStatus="";waterfall=null;waterfallStatus=""
                    live=null;client=null
                    memories=null;info=null;fmResult=null;hfResult=null;readStatus=""
                    askLogin=error is GalaxyLoginRequired
                    status=if(error is GalaxyLocalError)error.message.orEmpty()
                        else "Keine gültigen Live-Daten. WLAN und Geräte-Webserver prüfen."
                    dialog=true
                }
                break
            }
            delay(2_000)
        }
    }
    LaunchedEffect(client,selectedTab,appViewActive,foreground,ft8State?.running){
        val current=client?:return@LaunchedEffect
        if(!foreground)return@LaunchedEffect
        val link=GalaxyBackgroundLink.current?.takeIf{it.client===current}
        if(selectedTab!=1||!appViewActive){
            link?.fftWanted=false;link?.waterfall=null
            waterfall=null;waterfallStatus=""
            return@LaunchedEffect
        }
        link?.fftWanted=true
        waterfall=if(ft8State?.running==true)null else link?.waterfall
        ft8Waterfall=current.ft8Waterfall
        waterfallStatus=""
        current.setFftRequested(true)
        waterfallStatus="Warte auf echte Audio-FFT-Zeilen …"
        var lastData=if(waterfall!=null)SystemClock.elapsedRealtime() else 0L
        try{
            while(isActive&&client===current&&current.appViewActive&&foreground){
                if(busy){delay(250);continue}
                if(current.ft8Status?.running==true){
                    val data=current.readFt8Waterfall();ensureActive()
                    if(!busy&&client===current&&data!=null)ft8Waterfall=data
                    delay(1000)
                    continue
                }
                val batch=current.readWaterfall()
                ensureActive()
                val now=SystemClock.elapsedRealtime()
                if(busy){waterfall=null;lastData=0L;delay(250);continue}
                if(batch!=null&&live?.hz==batch.hz&&live?.mode==batch.mode){
                    val updated=mergeWaterfall(waterfall,batch)
                    if(updated!==waterfall){
                        waterfall=updated;lastData=now;link?.waterfall=updated
                        waterfallStatus="● LIVE · echte FFT-Daten"
                    }
                }
                if(lastData!=0L&&now-lastData>1800L){
                    waterfall=null;lastData=0L;link?.waterfall=null
                    waterfallStatus="Warte auf frische FFT-Daten …"
                }
                delay(400)
            }
        }catch(cancelled:CancellationException){throw cancelled}
        catch(error:Exception){
            waterfall=null
            waterfallStatus=if(error is GalaxyLocalError)error.message.orEmpty() else "Keine gültigen FFT-Daten empfangen."
            appViewActive=current.appViewActive;appViewStatus=current.appViewStatus
        }finally{
            val keep=GalaxyBackgroundLink.current?.takeIf{it.client===current}
            current.setFftRequested(keep!=null&&!keep.foreground&&keep.fftWanted)
        }
    }
    BackHandler(enabled=ft8Fullscreen){ft8Fullscreen=false}
    LaunchedEffect(ft8Fullscreen){
        val activity=owner as? ComponentActivity?:return@LaunchedEffect
        val insets=WindowCompat.getInsetsController(activity.window,activity.window.decorView)
        if(ft8Fullscreen){
            activity.requestedOrientation=ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            insets.systemBarsBehavior=androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            insets.hide(WindowInsetsCompat.Type.systemBars())
        }else{
            insets.show(WindowInsetsCompat.Type.systemBars())
            if(activity.requestedOrientation==ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE)
                activity.requestedOrientation=ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }
    if(ft8Fullscreen){
        Ft8Fullscreen(ft8State,ft8Waterfall,busy,{startOrStopFt8(null,"original",true)},{ft8Fullscreen=false},ft8LogInfo,ft8LogBusy,{toggleFt8Log()},live?.volume,live!=null&&fresh()&&!busy&&client?.ft8VolumeSupported==true&&ft8State?.running==true,{sendCommand(GalaxyCommand.Volume(it),decoderAction=true)})
        return
    }
    Box(
        Modifier.fillMaxSize().background(Deep).safeDrawingPadding()
            .border(1.dp, ScreenBlue).padding(1.dp)
    ) {
        Scaffold(
            containerColor = Deep,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                NavigationBar(
                    containerColor = Deep,
                    modifier = Modifier.border(1.dp, ScreenBlue),
                    windowInsets = WindowInsets(0, 0, 0, 0)
                ) {
                    listOf("Radio", "Dekoder", "Map").forEachIndexed { index, label ->
                        NavigationBarItem(
                            selected = selectedTab == index,
                            onClick = { if(index!=selectedTab)disarm();if(index!=1)client?.setFftRequested(false);selectedTab = index },
                            icon = { Text(listOf("◉", "▤", "◎")[index], color = if (selectedTab == index) Cyan else Muted) },
                            label = { Text(label) },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = Color(0xFF0B2547),
                                selectedTextColor = Cyan,
                                unselectedTextColor = Muted
                            )
                        )
                    }
                }
            }
        ) { insets ->
            Column(Modifier.fillMaxSize().padding(insets)) {
                Surface(
                    color = Deep,
                    modifier = Modifier.fillMaxWidth().border(1.dp, ScreenBlue)
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("GALAXY OS", style = MaterialTheme.typography.headlineSmall)
                            Text(when { activeSweep!=null -> "Radio · Scan läuft …"; busy -> "Decoder-App · Bestätige …"; live!=null -> "Decoder-App · LIVE"; client!=null -> "Decoder-App · Verbinde …"; else -> "Decoder-App · Nicht verbunden" }, color = if(live!=null) Cyan else Muted, style = MaterialTheme.typography.labelMedium)
                            if(appViewStatus.isNotBlank())Text(appViewStatus,color=if(appViewActive)Color(0xFF63E88B) else Muted,style=MaterialTheme.typography.labelSmall)
                            if(keepNotice.isNotBlank())Text(keepNotice,color=Muted,style=MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(
                            onClick = { if(client!=null || discovering)disconnect() else find() },
                            border = androidx.compose.foundation.BorderStroke(1.dp, ScreenBlue),
                            colors = ButtonDefaults.outlinedButtonColors(disabledContentColor = Muted),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) { Text(if(client!=null||discovering)"Trennen" else "Verbinden") }
                    }
                }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    when (selectedTab) {
                        0 -> RadioPanel(live, if(live!=null) privateGalaxyIp(ipInput) else null,
                            remote=remote,ready=remote&&live!=null&&fresh()&&!busy&&ft8State?.busy!=true,busy=busy||ft8State?.busy==true,
                            commandStatus=commandStatus,onRemote={setRemote(it)},onCommand={sendCommand(it)},
                            readReady=live!=null&&fresh()&&!busy,memories=memories,onLoadMemories={loadTools(true)},
                            fmResult=fmResult,hfResult=hfResult,activeSweep=activeSweep,scanSeconds=scanSeconds,
                            scanNotice=scanNotice,onScan={startSweep(it)},onStopViewing={disarm()},
                            info=info,onLoadInfo={loadTools(false)},onOriginal={openOriginal()},readStatus=readStatus)
                        1 -> DecoderPanel(presetId, onPreset = { tunePreset(it) }, live=live,waterfall=waterfall,waterfallStatus=waterfallStatus,appViewActive=appViewActive,tuneReady=live!=null&&fresh()&&!busy&&ft8State?.busy!=true,busy=busy,tuneStatus=decoderTuneStatus,foreground=foreground,
                            ft8Supported=ft8Supported,ft8State=ft8State,ft8Waterfall=ft8Waterfall,ft8Hint=ft8Hint,onFt8={preset,engine,stop->startOrStopFt8(preset,engine,stop)},onFullscreen={ft8Fullscreen=true},ft8LogInfo=ft8LogInfo,ft8LogBusy=ft8LogBusy,onFt8Log={toggleFt8Log()},volumeReady=live!=null&&fresh()&&!busy&&(ft8State?.busy!=true||(ft8State?.running==true&&client?.ft8VolumeSupported==true)),onVolume={sendCommand(GalaxyCommand.Volume(it),decoderAction=true)})
                        2 -> MapPanel(europe, onEurope = { europe = it })
                    }
                }
            }
        }
    }
    if(dialog){
        AlertDialog(
            onDismissRequest={disconnect()},
            title={Text(if(askLogin)"Web-Anmeldung" else "ATS Mini verbinden",color=Cyan)},
            text={
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement=Arrangement.spacedBy(10.dp)){
                    Text(status.ifBlank{"Galaxy OS muss im eigenen WLAN oder Hotspot erreichbar sein."},color=Muted)
                    OutlinedTextField(ipInput,{ipInput=it.take(15);user="";password="";askLogin=false},
                        label={Text("Radio-IP")},singleLine=true,enabled=!discovering,modifier=Modifier.fillMaxWidth())
                    if(discovering)LinearProgressIndicator(Modifier.fillMaxWidth())
                    if(askLogin){
                        Text("Die lokale HTTP-Web-Anmeldung ist unverschlüsselt. Nur im eigenen vertrauenswürdigen WLAN verwenden.",color=Muted)
                        OutlinedTextField(user,{user=it.take(64)},label={Text("Benutzer")},singleLine=true,modifier=Modifier.fillMaxWidth())
                        OutlinedTextField(password,{password=it.take(128)},label={Text("Passwort")},singleLine=true,
                            visualTransformation=PasswordVisualTransformation(),modifier=Modifier.fillMaxWidth())
                    }else{
                        OutlinedButton(onClick={find()},enabled=!discovering,modifier=Modifier.fillMaxWidth()){Text("Automatisch suchen")}
                        Text("Bei Galaxy-OS-Setup-AP: 10.1.1.1. Beim Handy-Hotspot die am Radio angezeigte IP verwenden.",color=Muted,
                            style=MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton={TextButton(onClick={connect()},enabled=!discovering&&privateGalaxyIp(ipInput)!=null){Text("Verbinden")}},
            dismissButton={TextButton(onClick={disconnect()}){Text("Abbrechen")}}
        )
    }
}
