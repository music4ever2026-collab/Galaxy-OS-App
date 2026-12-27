package de.galaxyos.decoder

/** App-local stable IDs only, not commands or firmware protocol IDs. */
enum class DecoderKind(val id: String, val label: String, val presentation: ResultPresentation) {
    CW("cw", "CW", ResultPresentation.TEXT),
    RTTY("rtty", "RTTY", ResultPresentation.TEXT),
    FT8_ORIGINAL("ft8-original", "FT8 ORIGINAL", ResultPresentation.MESSAGES),
    FT8_FFT("ft8-fft", "FT8 FFT", ResultPresentation.MESSAGES),
    NAVTEX("navtex", "NAVTEX", ResultPresentation.TEXT),
    WEFAX("wefax", "WEFAX", ResultPresentation.IMAGE),
    JS8("js8", "JS8", ResultPresentation.MESSAGES),
    PSK("psk", "PSK31/63/125", ResultPresentation.TEXT),
    HF_APRS("hf-aprs", "HF APRS / AX.25", ResultPresentation.MESSAGES),
    SSTV("sstv", "SSTV / MARTIN M1 / ROBOT36", ResultPresentation.IMAGE),
    OLIVIA("olivia", "OLIVIA / CONTESTIA", ResultPresentation.TEXT),
    WSPR("wspr", "WSPR", ResultPresentation.MESSAGES),
    FELD_HELL("feld-hell", "FELD-HELL", ResultPresentation.RASTER);

    companion object {
        fun fromId(id: String?): DecoderKind? = entries.firstOrNull { it.id == id }
    }
}

enum class ResultPresentation { TEXT, MESSAGES, IMAGE, RASTER }
