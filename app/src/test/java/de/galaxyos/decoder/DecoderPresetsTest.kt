package de.galaxyos.decoder

import org.junit.Assert.*
import org.junit.Test

class DecoderPresetsTest {
    @Test fun explicitFirmwarePresets() {
        assertEquals(152,decoderPresets.size)
        assertEquals(decoderPresets.size,decoderPresets.map{it.id}.toSet().size)
        assertEquals(29,receiverBands.count{it.id.startsWith("fw-")})
        assertTrue(presetsFor(receiverBands.first{it.id=="amateur-60m"}).any{it.mode=="FT8"&&it.kHz==5357})
        assertEquals(listOf(27235,27245),decoderPresets.filter{it.mode=="JS8"&&it.label.contains("CB")}.map{it.kHz})
        assertEquals(10147600,decoderPresets.first{it.mode=="HFAPRS"&&it.kHz==10148}.dialHz)
        assertTrue(presetsFor(receiverBands.first{it.id=="fw-0"}).isEmpty())
    }
    @Test fun decoderGroupsPreserveAllPresetsAndSortFrequencies() {
        val groups = decoderPresetGroups()
        assertEquals(16,groups.size)
        assertEquals(groups.map{it.first}.sorted(),groups.map{it.first})
        val grouped = groups.flatMap{it.second}
        assertEquals(152,grouped.size)
        assertEquals(decoderPresets.map{it.id}.toSet(),grouped.map{it.id}.toSet())
        for ((_,presets) in groups) {
            assertEquals(1,presets.map{it.mode}.distinct().size)
            assertEquals(presets.map{it.dialHz}.sorted(),presets.map{it.dialHz})
        }
        assertEquals(10,groups.first{it.first=="FT8"}.second.size)
        assertEquals(8,groups.first{it.first=="FT4"}.second.size)
        assertTrue(groups.first{it.first=="JS8"}.second.any{it.label=="JS8 CB 25"})
    }
    @Test fun distanceAndAntimeridian() {
        assertEquals(111.195,distanceKm(GeoPoint(0.0,0.0),GeoPoint(0.0,1.0)),.01)
        assertEquals(2,greatCircle(GeoPoint(0.0,179.0),GeoPoint(0.0,-179.0)).size)
        assertNull(HeardStation("unlocated",GeoPoint(1.0,1.0),null).located)
    }
}
