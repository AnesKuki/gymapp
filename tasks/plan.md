# Umsetzungsplan: Fitness-App

Anforderungen stehen in [SPEC.md](../SPEC.md), die abhakbaren Aufgaben in [todo.md](todo.md).

## Überblick

Native Android-App in 37 Aufgaben und sechs Phasen. Zuerst die Punkte, an denen das Projekt scheitern könnte, dann Training, Ernährung, Samsung-Daten mit Berichten, Claude-Anbindung und zuletzt Komfort und weitere Themes. Der Look Wärmebild ist von Anfang an dabei. Nach jeder Phase gibt es eine benutzbare App.

## Architekturentscheidungen

- **Zwei Module.** `:domain` ist reines Kotlin ohne Android (Zielwerte, Planvorschlag, Steigerung, Berichtsregeln) und dadurch in Sekunden testbar. `:app` enthält Compose, Datenbank, Health Connect und Kamera.
- **Pakete nach Feature** in `:app`: `onboarding`, `exercises`, `gyms`, `plans`, `workout`, `calendar`, `progress`, `nutrition`, `health`, `reports`, `exchange`, `backup`, `widget`, `reminders`.
- **Bausteine:** Room, DataStore, WorkManager, Health Connect Client, Google Code Scanner, Glance (Widget). Für die zwei Abfragen im Internet reichen `HttpURLConnection` und `org.json` von Android. Abhängigkeiten werden per Konstruktor übergeben, ohne DI-Framework. Die Versionen stehen in `gradle/libs.versions.toml`. Sie sind so gewählt, dass Android Studio 2025.3.2 und SDK 36 reichen.
- **Verlaufsschlüssel:** Maschinen und Kabelzüge über Übung + Studio (jedes Gerät gibt es dort einmal), freie Gewichte und Körpergewicht nur über Übung.
- **Ein Austauschformat:** JSON mit Versionsnummer und Typ (`plan`, `targetChange`, `foodEstimate`) für geteilte Pläne und Claude-Vorschläge. Ein Parser, eine Alt-gegen-neu-Ansicht.
- **Themes:** Ein `AppTheme` bündelt Farben, Schriften, Formen, Motiv, Fortschrittsbalken und Timer-Darstellung. Seiten greifen nur darauf zu und enthalten keine festen Farben oder Schriften. So kommt ein neues Theme dazu, ohne Seiten zu ändern. Die Wahl liegt im DataStore.
- **Statische Daten** (Übungen, BLS) entstehen per Importskript und liegen als Assets im Repo. Nutzerdaten liegen getrennt davon.
- **Datenbank-Migrationen** sind ab Version 0.1 Pflicht und werden getestet, weil Freunde dann echte Daten haben.

## Umgebung

