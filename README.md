# Galaxy OS App

Eigenständige Android-Begleit-App für die Empfangsdecoder von [Galaxy OS](https://github.com/firetvstick2k2-afk/Galaxy-OS) auf dem ATS Mini.

**Entwicklungsstand 0.1.0:** Android-Grundgerüst; noch keine aktive Funkgeräteverbindung, keine Live-Daten und keine Fernsteuerung. Kurzwellenfreunde bleibt das separate Radio-, DX- und Logbuch-Cockpit.

## Ziel

- Empfang, Dekodierung und Ton bleiben auf dem ATS Mini.
- Die App zeigt reale Decoderergebnisse und das Live-Spektrum; Bedienung später über eine lokale, ausdrücklich aktivierte Sitzung.
- Bei einer Remote-Decoder-Sitzung soll das Gerät auf eine sparsame Statusansicht wechseln und bei Trennung den bisherigen Zustand wiederherstellen.
- Keine Cloud-Verbindung, keine Sendeoption und keine Hardwaremodifikation.

## Entwicklung

Arbeitsbranch: `development`. Main nur nach ausdrücklicher Freigabe. Die endgültige Gestaltung wird gemeinsam nach dem Grundgerüst festgelegt. Details, Aufgaben und Grenzen: [Entwicklungsplan](docs/DEVELOPMENT.md).

## Android-Grundgerüst

Kotlin, Jetpack Compose, Android 8.0+ (API 26), API 35, JDK 17, AGP 8.7.3, Gradle 8.9. Eigene App-ID `de.galaxyos.decoder`.

Projekt in Android Studio importieren oder mit installiertem Gradle 8.9 und Android SDK 35 öffnen. Noch kein Wrapper, Workflow, Build, signierter APK oder Release eingerichtet. Builds und Tests erst nach Freigabe.
