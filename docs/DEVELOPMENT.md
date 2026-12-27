# Galaxy OS App – Entwicklungsplan

Stand 27.12.2026. Auftrag von Andre: separate Decoder-App, development anlegen und Android-Grundgerüst vorbereiten. Endgültiges Design anschließend gemeinsam abstimmen.

## Paket 1 – Grundgerüst

- [x] Repo music4ever2026-collab/Galaxy-OS-App und bestehender Main-Commit `72fa8d40edfc37b674ee61d2db765cc1db3bd0be` geprüft. Einzige Datei README.md, Blob `bcbcd0de8480fc8412e9c98d2e5cb0668f6e8e22`; übrige Dateien neu.
- [x] Development von exakt diesem Main-Commit abgeleitet. Main bleibt unangetastet.
- [x] Eigenständiges Kotlin/Compose-Projekt, App-ID de.galaxyos.decoder, Version 0.1.0, minimale scrollbare Start- und Detailansichten, Ressourcen für übersetzbare UI, echte Zustandsanzeige "nicht verbunden".
- [x] Decoder-Katalog anhand des Galaxy OS Dev-Stands `edbb2c0ade03954d2591182a5d17d1a3f9b7ecb8`, Datei firmware/galaxy-os/src/menus/MenuModelDefinitions.h. Das Geräte-Menü enthält 15 Einträge einschließlich Zurück und Frequenzsammlung, also 13 Decoder-Gruppen mit weiteren Untermodi (z.B. PSK, JS8, SSTV, FTX). Untermodi und Actions je Decoder anhand tatsächlicher Firmware prüfen, nicht aus Menütext ableiten.
- [x] Katalog-Tests als Quellcode angelegt. Keine simulierten Empfangsdaten, keine Netzberechtigung, keine Hintergrunddienste. Noch kein Build, Workflow, Signatur oder APK.
- [ ] Gradle 8.9 Wrapper bzw. reproduzierbare CI einrichten, nach Freigabe erster Build sowie UI-/Gerätetest; Tests noch nicht ausgeführt.
- [ ] Gemeinsam Design bestimmen; keine endgültige Optik vorab festlegen.

## Paket 2 – sichere lokale Verbindung (geplant)

- [ ] Bestehende Galaxy-OS-Webschnittstellen und mDNS zuerst lesen; vorhandene echte Statusinformationen in einer ausschließlich lesenden, sichtbaren Sitzung anzeigen. Manuelle IP und eindeutige Geräteauswahl, keine ungefragten Scans, nur tatsächlich lokal erreichbares Ziel; keine Cloud oder Weiterleitungen.
- [ ] Decoder-Fähigkeiten per versioniertem Vertrag ermitteln, unbekannte Version/Modus bleibt unverfügbar; nie Menüindex als Remote-Befehl verwenden.
- [ ] Bounded IO, Timeouts, feste Größenlimits, keine unbegrenzten Warteschlangen, sofortiges Beenden bei Verlassen/Trennen. Keine automatischen Schreibkommandos. Authentifizierung und Transportgrenzen vor Remote-Steuerung prüfen.
- [ ] Neue Firmware-API erst separat beschließen; keine Änderung an Galaxy OS oder Kurzwellenfreunde im Grundgerüst. Bereits vorhandene Steuerung ist keine Decoder-Streaming-API.

## Paket 3 – erste Remote-Decoder-Sitzung (geplant)

