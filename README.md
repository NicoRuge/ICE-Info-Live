<div align="center">

<img src="docs/images/banner.png" alt="ICEinfo: Dein ICE, sofort im Blick. Kostenlos, keine Werbung, für Android." width="820">

<h1>ICE Info</h1>

<b>Live-Infos für deine Fahrt im ICE und IC: Tempo, Verspätung, Wagenreihung und Anschlüsse in einer App.</b>

[![CI](https://github.com/NicoRuge/ICE-Info-Live/actions/workflows/ci.yml/badge.svg)](https://github.com/NicoRuge/ICE-Info-Live/actions/workflows/ci.yml)
[![Lizenz: GPL-3.0](https://img.shields.io/badge/Lizenz-GPL--3.0-blue.svg)](LICENSE)
![Android 13+](https://img.shields.io/badge/Android-13%2B-3DDC84.svg)

[<img src="https://play.google.com/intl/en_us/badges/static/images/badges/de_badge_web_generic.png" alt="Jetzt bei Google Play" height="80">](https://play.google.com/store/apps/details?id=com.nruge.iceinfo)

[Website](https://iceinfo.de) · [Verspätungsstatistik](https://stats.iceinfo.de) · [Änderungsprotokoll](CHANGELOG.md) · [Fehler melden](https://github.com/NicoRuge/ICE-Info-Live/issues/new/choose) · [Mitmachen](CONTRIBUTING.md)

</div>

*Unofficial Android app showing live information on board German ICE/IC trains. Available in German
and English; documentation is in German.*

Im Zug-WLAN liest ICE Info die Live-Daten direkt aus dem Bordportal (`iceportal.de`) und ergänzt sie
um öffentliche Bahn- und Geo-Quellen. Kostenlos, ohne Werbung und ohne Konto.

## Einblicke

<table align="center">
  <tr>
    <td align="center" valign="top" width="25%">
      <img src="docs/images/zugdaten.webp" alt="Zug: Tempo, nächster Halt, Wagenreihung" width="200"><br>
      <b>Zug</b><br><sub>Tempo, nächster Halt, Wagenreihung</sub>
    </td>
    <td align="center" valign="top" width="25%">
      <img src="docs/images/streckendaten.webp" alt="Strecke: Fahrtverlauf mit allen Halten" width="200"><br>
      <b>Strecke</b><br><sub>Fahrtverlauf mit allen Halten</sub>
    </td>
    <td align="center" valign="top" width="25%">
      <img src="docs/images/anschluesse.webp" alt="Anschlüsse: Was du am Ausstieg noch erreichst" width="200"><br>
      <b>Anschlüsse</b><br><sub>Was du am Ausstieg noch erreichst</sub>
    </td>
    <td align="center" valign="top" width="25%">
      <img src="docs/images/bahnhofsdaten.webp" alt="Bahnhof: Aufzüge und Ausstattung" width="200"><br>
      <b>Bahnhof</b><br><sub>Aufzüge und Ausstattung</sub>
    </td>
  </tr>
</table>

<table align="center">
  <tr>
    <td align="center" valign="top" width="25%">
      <img src="docs/images/fahrten.webp" alt="Meine Fahrten: Aufzeichnen und wiederfinden" width="200"><br>
      <b>Meine Fahrten</b><br><sub>Aufzeichnen und wiederfinden</sub>
    </td>
    <td align="center" valign="top" width="25%">
      <img src="docs/images/karte.webp" alt="Gesamtkarte: Alle GPS-Tracks auf einen Blick" width="200"><br>
      <b>Gesamtkarte</b><br><sub>Alle GPS-Tracks auf einen Blick</sub>
    </td>
    <td align="center" valign="top" width="25%">
      <img src="docs/images/statistik.webp" alt="Statistik: Kilometer, Rekorde, Pünktlichkeit" width="200"><br>
      <b>Statistik</b><br><sub>Kilometer, Rekorde, Pünktlichkeit</sub>
    </td>
  </tr>
</table>

<p align="center"><sub>Screenshots der englischen Oberfläche; die App gibt es auch auf Deutsch.<br>Kartendaten © <a href="https://www.openstreetmap.org/copyright">OpenStreetMap-Mitwirkende</a></sub></p>

## Funktionen

**Unterwegs**

- **Live-Status:** Geschwindigkeit mit Tacho, nächster Halt, Verspätung, Ankunfts- und Abfahrtszeiten
- **Zug:** Baureihe, Triebzugnummer und Taufname, Wagenreihung mit Sektoren, Sitzplatz- und Wagenwahl
- **Strecke:** Fahrtverlauf, dazu Tunnel, Brücken und Höchstgeschwindigkeit aus OpenStreetMap
- **Bordrestaurant und Podcasts** aus dem Bordportal
- **Benachrichtigung und Widget:** Live-Status auf dem Sperr- und Startbildschirm

**Am Ziel**

- **Anschlüsse:** Anschlusszüge und Abfahrtstafel am Ausstiegs- bzw. nächsten Halt
- **Bahnhof:** Services und Aufzüge, Wetter am Zielort

**Nach der Fahrt**

- **Fahrtaufzeichnung:** GPS-Track mit GPX-Export, Fahrtenhistorie, Gesamtkarte und Statistik
- **Verspätungsstatistik:** Fahrten lassen sich freiwillig und anonym teilen, das öffentliche Dashboard
  steht unter [stats.iceinfo.de](https://stats.iceinfo.de)

> [!TIP]
> Gerade nicht im Zug? Im **Demo-Modus** (Menü oben rechts) lässt sich die App überall ausprobieren.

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
