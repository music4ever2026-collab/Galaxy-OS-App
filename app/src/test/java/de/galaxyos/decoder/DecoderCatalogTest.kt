package de.galaxyos.decoder

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DecoderCatalogTest {
    @Test fun idsAreStableAndUnique() {
        val expected = listOf("cw", "rtty", "ft8-original", "ft8-fft", "navtex",
            "wefax", "js8", "psk", "hf-aprs", "sstv", "olivia", "wspr", "feld-hell")
        assertEquals(expected, DecoderKind.entries.map { it.id })
        assertEquals(expected.size, expected.toSet().size)
        for (entry in DecoderKind.entries) assertEquals(entry, DecoderKind.fromId(entry.id))
    }
    @Test fun unknownOrAbsentIdDoesNotSelectADecoder() {
        assertNull(DecoderKind.fromId(null))
        assertNull(DecoderKind.fromId("future"))
    }
}
