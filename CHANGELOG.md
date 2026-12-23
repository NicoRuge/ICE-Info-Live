# Änderungsprotokoll

Alle Versionen von ICE Info mit ihren Änderungen, die neueste zuerst. In der App findest du die Liste
im Menü unter „Änderungsprotokoll“.

## Inhalt

| Version | Datum | Wichtigste Änderung |
|---|---|---|
| [Unveröffentlicht](#unveröffentlicht) | | Genauere Streckenerkennung, Quellenangaben |
| [7.1](#version-71) | 20.12.2026 | Taufnamen, Podcast-Karte, Status-Chips |
| [7.0](#version-70) |  | Neues Design mit Tacho, neues ICE Portal |
| [6.4](#version-64) | 12.09.2026 | Aufgeräumte Fahrtenliste, Ausstieg für Aufzeichnung nötig |
| [6.3](#version-63) |  | Fahrtenkarte, anonyme Verspätungsstatistik |
| [6.2](#version-62) | 15.07.2026 | Fahrt teilen, Import und Export |
| [6.0.1](#version-601) |  | Verbindungsfehler behoben |
| [6](#version-6) | 28.05.2026 | Speisekarte und Fahrtaufzeichnung |
| [5.0.2](#version-502) | 22.05.2026 | Fehlende Anschlussziele ergänzt |
| [5.0](#version-50) | 18.05.2026 | Live Update auf dem Sperrbildschirm, Bahnhofsseite |
| [4.0.2](#version-402) | 14.05.2026 | Absturz beim Start behoben |
| [4.0](#version-40) | 14.05.2026 | Erster Kandidat für den Play Store |
| [3.9](#version-39) |  | Ausgefallene Halte, Debug-Dialog |
| [3.8](#version-38) | 09.05.2026 | Zusatzhalte, In-App-Updates |
| [3.6](#version-36) |  | Abfahrtsmonitor, Sprachumschalter |
| [3.5](#version-35) | 30.04.2026 | Neue POI-Karte, viele Fehlerbehebungen |
| [3.0](#version-30) | 26.04.2026 | Persönlicher Zielbahnhof |
| [2.3](#version-23) | 25.04.2026 | Englisch, mehrere Seiten |
| [1.5](#version-15) |  | Animierter Zug, dunkles Design |
| [1.0](#version-10) | 23.04.2026 | Erste Version |

<sub>Das Datum ist der Tag, an dem die Versionsnummer im Repository gesetzt wurde; im Play Store kann es
abweichen. Ohne Datum: Zwischenstand ohne eigenen Versions-Commit.</sub>

## Unveröffentlicht

### Neu

- Genauere Streckenerkennung: Die Zugposition wird dem befahrenen Gleis zugeordnet. Angezeigt werden
  Streckenname und -nummer, der aktuelle Tunnel oder die aktuelle Brücke und was auf der Strecke folgt
- Neue Einstellung „Anzeigegröße“: Die gesamte App lässt sich per Slider von 70 % bis 120 % skalieren, damit auf
  kleineren Displays alles passt
- Quellenangaben auf den Fahrtenkarten sowie Datenquellen und Lizenzen im Infodialog

### Behoben und verbessert

- Wagen aus dem Demo-Modus bleiben nach dessen Ende nicht mehr stehen
- Ein abgewählter Ausstieg wird auch in der Benachrichtigung übernommen
- Eine nicht lesbare Fahrtenliste wird gesichert, bevor sie überschrieben wird

[↑ Inhalt](#inhalt)

## Version 7.1

### Neu

- Triebzugnummer und Taufname des Zuges über dem Tacho – auch ohne Zug-WLAN aus der Wagenreihung
- Aktualisierte Liste aller ICE-Taufnamen (Stand Dezember 2026)
- Podcasts aus dem Bordportal jetzt als ausklappbare Karte direkt unter der Speisekarte
- Neue Status-Chips oben: „Live“ und – während einer Aufzeichnung – „Aufzeichnung“ mit Speichern/Abbrechen

### Behoben und verbessert

- Abfahrtstafel lädt wieder (geänderte bahn.de-Schnittstelle); der abgeschaltete Dienst transport.rest wurde entfernt
- Höchstgeschwindigkeit am Tacho besser lesbar; doppelte Vmax-Anzeige beim Zugtyp entfernt

[↑ Inhalt](#inhalt)

## Version 7.0

### Neu

- Neues Design im Material-3-Expressive-Stil für Zug, Fahrten, Anschlüsse und Startbildschirm – inklusive Tacho für die Geschwindigkeit
- Angepasst an das neue ICE Portal: Halte, Zeiten, Gleise und Verspätungsgründe werden wieder geladen
- Speisekarte im neuen Material-Expressive-Design – die Kategorien bleiben beim Scrollen oben sichtbar
- „Meine Fahrten“ zeigt jetzt Gesamtkilometer und Reisezeit auf einen Blick
- Neue Einstellung „Einfarbig“: neutrale Graustufen statt der Systemfarben
- Neue Einstellung „Animierter ICE“: fahrender Zug über der Geschwindigkeit ein- oder ausblenden
- Neuer „Was ist neu“-Bildschirm nach Updates

### Behoben und verbessert

- Verbindungsstatus vereinheitlicht: Live-Anzeige, Wiederverbinden und Hinweis bei nicht erreichbarem Bordportal sind jetzt konsistent
- Geschwindigkeit und Position werden auch angezeigt, wenn das Bordportal keine Fahrtdaten liefert
- Distanzen zwischen den Halten werden jetzt aus Bahnhofskoordinaten berechnet (Luftlinie)
- Ausverkaufte Artikel werden in der Speisekarte gekennzeichnet

[↑ Inhalt](#inhalt)

## Version 6.4

### Neu

- „Meine Fahrten“ überarbeitet: Fahrtkarten sind jetzt aufgeräumt und übersichtlich

### Behoben und verbessert

- Zum Aufzeichnen einer Fahrt muss jetzt ein Ausstieg gewählt sein
- Das Sharepic beim Tippen auf die Live-Geschwindigkeit wurde überarbeitet
- Ausstiegserkennung bei der Fahrtaufzeichnung weiter verbessert

[↑ Inhalt](#inhalt)

## Version 6.3

### Neu

- Aufgezeichnete Fahrten können jetzt benannt und bearbeitet werden
- Karte mit allen Fahrten (alle zusammen oder einzelne Tage)
- Neuer Anschluss- und Abfahrtsmonitor
- Fahrten anonym hochladen und zur Statistik auf stats.iceinfo.de beitragen
- „Fahrt ansehen“ öffnet einen In-App-Browser mit der hochgeladenen Fahrt

### Behoben und verbessert

- Fix für Live Notification auf älteren Android-Versionen
- Wenn der Zug steht, werden bei aktiver Fahrtaufzeichnung keine GPS-Punkte mehr gespeichert
- Die Fahrtaufzeichnung beinhaltet jetzt die Baureihe
- Die Koordinaten in Fahrtaufzeichnungen werden nur noch mit 5 Nachkommastellen gespeichert
- Anschlüsse vorübergehend aus dem unteren Menüband entfernt, der API-Endpunkt ist momentan nicht verwendbar
- Neue Ausstiegs-Erkennung reachedNext - der isNext-Halt gilt als Ausstieg, wenn der Zug ihn erreicht hat
- UI-Änderungen

[↑ Inhalt](#inhalt)

## Version 6.2

### Neu

- Zug-Seite zeigt nun den Taufnamen des Zuges
- Gesperrte Wagen werden jetzt als gesperrt in der Wagenreihung angezeigt
- Teilen-Button um einen Textblock mit Infos deiner Reise an Freunde zu schicken
- Import/Export aller aufgezeichneten Fahrten
- Im Streckenverlauf sind nun Fahrtrichtungswechsel angegeben ([#24](https://github.com/NicoRuge/ICE-Info-Live/issues/24))
- Fahrt teilen: Nun kannst du im Dreipunkt-Menü den aktuellen Stand deiner Fahrt teilen, mit Geschwindigkeit, Zugnummer, nächstem Halt und deinem Zielhalt ([#18](https://github.com/NicoRuge/ICE-Info-Live/issues/18))

### Behoben und verbessert

- „Aufzeichnung läuft“-Banner nun im Header, neben dem Live-Indikator ([#22](https://github.com/NicoRuge/ICE-Info-Live/issues/22))
- Fahrtaufzeichnungen werden jetzt zwischengespeichert und automatisch gespeichert, wenn die Reise abgeschlossen ist ([#21](https://github.com/NicoRuge/ICE-Info-Live/issues/21))
- Die Live-Notification beendet nun bei Verlust des Zug-WLANs, statt in den Demo-Modus zu springen ([#17](https://github.com/NicoRuge/ICE-Info-Live/issues/17))

[↑ Inhalt](#inhalt)

## Version 6.0.1

### Behoben und verbessert

- SSL-Verbindungsfehler zum ICE Portal behoben – die App verbindet sich jetzt auch bei ungültiger Zertifikatskette zuverlässig
- Die Wagenreihung bei Doppeltraktion zeigt jetzt in der Mitte nicht mehr zwei Triebköpfe nach links
- Debug-Dialog ist nun hilfreicher und die Textdatei zum Teilen beinhaltet mehr Daten

[↑ Inhalt](#inhalt)

## Version 6

### Neu

- **Speisekarte:** Jetzt die Live-Speisekarte des Bordrestaurants direkt in der App ansehen
- **Fahrten aufzeichnen:** Jetzt kannst du deine Fahrten aufzeichnen und in der App speichern, mit Daten wie Durchschnittsgeschwindigkeit, Verspätung, oder Karte mit dem Fahrtverlauf (Als .GPX exportierbar)
- Streckenkarte ersetzt durch einen Daten-Tab mit Streckeninfos zu Höchstgeschwindigkeit, Elektrifizierung, Gleisanzahl, Streckentyp, POIs
- Halte und Anschlüsse: Zeiten wechseln alle 5 Sekunden zwischen Uhrzeit HH:MM und Restzeit ('in X min') - kein Rechnen mehr ;)
- Swipen um Seiten zu wechseln

### Behoben und verbessert

- API-Abfragen wurden reduziert

[↑ Inhalt](#inhalt)

## Version 5.0.2

### Behoben und verbessert

- Anschlüsse: Fehlende Ziele werden jetzt aus den Abfahrtsdaten (transport.rest) ergänzt, da die ICE Portal API das Ziel nicht immer liefert

[↑ Inhalt](#inhalt)

## Version 5.0

### Neu

- Live Update (Android 16+): Die Reise wird jetzt als interaktive Fortschritts-Notification auf dem Sperrbildschirm und im Always-On-Display angezeigt
- Status-Chip in der Statusleiste: zeigt die aktuelle Geschwindigkeit; bei Verspätung wechselt es zwischen Speed und Verspätungs-Minuten
- Dynamische Material You Farben wieder eingebaut
- 'Bahnhof'-Seite listet Live-Infos zum gewählten Zielbahnhof auf
- Zurück-Gesten um zum Status oder zum Willkommensbildschirm zurückzukehren
- Service-Seite in Bahnhof umgewandelt. Mit Live-Daten zu Aufzügen, Rolltreppen und Ausstattung

### Behoben und verbessert

- Statusbildschirm angepasst. Konsistentes Material Design
- Neu gestalteter Willkommensbildschirm
- Bei aktiver WLAN-Verbindung fällt die App nicht mehr in den Willkommensbildschirm, sondern zeigt eine 'Keine API-Verbindung'-Meldung an ([#9](https://github.com/NicoRuge/ICE-Info-Live/issues/9))
- Textfarben von normalem Text nicht mehr Hellrot ([#7](https://github.com/NicoRuge/ICE-Info-Live/issues/7))
- Neues, stabileres Mapping der Baureihe

[↑ Inhalt](#inhalt)

## Version 4.0.2

### Behoben und verbessert

- Hotfix: App stürzte beim Start ab, ist gefixt

[↑ Inhalt](#inhalt)

## Version 4.0

*Release Candidate 1*

### Neu

- Erster Release-Kandidat für die öffentliche Veröffentlichung im Google Play Store
- Optionale, anonyme Absturzberichte via Firebase Crashlytics — standardmäßig aus, in den Einstellungen jederzeit umschaltbar
- Einmaliger Opt-in-Dialog beim ersten Start und nach jedem Update fragt aktiv nach Zustimmung zum Crash-Reporting
- Widget und Benachrichtigung vollständig lokalisiert (Deutsch / Englisch) — keine fest verdrahteten Texte mehr
- Theme-Auswahl (System/Hell/Dunkel) wird jetzt dauerhaft gespeichert und überlebt App-Neustarts
- Versionsnummer im Info-Dialog wird automatisch aus dem Build übernommen

### Behoben und verbessert

- Anschlüsse und Abfahrten zeigen keine Beispieldaten mehr, wenn keine echten Daten verfügbar sind — stattdessen klare Empty States
- Points-of-Interest-Karte wird ausgeblendet, wenn keine POIs in der Nähe sind, statt Demo-POIs zu zeigen
- Akku- und Datenverbrauch reduziert: Polling-Intervall der Benachrichtigung von 3 auf 5 Sekunden erhöht, mit exponentiellem Backoff (bis 60 s) bei Netzfehlern
- Cleartext-Verbindungen sind nur noch für iceportal.de erlaubt, alle übrigen Endpunkte werden HTTPS-erzwungen
- Unbenutzte Speicher-Berechtigung (WRITE_EXTERNAL_STORAGE) entfernt
- Code-Verschleierung und Resource-Shrinking (R8) aktiviert — APK ist deutlich kleiner
- Mehrere potenzielle Absturzursachen durch sichere Null-Behandlung in Netzwerk- und Service-Code entfernt
- WLAN-Statusabfrage und UI-Datenströme reagieren jetzt auf den App-Lebenszyklus — keine unnötige Aktivität im Hintergrund
- Statusleiste passt sich beim Wechsel des Themes sauberer an

[↑ Inhalt](#inhalt)

## Version 3.9

### Neu

- Streckenverlauf: Ankunfts- und Abfahrtszeiten werden jetzt pro Halt nebeneinander angezeigt
- Streckenverlauf: Ausgefallene Halte werden mit durchgestrichenem Namen und 'Entfällt'-Badge dargestellt
- Debug-Dialog in den Einstellungen: zeigt Geräteinformationen, OS-Version, App-Version sowie Auszüge der API-Antworten; mit Kopieren- und Teilen-Funktion

### Behoben und verbessert

- Zeitanzeige im Streckenverlauf verwendet jetzt Monospace-Schrift für saubere Ausrichtung
- Anschlussverbindungen nutzen jetzt konsistentes Design

[↑ Inhalt](#inhalt)

## Version 3.8

### Neu

- Halte - Zeigt jetzt einen Indikator an Halten, falls dieser Halt ein Zusatzhalt ist
- In-App Pop-Up bei neuem Update

### Behoben und verbessert

- Benachrichtigung: Text im Dark Mode war schwarz auf dunklem Hintergrund und damit nicht lesbar – Textfarben werden jetzt korrekt je nach System-Theme (Hell/Dunkel) aufgelöst
- Design Tweaks - Sehr viel mehr Konsistenz im App-Design

[↑ Inhalt](#inhalt)

## Version 3.6

### Neu

- Einstellung 'Reduzierte Bewegung': deaktiviert die ICE-Animation und Übergänge zwischen Screens
- Abfahrtsmonitor 'Weitere Abfahrten' auf der Anschlüsse-Seite: zeigt alle Abfahrten am gewählten Ausstiegsbahnhof (oder nächsten Halt) ab dem Zeitpunkt deiner Ankunft. Datenquelle: v6.db.transport.rest
- Sprach-Switch in den Einstellungen: Deutsch/Englisch umschaltbar, initial folgt der Systemsprache. App-Sprache erscheint auch in den Android-Systemeinstellungen unter 'App-Sprachen'

### Behoben und verbessert

- TravelSummaryCard: Verbleibende Reisezeit wird jetzt aus geplanter Ankunftszeit + Verspätung berechnet, statt aus Distanz/Zuggeschwindigkeit
- Anschlüsse: zeigt jetzt die Verbindungen am gewählten Ausstiegsbahnhof statt immer am nächsten Halt
- Übersetzung: zahlreiche feste deutsche Labels in String-Ressourcen extrahiert und ins Englische übersetzt

[↑ Inhalt](#inhalt)

## Version 3.5

### Neu

- Änderungsprotokoll im Menü
- Points of Interest: Material 3 Redesign mit echten Icons, Typ-Beschriftung und Distanz-Chip
- Theme-Auswahl: Buttons zu 'System / Hell / Dunkel' verkürzt für bessere Darstellung
- Info-Dialog: Material 3 Redesign mit gruppierten Karten

### Behoben und verbessert

- POI-Endpunkt auf /pois/map/{bbox} umgestellt – der alte /pois/all-Endpunkt funktionierte nicht
- Netzwerk: HTTPS-Timeout von 2s auf 5s erhöht, HTTP-Fallback ergänzt (ältere ICE-Züge)
- Netzwerk: POI-Antwort wird jetzt sowohl als Objekt {pois:[…]} als auch als Array […] korrekt geparst
- WLAN-Erkennung: SSID-Abfrage auf Android 12+ ohne Standortberechtigung repariert
- Benachrichtigung: zeigte beim Start immer Hamburg–München als Beispieldaten statt 'Verbinde…'
- Widget: Ausstieg-Warnung verglich Haltenamen statt EVA-Nummern – funktioniert jetzt zuverlässig
- Widget: CoroutineScope wurde bei jedem Update neu erstellt (Speicherleck) – jetzt ein geteilter Scope
- TravelSummaryCard: Ankunftszeit bei zukünftigen Halten war leer (actualArrival noch nicht bekannt)
- Einstellungen werden jetzt in einer einzigen SharedPreferences-Datei gespeichert
- Debug-Dateien ThemeGallery und ThemeTestScreen aus dem Produktionscode entfernt
- Zeitformatierung thread-sicher gemacht (DateTimeFormatter statt SimpleDateFormat)

[↑ Inhalt](#inhalt)

## Version 3.0

### Neu

- Auswahl eines persönlichen Zielbahnhofes

### Behoben und verbessert

- NotificationService Service ID geändert
- Anzeige der Geschwindigkeit und des gewählten Ausstieges stabilisiert, Icon in der Android-Statusleiste hinzugefügt, das die Geschwindigkeit anzeigt
- evaNr in der API-Abfrage verbessert

[↑ Inhalt](#inhalt)

## Version 2.3

### Neu

- Englisch als Appsprache eingebaut
- Separierung des Status-Bildschirmes auf mehrere Seiten:
  - Halte
  - Karte
  - Service (WIP)
  - Anschlüsse

### Behoben und verbessert

- Zuganimation auf der Statusseite überarbeitet

[↑ Inhalt](#inhalt)

## Version 1.5

### Neu

- Animierte Zug-Kopfzeile mit scrollenden Gleisen und verbesserter ICE-Klassifizierungslogik hinzugefügt
- Dunkles Design

### Behoben und verbessert

- Modularisierung des UI in separate Dateien
- Migration der Netzwerkschicht von manuellen `HttpURLConnection`-Aufrufen zu Ktor mit `kotlinx.serialization`
- Implementierung von `MainViewModel` für die Zustandsverwaltung und die Abfrage-Logik

[↑ Inhalt](#inhalt)

## Version 1.0

### Neu

- Statusseite mit Geschwindigkeit, Zugnummer und -klasse, nächste Halte, Karte mit aktuellem Standort
- Dunkles Design

[↑ Inhalt](#inhalt)
