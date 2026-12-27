package de.galaxyos.decoder
import org.junit.Assert.*
import org.junit.Test
class DecoderPresetTuneTest{
    @Test fun directFt8AndExactFractionalFrequency(){
        val ft8=decoderPresets.first{it.mode=="FT8"&&it.kHz==7074}
        assertEquals("freq=7074000&mode=USB",ft8.radioTune()!!.body())
        val fax=decoderPresets.first{it.mode=="WEFAX"&&it.bfoHz==-400}
        assertEquals(fax.dialHz.toLong(),fax.radioTune()!!.hz)
        assertEquals(150,decoderPresets.count{it.radioTune()!=null})
        assertTrue(decoderPresets.filter{it.radioTune()==null}.all{it.mode=="NAVTEX"})
    }
}
