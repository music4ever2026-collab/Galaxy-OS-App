package de.galaxyos.decoder

import java.util.Locale
import kotlin.math.roundToInt

/** Standard FT8 telegram interpretation; raw text always retained. The second
 * callsign is the transmitter in a directed standard message. No inference
 * for contest/free-text/hashed sender formats that cannot be resolved.
 * Reference: https://wsjt.sourceforge.io/wsjtx-main_en.html (Making QSOs). */
internal data class Ft8StationInfo(val sender:String?,val locator:String?,val country:String){
    val flag:String get()=if(country.length!=2)"" else country.map{String(Character.toChars(0x1F1E6+(it-'A')))}.joinToString("")
    val countryName:String get()=if(country.isEmpty())"Unbekannt" else
        Locale.Builder().setRegion(country).build().getDisplayCountry(Locale.GERMAN).ifBlank{country}
    val point:GeoPoint? get()=locator?.let(::locatorCenter)
    fun km(own:GeoPoint?):Int?=if(own!=null)point?.let{distanceKm(own,it).roundToInt()} else null
}
internal fun normalizeLocator(s:String):String?=s.trim().uppercase(Locale.ROOT).takeIf{it.matches(Regex("[A-R]{2}[0-9]{2}([A-X]{2})?"))}

/** Centre of a Maidenhead 4/6-character square, not street-level coordinates. */
internal fun locatorCenter(raw:String):GeoPoint?{
    val loc=normalizeLocator(raw)?:return null
    var lon=-180.0+(loc[0]-'A')*20.0+(loc[2]-'0')*2.0
    var lat=-90.0+(loc[1]-'A')*10.0+(loc[3]-'0')
    if(loc.length==6){
        lon+=(loc[4]-'A')*2.0/24+1.0/24
        lat+=(loc[5]-'A')/24.0+0.5/24
    }else{lon+=1.0;lat+=0.5}
    return GeoPoint(lat,lon)
}
private fun callToken(raw:String):String?{
    val s=raw.removeSurrounding("<",">")
    if(s=="..."||normalizeLocator(s)!=null||s=="RR73")return null
    return s.takeIf{it.matches(Regex("[A-Z0-9/]{3,15}"))&&it.any(Char::isLetter)&&it.any(Char::isDigit)}
}
private fun reportToken(s:String)=s in setOf("RRR","RR73","73")||s.matches(Regex("R?[+-][0-9]{2}"))
internal fun decodeFt8Station(text:String):Ft8StationInfo{
    val fields=text.trim().uppercase(Locale.ROOT).split(Regex("\\s+"))
    val unknown=Ft8StationInfo(null,null,"")
    if(fields.size !in 2..4)return unknown
    val senderIndex=when{
        fields[0] in setOf("CQ","QRZ","DE")->{
            if(fields[0]=="CQ"&&fields.size>=3&&fields[1].matches(Regex("[A-Z]{1,4}|[0-9]{3}")))2 else 1
        }
        callToken(fields[0])!=null||fields[0]=="<...>"->1
        else->return unknown
    }
    val sender=fields.getOrNull(senderIndex)?.let(::callToken)?:return unknown
    if(fields.size>senderIndex+2)return unknown
    val tail=fields.getOrNull(senderIndex+1)
    val loc=tail?.takeUnless{reportToken(it)}?.let(::normalizeLocator)
    if(tail!=null&&loc==null&&!reportToken(tail))return unknown
    return Ft8StationInfo(sender,loc,countryForFt8Call(sender))
}
/** Same prefix groups as Galaxy OS #234 AmberwaveFtxFlags.cpp, not a
 * verified transmitter location. Conflicting/compound prefixes remain unknown.
 * Longest explicit territory prefix wins. No online lookup. */
