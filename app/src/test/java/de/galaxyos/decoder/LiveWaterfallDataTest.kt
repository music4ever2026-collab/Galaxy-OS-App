package de.galaxyos.decoder

import org.junit.Assert.*
import org.junit.Test

class LiveWaterfallDataTest {
    private fun batch(epoch:Long=1,gen:Long=12,hz:Long=95_400_000,rows:Int=12)=
        LiveWaterfallBatch.fromHex(epoch,gen,hz,GalaxyMode.FM,rows,"00ff".repeat(rows*128))
    @Test fun exactRowsAndDeduplicate(){
        val first=batch()
        assertEquals(12,first.rows.size)
        assertEquals(0,first.rows.first()[0].toInt() and 255)
        assertEquals(255,first.rows.first()[1].toInt() and 255)
        val h=mergeWaterfall(null,first)
        assertSame(h,mergeWaterfall(h,first))
        assertEquals(16,mergeWaterfall(h,batch(gen=16)).rows.size)
        val gap=mergeWaterfall(h,batch(gen=40))
        assertEquals(40,gap.rows.size)
        assertEquals(16,gap.rows.count{it==null})
        assertEquals(24,gap.rows.count{it!=null})
        assertSame(h.rows.first(),gap.rows.first())
        assertEquals(128,mergeWaterfall(h,batch(gen=200)).rows.size)
        assertEquals(12,mergeWaterfall(h,batch(epoch=2,gen=16)).rows.size)
        assertEquals(12,mergeWaterfall(h,batch(gen=16,hz=95_500_000)).rows.size)
        assertEquals(12,mergeWaterfall(h,batch(gen=12,hz=95_600_000)).rows.size)
    }
    @Test fun measuredVisualRowsAdvanceOneAtATime(){
        val old=mergeWaterfall(null,batch())
        val target=mergeWaterfall(old,batch(gen=28,rows=12))
        val first=nextVisualRow(old,target)
        assertEquals(13L,first.generation)
        assertNull(first.rows.last())
        var h=first
        while(h.generation<target.generation)h=nextVisualRow(h,target)
        assertEquals(target.rows,h.rows)
        assertSame(target,nextVisualRow(null,target))
        val new=mergeWaterfall(target,batch(epoch=2,gen=24,rows=24))
        assertEquals(24,new.rows.size)
        assertSame(new,nextVisualRow(target,new))
    }
    @Test fun boundsAndBadHex(){
        assertThrows(IllegalArgumentException::class.java){batch(rows=25)}
        assertThrows(IllegalArgumentException::class.java){batch(gen=2)}
        assertThrows(IllegalArgumentException::class.java){LiveWaterfallBatch.fromHex(1,1,95_400_000,GalaxyMode.FM,1,"00")}
        assertThrows(IllegalStateException::class.java){LiveWaterfallBatch.fromHex(1,1,95_400_000,GalaxyMode.FM,1,"gg".repeat(256))}
        var h=mergeWaterfall(null,batch())
        for(g in 13L..180L)h=h.append(batch(gen=g))
        assertEquals(128,h.rows.size)
        assertEquals(0xffffffff.toInt(),waterfallColor(255))
    }
}
