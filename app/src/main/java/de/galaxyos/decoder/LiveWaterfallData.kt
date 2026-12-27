package de.galaxyos.decoder

/** Existing ATS Mini live-waterfall relative intensity, not calibrated power. */
internal data class LiveWaterfallBatch(
    val epoch:Long,val generation:Long,val hz:Long,val mode:GalaxyMode,val rows:List<ByteArray>
){
    init {
        require(epoch in 1L..4_294_967_295L && generation in 1L..4_294_967_295L)
        require(rows.size in 1..24 && rows.size.toLong()<=generation && rows.all{it.size==256})
        require(if(mode==GalaxyMode.FM)hz in 64_000_000L..108_100_000L else hz in 99_000L..30_000_000L)
    }
    companion object{
        fun fromHex(epoch:Long,generation:Long,hz:Long,mode:GalaxyMode,count:Int,hex:String):LiveWaterfallBatch{
            require(count in 1..24 && hex.length==count*512)
            fun nibble(c:Char)=when(c){in '0'..'9'->c-'0';in 'a'..'f'->c-'a'+10;else->error("Ungültige FFT-Daten")}
            val rows=List(count){r->ByteArray(256){b->
                val pos=r*512+b*2
                ((nibble(hex[pos]) shl 4) or nibble(hex[pos+1])).toByte()
            }}
            return LiveWaterfallBatch(epoch,generation,hz,mode,rows)
        }
    }
}

/** Chronological measured rows. Null explicitly marks missing generations; retunes reset. */
internal data class LiveWaterfallHistory(val epoch:Long,val generation:Long,val hz:Long,
    val mode:GalaxyMode,val rows:List<ByteArray?>){
    companion object{const val capacity=128}
    fun append(batch:LiveWaterfallBatch):LiveWaterfallHistory{
        val same=epoch==batch.epoch&&hz==batch.hz&&mode==batch.mode&&batch.generation>=generation
        if(same&&batch.generation==generation)return this
        val delta=if(same)batch.generation-generation else Long.MAX_VALUE
        val next=when{
            !same -> batch.rows.takeLast(capacity)
            delta<=batch.rows.size.toLong() -> (rows+batch.rows.takeLast(delta.toInt())).takeLast(capacity)
            else -> {
                // In 400ms the Mini can produce more than 12 available rows.
                // Keep older real rows; represent genuinely missed generations
                // with distinct blank markers, never repeat or invent a row.
                val missing=(delta-batch.rows.size).coerceAtMost(capacity.toLong()).toInt()
                (rows+List<ByteArray?>(missing){null}+batch.rows).takeLast(capacity)
            }
        }
        return LiveWaterfallHistory(batch.epoch,batch.generation,batch.hz,batch.mode,next)
    }
}
internal fun mergeWaterfall(old:LiveWaterfallHistory?,batch:LiveWaterfallBatch):LiveWaterfallHistory =
    old?.append(batch)?:LiveWaterfallHistory(batch.epoch,batch.generation,batch.hz,batch.mode,batch.rows)

/** Dark blue → cyan → yellow → white, same relative contrast as the Mini. */
internal fun waterfallColor(value:Int):Int{
    val stops=intArrayOf(0,24,60,115,145,190,255)
    val red=intArrayOf(0,0,0,0,180,255,255)
    val green=intArrayOf(7,20,55,213,225,230,255)
    val blue=intArrayOf(22,120,255,255,255,0,255)
    val v=value.coerceIn(0,255)
    val i=(0 until stops.lastIndex).first{v<=stops[it+1]}
    fun part(a:IntArray)=a[i]+(a[i+1]-a[i])*(v-stops[i])/(stops[i+1]-stops[i])
    return (0xff shl 24) or (part(red) shl 16) or (part(green) shl 8) or part(blue)
}

/** Move at most one received generation per visual frame. No interpolation of
 * intensity. A large discontinuity resets to the real latest window. */
internal fun nextVisualRow(current:LiveWaterfallHistory?,target:LiveWaterfallHistory):LiveWaterfallHistory{
    if(current==null||current.epoch!=target.epoch||current.hz!=target.hz||current.mode!=target.mode||
       current.generation>=target.generation)return target
    val delta=target.generation-current.generation
    if(delta>target.rows.size||delta>32L)return target
    val row=target.rows[target.rows.size-delta.toInt()]
    return LiveWaterfallHistory(target.epoch,current.generation+1,target.hz,target.mode,
        (current.rows+listOf(row)).takeLast(LiveWaterfallHistory.capacity))
}
