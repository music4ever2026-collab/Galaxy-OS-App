# Galaxy OS App

Eigenständige Android-Begleit-App für die Empfangsdecoder von [Galaxy OS](https://github.com/firetvstick2k2-afk/Galaxy-OS) auf dem ATS Mini.

**Entwicklungsstand 0.1.0:** Android-Grundgerüst mit Radio-, Dekoder- und Map-Reitern; noch keine aktive Funkgeräteverbindung, keine Live-Daten und keine Fernsteuerung. Kurzwellenfreunde bleibt das separate Radio-, DX- und Logbuch-Cockpit.

## Ziel

- Empfang, Dekodierung und Ton bleiben auf dem ATS Mini.
- Die App zeigt reale Decoderergebnisse und das Live-Spektrum; Bedienung später über eine lokale, ausdrücklich aktivierte Sitzung.
- Bei einer Remote-Decoder-Sitzung soll das Gerät auf eine sparsame Statusansicht wechseln und bei Trennung den bisherigen Zustand wiederherstellen.
- Keine Cloud-Verbindung, keine Sendeoption und keine Hardwaremodifikation.

## Entwicklung

Arbeitsbranch: `development`. Main nur nach ausdrücklicher Freigabe. Das erste Cockpit-Design ist gemeinsam festgelegt: einheitlich LCD-dunkles Galaxy-OS-Design mit blauen Rahmen, Verbindungsknopf in der Kopfzeile, analoges Nadelinstrument, Dot-Matrix-Frequenz und drei Reiter. Details, Aufgaben und Grenzen: [Entwicklungsplan](docs/DEVELOPMENT.md).

## Cockpit

- **Radio:** analoges RSSI-Zeigerinstrument, Dot-Matrix-LCD, ein VFO, Frequenz-/Modusvorgabe, Speicher, die 40 Web-Frequenzreferenzen, UKW-/Allband-Scanner und Geräteinfos. Remote-Aktionen gesperrt.
- **Dekoder:** Scrollbares Frequenz-Dropdown mit 16 Decoder-Kategorien und 152 tatsächlichen Decoder-Presets der Firmware #231 inklusive Untermodi und BFO. Großer Waterfall-Platzhalter und Bereich für reale dekodierte Daten.
- **Map:** echte Natural-Earth-Küstenkarte offline, Welt/Europa, vorbereitete Stations-/Entfernungsdarstellung ohne erfundene Standorte.

## Android-Grundgerüst

Kotlin, Jetpack Compose, Android 8.0+ (API 26), API 35, JDK 17, AGP 8.7.3, Gradle 8.9. Eigene App-ID `de.galaxyos.decoder`.

Projekt in Android Studio importieren oder mit installiertem Gradle 8.9 und Android SDK 35 öffnen. Erster freigegebener Preview-Workflow auf development (Gradle 8.9, Unit-Tests, Debug-APK, APK-/SHA-Prüfung). Die Test-APK trägt die separate ID `de.galaxyos.decoder.preview` und eine temporäre Debug-Signatur; sie ist ausdrücklich kein offizieller oder dauerhaft updatefähiger Release. Keine Firmwareverbindung. Der Buildstatus wird erst nach tatsächlichem Run als erfolgreich dokumentiert.