- Android Studio und SDK (Plattformen 34 bis 36.1) sind installiert. `java` liegt nicht im PATH, deshalb für Gradle im Terminal `JAVA_HOME` auf das `jbr`-Verzeichnis von Android Studio setzen (JDK 21).
- `gh` ist nicht installiert. Das Repo [AnesKuki/gymapp](https://github.com/AnesKuki/gymapp) ist angelegt.
- Commits nutzen die noreply-Adresse von GitHub, damit die private E-Mail nicht in der Historie steht, falls das Repo öffentlich wird.

## Abhängigkeiten

```
Grundgerüst ─ Profil ─ Zielwerte ───────────── Ernährung ─┐
      │          └─ Planvorschlag                         │
      ├─ Übungen ─ Studios ─ Pläne ─ Training ─ Verlauf ──┼─ Berichte ─ Claude-Export
      └─ Health-Connect-Test ───────── Samsung-Sync ──────┘
```

## Phasen

| Phase | Aufgaben | Ergebnis |
|---|---|---|
| 0 Fundament und Risiken | 1-3 | Checkpoint A: Samsung-Daten kommen in einer APK ohne Store an |
| 1 Training | 4-17 | Checkpoints B bis E: Version 0.1 mit Onboarding, Plan, Studios, Verlauf, Backup |
| Umbau Onboarding | 38-41, 43 | Jede Seite eine eigene Welt, verbunden durch Lava, Entwurf in [onboarding.md](onboarding.md) |
| 2 Ernährung | 18-20, 36, 37 | Checkpoint F: Version 0.2 mit Suche, Barcode, Mahlzeiten und Essensfoto |
| 3 Samsung und Berichte | 21-24 | Checkpoint G: Version 0.3 mit Trends und Berichten |
| 4 Claude und Teilen | 25-28 | Checkpoint H: Export, Vorschlag, Übernahme |
| 5 Abrunden | 29-35 | Checkpoint I: Version 1.0 mit Widget, Erinnerungen und vier wählbaren Themes |
| Optional, ganz am Ende | 42 | Ranked-System mit Elo und Ligen, Regeln und Bilder vorher mit dem Nutzer klären |

**Parallel möglich:** Phase 2 neben den Aufgaben 10-15, Aufgabe 21 direkt nach 4, Aufgabe 26 nach 8, Aufgabe 31 jederzeit nach 6, die Aufgaben 32-34 jederzeit nach Checkpoint E. Nicht parallel: alles, was das Datenbankschema ändert.

## Risiken

| Risiko | Auswirkung | Gegenmaßnahme |
|---|---|---|
| Health Connect verweigert Rechte bei APKs ohne Store. Das ist nicht eindeutig dokumentiert | Hoch | Aufgabe 2 ganz am Anfang, Stopp bei Checkpoint A |
| Signaturschlüssel geht verloren, Updates sind dann unmöglich | Hoch | Sicherung an zwei Orten vor Version 0.1 |
| Handy geht verloren, alle Daten sind weg | Hoch | Backup (Aufgabe 16) vor dem ersten Release, Erinnerung daran |
| Pausentimer wird vom Energiesparen gestoppt | Mittel | Aufgabe 11 auf einem Samsung-Gerät bei gesperrtem Bildschirm prüfen |
| Samsung synchronisiert verspätet | Mittel | „Zuletzt aktualisiert“ anzeigen, Hinweis, Samsung Health einmal zu öffnen |
| Maschinell übersetzte Übungen sind falsch | Mittel | Stichproben an Checkpoint B und in Aufgabe 31 |
| Google verlangt ab 2027 schrittweise [verifizierte Entwickler](https://developer.android.com/developer-verification), Termin für Deutschland offen | Mittel | Kostenloses Konto für begrenzte Verteilung (bis 50 Geräte), sobald es hier gilt |
| Vier Themes vervielfachen den Prüfaufwand | Mittel | Gleicher Aufbau in allen Themes, Bildvergleichstests je Seite und Theme ab Aufgabe 32, ein Theme nach dem anderen |
| Google ändert Modelle, Preise oder Bedingungen | Mittel | Modell steht an einer Stelle, Handeingabe und Claude-App bleiben als Weg, vor Aufgabe 36 neu prüfen |
| Google-Schlüssel gerät in falsche Hände und verursacht Kosten | Mittel | Verschlüsselt speichern, nie in Backup, Export oder Protokoll, Hinweis auf ein Ausgabenlimit bei Google |
| Claude-App nimmt geteilte Dateien nicht an | Niedrig | Aufgabe 3 klärt es früh, Ausweichweg über Speichern oder Kopieren |

## Abschlussprüfung

Einmal komplett auf dem Testgerät: APK installieren, Onboarding als sehr große Person, Planvorschlag, Training in zwei Studios, Essen per Suche und Barcode, Samsung-Werte vergleichen, Wochenbericht, Export an Claude, Vorschlag übernehmen, alle vier Themes durchwechseln, Backup und Wiederherstellung. Danach dasselbe Onboarding auf einem zweiten Handy auf Englisch.
