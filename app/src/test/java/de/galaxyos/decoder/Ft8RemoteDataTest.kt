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
        assertEquals(waterfallColor(0),ft8Color(0))
        assertEquals(waterfallColor(0),ft8Color(80,83))
        assertEquals(0xffffffff.toInt(),ft8Color(150,83))
        assertEquals(83,ft8NoiseFloor(ByteArray(160){80.toByte()}))
    }
    @Test fun trueFt8HistoryAndSlotRestart(){
        fun snap(vararg values:Int)=Ft8Waterfall(7074000,values.size,160,ByteArray(values.size*160){values[it/160].toByte()})
        val a=Ft8DisplayHistory.from(snap(1,2))
        val b=a.append(snap(1,2,3))
        assertEquals(listOf(1,2,3),b.rows.map{it?.first()?.toInt()})
        assertSame(b,b.append(snap(1,2,3)))
        val c=b.append(snap(2,3,4))
        assertEquals(listOf(1,2,3,4),c.rows.map{it?.first()?.toInt()})
        val d=c.append(snap(8,9))
        assertEquals(listOf(1,2,3,4,null,8,9),d.rows.map{it?.first()?.toInt()})
        assertEquals(7L,d.sequence)
    }
    @Test fun classicSevenSegments(){
        assertEquals(0x7f,sevenSegments('8'))
        assertEquals(0x06,sevenSegments('1'))
        assertEquals(0x40,sevenSegments('-'))
        assertEquals(0,sevenSegments('.'))
    }
    @Test fun js8TextHistoryNoFakeMeasurements(){
        val one=TextDecodeLine(1,"CQ DL1ABC",1200,"NORMAL")
        val two=one.copy(sequence=2)
        assertEquals(listOf(one,two),mergeTextMessages(listOf(one),listOf(one,two)))
        val queued=Ft8RemoteStatus.queued(7078000,"original","JS8")
        val live=queued.copy(state="active",textLines=listOf(one),textPrepared=true,textReceiving=true)
        assertTrue(live.running)
        assertTrue(live.messages.isEmpty())
        assertTrue(live.label.contains("JS8"))
        assertThrows(IllegalArgumentException::class.java){Ft8RemoteStatus.queued(7078000,"fft","JS8")}
    }
    @Test fun pskTextDoesNotInventSlots(){
        for(mode in pskModes){
            val queued=Ft8RemoteStatus.queued(14070000,"original",mode)
            val live=queued.copy(state="active",stream=DecoderTextStream("CQ CQ",1000,18,true,1.3))
            assertTrue(live.psk&&live.textMode&&live.messages.isEmpty())
            assertEquals("CQ CQ",live.stream?.text)
            assertThrows(IllegalArgumentException::class.java){Ft8RemoteStatus.queued(14070000,"fft",mode)}
        }
        assertThrows(IllegalArgumentException::class.java){DecoderTextStream("A".repeat(385),1000,18,true,0.0)}
    }
    @Test fun oliviaStreamUsesActualQualityNotFakeAdc(){
        for(mode in oliviaModes){
            val state=Ft8RemoteStatus.queued(14071000,"original",mode).copy(state="active",stream=DecoderTextStream("CQ",1500,null,true,0.0,2.1,0))
            assertTrue(state.streamMode&&state.textMode&&!state.psk)
            assertNull(state.stream?.level)
            assertEquals(2.1,state.stream?.quality)
            assertThrows(IllegalArgumentException::class.java){Ft8RemoteStatus.queued(14071000,"fft",mode)}
        }
    }
    @Test fun aprsSnapshotHasRealFrameCount(){
        val packet=DecoderTextStream("DL1ABC>APRS:TEST",1700,20,true,null,packetSequence=4L,crcErrors=2L)
        val state=Ft8RemoteStatus.queued(10147600,"original","HFAPRS").copy(state="active",stream=packet)
        assertTrue(state.aprs&&state.streamMode&&state.textMode)
        assertNull(packet.errorHz);assertEquals(4L,packet.packetSequence)
        assertThrows(IllegalArgumentException::class.java){Ft8RemoteStatus.queued(10147600,"fft","HFAPRS")}
    }
    @Test fun wsprStatusKeepsActualPowerAndNoFakeSnr(){
        val spot=WsprSpot("K1ABC","FN42",1760000040,37,3.1,1500.0,0.25,1.0,2)
        val state=Ft8RemoteStatus.queued(14095600,"original","WSPR").copy(state="active",wsprStatus=WsprRemoteStatus(1,0,1760000040,0,37,0,0),wsprSpots=listOf(spot))
        assertTrue(state.wspr&&state.messages.isEmpty())
        assertEquals(listOf(spot),mergeWsprSpots(listOf(spot),listOf(spot)))
        assertThrows(IllegalArgumentException::class.java){Ft8RemoteStatus.queued(14095600,"fft","WSPR")}
    }
    @Test fun hellRasterPreservesInkAndGaps(){
        val s=HellRaster(2,14,1500,24,true,false,"00ff"+"00".repeat(13)+"01"+"00".repeat(14))
        val pixels=s.pixels()
        assertEquals(4032,pixels.size)
        assertEquals(0xffffffff.toInt(),pixels[13*144+142])
        assertEquals(0xffffffff.toInt(),pixels[27*144+142])
        assertEquals(0xffffd740.toInt(),pixels[143])
        assertTrue(Ft8RemoteStatus.queued(14072500L,"original","FELDHELL").copy(hellRaster=s).hell)
        assertTrue(runCatching{HellRaster(145,14,1500,0,false,false,"")}.isFailure)
    }
    @Test fun navtexUsesOnlyScopedDialsAndGenuineHeader(){
        for(hz in navtexDialHz)assertTrue(validRemoteDecoderHz(hz,"NAVTEX"))
        assertFalse(validRemoteDecoderHz(490000L,"NAVTEX"))
        assertFalse(validRemoteDecoderHz(517000L,"FT8"))
        assertFalse(GalaxyControlMath.valid(517000L,GalaxyMode.USB))
        val s=Ft8RemoteStatus.queued(517000L,"original","NAVTEX").copy(state="active",stream=DecoderTextStream("A".repeat(512),null,null,true,null,navSynced=true,navStation="A",navType="B",navSerial=12,navOpen=true),gapsAvailable=false)
        assertTrue(s.streamMode);assertEquals("—",s.gapLabel);assertEquals("A",s.stream?.navStation)
    }
    @Test fun cwRttyHaveRealMetricsAndNoInventedGapCount(){
        val cw=Ft8RemoteStatus.queued(7030000,"original","CW").copy(state="active",stream=DecoderTextStream("CQ CQ",null,21,true,null,wpm=18),gapsAvailable=false)
        assertTrue(cw.legacyText&&cw.streamMode);assertEquals("—",cw.gapLabel);assertEquals(18,cw.stream?.wpm)
        val rtty=Ft8RemoteStatus.queued(4583000,"original","RTTY").copy(state="active",stream=DecoderTextStream("A".repeat(512),null,18,true,null,baud=50.0,markHz=2125.0,spaceHz=2295.0,polarity=0),gapsAvailable=false)
        assertEquals(512,rtty.stream?.text?.length);assertEquals("—",rtty.gapLabel)
        assertThrows(IllegalArgumentException::class.java){Ft8RemoteStatus.queued(7030000,"fft","CW")}
    }
    @Test fun remoteFt4AndUtcProbe(){
        val ft4=Ft8RemoteStatus.queued(7047500,"original","FT4")
        assertEquals("FT4",ft4.mode)
        assertThrows(IllegalArgumentException::class.java){Ft8RemoteStatus.queued(7047500,"fft","FT4")}
        val now=1_800_000_000_000L
        assertTrue(phoneUtcProbeValid(now,now+60,60))
        assertTrue(remoteUtcClose(now,now+60,60,now+30))
        assertFalse(phoneUtcProbeValid(now,now+700,700))
        assertFalse(phoneUtcProbeValid(now,now+5000,50))
        assertFalse(remoteUtcClose(now,now+60,60,now+1500))
    }
    @org.junit.Test fun sstvCompleteRows(){
        val st=SstvRemoteStatus(3,1,240,2,0,false)
        org.junit.Assert.assertTrue(st.complete)
        org.junit.Assert.assertFalse(SstvRemoteStatus(2,1,239,2,0,false).complete)
        val row=decodeSstvRows("f80007e0001f"+"0000".repeat(317),1)
        org.junit.Assert.assertEquals(0xffff0000.toInt(),row[0])
        org.junit.Assert.assertEquals(0xff00ff00.toInt(),row[1])
        org.junit.Assert.assertEquals(0xff0000ff.toInt(),row[2])
        org.junit.Assert.assertTrue(runCatching{decodeSstvRows("00",1)}.isFailure)
        org.junit.Assert.assertFalse(validRemoteDecoderHz(14074000L,"SSTV"))
        org.junit.Assert.assertTrue(validRemoteDecoderHz(3735000L,"SSTV_M1"))
    }
    @org.junit.Test fun wefaxStoppedRaster(){
        val st=WefaxRemoteStatus(0,120,23,1223,0,2,0,0,false,0)
        org.junit.Assert.assertTrue(st.available&&st.truncated)
        org.junit.Assert.assertEquals(1200,st.rows)
        org.junit.Assert.assertFalse(st.copy(state=3).available)
        org.junit.Assert.assertTrue(runCatching{st.copy(end=1224)}.isFailure)
        val row=decodeWefaxRows("007fff"+"00".repeat(901),1)
        org.junit.Assert.assertEquals(0xff000000.toInt(),row[0])
        org.junit.Assert.assertEquals(0xff7f7f7f.toInt(),row[1])
        org.junit.Assert.assertEquals(0xffffffff.toInt(),row[2])
        org.junit.Assert.assertTrue(runCatching{decodeWefaxRows("00",1)}.isFailure)
        org.junit.Assert.assertFalse(validRemoteDecoderHz(14074000L,"WEFAX"))
        org.junit.Assert.assertTrue(validRemoteDecoderHz(7878100L,"WEFAX"))
    }
}