- [ ] Zuerst einen kleinen Textdecoder auswählen; getrennte Zustände für Verbindung, bestätigte Sitzung, Ergebnisse, Fehler und Stopp. Eindeutige Sitzung und tatsächliche Bestätigung, Ergebnisse mit Frequenz, Modus, Sequenz und gültiger Zeit soweit vorhanden; keine erfundenen Daten.
- [ ] ATS Mini bleibt Empfänger und Decoder, Ton spielt weiterhin lokal. Nur begrenzte Ergebnis-/Messwertframes zum Handy. Einfaches lokales Frequenz-/Decoder-/Verbindungsstatus-Layout erst nach ausdrücklich gestarteter Remote-Sitzung. Lokaler Abbruch jederzeit, definierte Rückkehr zu vorherigem VFO und Layout, Lease/Timeout bei Verbindungsverlust; keine konkurrierende Besitznahme.
- [ ] WLAN-Verhalten im laufenden Decoder ist gesondertes Risiko: bestehende Offline-Decoder und deren Suspend/Restore unverändert lassen. CPU/Heap/Stack, Watchdog, ADC/WLAN und tatsächlichen Verbrauch mit Gerätetest messen. Keine Abschaltung des Watchdogs, Änderungen an DSP, Sampling, Audio-Capture, Slot-Lifecycle nur mit gesonderter Freigabe.
- [ ] Ausgewählte Decoder nacheinander integrieren, Actions und Untermodi nur nach Capability-Bestätigung; Text, Nachrichten, Raster und Bilder mit strikt begrenztem Speicher. Empfangsprotokolle lokal und explizit exportierbar.
- [ ] Echtes kontinuierliches Audio-Spektrum/Waterfall erst mit bestätigten Messwertframes, korrekter Bandbreiten-/Achsenangabe und begrenzter Aktualisierung. Kein künstliches Spektrum und keine Gleichsetzung mit endlichem RF-Sweep.

## Arbeitsregeln

Ausschließlich development, korrekten Branch und Datei-/Blob-SHAs vor Änderung prüfen. Änderungen und offene Punkte dokumentieren. Keine Builds, Actions, Releases oder Flash-/Hardwaretests ohne Freigabe. Keine Delegation an Work/Codex. Main bleibt unangetastet. Kurzwellenfreunde bleibt die getrennte Radio-/DX-/Logbuch-App. Firmware < bestätigte DBFM-Slotgrenze; Partitionen und Bootloader bleiben unangetastet.

## Paket 1b – vom Nutzer vorgegebenes Cockpit (27.12., 17:24–17:27 MEZ)

