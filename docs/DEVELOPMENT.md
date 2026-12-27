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
