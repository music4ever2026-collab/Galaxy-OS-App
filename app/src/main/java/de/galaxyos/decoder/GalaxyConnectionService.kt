package de.galaxyos.decoder

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import kotlinx.coroutines.*

/** Only the explicitly selected, verified LAN receiver; memory-only handover. */
internal class BackgroundLink(val client:GalaxyLocalClient,val ip:String,initial:GalaxyRadioState){
    val id=SystemClock.elapsedRealtimeNanos()
    @Volatile var foreground=true
    @Volatile var fftWanted=false
    @Volatile var live=initial
    @Volatile var receivedAt=SystemClock.elapsedRealtime()
    @Volatile var waterfall:LiveWaterfallHistory?=null
}
internal object GalaxyBackgroundLink{
    @Volatile var current:BackgroundLink?=null
        private set
    @Synchronized fun attach(context:Context,client:GalaxyLocalClient,ip:String,live:GalaxyRadioState):Boolean{
        if(current?.client===client)return true
        if(current!=null)return false
        val link=BackgroundLink(client,ip,live)
        current=link
        return try{
            context.startForegroundService(Intent(context,GalaxyConnectionService::class.java).putExtra("id",link.id))
            true
        }catch(_:Exception){current=null;false}
    }
    @Synchronized fun detach(client:GalaxyLocalClient?=null){
        val link=current?:return
        if(client!=null&&link.client!==client)return
        link.fftWanted=false;link.client.setFftRequested(false);link.client.finishFt8Log()
        current=null
    }
}

/** User-visible connectedDevice FGS; does only existing local reads in background. */
class GalaxyConnectionService:Service(){
    private val job=SupervisorJob()
    private val scope=CoroutineScope(job+Dispatchers.Main.immediate)
    private var worker:Job?=null
    private var owned:BackgroundLink?=null
    override fun onBind(intent:Intent?):IBinder?=null
    override fun onStartCommand(intent:Intent?,flags:Int,startId:Int):Int{
        val link=GalaxyBackgroundLink.current
        if(intent?.action=="de.galaxyos.decoder.DISCONNECT"){
            if(link!=null&&intent.getLongExtra("id",-1L)==link.id)GalaxyBackgroundLink.detach(link.client)
            if(owned==null)stopSelf()
            return START_NOT_STICKY
        }
        if(link==null||intent?.getLongExtra("id",-1L)!=link.id){stopSelf();return START_NOT_STICKY}
        if(owned===link&&worker?.isActive==true)return START_NOT_STICKY
        val manager=getSystemService(NotificationManager::class.java)?:run{GalaxyBackgroundLink.detach(link.client);stopSelf();return START_NOT_STICKY}
        manager.createNotificationChannel(NotificationChannel("galaxy_connection","Galaxy OS Verbindung",NotificationManager.IMPORTANCE_LOW))
        val flagsImmutable=PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val open=PendingIntent.getActivity(this,0,Intent(this,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),flagsImmutable)
        val stop=PendingIntent.getService(this,link.id.toInt(),Intent(this,GalaxyConnectionService::class.java)
            .setAction("de.galaxyos.decoder.DISCONNECT").putExtra("id",link.id),flagsImmutable)
        val notification=Notification.Builder(this,"galaxy_connection")
            .setContentTitle("Galaxy OS verbunden").setContentText("ATS Mini · Empfang im Hintergrund")
            .setSmallIcon(android.R.drawable.stat_notify_sync).setOngoing(true)
            .setContentIntent(open).addAction(Notification.Action.Builder(android.R.drawable.ic_menu_close_clear_cancel,"Trennen",stop).build())
            .build()
        try{
            if(Build.VERSION.SDK_INT>=29)startForeground(73,notification,ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE)
            else startForeground(73,notification)
        }catch(_:Exception){GalaxyBackgroundLink.detach(link.client);stopSelf();return START_NOT_STICKY}
        owned=link
        worker?.cancel()
        worker=scope.launch{
            try{
                var lastPoll=0L
                var lastFft=0L
                while(isActive&&GalaxyBackgroundLink.current===link){
                    if(link.foreground){lastPoll=0L;delay(300);continue}
                    val now=SystemClock.elapsedRealtime()
                    if(lastPoll==0L||now-lastPoll>=2000L){
                        val state=link.client.readState()
                        ensureActive()
                        if(GalaxyBackgroundLink.current!==link||link.foreground)continue
                        link.live=state;link.receivedAt=SystemClock.elapsedRealtime();lastPoll=link.receivedAt
                        if(!link.client.appViewActive)link.waterfall=null
                    }
                    val fft=link.fftWanted&&link.client.appViewActive
                    link.client.setFftRequested(fft)
                    if(fft&&link.client.ft8Status?.running==true){
                        link.waterfall=null;link.client.readFt8Waterfall();ensureActive()
                    }else if(fft){
                        val batch=link.client.readWaterfall();ensureActive()
                        if(GalaxyBackgroundLink.current!==link||link.foreground)continue
                        if(batch!=null&&batch.hz==link.live.hz&&batch.mode==link.live.mode){
                            val updated=mergeWaterfall(link.waterfall,batch)
                            if(updated!==link.waterfall){link.waterfall=updated;lastFft=SystemClock.elapsedRealtime()}
                        }
                        if(lastFft!=0L&&SystemClock.elapsedRealtime()-lastFft>1800L){link.waterfall=null;lastFft=0L}
                    }else{link.waterfall=null;lastFft=0L}
                    delay(if(fft&&link.client.ft8Status?.running!=true)400L else 1000L)
                }
            }catch(cancelled:CancellationException){throw cancelled}
            catch(_:Exception){GalaxyBackgroundLink.detach(link.client)}
            finally{
                if(GalaxyBackgroundLink.current!==link){
                    withContext(NonCancellable){runCatching{link.client.stopAppView()}}
                }
                if(owned===link){
                    owned=null
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf(startId)
                }
            }
        }
        return START_NOT_STICKY
    }
    override fun onTaskRemoved(rootIntent:Intent?){
        owned?.let{GalaxyBackgroundLink.detach(it.client)}
        super.onTaskRemoved(rootIntent)
    }
    override fun onDestroy(){
        owned?.let{GalaxyBackgroundLink.detach(it.client)}
        job.cancel()
        super.onDestroy()
    }
}
