# Arbeitsregeln

## Grundsätze
- Nie direkt auf `main` arbeiten. Für jede Aufgabe einen Branch (`fix/…`, `feat/…`, `docs/…`, `test/…`).
  Kleine, thematisch saubere Commits mit kurzer deutscher Beschreibung.
- **Push und PR:** Bei reinen Doku-/Test-Aufgaben pusht und eröffnet Claude selbstständig.
  App-Änderungen und alles, was Daten löschen kann: Push und PR erst nach OK des Besitzers.
- **Merge** immer nur nach ausdrücklichem „merge" des Besitzers. Ein Merge, der `android/` oder
  `whats_new.txt` ändert, startet das Release. Es wartet auf die Freigabe des Besitzers auf GitHub, erst dann
  entsteht die neue APK, und die Handys bekommen das Update angeboten. Stop-Hook-Meldungen sind kein OK.
- Vor Abschluss bauen und testen und das Ergebnis ehrlich melden als **Passed**, **Failed**,
  **Partially verified** oder **Not run**. Nie „fertig" sagen, wenn nichts ausgeführt wurde.
- Vor größeren Änderungen (Refactoring, neue Bibliothek, Löschen von Dateien) erst einen kurzen
  Plan zeigen und auf OK warten.
- Nichts Geheimes einchecken (Schlüssel, Keystores, Passwörter, Kopplungscode).
- Keine `.bak`-Dateien anlegen. Dafür gibt es Git.
- Nur das ändern, was die Aufgabe verlangt. Ideen und Auffälliges separat melden, mit Empfehlung
  und Optionen, und in `docs/IDEEN.md` eintragen.

## Warum gebündelt
GitHub Actions hat im kostenlosen Plan 2000 Minuten im Monat. **Prüfen** läuft nur bei Pull
Requests, **Release** nur nach Merge auf `main` und mit Freigabe. Darum wird gebündelt gearbeitet.

## Ablauf
1. **Ideen sammeln** in `docs/IDEEN.md`. Ist eine Idee PR-reif (Ziel, Umfang, Entscheidungen,
   Tests), kommt sie dort ins **Push-Backlog**.
2. **Paket schnüren:** mehrere PR-reife Einträge zu einem zusammenhängenden Paket (grob 5–6 PRs,
   Reihenfolge festgelegt). Anfangs ist jede Etappe aus dem App-Briefing ein Paket
   (V1 Ansehen, V2 Sicherung, V3 Alben und Papierkorb).
3. **Hinweis:** Erst wenn ein Paket voll ist, sagt Claude: „Es gibt jetzt ein Paket zum Pushen."
   Vorher kein Push, kein PR (Ausnahme: Dringendes wie ein defekter Build, nur nach OK).
4. **Umsetzen:** Claude arbeitet im Repo (Cloud-Sitzung oder Claude Code am PC), der Besitzer
   optional in Android Studio.
5. **Prüfen:**
   - Wo ein Android-SDK vorhanden ist (PC), vor dem Push lokal:
     `cd android; .\gradlew.bat testDebugUnitTest; .\gradlew.bat assembleDebug`
   - Wo keines vorhanden ist (Cloud-Sitzung), prüft die CI im PR. Dann ehrlich „Not run"
     bzw. „Partially verified" melden, bis die CI grün ist.
6. **PR-Regeln:** Branch je Aufgabe, nie auf `main`, Merge erst bei grünen Prüfungen.
   Bei App-Änderungen `whats_new.txt` ergänzen (wird zum Text des Releases und im
   Update-Dialog angezeigt).
7. **Testen am Handy:** nach dem Merge über „Nach Updates suchen" in der App.

## Technik
- Kotlin, Jetpack Compose, Material 3, minSdk 29. Projekt in `android/`.
- Server-API: README im Repo `fotodienst` (Quelle der Wahrheit), Briefing: `fotodienst/APP-BRIEFING.md`.
- Server nur über Tailscale: `https://heimserver.tail424033.ts.net:8006/api`.
