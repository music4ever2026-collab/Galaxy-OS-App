package de.galaxyos.decoder

internal data class GalaxyMemory(val slot:Int,val name:String,val hz:Long,val mode:GalaxyMode)
internal data class GalaxySweepSpec(val mode:GalaxyMode,val first:Long,val last:Long,val step:Long){
    init{
        require(last>first&&step>0&&(last-first)%step==0L)
        require(GalaxyControlMath.valid(first,mode)&&GalaxyControlMath.valid(last,mode))
        if(mode==GalaxyMode.FM)require(first%100_000L==0L&&last%100_000L==0L&&step==100_000L&&(last-first)/step+1<=441)
        else require(first>=150_000L&&first%1000L==0L&&last%1000L==0L&&step%1000L==0L&&step/1000L in 5L..1000L&&
            (step/1000L).toInt() in listOf(5,10,25,50,100,250,500,1000)&&last-first<=1_000_000L&&(last-first)/step+1<=201)
    }
    val fm get()=mode==GalaxyMode.FM
    val startPath get()=if(fm)"/spectrum/start" else "/all-spectrum/start"
    val resultPath get()=if(fm)"/spectrum.json" else "/all-spectrum.json"
    val count get()=((last-first)/step+1).toInt()
    fun form()=if(fm)"start_hz=$first&end_hz=$last&mode=FM&step_hz=$step"
        else "start_khz=${first/1000}&end_khz=${last/1000}&mode=${mode.name}&step_khz=${step/1000}"
    fun accepts(hz:Long)=hz in first..last&&(hz-first)%step==0L
    companion object{
        val hfSteps=listOf(5,10,25,50,100,250,500,1000)
        fun parse(mode:GalaxyMode,from:String,to:String,stepKHz:Int):GalaxySweepSpec?{
            val first=GalaxyControlMath.parse(from,mode)?:return null
            val last=GalaxyControlMath.parse(to,mode)?:return null
            val step=stepKHz*1000L
            if(last<=first||step<=0||(last-first)%step!=0L)return null
            val count=(last-first)/step+1
            if(mode==GalaxyMode.FM){
                if(stepKHz!=100||first%100000L!=0L||last%100000L!=0L||count !in 2L..441L)return null
            }else{
                if(stepKHz !in hfSteps||first%1000L!=0L||last%1000L!=0L||first<150_000L||last-first>1_000_000L||count !in 2L..201L)return null
            }
            return GalaxySweepSpec(mode,first,last,step)
        }
    }
}
internal data class GalaxySpectrumPoint(val hz:Long,val rssi:Int,val snr:Int)
internal data class GalaxySweepResult(val spec:GalaxySweepSpec,val samples:List<GalaxySpectrumPoint>){
    init {
        require(samples.size<=spec.count && samples.all{spec.accepts(it.hz)&&it.rssi in 0..254&&it.snr in 0..255})
        require(samples.zipWithNext().all{(a,b)->a.hz<b.hz})
    }
    fun nearest(fraction:Float):GalaxySpectrumPoint?{
        if(!fraction.isFinite()||fraction !in 0f..1f)return null
        val target=spec.first+fraction.toDouble()*(spec.last-spec.first)
        return samples.minByOrNull{kotlin.math.abs(it.hz-target)}?.takeIf{kotlin.math.abs(it.hz-target)<=spec.step/2.0}
    }
    // Local maxima of real measured RSSI. They are signal candidates, not confirmed stations.
    fun peaks():List<GalaxySpectrumPoint> = samples.filterIndexed{index,p->
        val left=samples.getOrNull(index-1)?.takeIf{p.hz-it.hz==spec.step}?.rssi?:-1
        val right=samples.getOrNull(index+1)?.takeIf{it.hz-p.hz==spec.step}?.rssi?:-1
        p.rssi>=left&&p.rssi>=right&&(p.rssi>left||p.rssi>right)
    }.sortedByDescending{it.rssi}
}

internal data class GalaxyDeviceInfo(val battery:String,val clock:String,val network:String,val ip:String,val mac:String,val firmware:String)
internal object GalaxyDeviceInfoParser{
    fun parse(html:String):GalaxyDeviceInfo?{
        if(!html.contains("GALAXY OS",ignoreCase=true))return null
        val from=html.indexOf("<DIV CLASS=\"GRID\">",ignoreCase=true)
        if(from<0)return null
        val block=html.substring(from).substringBefore("<SCRIPT>")
        val values=Regex("<SPAN CLASS=\"VALUE\">(.*?)</SPAN>",setOf(RegexOption.IGNORE_CASE,RegexOption.DOT_MATCHES_ALL))
            .findAll(block).take(8).map{m->
                m.groupValues[1].replace(Regex("<[^>]*>"),"").replace("&amp;","&").replace("&quot;","\"")
                    .replace("&#39;","'").replace("&lt;","<").replace("&gt;",">").replace("&nbsp;"," ").trim().take(128)
            }.toList()
        if(values.size!=8)return null
        return GalaxyDeviceInfo(values[2],values[3],values[4],values[5],values[6],values[7])
    }
}
