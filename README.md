# Galaxy OS App

Eigenständige Android-Begleit-App für die Empfangsdecoder von [Galaxy OS](https://github.com/firetvstick2k2-afk/Galaxy-OS) auf dem ATS Mini.

**Entwicklungsstand 0.1.6 (Hintergrund- und Waterfall-Preview):** Radio-, Dekoder- und Map-Reiter mit lokaler Anbindung an Galaxy OS 1.1; bestätigte Abstimmung, Modulation, Schritt und Lautstärke nach ausdrücklicher Freigabe. Benannte Speicher, Geräteinformationen sowie UKW- und Allband-Spektrumscanner über die vorhandenen Web-Endpunkte. Mit neuer Galaxy-OS-Entwicklungsfirmware: automatisch verbundene, versteckte CONNECTED-Ansicht und echte Live-Audio-FFT im Dekoder-Reiter. Direkte Decoder-Vorwahl stimmt Frequenz/Modulation ab; dekodierte Daten und Decoderstart folgen getrennt. Kurzwellenfreunde bleibt das separate Radio-, DX- und Logbuch-Cockpit.

## Ziel

- Empfang, Dekodierung und Ton bleiben auf dem ATS Mini.
- Die App zeigt zunächst reale Audio-FFT-Zeilen; echte Decoderergebnisse und Decodersteuerung folgen über eine lokale Sitzung.
- Beim Verbinden mit kompatibler Firmware wechselt das Gerät in eine sparsame, nicht auswählbare CONNECTED-Ansicht; das vorherige Layout kehrt bei Trennung zurück.
- Keine Cloud-Verbindung, keine Sendeoption und keine Hardwaremodifikation.

## Entwicklung

Arbeitsbranch: `development`. Main nur nach ausdrücklicher Freigabe. Das erste Cockpit-Design ist gemeinsam festgelegt: einheitlich LCD-dunkles Galaxy-OS-Design mit blauen Rahmen, Verbindungsknopf in der Kopfzeile, analoges Nadelinstrument, Dot-Matrix-Frequenz und drei Reiter. Details, Aufgaben und Grenzen: [Entwicklungsplan](docs/DEVELOPMENT.md).

## Cockpit

- **Radio:** analoges RSSI-Zeigerinstrument, Dot-Matrix-LCD, ein VFO, Frequenz-/Modusvorgabe, Speicher, die 40 Web-Frequenzreferenzen, UKW-/Allband-Scanner und Geräteinfos. Echte Frequenz, Empfangspegel, Band, Betriebsart, Stereo, RDS/Radiotext, PTY, SNR und Lautstärke aus der bestehenden Webschnittstelle; Analogzeiger mit schneller, weicher 240-ms-Bewegung und einzelnen LCD-Dezimalpunkten; Radio-Steuerung separat freigebbar, echte RSSI-Spektrum-Messungen mit antippbaren Messpunkten und Signalspitzen.
- **Dekoder:** Scrollbares Frequenz-Dropdown mit 16 Decoder-Kategorien und 152 tatsächlichen Decoder-Presets der Firmware #231 inklusive Untermodi und BFO. Großes Live-Audio-Spektrum und Waterfall mit echten 256 FFT-Bins (neue Firmware); dekodierte Daten bleiben bis zur gesonderten Anbindung leer.
- **Map:** echte Natural-Earth-Küstenkarte offline, Welt/Europa, vorbereitete Stations-/Entfernungsdarstellung ohne erfundene Standorte.

## Android-Grundgerüst

Kotlin, Jetpack Compose, Android 8.0+ (API 26), API 35, JDK 17, AGP 8.7.3, Gradle 8.9. Eigene App-ID `de.galaxyos.decoder`.

Projekt in Android Studio importieren oder mit installiertem Gradle 8.9 und Android SDK 35 öffnen. Erster freigegebener Preview-Workflow auf development (Gradle 8.9, Unit-Tests, Debug-APK, APK-/SHA-Prüfung). Die Test-APK trägt die separate ID `de.galaxyos.decoder.preview` und eine temporäre Debug-Signatur; sie ist ausdrücklich kein offizieller oder dauerhaft updatefähiger Release. Keine Firmwareänderung. Der Buildstatus wird erst nach tatsächlichem Run als erfolgreich dokumentiert.


## Lokale Live-Anzeige und Radio-Steuerung (Preview)

1. ATS Mini mit Galaxy OS 1.1 im eigenen WLAN/Hotspot verbinden, Webcontroller aktivieren.
2. In der App oben rechts **Verbinden** antippen. Die App sucht den Galaxy-OS-mDNS-Dienst (maximal acht Sekunden); alternativ die am Gerät angezeigte private IPv4-Adresse eingeben.
3. Falls das Gerät eine Web-Anmeldung verlangt, die eigenen Zugangsdaten nur im vertrauenswürdigen lokalen WLAN eingeben. HTTP ist unverschlüsselt; die App speichert die Zugangsdaten nicht.
4. Live-Daten erscheinen nach gültiger Antwort. Frequenz am Gerät ändern und Messwerte bzw. Radiotext beobachten. Beim Trennen, App-Verlassen oder Verbindungsfehler werden die Live-Werte gelöscht.

Lesende GET-Anfragen nutzen die vorhandenen Endpunkte /rds.json und /radio/tune-status.json. Nur nach bewusstem Aktivieren der Fernsteuerung dürfen Frequenz/Modulation, Step und Lautstärke per lokalem POST gesteuert werden. Die App wartet auf echte Rückmeldung des Geräts; kein erneuter Versand bei ausbleibender Bestätigung. Beim Ausschalten, Tabwechsel oder App-Hintergrund werden keine weiteren Befehle gesendet. Ein bereits angenommener Befehl kann am Radio noch ausgeführt werden. Kein Portscan, keine Cloud, kein Upload, kein Funk-Sendebefehl. 
Preview #4 ist am tatsächlichen ATS Mini live bestätigt. Preview #5 ist vom Nutzer als funktionierend bestätigt; die Nadel läuft deutlich flüssiger. Einzelne Befehls-/Fehlerszenarien bleiben gesondert zu prüfen. Die Firmware muss dafür nicht neu geflasht werden.

### Radio-Steuerung
- Mit dem ATS Mini verbinden und im Radio-Reiter den Schalter **ATS Mini-Fernsteuerung** einschalten.
- Frequenz mit Punkt und Betriebsart vorgeben, dann **Frequenz einstellen**. Step übernimmt die am ATS Mini konfigurierte Schrittweite.
- Lautstärkeregler sendet genau einen gewählten Wert bei Loslassen. Die tatsächliche Lautstärke wird erst nach Rückmeldung angezeigt.
- Bei Fehler oder fehlender Rückmeldung wird die Freigabe beendet; kein automatischer erneuter Befehl. Decoder-Fernsteuerung bleibt offen; Live-Audio-FFT benötigt die passende neue Firmware.

### Speicher und Spektrum
- Im Senderspeicher die benannten Einträge vom Mini lesen. Bei freigegebener Fernsteuerung führt ein Tipp auf einen Eintrag zur bestätigten Abstimmung; keine Speicheränderung.
- Frequenzsammlung: eine der 40 Referenzen auswählen und die Vorgabe gezielt abstimmen.
- UKW-Spektrumscanner: Bereich im 100-kHz-Raster. Allband: AM, USB oder LSB, bis 1000 kHz Spanne mit 5–1000 kHz Schrittweite. Start bewusst auslösen, abschließende echte RSSI-/SNR-Messpunkte abwarten; gelbe Punkte markieren lokale Signalspitzen, keine Senderidentifizierung. Antippen stimmt auf einen vorhandenen Messpunkt ab. Fehlende Messpunkte werden nicht ergänzt.
- Die Firmware restauriert nach erfolgreichem Sweep den ursprünglichen Empfang. Die App hat keine Remote-Stoppfunktion: **Anzeige beenden** stoppt das Abfragen, nicht den möglichen laufenden Scan am Gerät. Bei Bedarf direkt am Mini abbrechen.
- Geräteinfos nur auf ausdrücklichen Abruf; Original-Webcontroller öffnet die bestätigte lokale IP. Konfiguration/OTA/Patches dort belassen. Keine neue Firmware, keine weiteren Berechtigungen.
- Ein Frequenzbereichs-Sweep ist **kein Echtzeit-Audio-FFT/Waterfall**. Laufende Audio-FFT separat im Decoder-Reiter; Decoderergebnisse später.


### Remote-Ansicht und Live-Audio-Waterfall
Mit der dazugehörigen neuen Galaxy OS Dev-Firmware (nicht unveränderte 1.1) erscheint nach **Verbinden** automatisch auf dem Mini die schlichte CONNECTED-Ansicht. Sie ist nicht als lokales Layout auswählbar. Im Radio- und Map-Reiter bleibt die rechenintensive Audio-FFT des Remote-Views aus; im Dekoder-Reiter fordert die App vorhandene Audio-Waterfall-Zeilen an. Der Mini spielt weiterhin seinen normalen Ton. Der große Verlauf auf dem Handy behält echte ältere Zeilen bei Übertragungslücken; fehlende Zeilen werden dunkelgrau markiert. Die Zacken-Spektrumkurve ist optional und standardmäßig ausgeblendet. Er verwendet ausschließlich echte relative FFT-Intensität (0–2 kHz Audio, keine HF-Bandbreite und keine kalibrierten dBµV). Keine Roh-Audioübertragung, kein künstliches Spektrum und kein neuer Decoderbetrieb.
Trennen, App-Beenden, Bedienung am Encoder oder 12 Sekunden ohne berechtigten Kontakt beenden die Anzeige am Mini. Beim Wechsel zur Kamera oder Minimieren bleiben die bestätigte Geräteverbindung und die angeforderte FFT über einen lokalen Android-Connected-Device-Dienst erhalten, ohne weitere Fernsteuerbefehle. Die gespeicherte lokale Layoutwahl und Helligkeit bleiben unverändert. Kein automatischer Wiederstart nach lokaler Übernahme. Der vorherige Radio-Steuerungsschalter bleibt separat; im alten Firmwarestand sind Radio/Speicher/Scanner weiterhin verfügbar, die neue Ansicht und FFT jedoch nicht.

Bei verbundener App stimmt die bewusste Auswahl eines Decoder-Presets direkt den Empfang auf die gültige Frequenz/Modulation ab, bestätigt mit der bisherigen Radio-API. Keine automatische Abstimmung beim App-Start oder Wiederherstellen der Auswahl; die beiden niedrigen NAVTEX-SSB-Frequenzen bleiben mit der vorhandenen Web-API noch gesperrt. Die direkte Abstimmung bleibt von einem ausdrücklich angeforderten FT8-Start getrennt.

Die echte Waterfall-Zeilenfolge wird am Handy über ein GPU-gezeichnetes Bild pro Messpaket animiert statt bei jeder Zeile die gesamte Oberfläche neu zu zeichnen. Fehlende Zeilen bleiben als Übertragungslücken erkennbar. Vorschau unterstützt bis 24 Zeilen pro Firmware-Paket; bestehende #232 liefert weiter bis 12. Der sichtbare Connected-Device-Vordergrunddienst läuft nur nach bewusstem Verbinden und kann über Trennen/App-Beenden bzw. Android gestoppt werden. Sichtbarkeit der Benachrichtigung unterliegt Androids Systemeinstellungen; keine Kamera-, Mikrofon-, Orts- oder Speicherberechtigung. Bei Prozessverlust endet die Mini-Sitzung nach ihrem bestehenden 12-s-Lease.


### FT8-Vorschau (Firmware #233 und neuer)
FT8 ORIGINAL/FFT verwenden die vorhandene ATS-Routine mit bestätigter Frequenz und Modulation; Start und Stopp ausdrücklich in der App. Echte ATS-Ergebnisse mit Rufzeichen, SNR, UTC, Score, LDPC und der dort vorhandenen Länderzuordnung (Flagge nur bei bekanntem ISO-Land; keine genaue Standortbestimmung). Großansicht im Querformat. Der bestehende FT8-Wasserfall wird aus tatsächlichen ATS-Daten angezeigt; ältere Firmware behält Radio/Scanner und ggf. Audio-FFT, kein FT8-Fernstart. Geräte- und Empfangstest stehen aus.


### FT8-Feinschliff (Preview #11)
Vier neueste Nachrichten im Hoch- und Querformat. Optionaler lokaler Textlog im Android-Downloads-Ordner (ab Android 10; bewusst starten/stoppen, ab Start bzw. den noch vorliegenden Meldungen, auch bei minimierter App; keine zusätzliche Speicherberechtigung). Die Frequenzanzeigen sind testweise blaue Siebensegment-LCDs. Das FT8-Spektrum nutzt die echten ATS-Magnituden mit relativer blau/cyan/gelb/weißer Anzeige, festen Zeilen und scrollender GPU-Darstellung; Slotwechsel markiert, keine erfundenen Daten. FT8-Palette und Anzeige verändern nicht den Decoder. Die tatsächliche FFT-Datenrate bleibt die des FT8-Engines. Lautstärke auch im Decoder und Querformat; bei laufendem FT8 mit Firmware #234+ ausschließlich ein bestätigter Lautstärkebefehl pro Loslassen des Reglers. Keine automatische Änderung. #233 ORIGINAL-Praxistest mit echten Nachrichten und null gemeldeten Audio-Lücken erfolgreich; weitere Tests offen. Rufzeichen/Land im Telegramm sind nicht zwingend der Sender (gerichtete Meldungen).


### Preview #13 – Decoder-Cockpit ohne Live-Waterfall
Auf Wunsch von Andre keine Live-Audio-/FT8-Wasserfallanzeige und keine FFT-Abfragen mehr, auch nicht im Hintergrund. Die App sendet immer X-Galaxy-App-FFT: 0; die beiden Waterfall-URLs wurden aus der HTTP-Allowlist entfernt. Der Mini nutzt bei aktivem FT8 weiterhin seine unveränderte Decoder-Routine; die App zeigt nur echte Empfangsdaten, Nachrichten, Länder-Präfixe, Locator im Telegramm, Score, LDPC, Slot, Offset und SNR. Vier aktuelle Karten, im Querformat als adaptive Kacheln, mit Lautstärke/Log/Stopp. Radio-Spektrumscanner (endliche Messungen), S-Meter, Siebensegment und alle bestehenden Radiofunktionen bleiben unverändert. Firmware #234 kann weiter verwendet werden. Lokaler ATS-Waterfall bleibt erhalten; ein Watchdog bei gleichzeitig lokalem Waterfall und AP ist separat zu untersuchen.


### Preview #14 – FT8-Vollbildliste / QTH
Im Querformat eine kompakte, scrollbare Liste mit feststehender Kopfzeile und bis zu 64 aktuell empfangenen Meldungen. Im Hochformat weiterhin vier Karten. Flagge/Land werden aus dem wahrscheinlichen Sende-Rufzeichen eines erkannten FT8-Standardtelegramms (CQ oder gerichtete Meldung) anhand der vorhandenen ATS-Präfixgruppen angezeigt; unbekannte oder mehrdeutige Formate bleiben neutral. Rufzeichen und Locator werden nicht verwechselt, RR73 ist eine Bestätigung, kein Locator. Eigener QTH per 4-/6-stelligem Maidenhead lokal einstellbar. Nur bei vorhandenem Sender-Locator und QTH ungefähre Großkreisentfernung zum Feldmittelpunkt. Map zeigt die Sender aus dem aktuellen begrenzten Empfangsverlauf mit tatsächlichem übermittelten Locator, keine erfundenen Länder-Mittelpunkte. Log speichert das erkannte Sende-Rufzeichen, Land, Locator sowie tatsächliches Telegramm. Kein Live-Waterfall, keine zusätzlichen Firmware-Abfragen, keine Firmware-Änderung. Lautstärke/Log/Stopp beibehalten.


### Preview #15 – Empfangsstatus und Piratenflagge
Bei FT8 zeigt die kompakte Empfangsübersicht den SNR der zuletzt tatsächlich dekodierten Nachricht statt des Tuner-SNR (der in SSB bei schwachem Empfang 0 melden kann). Der Tuner-RSSI bleibt echt; außerhalb FT8 weiterhin Tuner-SNR. Einzelwerte je Telegramm unverändert. Bei verlorener Geräteverbindung werden nur letzte Meldungen angezeigt, nicht fälschlich FT8 LIVE; Steuerung gesperrt. Unbekannte Präfixländer erhalten eine neutrale Piratenflagge als gewünschtes Designsymbol, ausdrücklich keine Aussage über Nationalität oder Aktivität. Keine Firmware-Änderung.


### Preview #16 – FT4 und UTC vom Handy (Firmware #235+)
FT4 nutzt die vorhandene Original-Routine des ATS Mini. Nur für eine ausdrücklich gestartete App-FT4-Sitzung darf das WLAN aktiv bleiben; FT4 benötigt gültige UTC. Wenn die Uhr fehlt und die automatische Handyzeit aktiv ist, prüft die App die lokale Übertragungsverzögerung, überträgt UTC in Millisekunden und verifiziert sie über einen erneuten Geräteabruf, bevor sie FT4 startet. Keine Uhränderung während laufender Decoder und keine Überschreibung einer vorhandenen gültigen Geräte-UTC. Bei unsicherer Zeit Hinweis auf automatische Handy-Uhr bzw. Mini-WLAN/Internet/NTP. Bestehende FT8-Funktionen und alte Firmware bleiben kompatibel; FT4 braucht #235. Kein App-Waterfall, echtes Ergebnis-Cockpit, QTH, Karte, Lautstärke und Log auch FT4. Die sichtbare FT4-Funktion ist kein Beweis erfolgreicher Funkdekodierung; Praxistest steht aus. Weitere vorhandene Decoder folgen nach individueller Ressourcen-/UTC-/Netzwerkprüfung.

### SSTV (Preview #25)
- [x] Robot36 (default) and Martin M1 use the real original Mini decoder. Seven native sideband presets, real VIS/rows/gaps, no waterfall.
- [x] Explicit complete-image retrieval only, max four RGB565 rows per request, generation and row/count validation. Display last complete image; PNG to Downloads, no new permission. Never save a partial transfer. Stop and ordinary polling may proceed between requests.
- [ ] CI and device tests: actual Robot36/Martin M1 receive, image colors/row order, WLAN gap tolerance, save, volume, stop and lease cleanup.

### WEFAX (Preview #26)
- [x] All 16 existing USB dials including fractional BFO. Existing WEFAX IOC 576/120 LPM receiver, actual sync/row count/offset/slant and dropped raster rows (not audio gap count). Manual image start/end or existing automatic sync; no waterfall.
- [x] Explicit download of the last stopped retained image (may be partial or truncated), eight grayscale rows per request, exact revision and bounds checked. View actual received raster; save full retained 904-px raster as PNG in Downloads. No new permissions or extra Mini image allocation.
- [ ] CI and device tests: actual receive, manual/automatic picture end, row orientation/truncation, download/volume/stop/lease and WLAN stability. All catalogue decoder families are now connected, pending runtime verification.

**Handoff:** All agreed remote modes are connected in source: FT8 Original/FFT, FT4, JS8 NORMAL, PSK31/63/125, Olivia/Contestia, HF APRS, WSPR, CW, RTTY, NAVTEX, Feld-Hell, SSTV Robot36/Martin M1 and WEFAX. Release verification and actual ATS Mini tests remain distinct; no synthetic decoded data.
