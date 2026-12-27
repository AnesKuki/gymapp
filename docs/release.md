# Eine Version veröffentlichen

Der Code liegt im privaten Repo `gymapp`. Freunde laden die App aus dem öffentlichen Repo [gym](https://github.com/AnesKuki/gym), dort liegen nur Anleitung, Lizenzen und fertige APKs. GitHub Actions füllt es bei jedem Tag, siehe `.github/workflows/release.yml`.

## Einmal einrichten

1. **Öffentliches Repo anlegen:** Auf <https://github.com/new> den Namen `gym` eintragen, „Public“ wählen und „Add README“ einschalten. Ein leeres Repo kann kein Release haben.
2. **Token anlegen:** Auf <https://github.com/settings/personal-access-tokens/new> unter „Only select repositories“ nur `gym` wählen und bei „Contents“ „Read and write“ einstellen. Mehr Rechte braucht es nicht. Läuft das Token ab, schlägt nur der letzte Schritt fehl, dann ein neues eintragen.
3. **Secrets eintragen:** Unter <https://github.com/AnesKuki/gymapp/settings/secrets/actions> drei anlegen: `PUBLIC_REPO_TOKEN` mit dem Token, `KEYSTORE_BASE64` und `KEYSTORE_PASSWORD` aus dem nächsten Schritt.
4. **Schlüssel anlegen:** Im Projektordner ausführen. Das Skript legt beide Werte nacheinander in die Zwischenablage.

   ```powershell
   powershell -ExecutionPolicy Bypass -File tools\create-release-key.ps1
   ```

5. **Schlüssel sichern:** Den Ordner `gym-signatur` aus dem Benutzerordner an zwei weitere Orte kopieren. Ohne ihn kann niemand mehr aktualisieren, ohne die App zu löschen. Er gehört nie ins Repo, in einen Chat oder zu Freunden.

## Jede Version

1. In `app/build.gradle.kts` `versionName` und `versionCode` erhöhen, committen und pushen.
2. Einen Tag mit derselben Version pushen, zum Beispiel `v0.1.0`:

   ```powershell
   git tag v0.1.0
   ```

   ```powershell
   git push origin v0.1.0
   ```

3. Unter „Actions“ zusehen. Schlägt etwas fehl, wird nichts veröffentlicht. Danach steht die APK unter <https://github.com/AnesKuki/gym/releases>.

## Von der Testversion wechseln

Testversionen sind mit einem anderen Schlüssel signiert, Android lehnt das Update deshalb ab. Einmalig: Backup speichern, prüfen, dass die Datei wirklich in „Downloads“ liegt, erst dann die App löschen, die neue installieren und auf der ersten Seite das Backup wiederherstellen.
