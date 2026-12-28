package de.galaxyos.decoder

import java.util.Locale

/** Static selection data, not a received signal, and not a remote command. */
data class DecoderPreset(
    val label: String, val kHz: Int, val modulation: String, val bandwidthChoice: Int,
    val mode: String, val bfoHz: Int, val baud: Double?
) {
    val id get() = "$mode:$kHz:$bfoHz:$label"
    val dialHz get() = kHz * 1000 + bfoHz
    val displayFrequency get() = if (bfoHz == 0) "$kHz kHz"
        else String.format(Locale.ROOT, "%.3f kHz", dialHz / 1000.0)
}
/** Only the supported existing receive-only tune command; no decoder, BFO
 * profile or filter changes. Unsupported low-frequency SSB remains local. */
internal fun DecoderPreset.navtexRemotePreset()=mode=="NAVTEX"&&modulation=="USB"&&dialHz.toLong() in navtexDialHz
internal fun DecoderPreset.radioTune():GalaxyCommand.Tune? {
    val radioMode=runCatching{GalaxyMode.valueOf(modulation)}.getOrNull()?:return null
    val hz=dialHz.toLong()
    return if(GalaxyControlMath.valid(hz,radioMode))GalaxyCommand.Tune(hz,radioMode) else null
}
data class ReceiverBand(val id: String, val label: String, val minKHz: Int, val maxKHz: Int) {
    fun contains(p: DecoderPreset) = p.kHz in minKHz..maxKHz
}

// All physically selectable firmware bands, plus explicit 60m amateur filter.
// Duplicate 15m bands remain separately named; ranges can intentionally overlap.
val receiverBands = listOf(
    ReceiverBand("fw-0", "VHF / UKW", 64000, 108000),
    ReceiverBand("fw-1", "ALL", 100, 30000),
    ReceiverBand("fw-2", "LW", 100, 495),
    ReceiverBand("fw-3", "MW1", 100, 1800),
    ReceiverBand("fw-4", "MW2", 495, 1701),
    ReceiverBand("fw-5", "MW3", 1700, 3500),
    ReceiverBand("fw-6", "160M", 1800, 2000),
    ReceiverBand("fw-7", "90M", 3200, 3400),
    ReceiverBand("fw-8", "80M", 3500, 4000),
    ReceiverBand("fw-9", "75M", 3900, 4000),
    ReceiverBand("fw-10", "60M", 4700, 5100),
    ReceiverBand("fw-11", "49M", 5900, 6200),
    ReceiverBand("fw-12", "40M", 7000, 7300),
    ReceiverBand("fw-13", "41M", 7200, 7500),
    ReceiverBand("fw-14", "31M", 9400, 9900),
    ReceiverBand("fw-15", "30M", 10000, 10200),
    ReceiverBand("fw-16", "25M", 11600, 12100),
    ReceiverBand("fw-17", "22M", 13500, 13900),
    ReceiverBand("fw-18", "20M", 14000, 14400),
    ReceiverBand("fw-19", "19M", 15100, 15900),
    ReceiverBand("fw-20", "16M", 17400, 18100),
    ReceiverBand("fw-21", "17M", 18000, 18200),
    ReceiverBand("fw-22", "15M Rundfunk", 18900, 19100),
    ReceiverBand("fw-23", "15M", 21000, 21500),
    ReceiverBand("fw-24", "13M", 21500, 21900),
    ReceiverBand("fw-25", "12M", 24800, 25000),
    ReceiverBand("fw-26", "CB", 25000, 28000),
    ReceiverBand("fw-27", "11M", 25600, 26100),
    ReceiverBand("fw-28", "10M", 28000, 29700),
    ReceiverBand("amateur-60m", "60M AFU", 5250, 5450)
)

