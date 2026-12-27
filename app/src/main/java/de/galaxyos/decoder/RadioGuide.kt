package de.galaxyos.decoder

import java.math.BigDecimal

data class RadioGuideEntry(val label:String,val hz:Long,val mode:String) {
    val kHz get() = BigDecimal.valueOf(hz,3).stripTrailingZeros().toPlainString()
}
data class RadioGuideGroup(val label:String,val entries:List<RadioGuideEntry>)

// Static guide copied from the owner's Galaxy OS Web main page reference, not live stations.
val radioGuide = listOf(
    RadioGuideGroup("Internationale Baken", listOf(
        RadioGuideEntry("20 m · IARU-Bake", 14100000L, "USB"),
        RadioGuideEntry("17 m · IARU-Bake", 18110000L, "USB"),
        RadioGuideEntry("15 m · IARU-Bake", 21150000L, "USB"),
        RadioGuideEntry("12 m · IARU-Bake", 24930000L, "USB"),
        RadioGuideEntry("10 m · IARU-Bake", 28200000L, "USB"),
    )),
    RadioGuideGroup("DWD · Wetterdaten", listOf(
        RadioGuideEntry("DWD RTTY", 3855000L, "USB"),
        RadioGuideEntry("DWD RTTY", 4583000L, "USB"),
        RadioGuideEntry("DWD RTTY", 7646000L, "USB"),
        RadioGuideEntry("DWD Wetterfax", 7880000L, "USB"),
        RadioGuideEntry("DWD RTTY", 10100800L, "USB"),
        RadioGuideEntry("DWD RTTY", 11039000L, "USB"),
        RadioGuideEntry("DWD Wetterfax", 13882500L, "USB"),
        RadioGuideEntry("DWD RTTY", 14467300L, "USB"),
    )),
    RadioGuideGroup("Zeitzeichen", listOf(
        RadioGuideEntry("WWV / WWVH", 2500000L, "AM"),
        RadioGuideEntry("WWV / WWVH", 5000000L, "AM"),
        RadioGuideEntry("WWV / WWVH", 10000000L, "AM"),
        RadioGuideEntry("WWV / WWVH", 15000000L, "AM"),
        RadioGuideEntry("WWV", 20000000L, "AM"),
        RadioGuideEntry("WWV · experimentell", 25000000L, "AM"),
    )),
    RadioGuideGroup("Kurzwellen-Rundfunkbänder", listOf(
        RadioGuideEntry("75 m", 3950000L, "AM"),
        RadioGuideEntry("60 m", 5000000L, "AM"),
        RadioGuideEntry("49 m", 6000000L, "AM"),
        RadioGuideEntry("41 m", 7300000L, "AM"),
        RadioGuideEntry("31 m", 9500000L, "AM"),
        RadioGuideEntry("25 m", 11800000L, "AM"),
        RadioGuideEntry("19 m", 15100000L, "AM"),
        RadioGuideEntry("16 m", 17500000L, "AM"),
    )),
    RadioGuideGroup("Amateurfunkbänder", listOf(
        RadioGuideEntry("80 m", 3700000L, "LSB"),
        RadioGuideEntry("40 m", 7100000L, "LSB"),
        RadioGuideEntry("20 m", 14200000L, "USB"),
        RadioGuideEntry("17 m", 18130000L, "USB"),
        RadioGuideEntry("15 m", 21285000L, "USB"),
        RadioGuideEntry("12 m", 24950000L, "USB"),
        RadioGuideEntry("10 m", 28400000L, "USB"),
    )),
    RadioGuideGroup("Mystery / Zahlensender", listOf(
        RadioGuideEntry("The Buzzer · UVB-76", 4625000L, "USB"),
        RadioGuideEntry("V32", 7910000L, "USB"),
        RadioGuideEntry("V32 Alternative", 7842000L, "USB"),
    )),
    RadioGuideGroup("Digitale Signale", listOf(
        RadioGuideEntry("HF-Daten", 10150000L, "USB"),
        RadioGuideEntry("HF-Daten", 14070000L, "USB"),
        RadioGuideEntry("HF-Daten", 21070000L, "USB"),
    )),
)
