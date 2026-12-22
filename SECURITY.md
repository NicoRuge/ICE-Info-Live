# Sicherheit

Bitte melde Sicherheitslücken **nicht** als öffentliches Issue, sondern per E-Mail an
[iceinfo@nico-ruge.de](mailto:iceinfo@nico-ruge.de). Hilfreich sind App-Version, Schritte zum
Nachstellen und eine Einschätzung der Auswirkung.

Unterstützt wird jeweils die aktuelle Version im Play Store.

## Bekannte, bewusste Entscheidungen

- Für `iceportal.de` prüft die App keine Zertifikate und erlaubt HTTP. Das Portal ist nur im
  Zug-WLAN erreichbar und liefert je nach Zug keine gültige Zertifikatskette. Für alle anderen
  Hosts gilt die normale Prüfung.
