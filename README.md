# Fotos

Eigene Android-Foto-App (ähnlich Google Fotos) für den Haushalt. Die Fotos liegen auf dem
Raspberry Pi zu Hause; die App ist nur Client des Foto-Dienstes (Kotlin/Ktor, Repo `fotodienst`,
nur über Tailscale erreichbar).

Stand 26.12.2026 (v0.1.4): Fotos ansehen, neue Kamerafotos im WLAN automatisch sichern, einzelne Fotos hochladen.
Alben und Papierkorb sind geplant, aber pausiert. Später soll die App als Modul in [SB Home](https://github.com/lukads13/sb-home) einziehen.

## Installieren
1. Neueste APK unter [Releases](https://github.com/lukads13/fotoapp/releases/latest) aufs Handy laden und installieren.
2. Danach aktualisiert sich die App selbst: Knopf **Nach Updates suchen**, und bei jedem 10. Start sucht sie von allein.
   Beim ersten Update fragt Android einmalig, ob die App Updates installieren darf.

## Bauen
- Android-Projekt liegt in `android/` (in Android Studio diesen Ordner öffnen).
- Lokal: `cd android; .\gradlew.bat testDebugUnitTest; .\gradlew.bat assembleDebug`
- GitHub Actions: **Prüfen** (Tests + Debug-Build) bei jedem Pull Request,
  **Release** (signierte APK als GitHub Release) nach einem Merge auf `main`, der die App oder `whats_new.txt` ändert.
  Der Lauf wartet auf die Freigabe des Besitzers.

## Secrets (Settings → Secrets and variables → Actions)
| Name | Inhalt |
|---|---|
| `KEYSTORE_BASE64` | Signaturschlüssel `fotoapp-release.jks`, Base64-kodiert |
| `KEYSTORE_PASSWORD` | Passwort des Schlüsselspeichers |
| `KEY_ALIAS` | `fotoapp` |
| `KEY_PASSWORD` | Passwort des Schlüssels |

Der Schlüssel wird nie eingecheckt. Geht er verloren, lassen sich Updates nicht mehr über die
installierte App einspielen (dann einmal deinstallieren und neu installieren).

## Dokumente
- [`CLAUDE.md`](CLAUDE.md): Arbeitsregeln
- [`docs/IDEEN.md`](docs/IDEEN.md): offene Ideen und Push-Backlog
- [`docs/ARCHIV.md`](docs/ARCHIV.md): fertige Pakete
