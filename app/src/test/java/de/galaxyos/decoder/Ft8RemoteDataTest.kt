package de.galaxyos.decoder
import java.util.Base64
import org.junit.Assert.*
import org.junit.Test
class Ft8RemoteDataTest{
    @Test fun publishedCountryOnlyAndHistory(){
        val m=Ft8Line("CQ DL1ABC JO31","DL1ABC","DE",-12.5,1200.0,98,1,"42",1760000010,true,.2)
        assertEquals("Deutschland",m.countryName)
        assertEquals("🇩🇪",m.flag)
        assertEquals("",m.copy(country="").flag)
        assertEquals(1,mergeFt8Messages(listOf(m),listOf(m)).size)
        assertEquals(2,mergeFt8Messages(listOf(m),listOf(m.copy(slotId="43"))).size)
        assertTrue(Ft8RemoteStatus.queued(7074000,"original").busy)
        assertThrows(IllegalArgumentException::class.java){m.copy(country="ZZZ")}
    }
    @Test fun actualDecoderWaterfallAndPalette(){
        val bytes=ByteArray(96*160){it.toByte()}
        val b64=Base64.getEncoder().encodeToString(bytes)
        assertEquals(20480,b64.length)
        assertArrayEquals(bytes,Ft8Waterfall.decode(7074000,96,160,b64).data)
        assertThrows(IllegalArgumentException::class.java){Ft8Waterfall.decode(7074000,97,160,b64)}
        assertEquals(0xffffffff.toInt(),ft8Color(255))
        assertEquals(0xff000000.toInt(),ft8Color(0))
    }
}
