# ICE Info

[![CI](https://github.com/NicoRuge/ICE-Info-Live/actions/workflows/ci.yml/badge.svg)](https://github.com/NicoRuge/ICE-Info-Live/actions/workflows/ci.yml)
[![Lizenz: GPL-3.0](https://img.shields.io/badge/Lizenz-GPL--3.0-blue.svg)](LICENSE)

*Unofficial Android app showing live information on board German ICE/IC trains. Available in German
and English; documentation is in German.*

Android-App mit Live-Informationen für Reisende in ICE- und IC-Zügen der Deutschen Bahn.
Im Zug-WLAN verbindet sich die App mit dem Bordportal (`iceportal.de`) und ergänzt die Daten
um öffentliche Bahn- und Geo-Quellen.

[<img src="https://play.google.com/intl/en_us/badges/static/images/badges/de_badge_web_generic.png" alt="Jetzt bei Google Play" height="80">](https://play.google.com/store/apps/details?id=com.nruge.iceinfo)

## Funktionen

- **Live-Status:** Geschwindigkeit mit Tacho, nächster Halt, Verspätung, Ankunfts- und Abfahrtszeiten
- **Zug:** Baureihe, Triebzugnummer und Taufname, Wagenreihung mit Sektoren, Sitzplatz- und Wagenwahl
- **Strecke:** Karte (OpenStreetMap) mit Tunneln, Brücken und Höchstgeschwindigkeit
- **Bordrestaurant:** Speisekarte aus dem Bordportal
- **Podcasts** aus dem Bordportal
- **Anschlüsse:** Anschlusszüge und Abfahrtstafel am Ausstiegs- bzw. nächsten Halt
- **Bahnhof:** Services und Aufzüge, Wetter am Zielort
- **Fahrtaufzeichnung:** GPS-Track mit GPX-Export, Fahrtenhistorie, Gesamtkarte und Statistik
- **Benachrichtigung und Widget:** Live-Status auf dem Sperr- und Startbildschirm
- **Verspätungsstatistik:** Fahrten lassen sich freiwillig und anonym teilen – öffentliches Dashboard unter
  [stats.iceinfo.de](https://stats.iceinfo.de)
- **Demo-Modus** zum Ausprobieren ohne Zug-WLAN

## Tech-Stack

Kotlin · Jetpack Compose (Material 3 Expressive) · MVVM mit `StateFlow` · Coroutines · Ktor Client ·
kotlinx.serialization · Coil · osmdroid · DataStore · Glance-Widget · WorkManager · Firebase Crashlytics

`minSdk 33`, `targetSdk 36`

## Bauen

Voraussetzung: Android Studio (aktuelle Version) bzw. JDK 21.

```bash
./gradlew assembleDebug    # Debug-APK
./gradlew installDebug     # auf Gerät/Emulator installieren
./gradlew test             # Unit-Tests
./gradlew spotlessApply    # Code formatieren
./gradlew detekt           # statische Analyse
```

Optionale Schlüssel in `local.properties` (nicht eingecheckt):

```properties
DB_CLIENT_ID=...        # DB API Marketplace (StaDa/FaSta) – sonst bleiben Bahnhofs-Services leer
DB_CLIENT_SECRET=...
STATS_API_TOKEN=...     # eigene Stats-API – sonst schlägt das Teilen von Fahrten fehl
```

Ohne Zug-WLAN lässt sich die App über den **Demo-Modus** (Menü oben rechts) testen.

## Projektstruktur

```
app/src/main/java/com/nruge/iceinfo/
├── *Repository.kt     Datenquellen (je Quelle ein Repository)
├── model/             Datenmodelle
├── ui/                ViewModel, Navigation, Dialoge
│   └── components/    Compose-Screens und UI-Bausteine
├── util/              HTTP-Client, Einstellungen, Hilfsfunktionen
└── widget/            Home-Screen-Widget
server/                Backend für die Verspätungsstatistik (FastAPI + SQLite), siehe server/README.md
```

Ausführlichere Architektur-Notizen stehen in [CLAUDE.md](CLAUDE.md).

## Datenquellen

| Quelle | Verwendung |
|---|---|
| ICE-Bordportal (`iceportal.de`) | Live-Status, Fahrtverlauf, Speisekarte, Podcasts – nur im Zug-WLAN |
| bahn.de | Abfahrtstafel, Wagenreihung, Bahnhofskoordinaten |
| [DB API Marketplace](https://developers.deutschebahn.com) | Bahnhofsdaten (StaDa) und Aufzüge (FaSta) |
| [OpenStreetMap](https://www.openstreetmap.org/copyright) / Overpass | Karte und Streckeninformationen – © OpenStreetMap-Mitwirkende |
| [Open-Meteo](https://open-meteo.com) | Wetter |
| [Wikipedia](https://de.wikipedia.org/wiki/Liste_benannter_IC/ICE-Fahrzeuge) | Taufnamen der Triebzüge (CC BY-SA 4.0) |

ICE Info ist ein privates Projekt und steht in keiner Verbindung zur Deutschen Bahn AG.

## Mitmachen

Fehlerberichte und Pull Requests sind willkommen, siehe [CONTRIBUTING.md](CONTRIBUTING.md).
Sicherheitslücken bitte vertraulich melden, siehe [SECURITY.md](SECURITY.md).
Datenschutz: [iceinfo.de/datenschutz](https://iceinfo.de/datenschutz)

## Lizenz

[GNU General Public License v3.0](LICENSE). Schriften, Daten und Bibliotheken Dritter stehen unter
eigenen Lizenzen, siehe [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