// Only entries with an explicit decoder in Galaxy OS #231.
// Index positions of this list must never become firmware commands.
val decoderPresets = listOf(
    DecoderPreset("CW 160m QRP", 1836, "USB", 0, "CW", 0, null),
    DecoderPreset("CW 80m QRP", 3560, "USB", 0, "CW", 0, null),
    DecoderPreset("CW 40m QRP", 7030, "USB", 0, "CW", 0, null),
    DecoderPreset("CW 30m QRP", 10116, "USB", 0, "CW", 0, null),
    DecoderPreset("CW 20m QRP", 14060, "USB", 0, "CW", 0, null),
    DecoderPreset("CW 17m", 18096, "USB", 0, "CW", 0, null),
    DecoderPreset("CW 15m", 21060, "USB", 0, "CW", 0, null),
    DecoderPreset("CW 12m", 24906, "USB", 0, "CW", 0, null),
    DecoderPreset("CW 10m", 28060, "USB", 0, "CW", 0, null),
    DecoderPreset("FT8 160m", 1840, "USB", 4, "FT8", 0, null),
    DecoderPreset("FT8 80m", 3573, "USB", 4, "FT8", 0, null),
    DecoderPreset("FT8 60m", 5357, "USB", 4, "FT8", 0, null),
    DecoderPreset("FT8 40m", 7074, "USB", 4, "FT8", 0, null),
    DecoderPreset("FT8 30m", 10136, "USB", 4, "FT8", 0, null),
    DecoderPreset("FT8 20m", 14074, "USB", 4, "FT8", 0, null),
    DecoderPreset("FT8 17m", 18100, "USB", 4, "FT8", 0, null),
    DecoderPreset("FT8 15m", 21074, "USB", 4, "FT8", 0, null),
    DecoderPreset("FT8 12m", 24915, "USB", 4, "FT8", 0, null),
    DecoderPreset("FT8 10m", 28074, "USB", 4, "FT8", 0, null),
    DecoderPreset("FT4 80m", 3575, "USB", 4, "FT4", 0, null),
    DecoderPreset("FT4 40m", 7048, "USB", 4, "FT4", 0, null),
    DecoderPreset("FT4 30m", 10140, "USB", 4, "FT4", 0, null),
    DecoderPreset("FT4 20m", 14080, "USB", 4, "FT4", 0, null),
    DecoderPreset("FT4 17m", 18104, "USB", 4, "FT4", 0, null),
    DecoderPreset("FT4 15m", 21140, "USB", 4, "FT4", 0, null),
    DecoderPreset("FT4 12m", 24919, "USB", 4, "FT4", 0, null),
    DecoderPreset("FT4 10m", 28180, "USB", 4, "FT4", 0, null),
    DecoderPreset("RTTY 80m", 3580, "USB", 4, "RTTY", 0, 45.45),
    DecoderPreset("RTTY 40m", 7045, "USB", 4, "RTTY", 0, 45.45),
    DecoderPreset("RTTY 20m", 14080, "USB", 4, "RTTY", 0, 45.45),
    DecoderPreset("RTTY 15m", 21080, "USB", 4, "RTTY", 0, 45.45),
    DecoderPreset("RTTY 10m", 28080, "USB", 4, "RTTY", 0, 45.45),
    DecoderPreset("PINNEBERG DDK 2", 4583, "USB", 4, "RTTY", 0, 50.0),
    DecoderPreset("PINNEBERG DDH 7", 7646, "USB", 4, "RTTY", 0, 50.0),
    DecoderPreset("PINNEBERG DDK 9", 10101, "USB", 4, "RTTY", 0, 50.0),
    DecoderPreset("PINNEBERG DDH 9", 11039, "USB", 4, "RTTY", 0, 50.0),
    DecoderPreset("PINNEBERG DDH 8", 14467, "USB", 4, "RTTY", 0, 50.0),
    DecoderPreset("JAPAN JMH Tokyo 3620.6", 3621, "USB", 4, "WEFAX", -400, null),
    DecoderPreset("CHINA XSQ Guangzhou 4197.85", 4198, "USB", 4, "WEFAX", -150, null),
    DecoderPreset("SOUTH KOREA HLL2 Seoul 5855.6", 5856, "USB", 4, "WEFAX", -400, null),
    DecoderPreset("THAILAND HSW64 Bangkok 7393.1", 7393, "USB", 4, "WEFAX", 100, null),
    DecoderPreset("SOUTH KOREA HLL2 Seoul 7431.6", 7432, "USB", 4, "WEFAX", -400, null),
    DecoderPreset("JAPAN JMH Tokyo 7793.1", 7793, "USB", 4, "WEFAX", 100, null),
    DecoderPreset("GERMANY DDK3 Hamburg 7878.1", 7878, "USB", 4, "WEFAX", 100, null),
    DecoderPreset("CHINA XSQ Guangzhou 8410.6", 8411, "USB", 4, "WEFAX", -400, null),
    DecoderPreset("USA NMC Pt Reyes 8680.1", 8680, "USB", 4, "WEFAX", 100, null),
    DecoderPreset("SOUTH KOREA HLL2 Seoul 9163.1", 9163, "USB", 4, "WEFAX", 100, null),
    DecoderPreset("USA KVM70 Honolulu 9980.6", 9981, "USB", 4, "WEFAX", -400, null),
    DecoderPreset("AUSTRALIA VMC 11028.1", 11028, "USB", 4, "WEFAX", 100, null),
    DecoderPreset("CHINA XSQ Guangzhou 12627.35", 12627, "USB", 4, "WEFAX", 350, null),
    DecoderPreset("USA NMC Pt Reyes 12784.1", 12784, "USB", 4, "WEFAX", 100, null),
    DecoderPreset("AUSTRALIA VMC 13918.1", 13918, "USB", 4, "WEFAX", 100, null),
    DecoderPreset("JAPAN JMH Tokyo 13986.6", 13987, "USB", 4, "WEFAX", -400, null),
    DecoderPreset("NAVTEX 518 kHz International", 517, "USB", 4, "NAVTEX", 0, null),
    DecoderPreset("NAVTEX 490 kHz National", 489, "USB", 4, "NAVTEX", 0, null),
    DecoderPreset("NAVTEX 4208.5 kHz HF", 4209, "USB", 4, "NAVTEX", 0, null),
    DecoderPreset("PSK31 160m", 1838, "USB", 4, "PSK31", 0, 31.25),
    DecoderPreset("PSK31 80m", 3580, "USB", 4, "PSK31", 0, 31.25),
    DecoderPreset("PSK31 40m 7040", 7040, "USB", 4, "PSK31", 0, 31.25),
    DecoderPreset("PSK31 40m 7070", 7070, "USB", 4, "PSK31", 0, 31.25),
    DecoderPreset("PSK31 40m R2", 7080, "USB", 4, "PSK31", 0, 31.25),
    DecoderPreset("PSK31 30m 10140", 10140, "USB", 4, "PSK31", 0, 31.25),
    DecoderPreset("PSK31 30m 10142", 10142, "USB", 4, "PSK31", 0, 31.25),
    DecoderPreset("PSK31 20m", 14070, "USB", 4, "PSK31", 0, 31.25),
    DecoderPreset("PSK31 17m", 18100, "USB", 4, "PSK31", 0, 31.25),
    DecoderPreset("PSK31 15m", 21070, "USB", 4, "PSK31", 0, 31.25),
    DecoderPreset("PSK31 12m", 24920, "USB", 4, "PSK31", 0, 31.25),
    DecoderPreset("PSK31 10m", 28120, "USB", 4, "PSK31", 0, 31.25),
    DecoderPreset("PSK63 160m", 1840, "USB", 4, "PSK63", 0, 62.5),
    DecoderPreset("PSK63 80m", 3582, "USB", 4, "PSK63", 0, 62.5),
    DecoderPreset("PSK63 40m", 7042, "USB", 4, "PSK63", 0, 62.5),
    DecoderPreset("PSK63 30m", 10142, "USB", 4, "PSK63", 0, 62.5),
    DecoderPreset("PSK63 20m", 14072, "USB", 4, "PSK63", 0, 62.5),
    DecoderPreset("PSK63 17m", 18097, "USB", 4, "PSK63", 0, 62.5),
    DecoderPreset("PSK63 15m", 21072, "USB", 4, "PSK63", 0, 62.5),
    DecoderPreset("PSK63 12m", 24917, "USB", 4, "PSK63", 0, 62.5),
    DecoderPreset("PSK63 10m", 28072, "USB", 4, "PSK63", 0, 62.5),
    DecoderPreset("PSK125 160m", 1840, "USB", 4, "PSK125", 0, 125.0),
    DecoderPreset("PSK125 80m", 3582, "USB", 4, "PSK125", 0, 125.0),
    DecoderPreset("PSK125 40m", 7042, "USB", 4, "PSK125", 0, 125.0),
    DecoderPreset("PSK125 30m", 10142, "USB", 4, "PSK125", 0, 125.0),
    DecoderPreset("PSK125 20m", 14072, "USB", 4, "PSK125", 0, 125.0),
    DecoderPreset("PSK125 17m", 18097, "USB", 4, "PSK125", 0, 125.0),
    DecoderPreset("PSK125 15m", 21072, "USB", 4, "PSK125", 0, 125.0),
    DecoderPreset("PSK125 12m", 24917, "USB", 4, "PSK125", 0, 125.0),
    DecoderPreset("PSK125 10m", 28072, "USB", 4, "PSK125", 0, 125.0),
    DecoderPreset("HF APRS 30m 10147.6", 10148, "USB", 4, "HFAPRS", -400, 300.0),
    DecoderPreset("HF APRS 40m AU 7045.2", 7045, "USB", 4, "HFAPRS", 200, 300.0),
    DecoderPreset("HF APRS 20m AU 14103", 14103, "USB", 4, "HFAPRS", 0, 300.0),
    DecoderPreset("SSTV 80m EU", 3735, "LSB", 4, "SSTV", 0, null),
    DecoderPreset("SSTV 80m US", 3845, "LSB", 4, "SSTV", 0, null),
    DecoderPreset("SSTV 40m EU", 7165, "LSB", 4, "SSTV", 0, null),
    DecoderPreset("SSTV 40m US", 7171, "LSB", 4, "SSTV", 0, null),
    DecoderPreset("SSTV 20m", 14230, "USB", 4, "SSTV", 0, null),
    DecoderPreset("SSTV 15m", 21340, "USB", 4, "SSTV", 0, null),
    DecoderPreset("SSTV 10m", 28680, "USB", 4, "SSTV", 0, null),
    DecoderPreset("OLIVIA 160m R1", 1838, "USB", 4, "OLIVIA", -500, 31.25),
    DecoderPreset("OLIVIA 160m R2", 1826, "USB", 4, "OLIVIA", -500, 31.25),
    DecoderPreset("OLIVIA 80m", 3582, "USB", 4, "OLIVIA", -500, 31.25),
    DecoderPreset("OLIVIA 40m R2", 7039, "USB", 4, "OLIVIA", 0, 31.25),
    DecoderPreset("OLIVIA 40m R1", 7042, "USB", 4, "OLIVIA", -500, 31.25),
    DecoderPreset("OLIVIA 40m ALT", 7071, "USB", 4, "OLIVIA", 0, 31.25),
    DecoderPreset("OLIVIA 30m", 10142, "USB", 4, "OLIVIA", -500, 31.25),
    DecoderPreset("OLIVIA 20m", 14071, "USB", 4, "OLIVIA", 0, 31.25),
    DecoderPreset("OLIVIA 17m", 18101, "USB", 4, "OLIVIA", 0, 31.25),
    DecoderPreset("OLIVIA 15m", 21071, "USB", 4, "OLIVIA", 0, 31.25),
    DecoderPreset("OLIVIA 12m", 24921, "USB", 4, "OLIVIA", 0, 31.25),
    DecoderPreset("OLIVIA 10m", 28121, "USB", 4, "OLIVIA", 0, 31.25),
    DecoderPreset("CONTESTIA 160m", 1842, "USB", 4, "CONTESTIA", -500, 31.25),
    DecoderPreset("CONTESTIA 80m", 3582, "USB", 4, "CONTESTIA", -500, 31.25),
    DecoderPreset("CONTESTIA 40m", 7042, "USB", 4, "CONTESTIA", -500, 31.25),
    DecoderPreset("CONTESTIA 30m", 10142, "USB", 4, "CONTESTIA", -500, 31.25),
    DecoderPreset("CONTESTIA 20m", 14072, "USB", 4, "CONTESTIA", -500, 31.25),
    DecoderPreset("CONTESTIA 17m", 18102, "USB", 4, "CONTESTIA", -500, 31.25),
    DecoderPreset("CONTESTIA 15m", 21072, "USB", 4, "CONTESTIA", -500, 31.25),
    DecoderPreset("CONTESTIA 12m", 24922, "USB", 4, "CONTESTIA", -500, 31.25),
    DecoderPreset("CONTESTIA 10m", 28122, "USB", 4, "CONTESTIA", -500, 31.25),
    DecoderPreset("WSPR 160m", 1837, "USB", 4, "WSPR", -400, 375.0 / 256.0),
    DecoderPreset("WSPR 80m", 3569, "USB", 4, "WSPR", -400, 375.0 / 256.0),
    DecoderPreset("WSPR 60m", 5287, "USB", 4, "WSPR", 200, 375.0 / 256.0),
    DecoderPreset("WSPR 40m", 7039, "USB", 4, "WSPR", -400, 375.0 / 256.0),
    DecoderPreset("WSPR 30m", 10139, "USB", 4, "WSPR", -300, 375.0 / 256.0),
    DecoderPreset("WSPR 20m", 14096, "USB", 4, "WSPR", -400, 375.0 / 256.0),
    DecoderPreset("WSPR 17m", 18105, "USB", 4, "WSPR", -400, 375.0 / 256.0),
    DecoderPreset("WSPR 15m", 21095, "USB", 4, "WSPR", -400, 375.0 / 256.0),
    DecoderPreset("WSPR 12m", 24925, "USB", 4, "WSPR", -400, 375.0 / 256.0),
    DecoderPreset("WSPR 10m", 28125, "USB", 4, "WSPR", -400, 375.0 / 256.0),
    DecoderPreset("FELD-HELL FHC 160m", 1842, "USB", 4, "FELDHELL", 0, 122.5),
    DecoderPreset("FELD-HELL 80m", 3583, "USB", 4, "FELDHELL", -500, 122.5),
    DecoderPreset("FELD-HELL 40m", 7043, "USB", 4, "FELDHELL", -500, 122.5),
    DecoderPreset("FELD-HELL 30m", 10143, "USB", 4, "FELDHELL", -500, 122.5),
    DecoderPreset("FELD-HELL 20m", 14073, "USB", 4, "FELDHELL", -500, 122.5),
    DecoderPreset("FELD-HELL 17m", 18103, "USB", 4, "FELDHELL", -500, 122.5),
    DecoderPreset("FELD-HELL 15m", 21073, "USB", 4, "FELDHELL", -500, 122.5),
    DecoderPreset("FELD-HELL 12m", 24923, "USB", 4, "FELDHELL", -500, 122.5),
    DecoderPreset("FELD-HELL 10m", 28073, "USB", 4, "FELDHELL", -500, 122.5),
    DecoderPreset("FELD-HELL FHC 20m", 14062, "USB", 4, "FELDHELL", -500, 122.5),
    DecoderPreset("FELD-HELL EU 80m", 3591, "USB", 4, "FELDHELL", -500, 122.5),
    DecoderPreset("FELD-HELL EU 40m", 7085, "USB", 4, "FELDHELL", 0, 122.5),
    DecoderPreset("FELD-HELL EU 30m", 10144, "USB", 4, "FELDHELL", 0, 122.5),
    DecoderPreset("FELD-HELL EU 20m", 14068, "USB", 4, "FELDHELL", 0, 122.5),
    DecoderPreset("JS8 160m", 1842, "USB", 4, "JS8", 0, null),
    DecoderPreset("JS8 80m", 3578, "USB", 4, "JS8", 0, null),
    DecoderPreset("JS8 40m", 7078, "USB", 4, "JS8", 0, null),
    DecoderPreset("JS8 30m", 10130, "USB", 4, "JS8", 0, null),
    DecoderPreset("JS8 20m", 14078, "USB", 4, "JS8", 0, null),
    DecoderPreset("JS8 17m", 18104, "USB", 4, "JS8", 0, null),
    DecoderPreset("JS8 15m", 21078, "USB", 4, "JS8", 0, null),
    DecoderPreset("JS8 12m", 24922, "USB", 4, "JS8", 0, null),
    DecoderPreset("JS8 CB 24", 27235, "USB", 4, "JS8", 0, null),
    DecoderPreset("JS8 CB 25", 27245, "USB", 4, "JS8", 0, null),
    DecoderPreset("JS8 10m", 28078, "USB", 4, "JS8", 0, null),
)
fun presetsFor(band: ReceiverBand): List<DecoderPreset> =
    decoderPresets.filter { band.contains(it) }.sortedWith(compareBy({ it.dialHz }, { it.label }))


/** Presentation groups, ordered by decoder name then exact dial frequency.
 * FT8 remains one preset category: actual engine selection is a separate future action.
 */
internal fun decoderPresetGroups(): List<Pair<String,List<DecoderPreset>>> =
    decoderPresets.groupBy { preset ->
        when (preset.mode) {
            "HFAPRS" -> "HF APRS / AX.25"
            "FELDHELL" -> "FELD-HELL"
            else -> preset.mode
        }
    }.toSortedMap().map { (name, presets) ->
        name to presets.sortedWith(compareBy({ it.dialHz }, { it.label }))
    }
