# Ideen und Push-Backlog

## Ideen (noch nicht PR-reif)
- Android-TV-App mit Bildschirmschoner (Sony Bravia XR-55A80K), Alben auswählbar.
- Import der Bestandsfotos aus Google Fotos (~70 GB, braucht SSD am Pi).
- Geräteverwaltung (gekoppelte Geräte anzeigen/entfernen).
- Tailscale direkt in der App (libtailscale).
- HEIC und Videos.

## Push-Backlog

### Paket 1: Grundgerüst und V1 Ansehen
1. `feat/grundgeruest` – Android-Projekt, CI (Prüfen + Release), Selbst-Update aus GitHub Releases. *(gemergt, PR #1)*
2. `feat/kopplung` – Profil wählen, Kopplungscode eingeben, Token im Keystore; bei 401 zurück zur Kopplung; `/health` mit kurzem Timeout und Hinweis „Tailscale öffnen“. *(gemergt, PR #2)*
3. `feat/raster` – Fotoraster mit 256-px-Vorschau (Coil, Paging 3), endloses Scrollen, neueste zuerst; Vollbild 1280 px mit Wischen, Zoom und „Original laden“. *(gemergt, PR #3)*

### Paket 2: V2 Sicherung und Upload
1. `feat/sicherung` – Schalter „Automatisch sichern“ (WorkManager, nur WLAN, stündlich und bei neuen Fotos), nur JPG/PNG aus `DCIM/Camera`, Duplikatprüfung per SHA-256, Fortschritt in eigener SQLite-Tabelle, Statusanzeige, manuelles Hochladen per Photo Picker. *(lokal fertig)*

### Paket 3: V3 Alben und Papierkorb
Siehe Briefing, wird nach Paket 2 aufgeteilt.