- [x] Drei gleichwertige untere Reiter Radio, Dekoder, Map; Schwarz, tiefes Blau und kräftiges Blau. Ein VFO. Alle Register scrollen; keine endgültige Hardwareverbindung oder Simulation.
- [x] Analoges, an klassischem Zeigerinstrument orientiertes Canvas: elfenbeinfarbene Skala, Teilstriche, roter Bereich, plastischer Rahmen, Zeigerachse und Glasreflex. Skala 0–100 dBµV, keine unkalibrierte S-Einheiten-Umrechnung; im Offlinezustand ausdrücklich geparkter Zeiger. Frequenz-Dot-Matrix-LCD mit einzeln gezeichneten Punkten, keine erfundenen Ziffern im Offlinezustand.
- [x] Radio: Frequenz-/Band-/Modulationsvorgabe, Schritte, Lautstärke, Speicher, alle 40 statischen Web-Frequenzreferenzen (7 Gruppen), UKW- und Allband-Scanner-Vorgaben, RDS/PTY/RSSI/SNR/Akku/UTC/Geräteinfos. Offline keine Fake-Daten oder aktiven Fernsteuerungsbefehle; nicht verbundene Aktionen ausgegraut. Konfiguration/Updates/Patches bleiben im Original-Webcontroller, dessen Öffnen erst bei bestätigter Verbindung folgt.
- [x] Decoder: 29 tatsächliche BandManager-Bänder plus expliziter 60m-AFU-Filter; die 152 von der Firmware mit DecoderKind versehenen Frequenzpunkte aus 198 Gesamtreferenzen, aufgelöst einschließlich JS8-Presets, BFO, Modulation, Bandbreitenindex, Baud soweit konkret definiert. Nur diese expliziten Einträge sind auswählbar; keine Zuordnung freier Frequenzreferenzen zu erfundenen Dekodern. Überlappende Bandgrenzen bewusst beibehalten, 15m-Rundfunk separat, UKW leer, wenn keine Decoderfrequenz. Auswahl momentan lokal, keine Startbestätigung. Großer Waterfall-Platzhalter und separater Datenbereich; keine künstlichen FFT-Zeilen.
- [x] Offline-Welt-/Europa-Küstenkarte mit 5.070 Punkten; Natural Earth (public domain, https://www.naturalearthdata.com/about/terms-of-use/). Identisches bestehendes Kartenasset aus eigenem Kurzwellenfreunde-Repo, Blob 9427b3441c7ac26f26b797cfbdceca116c6995b0. Map-Modell berechnet Großkreiswege und Luftlinie erst mit eigenem QTH und belegtem Stationsstandort, behandelt Datumsgrenze; begrenzte visuelle Liste. Keine Standortfreigabe, Datenquelle, Funkempfangs- oder Rufzeichenortung implementiert.
- [x] Quellcode-Testfälle für Katalogzahl, BFO, JS8-CB, Bänder, Distanz, Datumsgrenze, fehlende Standortquelle. Statische Datenabgleichprüfung (152 eindeutige IDs, 40 Guide-Einträge, Kartenkoordinaten im gültigen Bereich); kein Build und keine Tests ausgeführt.
- [ ] Erster Build, tatsächliche Layoutprüfung am Handy, Instrument-Skalierung und Darstellung mit echten Messwerten. Vor Netzwerk-Implementierung die in Paket 2 dokumentierten Grenzen prüfen und Firmware-Schnittstelle gemeinsam abstimmen.
- [ ] Bei echter Decoderwahl in der App muss der passende Decoder auf dem ATS Mini bestätigt starten, anschließend Wasserfall und Ergebnisse live; bei FT8-Engine-Wahl oder mehrdeutigen Presets explizite Auswahl, kein Raten. QTH aus bestätigter Einstellung und Stationen aus echten Decoderresultaten, Locatorqualität/Standortquelle sichtbar; Weltkarte nur belegte Pfade. Kein Empfangsnachweis allein durch statische Presets oder Rufzeichen.
- Quellen: Galaxy-OS Dev edbb2c0ade03954d2591182a5d17d1a3f9b7ecb8: DecoderFrequencyList.h, Js8Presets.h, BandManager.cpp, GalaxyWebPages.h. Radio-Guide-Abgleich aus Kurzwellenfreunde development aba0a0ab245edcddbbbcf831828d364bae9e65b8 (GalaxyToolsModel.kt). Nur Galaxy-OS-App/development geändert; Main, Firmware und die Kurzwellenfreunde-App bleiben unverändert.

## Paket 1c – erster ausdrücklich freigegebener Android-Preview-Build

- [x] Andre hat am 27.12.2026 um 18:12 MEZ den Build und die selbstständige Arbeit an der Galaxy OS App freigegeben. Main bleibt unangetastet; keine Freigabe zum eigenständigen Flashen von Geräten oder für andere Projekte abgeleitet.
- [x] Workflow android-preview.yml nur development, Gradle 8.9 / JDK 17 / Android SDK 35. Unit-Tests und Debug-Build; apksigner, Package-ID, min-/target SDK, fehlende Internet-Berechtigung, SHA256 prüfen. Nach Erfolg als nicht-Latest-Preview auf exakt demselben Dev-Commit veröffentlichen; keine vorhandenen Tags/Assets überschreiben. Gradle-Wrapper noch offen.
- [x] Separate Debug-ID de.galaxyos.decoder.preview; sichtbarer Preview-Appname. Temporärer Debug-Key, bewusst keine dauerhafte Release-Signatur oder Behauptung der Updatefähigkeit. Produktivsignatur separat vor regulären Builds einrichten; private Schlüssel nie im Repository.
- [x] #2 (52143865292) vollständig grün, `:app:testDebugUnitTest :app:assembleDebug` und APK-Prüfung abgeschlossen. Exakter Preview-Commit `a59585de1bfe5d9dfa4a476ee1fcbfd3bbef3fad`. GitHub Pre-Release `preview-2` zeigt genau auf diesen Commit, APK 8.831.054 Bytes, SHA256 `1e835ec87340215395c1f015478af325dc9b0469724ba90f3edb4eba07c03769` (gleich CI), temporäres Debug-Zertifikat SHA256 `9550bcbbf0e6b41a5623aba4c3d99ec9f85e4b7d8e58dcba7c56f643ce0c4061`. APK-Signature Scheme v2 gültig, `de.galaxyos.decoder.preview` 0.1.0-preview (1), API 26/35, ohne INTERNET-Berechtigung. Prüfsummen/Info als Release-Assets vorhanden. [Preview APK](https://github.com/music4ever2026-collab/Galaxy-OS-App/releases/download/preview-2/Galaxy-OS-App-Preview.apk) dem Nutzer geliefert; reale Smartphone-UI-Prüfung noch offen. Keine Update-Garantie für Debug-Signatur, kein offizieller Release.
- [ ] Andre prüft alle drei Ansichten, Nadelinstrument, Punktmatrix bei Offlinezustand, Bandwahl und Frequenzliste, Waterfall-Platzhalter und Welt-/Europa-Karte. Größere Systemschrift und Erreichbarkeit der unteren Bedienelemente prüfen. Kein ATS Mini oder Firmwareflash erforderlich.

- [x] #1 (52143387045) vor Gradle abgebrochen, `sdkmanager: command not found`. Bewährten SDK-Setup-Schritt aus Kurzwellenfreunde CI hinzugefügt. Kein Kotlin- oder Testbefund aus #1, keine APK. Nur Workflow und Doku verändert; erneuter automatischer Development-Run.


## Paket 1d – Designkorrekturen nach Smartphone-Preview #2 (27.12.2026)

- [x] Andre hat am 27.12. um 20:05 MEZ Fotos aller drei Reiter des installierten Preview #2 gezeigt: Radio mit Analoginstrument und Dot-Matrix, Dekoder und Offline-Weltkarte. Damit visuelle Grunddarstellung auf Smartphone bestätigt; keine Funkgeräteverbindung oder Live-Daten getestet.
- [x] Nach Nutzerwunsch 20:11 MEZ: kompakter Verbindungsknopf rechts im globalen Header; VFO-Überschrift und bisheriger großer Verbindungsknopf aus Radio entfernt. Analoginstrument steht als erstes Element ganz oben. Offline-Preview-Knopf bleibt bewusst deaktiviert; kein Verbindungsversuch.
- [x] Einheitlicher LCD-Hintergrund #010916 in allen drei Reitern, Kopf-/Fußleiste, Karten und Dropdowns; sichtbare Rahmen #1988FF um App-Inhalt innerhalb der sicheren Systemleisten, Panels, LCD, Scan-/Waterfall-Plots und Kartenfenster. Aktive Navigation und Auswahlchips blau statt grauviolett; analoges elfenbeinfarbenes Messinstrument unverändert.
- [x] Nur im Dekoder-Reiter die Bandwahl entfernt. Ein scrollbares Frequenz-Dropdown mit 16 Decoder-Modus-Kategorien, alphabetisch und innerhalb jeder Kategorie nach Dial-Frequenz sortiert; alle 152 unveränderten Presets inklusive BFO, JS8-CB und Untermodi erhalten. Radio-Bandwahl bleibt erhalten. FT8-Engine-Wahl folgt bei realer Anbindung.
- [x] Statisch überprüft: ausschließlich UI/Katalog-Gruppierung, Testfall und Dokumentation; kein Firmware-Code, Netzwerkzugriff, Sende-/Fernsteuerbefehl oder Main-Änderung. Gruppierungstest ergänzt (alle 152 IDs exakt einmal, 16 Gruppen, Frequenzsortierung).
- [ ] Automatischen Preview-CI-Run und APK prüfen; neuer Smartphone-Designtest. Temporäre Debug-Signatur weiterhin ohne Updategarantie. Erst anschließend die lokale Geräteanbindung.