private val explicitPrefixes=listOf(
    "VP2E" to "AI",
    "VP2M" to "MS",
    "VP2V" to "VG",
    "VK9C" to "CC",
    "VK9N" to "NF",
    "VK9W" to "CX",
    "VK9X" to "CX",
    "3B8" to "MU",
    "3B9" to "MU",
    "VP9" to "BM",
    "PJ2" to "CW",
    "PJ4" to "BQ",
    "PJ5" to "SX",
    "PJ7" to "SX",
    "VP5" to "TC",
    "ZD7" to "SH",
    "ZD8" to "SH",
    "3D2" to "FJ",
    "EA8" to "ES",
    "EA9" to "ES",
    "EA6" to "ES",
    "KP4" to "PR",
    "KP3" to "PR",
    "KP2" to "VI",
    "KH6" to "US",
    "KH7" to "US",
    "KL7" to "US",
    "9M2" to "MY",
    "9M4" to "MY",
    "9M6" to "MY",
    "9M8" to "MY",
    "VP6" to "PN",
    "VP8" to "FK",
    "ZL7" to "NZ",
    "ZL8" to "NZ",
    "ZL9" to "NZ",
    "3W" to "VN",
    "YB" to "ID",
    "YC" to "ID",
    "YD" to "ID",
    "YE" to "ID",
    "YF" to "ID",
    "YG" to "ID",
    "YH" to "ID"
)
private val countryGroups=mapOf(
    "DE" to "DL DA DB DC DD DF DG DH DJ DK DM DO DP DQ DR",
    "GB" to "G M GM GW GI 2E 2I 2M 2W",
    "FR" to "F TM TO",
    "IT" to "I IK IZ",
    "ES" to "EA EB EC ED EE EF EG EH EA8 EA9 EA6",
    "PT" to "CT CS",
    "BE" to "ON",
    "NL" to "PA PB PC PD PE PF PG PH PI",
    "CH" to "HB HE",
    "AT" to "OE",
    "CZ" to "OK OL",
    "SK" to "OM",
    "PL" to "SP SQ SR",
    "SE" to "SM SA SB SC SD SE SF SG SH SI SJ SK SL 7S 8S",
    "DK" to "OZ",
    "NO" to "LA LB LC LD LE LF LG LH LI LJ LK LL LM LN",
    "FI" to "OH OF OG",
    "CA" to "VE VA VO VY",
    "AU" to "VK AX",
    "JP" to "JA JE JF JG JH JI JJ JK JL JM JN JO JP JQ JR",
    "NZ" to "ZL ZL7 ZL8 ZL9",
    "BR" to "PY PP PQ PR PS PT PU PV PW PX",
    "AR" to "LU LO LP LQ LR LS LT LW",
    "MX" to "XE XF 4A 4B 4C",
    "KR" to "HL DS DT D7 D8",
    "CN" to "BY BA BD BG BH BI BJ BL BT BU BW BX BZ",
    "BG" to "LZ",
    "RU" to "R RA RC RD RE RF RG RH RI RJ RK RL RM RN RO RP RQ RR RT RU RV RW RX RY RZ",
    "UA" to "UR US UT UU UV UW UX UY UZ",
    "RO" to "YO YP YQ YR",
    "HU" to "HA HG",
    "RS" to "YU YT",
    "HR" to "9A",
    "SI" to "S5",
    "ME" to "4O",
    "MD" to "ER",
    "EE" to "ES",
    "LV" to "YL",
    "LT" to "LY",
    "BY" to "EW",
    "IL" to "4X 4Z",
    "GR" to "SV SX J4",
    "MT" to "9H",
    "MY" to "9M 9W 9M2 9M6 9M8 9M4",
    "IN" to "VU AT",
    "LK" to "4S",
    "SG" to "9V",
    "TH" to "HS E2",
    "TW" to "BM BN",
    "PH" to "DU DV DW DX DY DZ 4D 4E 4F 4G 4H 4I",
    "OM" to "A4",
    "AE" to "A6",
    "QA" to "A7",
    "BH" to "A9",
    "SA" to "HZ",
    "CY" to "5B P3 ZC4",
    "MK" to "Z3",
    "TR" to "TA TB TC",
    "MA" to "CN",
    "GH" to "9G",
    "KE" to "5Z",
    "ZA" to "ZS ZT ZU",
    "CV" to "D4",
    "GM" to "C5",
    "LY" to "5A",
    "TN" to "3V",
    "DZ" to "7X",
    "MW" to "7Q",
    "ZM" to "9J",
    "TZ" to "5H",
    "JO" to "JY",
    "SY" to "YK",
    "IR" to "EP EQ",
    "PK" to "AP",
    "KW" to "9K",
    "SL" to "9L",
    "LS" to "7P",
    "VE" to "YV YY",
    "EC" to "HC HD",
    "PE" to "OA",
    "BO" to "CP",
    "CL" to "CE",
    "UY" to "CX",
    "CO" to "HK",
    "CR" to "TI TE",
    "PA" to "HP",
    "GT" to "TG",
    "SV" to "YS",
    "HN" to "HR",
    "NI" to "YN H6 H7",
    "PY" to "ZP",
    "NC" to "FK",
    "PF" to "FO",
    "FM" to "V6",
    "PW" to "T8",
    "VU" to "YJ",
    "PG" to "P2",
    "TO" to "A3",
    "WS" to "5W",
    "CK" to "ZK",
    "BN" to "V8",
    "AW" to "P4",
    "BZ" to "V3",
    "BS" to "C6",
    "KY" to "ZF",
    "JM" to "6Y",
    "DO" to "HI",
    "CU" to "CO CM",
    "BB" to "8P",
    "GY" to "8R",
    "SR" to "PZ",
    "IQ" to "YI",
    "KH" to "XU",
    "LA" to "XW",
    "BT" to "A5",
    "BD" to "S2",
    "NP" to "9N",
    "MR" to "5T",
    "NE" to "5U",
    "TG" to "5V",
    "GA" to "TR",
    "CI" to "TU",
    "BJ" to "TY",
    "ML" to "TZ",
    "BF" to "XT",
    "GN" to "3X",
    "BI" to "9U",
    "RW" to "9X",
    "ET" to "ET",
    "SD" to "ST",
    "EG" to "SU",
    "MG" to "5R",
    "NA" to "V5",
    "BW" to "A2",
    "MZ" to "C9",
    "AO" to "D2",
    "KM" to "D6",
    "LR" to "EL",
    "GW" to "J5",
    "DJ" to "J2",
    "ST" to "S9",
    "CF" to "TL",
    "CG" to "TN",
    "TD" to "TT",
    "UG" to "5X",
    "TT" to "9Y",
    "BM" to "VP9",
    "AG" to "V2",
    "GD" to "J3",
    "LC" to "J6",
    "DM" to "J7",
    "VC" to "J8",
    "CW" to "PJ2",
    "BQ" to "PJ4",
    "SX" to "PJ5 PJ7",
    "TC" to "VP5",
    "GP" to "FG",
    "MQ" to "FM",
    "GF" to "FY",
    "MU" to "3B8 3B9",
    "GI" to "ZB",
    "SH" to "ZD7 ZD8",
    "PR" to "KP4 KP3",
    "VI" to "KP2",
    "US" to "KH6 KH7 KL7",
    "MH" to "V7",
    "KN" to "V4",
    "AI" to "VP2E",
    "MS" to "VP2M",
    "VG" to "VP2V",
    "FK" to "VP8",
    "PN" to "VP6",
    "FJ" to "3D2 FJ",
    "VN" to "3W",
    "NG" to "5N 5O",
    "CD" to "9Q 9S",
    "BA" to "E7 T9",
    "SB" to "H4",
    "EH" to "S0",
    "TV" to "T2",
    "KI" to "T3",
    "SO" to "T5",
    "SM" to "T7",
    "CC" to "VK9C",
    "NF" to "VK9N",
    "CX" to "VK9W VK9X",
    "ID" to "YB YC YD YE YF YG YH"
)
private val prefixCountries=countryGroups.flatMap{(country,values)->values.split(' ').map{it to country}}.toMap()
internal fun countryForFt8Call(raw:String):String{
    val call=raw.uppercase(Locale.ROOT)
    if('/' in call||call.startsWith("BV"))return "" // conflicted in ATS source
    explicitPrefixes.firstOrNull{call.startsWith(it.first)}?.let{return it.second}
    // Numeric prefixes such as 9V or A4, then ordinary letters before the digit.
    prefixCountries[call.take(2)]?.let{if(call.take(2).any(Char::isDigit))return it}
    val letters=call.takeWhile{it in 'A'..'Z'}.take(3)
    if(letters.length==2&&letters[0]=='A'&&letters[1] in 'A'..'L')return "US"
    return prefixCountries[letters]?:""
}
internal fun heardFromFt8(lines:List<Ft8Line>):List<HeardStation> =
    lines.map{decodeFt8Station(it.text)}.filter{it.sender!=null}.groupBy{it.sender!!}.map{(call,infos)->
        val loc=infos.lastOrNull{it.point!=null}
        HeardStation(call,loc?.point,loc?.locator?.let{"FT8-Sendelocator $it (ungefährer Feldmittelpunkt)"})
    }
