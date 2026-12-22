# Inhalte und Bibliotheken Dritter

Der Quellcode von ICE Info steht unter der [GPL-3.0](LICENSE). Die folgenden Bestandteile
stehen unter eigenen Bedingungen.

## Schriften und Grafiken im Repository

| Bestandteil | Dateien | Lizenz |
|---|---|---|
| Inter, © The Inter Project Authors | `app/src/main/res/font/inter_28pt_regular.ttf`, `server/fonts/inter.ttf` | [SIL OFL 1.1](LICENSES/OFL-1.1-Inter.txt) |
| Space Grotesk, © The Space Grotesk Project Authors | `app/src/main/res/font/spacegrotesk_bold.ttf`, `server/fonts/spacegrotesk.ttf` | [SIL OFL 1.1](LICENSES/OFL-1.1-SpaceGrotesk.txt) |
| Zug- und Gleisgrafik, laut Dateikopf © The Android Open Source Project | `app/src/main/res/drawable/ice.xml`, `traintracks.xml` | [Apache 2.0](LICENSES/Apache-2.0.txt) |

Der Kartenausschnitt in `docs/images/karte.webp` zeigt Daten von
[OpenStreetMap](https://www.openstreetmap.org/copyright), © OpenStreetMap-Mitwirkende.

## Daten

| Quelle | Verwendung | Lizenz |
|---|---|---|
| [OpenStreetMap](https://www.openstreetmap.org/copyright) | Kartenkacheln, Streckendaten | © OpenStreetMap-Mitwirkende, ODbL |
| [Open-Meteo](https://open-meteo.com) | Wetter, Ortssuche | CC BY 4.0 |
| [Wikipedia](https://de.wikipedia.org/wiki/Liste_benannter_IC/ICE-Fahrzeuge) | Taufnamen (`app/src/main/assets/ice_names_2026.json`, `ice_special_names.json`), aufbereitet | CC BY-SA 4.0 |
| [DB API Marketplace](https://developers.deutschebahn.com) | Stationsdaten (StaDa), Aufzüge (FaSta) | CC BY 4.0 |

## Bibliotheken

Die vollständige Liste steht in [`gradle/libs.versions.toml`](gradle/libs.versions.toml).

- AndroidX/Jetpack Compose, Kotlin, kotlinx, Ktor, OkHttp, Coil und osmdroid: Apache 2.0
- Google Play In-App-Updates und von Firebase eingebundene Google-Play-Dienste-Bibliotheken:
  proprietär, es gelten die Bedingungen von Google

## Marken

ICE, IC und Deutsche Bahn sind Marken der Deutschen Bahn AG. Google Play und Buy Me a Coffee sind
Marken ihrer Inhaber. ICE Info ist ein privates Projekt ohne Verbindung zu diesen Unternehmen.
