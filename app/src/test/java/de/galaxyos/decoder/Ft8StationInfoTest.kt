package de.galaxyos.decoder
import org.junit.Assert.*
import org.junit.Test
class Ft8StationInfoTest{
    @Test fun cqAndDirected(){
        val cq=decodeFt8Station("CQ LZ1ZF KN22")
        assertEquals("LZ1ZF",cq.sender);assertEquals("BG",cq.country);assertEquals("KN22",cq.locator)
        assertEquals("🇧🇬",cq.flag)
        val directed=decodeFt8Station("9V1YC LZ2EW KN13")
        assertEquals("LZ2EW",directed.sender);assertEquals("BG",directed.country);assertEquals("KN13",directed.locator)
        val report=decodeFt8Station("VE2LBI DK2DB R-07")
        assertEquals("DK2DB",report.sender);assertEquals("DE",report.country);assertNull(report.locator)
        assertEquals("UX5UO",decodeFt8Station("<...> UX5UO -12").sender)
        assertEquals("DL1ABC",decodeFt8Station("CQ DX DL1ABC JO31").sender)
        assertEquals("DL1ABC",decodeFt8Station("CQ 290 DL1ABC JO31").sender)
    }
    @Test fun unknownAndReportsNotLocations(){
        assertNull(decodeFt8Station("K1ABC DL1ABC RR73").locator)
        assertNull(decodeFt8Station("K1ABC <...> JO31").sender)
        assertNull(decodeFt8Station("HELLO DL1ABC JO31").sender)
        assertNull(decodeFt8Station("K1ABC DL1ABC JO31 EXTRA").sender)
        assertEquals("",countryForFt8Call("BV1ABC"))
        assertEquals("",countryForFt8Call("EA8/DL1ABC"))
        assertEquals("SG",countryForFt8Call("9V1YC"))
    }
    @Test fun maidenheadDistance(){
        val own=locatorCenter("jo31")!!
        assertEquals(51.5,own.latitude,1e-8)
        assertEquals(7.0,own.longitude,1e-8)
        assertNull(locatorCenter("ZZ01"))
        assertTrue(locatorCenter("JO31AA")!!.latitude<own.latitude)
        val station=decodeFt8Station("CQ LZ1ZF KN22")
        assertNotNull(station.km(own))
        assertTrue(station.km(own)!!>1000)
        assertNull(station.km(null))
        assertNull(decodeFt8Station("DL1ABC LZ1ZF RR73").km(own))
    }
}
