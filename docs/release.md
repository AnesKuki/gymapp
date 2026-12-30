# Eine Version veröffentlichen

Code und fertige APKs liegen im selben Repo. GitHub Actions baut, signiert und veröffentlicht bei jedem Tag, siehe `.github/workflows/release.yml`.

## Einmal einrichten

1. **Schlüssel anlegen:** Im Projektordner ausführen. Das Skript legt beide Werte nacheinander in die Zwischenablage.

   ```powershell
   powershell -ExecutionPolicy Bypass -File tools\create-release-key.ps1
   ```

   Gibt es schon einen Schlüssel, ändert das Skript nichts. Die Werte lassen sich dann einzeln kopieren:

   ```powershell
   Set-Clipboard ([Convert]::ToBase64String([IO.File]::ReadAllBytes("$HOME\gym-signatur\gym-release.jks")))
   ```

   ```powershell
   Set-Clipboard (Get-Content "$HOME\gym-signatur\passwort.txt")
   ```

2. **Secrets eintragen:** Unter <https://github.com/AnesKuki/gymapp/settings/secrets/actions> `KEYSTORE_BASE64` und `KEYSTORE_PASSWORD` anlegen.
3. **Schlüssel sichern:** Den Ordner `gym-signatur` aus dem Benutzerordner an zwei weitere Orte kopieren. Ohne ihn kann niemand mehr aktualisieren, ohne die App zu löschen. Er gehört nie ins Repo, in einen Chat oder zu Freunden.
4. **Repo öffentlich machen:** Unter <https://github.com/AnesKuki/gymapp/settings> ganz unten „Change visibility“. Vorher können nur eingeladene Personen die App laden.

## Jede Version

1. In `app/build.gradle.kts` `versionName` und `versionCode` erhöhen, committen und pushen.
2. Einen Tag mit derselben Version pushen, zum Beispiel `v0.1.0`:

   ```powershell
   git tag v0.1.0
   ```

   ```powershell
   git push origin v0.1.0
   ```

3. Unter „Actions“ zusehen. Schlägt etwas fehl, wird nichts veröffentlicht. Danach steht die APK unter <https://github.com/AnesKuki/gymapp/releases>.

## Von der Testversion wechseln

Testversionen sind mit einem anderen Schlüssel signiert, Android lehnt das Update deshalb ab. Einmalig: Backup speichern, prüfen, dass die Datei wirklich in „Downloads“ liegt, erst dann die App löschen, die neue installieren und auf der ersten Seite das Backup wiederherstellen.
