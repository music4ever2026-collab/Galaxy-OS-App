# Galaxy OS App

Eigenständige Android-Begleit-App für die Empfangsdecoder von [Galaxy OS](https://github.com/firetvstick2k2-afk/Galaxy-OS) auf dem ATS Mini.

**Entwicklungsstand 0.1.2 (Radio-Preview):** Radio-, Dekoder- und Map-Reiter mit lokaler Anbindung an Galaxy OS 1.1; bestätigte Abstimmung, Modulation, Schritt und Lautstärke nach ausdrücklicher Freigabe. Decoder-Datenstrom und Scanner folgen getrennt. Kurzwellenfreunde bleibt das separate Radio-, DX- und Logbuch-Cockpit.

## Ziel

- Empfang, Dekodierung und Ton bleiben auf dem ATS Mini.
- Die App zeigt reale Decoderergebnisse und das Live-Spektrum; Bedienung später über eine lokale, ausdrücklich aktivierte Sitzung.
- Bei einer Remote-Decoder-Sitzung soll das Gerät auf eine sparsame Statusansicht wechseln und bei Trennung den bisherigen Zustand wiederherstellen.
- Keine Cloud-Verbindung, keine Sendeoption und keine Hardwaremodifikation.

## Entwicklung

Arbeitsbranch: `development`. Main nur nach ausdrücklicher Freigabe. Das erste Cockpit-Design ist gemeinsam festgelegt: einheitlich LCD-dunkles Galaxy-OS-Design mit blauen Rahmen, Verbindungsknopf in der Kopfzeile, analoges Nadelinstrument, Dot-Matrix-Frequenz und drei Reiter. Details, Aufgaben und Grenzen: [Entwicklungsplan](docs/DEVELOPMENT.md).

## Cockpit

- **Radio:** analoges RSSI-Zeigerinstrument, Dot-Matrix-LCD, ein VFO, Frequenz-/Modusvorgabe, Speicher, die 40 Web-Frequenzreferenzen, UKW-/Allband-Scanner und Geräteinfos. Echte Frequenz, Empfangspegel, Band, Betriebsart, Stereo, RDS/Radiotext, PTY, SNR und Lautstärke aus der bestehenden Webschnittstelle; Analogzeiger mit schneller, weicher 240-ms-Bewegung und einzelnen LCD-Dezimalpunkten; Radio-Steuerung separat freigebbar, Scanner noch gesperrt.
- **Dekoder:** Scrollbares Frequenz-Dropdown mit 16 Decoder-Kategorien und 152 tatsächlichen Decoder-Presets der Firmware #231 inklusive Untermodi und BFO. Großer Waterfall-Platzhalter und Bereich für reale dekodierte Daten.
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
Preview #4 ist am tatsächlichen ATS Mini live bestätigt. Neue Zeigerbewegung und Steuerung müssen praktisch getestet werden. Die Firmware muss dafür nicht neu geflasht werden.

### Radio-Steuerung
- Mit dem ATS Mini verbinden und im Radio-Reiter den Schalter **ATS Mini-Fernsteuerung** einschalten.
- Frequenz mit Punkt und Betriebsart vorgeben, dann **Frequenz einstellen**. Step übernimmt die am ATS Mini konfigurierte Schrittweite.
- Lautstärkeregler sendet genau einen gewählten Wert bei Loslassen. Die tatsächliche Lautstärke wird erst nach Rückmeldung angezeigt.
- Bei Fehler oder fehlender Rückmeldung wird die Freigabe beendet; kein automatischer erneuter Befehl. Speicher, Scanner, Decoder-Fernsteuerung und FFT bleiben offen.
