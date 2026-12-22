# Mitmachen

Danke für dein Interesse an ICE Info. Fehlerberichte, Ideen und Pull Requests sind willkommen,
auf Deutsch oder Englisch.

## Einrichten

1. Repository forken und klonen, in Android Studio öffnen (JDK 21).
2. `./gradlew assembleDebug` ausführen. API-Schlüssel sind dafür nicht nötig (siehe
   [README](README.md#bauen)); ohne sie bleiben Bahnhofs-Services leer und Fahrten lassen sich
   nicht teilen.
3. Ohne Zug-WLAN lässt sich die App im **Demo-Modus** testen (Menü oben rechts).

## Vor dem Pull Request

```bash
./gradlew spotlessApply
```

```bash
./gradlew spotlessCheck detekt testDebugUnitTest assembleDebug
```

- Ein Pull Request behandelt ein Thema. Größere Änderungen bitte vorher in einem Issue besprechen.
- Texte für Nutzer gehören in **beide** `strings.xml` (Deutsch und Englisch).
- Wiederverwendbare Composables bekommen einen Parameter `modifier: Modifier = Modifier`.
- Neue Kotlin-Dateien erhalten den Lizenz-Header automatisch durch `spotlessApply`.
- Neue Detekt-Meldungen bitte beheben, nicht in die Baseline aufnehmen.
- Keine Schlüssel, Tokens oder mitgeschnittenen Bordportal-Daten mit persönlichen Inhalten einchecken.

Architektur und Konventionen stehen in [CLAUDE.md](CLAUDE.md).

## Lizenz

Mit einem Beitrag stimmst du zu, dass er unter der [GPL-3.0](LICENSE) veröffentlicht wird.
