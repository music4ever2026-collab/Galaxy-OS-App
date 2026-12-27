package de.galaxyos.decoder

import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayInputStream

class GalaxyRadioProtocolTest {
    @Test fun privateAddressesOnly() {
        for (ip in listOf("10.20.30.40","172.16.0.4","172.31.9.4","192.168.1.4","10.1.1.1"))
            assertEquals(ip,privateGalaxyIp(ip))
        for (ip in listOf("https://10.1.1.1","10.1.1.1:80","8.8.8.8","172.32.0.1","127.0.0.1","169.254.1.2",
            "10.1.1.255","10.1.1.0","10.01.1.1","10.1.1.256","galaxy-os.local","::1","10.1.1.1\nHost: evil"))
            assertNull(ip,privateGalaxyIp(ip))
    }
    @Test fun realReceiverUnitsAndLimits() {
        assertEquals(GalaxyMode.FM,GalaxyMode.fromWire(0))
        assertEquals(GalaxyMode.LSB,GalaxyMode.fromWire(1))
        assertEquals(GalaxyMode.USB,GalaxyMode.fromWire(2))
        assertEquals(GalaxyMode.AM,GalaxyMode.fromWire(3))
        assertNull(GalaxyMode.fromWire(255))
        assertEquals("95.40",GalaxyControlMath.label(95_400_000,GalaxyMode.FM))
        assertEquals("7074.25",GalaxyControlMath.label(7_074_250,GalaxyMode.USB))
        assertTrue(validLiveRadio(95_400_000,GalaxyMode.FM,63,59,40))
        assertTrue(validLiveRadio(7_074_250,GalaxyMode.USB,0,-1,-1))
        assertFalse(validLiveRadio(95_400_000,GalaxyMode.USB,20,20,10))
        assertFalse(validLiveRadio(95_400_000,GalaxyMode.FM,64,59,40))
        assertFalse(validLiveRadio(95_400_000,GalaxyMode.FM,20,255,40))
    }
    private fun read(raw:String)=GalaxyHttpWire.read(ByteArrayInputStream(raw.toByteArray(Charsets.UTF_8)))
    @Test fun wireReaderBoundsAndStatus() {
        assertEquals("{}",read("HTTP/1.0 200 OK\r\nContent-Length: 2\r\n\r\n{}").body)
        assertEquals("{}",read("HTTP/1.1 200 OK\r\nTransfer-Encoding: chunked\r\n\r\n2\r\n{}\r\n0\r\n\r\n").body)
        assertEquals(302,read("HTTP/1.0 302 Found\r\nLocation: http://example.com/\r\nContent-Length: 0\r\n\r\n").code)
        assertTrue(runCatching{read("HTTP/1.0 200 OK\r\nContent-Length: 16385\r\n\r\n")}.isFailure)
        assertTrue(runCatching{read("HTTP/1.0 200 OK\r\nContent-Length: 3\r\n\r\n{}")}.isFailure)
        assertTrue(runCatching{read("HTTP/1.0 200 OK\r\nContent-Length: 2\r\nContent-Length: 2\r\n\r\n{}")}.isFailure)
    }
    @Test fun explicitCommandsAndFrequencyInput() {
        assertEquals(95_400_000L,GalaxyControlMath.parse("95.40",GalaxyMode.FM))
        assertEquals(95_400_000L,GalaxyControlMath.parse("95,40",GalaxyMode.FM))
        assertEquals(7_074_250L,GalaxyControlMath.parse("7074.250",GalaxyMode.USB))
        assertNull(GalaxyControlMath.parse("95.405",GalaxyMode.FM))
        assertNull(GalaxyControlMath.parse("100.5",GalaxyMode.AM))
        assertNull(GalaxyControlMath.parse("108.1",GalaxyMode.FM))
        assertNull(GalaxyControlMath.parse("95.4&mode=USB",GalaxyMode.FM))
        assertEquals("/radio/tune",GalaxyCommand.Tune(95_400_000L,GalaxyMode.FM).path)
        assertEquals("freq=95400000&mode=FM",GalaxyCommand.Tune(95_400_000L,GalaxyMode.FM).body())
        assertEquals("direction=up",GalaxyCommand.Step(true).body())
        assertEquals("direction=down",GalaxyCommand.Step(false).body())
        assertEquals("volume=63",GalaxyCommand.Volume(63).body())
        assertTrue(runCatching{GalaxyCommand.Volume(64)}.isFailure)
        assertTrue(runCatching{GalaxyCommand.Tune(95_405_000L,GalaxyMode.FM)}.isFailure)
    }
}
