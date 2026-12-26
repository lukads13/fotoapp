# Archiv

Fertige Pakete der Foto-App. Was offen ist, steht in [`IDEEN.md`](IDEEN.md). Archiviert am 26.12.2026.

Paket 1 ist als v0.1.1 bis v0.1.3 erschienen, Paket 2 als v0.1.4 am 12.12.2026.

### Paket 1: Grundgerüst und V1 Ansehen
1. `feat/grundgeruest` – Android-Projekt, CI (Prüfen + Release), Selbst-Update aus GitHub Releases. *(gemergt, PR #1)*
2. `feat/kopplung` – Profil wählen, Kopplungscode eingeben, Token im Keystore; bei 401 zurück zur Kopplung; `/health` mit kurzem Timeout und Hinweis „Tailscale öffnen“. *(gemergt, PR #2)*
3. `feat/raster` – Fotoraster mit 256-px-Vorschau (Coil, Paging 3), endloses Scrollen, neueste zuerst; Vollbild 1280 px mit Wischen, Zoom und „Original laden“. *(gemergt, PR #3)*

### Paket 2: V2 Sicherung und Upload
1. `feat/sicherung` – Schalter „Automatisch sichern“ (WorkManager, nur WLAN, stündlich und bei neuen Fotos), nur JPG/PNG aus `DCIM/Camera`, Duplikatprüfung per SHA-256, Fortschritt in eigener SQLite-Tabelle, Statusanzeige, manuelles Hochladen per Photo Picker. *(gemergt, PR #4)*
