# Spezifikation: Fitness-App (Arbeitstitel)

Stand: 24.12.2026. Freigegeben als Grundlage für [tasks/plan.md](tasks/plan.md) und [tasks/todo.md](tasks/todo.md).

> Das Repo `gymapp` ist zunächst privat, kann aber später öffentlich werden. Persönliche Werte (Größe, Gewicht, Gesundheitsdaten) gehören nicht hinein.

## 1. Ziel

Eine Android-App, die Samsung-Health-Daten, Trainingsplanung, Kalorienzählen und Auswertung verbindet. Sie läuft komplett auf dem Handy, kostet nichts im Betrieb und lässt sich als APK an Freunde weitergeben.

**Nutzer:** eine Person als Hauptnutzer, dazu Freunde, die die App über GitHub installieren und per Onboarding selbst einrichten.

## 2. Entscheidungen

| Thema | Entschieden |
|---|---|
| Plattform | Nur Android ab Version 9 (API 28), Kotlin und Jetpack Compose |
| Verteilung | Signierte APK über GitHub Releases. Repo [AnesKuki/gymapp](https://github.com/AnesKuki/gymapp), zunächst privat |
| App-ID | `io.github.aneskuki.gymapp`, nach dem ersten Release nicht mehr änderbar |
| Daten | Nur lokal, kein Login, kein Server, Backup als Datei |
| Sprache | Deutsch und Englisch ab Version 1, auch bei Übungen und Lebensmitteln |
| Ernährung | Diese App ist die einzige Quelle für Kalorien. Ernährungsdaten aus Samsung Health werden nicht importiert |
| Studios | Maschinen haben pro Studio einen eigenen Verlauf, freie Gewichte und Körpergewicht einen gemeinsamen |
| Plan, Berichte, Tipps | Feste, nachvollziehbare Regeln, die offline laufen |
| Claude | Kein API-Schlüssel. Markdown-Export für die Claude-App, Vorschläge kommen per Import zurück |
| Design | Vier wählbare Themes: Wärmebild (Standard), Raster, Lichtform, Glut. Gleicher Aufbau, anderer Look. Details in A11 |

## 3. Anforderungen

### A1 Onboarding
- Fragt ab: Ziel (Muskelaufbau, Abnehmen, Kraft, Fitness), Geschlecht (männlich, weiblich, divers/keine Angabe), Geburtsjahr, Größe, Gewicht, Zielgewicht, Trainingserfahrung, Trainingstage pro Woche, Dauer pro Einheit, Trainingsort und Geräte, Schwerpunkte, Beschwerden, Schlafziel.
- Alle Angaben sind später änderbar.
- Sobald es mehr als ein Theme gibt, beginnt das Onboarding mit der Theme-Auswahl (A11).
- Ergebnis: Kalorienziel, Proteinziel und ein Planvorschlag.

### A2 Große Menschen
- Größe von 120 bis 230 cm. Alle Berechnungen nutzen die echte Größe.
- Ab 190 cm bevorzugt der Planvorschlag Übungen, die mit langen Armen und Beinen oft angenehmer sind, z.B. Trap-Bar- oder rumänisches Kreuzheben statt klassischem, Kurzhantel- statt Langhantelbank. Das ist eine weiche Vorliebe, jede Übung bleibt tauschbar.
- Pro Gerät lassen sich Sitzhöhe, Lehne und Polster speichern. Sie erscheinen beim nächsten Training.
- Kein BMI-Urteil. Bewertet wird der Gewichtstrend.

### A3 Training
- Vorgeschlagene Pläne, eigene Pläne, eigene Workouts und eigene Übungen.
- Pro Übung mehrere Sätze mit Gewicht und Wiederholungen. Die Werte vom letzten Mal sind sichtbar.
- Pausentimer startet nach jedem Satz und meldet sich auch bei gesperrtem Bildschirm.
- Persönliche Rekorde und geschätztes 1RM werden automatisch erkannt.

### A4 Studios
- Mehrere Studios mit eigener Geräteliste und eigenen Gewichtsstufen.
- Studio ist beim Trainingsstart wählbar.
- Fehlt ein Gerät, schlägt die App eine Alternative mit gleichem Bewegungsmuster und gleicher Hauptmuskelgruppe vor.

### A5 Kalender und Verlauf
- Monatskalender mit Trainings und Einheiten pro Woche gegen das eigene Ziel.
- Graphen pro Übung sowie für Gewicht, Schlaf, Schritte, Kalorien und Protein.
- Mit einer Samsung-Uhr dazu Körperfett, Puls, Blutsauerstoff und VO2max. Wer nichts davon misst, sieht diese Graphen nicht.
- Mit der Uhr aufgezeichnete Bewegung wie Gehen oder Laufen steht als eigener Eintrag im Kalender, mit Dauer, Strecke, Kalorien und Puls. Als Krafttraining zählt sie nicht, auch nicht für das Wochenziel.

### A6 Ernährung
- Tagesansicht mit Kalorien, Protein, Kohlenhydraten und Fett gegen das Ziel.
- Eintragen per Suche, Barcode, eigenes Lebensmittel, Favorit oder gespeicherte Mahlzeit.

### A7 Berichte
- Woche, Monat und Quartal, jeweils mit Vergleich zum Zeitraum davor.
- Höchstens drei Tipps. Jeder nennt die Zahl, auf der er beruht.
- Reichen die Daten nicht, steht das im Bericht statt eines Tipps.

| Tipp | Regel (Startwert, wird an Checkpoint G justiert) |
|---|---|
| Mehr Protein | Schnitt unter 90 % des Ziels bei mindestens 4 eingetragenen Tagen |
| Mehr Schlaf | Schnitt mehr als 30 min unter dem Ziel oder 3 Nächte unter 6 h |
| Gewicht erhöhen | 2 Einheiten hintereinander alle Sätze am oberen Ende des Wiederholungsbereichs: nächste Gewichtsstufe des Geräts |
| Plateau | 4 Wochen und mindestens 4 Einheiten ohne besseres 1RM: leichtere Woche oder anderer Wiederholungsbereich |
| Kalorien anpassen | 14-Tage-Gewichtstrend liegt neben dem Ziel |
| Öfter trainieren | Weniger Einheiten als geplant |

### A8 Claude und Teilen
- Export als Markdown mit wählbarem Zeitraum und wählbaren Kategorien, per Teilen-Menü oder als Datei.
- Antworten von Claude lassen sich zurückholen. Die App zeigt alt gegen neu, übernommen wird erst nach Bestätigung.
- Essensfoto: Foto an die Claude-App teilen, Schätzung zurückholen, korrigieren, eintragen.
- Trainingspläne lassen sich als Datei oder QR-Code mit Freunden teilen.

### A9 Datenschutz und Sicherheit
- Kein automatisches Google-Backup der Gesundheitsdaten (`allowBackup` aus).
- Hinweis vor jedem Export, dass Gesundheitsdaten das Handy verlassen.
- Unter 18 Jahren keine Vorschläge zum Kaloriendefizit. Die App kennt nur das Geburtsjahr, deshalb gilt das bis zum Ende des Jahres, in dem jemand 18 wird.
- Das Kalorienziel liegt nie unter dem Grundumsatz.
- Sichtbarer Hinweis, dass die App keinen medizinischen Rat gibt.

### A10 Komfort
- Homescreen-Widget: Kalorien, Protein, Schritte, nächstes Training.
- Erinnerungen für Training, Essen und neuen Bericht, einzeln abschaltbar.

### A11 Themes
- Vier Themes: **Wärmebild** (warm, orange-rot, große dünne Schrift), **Raster** (Rot und Schwarz, Halbton und Pixelzahlen), **Lichtform** (leuchtende Verläufe, Serifenschrift), **Glut** (Orange, Sand und Braun, schräge fette Zahlen).
- Auswahl im Onboarding durch Wischen mit echter Vorschau, Wärmebild ist vorausgewählt. Später jederzeit in den Einstellungen änderbar.
- Ein Wechsel wirkt sofort, ohne Neustart, und ändert keine Daten. Die Wahl ist im Backup enthalten.
- In allen Themes sitzen Knöpfe, Werte und Abläufe an derselben Stelle. Es wechseln nur Farben, Schrift, Formen, Motiv, Fortschrittsbalken und die Darstellung des Pausentimers.
- Kleine Schrift hat in jedem Theme mindestens 4,5:1 Kontrast, große mindestens 3:1. Große Systemschrift schneidet nichts ab, bei reduzierten Animationen steht das Motiv still.
- Jeder Tab ist ein großes Motiv mit senkrechtem Titel, jede Unterseite beginnt mit einem Bild. Wo es um Übungen geht, ist das ein Körper, auf dem die trainierten Muskeln glühen. Das Onboarding und die Seiten zum Ändern des Profils bleiben schlicht.
- Die Wireframes legen fest, was wo sitzt, nicht wie es aussieht.
- Das Widget übernimmt die Farben des gewählten Themes.
- Schriften und Bilder liegen in der App, ohne Nachladen. Ihre Lizenzen und Herkunft stehen in `NOTICE.md`.

### A12 Bewegung
- Jeder Druck antwortet sofort: Die Fläche gibt nach und glüht unter dem Finger, eine Auswahl gibt dazu einen feinen Ruck in der Hand.
- Unterseiten schieben sich von rechts herein und gehen denselben Weg zurück. Tabs kommen aus der Richtung, in der sie liegen.
- Wichtige Zahlen zählen hoch, geänderte laufen vom alten zum neuen Wert. Vorgelesen wird sofort der Endwert.
- Was lädt, zeigt Platzhalter genau dort, wo gleich die Werte stehen.
- Am Rand zieht sich eine Seite ein Stück weiter und federt zurück.
- Große Momente (Ergebnis, Rekord) dürfen auffallen. Was man ständig tut, zum Beispiel Sätze eintragen, bewegt sich nur kurz und hält nie auf.
- Kurven und Zeiten stehen in `ui/Motion.kt`. Sind Animationen im Handy ausgeschaltet, ist alles sofort da.

## 4. Berechnungen (Startwerte, Quellen für die Tagesziele in `docs/adr/0003-zielwerte.md`)

- **Grundumsatz** nach Mifflin-St Jeor: `10 × kg + 6,25 × cm − 5 × Alter`, dazu `+5` (männlich) oder `−161` (weiblich). Bei divers/keine Angabe der Mittelwert `−78`. Liegt ein Grundumsatz aus der Körpermessung der Uhr vor, bietet die App ihn als Alternative an. Das Kalorienziel ändert sich erst nach Bestätigung.
- **Aktivität** nach Trainingstagen: 2-3 Tage 1,45, 4 Tage 1,55, 5-6 Tage 1,65. Danach korrigiert der Gewichtstrend.
- **Ziel:** Abnehmen −15 %, Muskelaufbau +10 %, Kraft +5 %, Fitness ±0.
- **Protein:** Abnehmen 2,0 g/kg, Muskelaufbau und Kraft 1,8 g/kg, Fitness 1,4 g/kg. Bezug ist das Zielgewicht, falls es unter dem aktuellen Gewicht liegt.
- **1RM** nach Epley: `Gewicht × (1 + Wiederholungen / 30)`, nur bis 12 Wiederholungen. In Aufgabe 14 gegen Quellen prüfen.

## 5. Datenquellen

| Quelle | Wofür | Lizenz und Pflichten |
|---|---|---|
| [Health Connect](https://developer.android.com/health-and-fitness/health-connect/data-types) | Schritte, Schlaf, Gewicht, Körperfett, Grundumsatz, Puls, Blutsauerstoff, VO2max, Workouts ([Samsungs Zuordnung](https://developer.samsung.com/health/blog/en/accessing-samsung-health-data-through-health-connect)) | Rechte einzeln anfragen, Verlaufsrecht für Daten älter als 30 Tage |
| [BLS 4.0](https://www.blsdb.de/) | 7.140 Lebensmittel ohne Barcode, deutsch und englisch | CC BY 4.0, Max Rubner-Institut nennen |
| [Open Food Facts](https://openfoodfacts.github.io/openfoodfacts-server/api) | Produkte per Barcode | ODbL, Quelle nennen, eigener User-Agent, 15 Produktabfragen pro Minute und IP |
| [free-exercise-db](https://github.com/yuhonas/free-exercise-db) | 892 Übungen, nur englisch, deutsche Namen von uns | Unlicense, Bilder sind nicht übernommen, ihre Herkunft wäre vorher zu prüfen |

## 6. Nicht in Version 1

- Coach-Chat in der App, Fotoschätzung direkt in der App, KI-formulierter Berichtstext. Alle drei brauchen einen API-Schlüssel, weil Anthropic [fremden Apps keinen Login mit dem Claude-Abo erlaubt](https://code.claude.com/docs/en/legal-and-compliance). Vorgemerkt für später: Coach mit Claude Opus 5.6 (Aufwand mittel, umschaltbar auf hoch), Essensfotos mit Claude Haiku 5.5, Schlüssel pro Nutzer.
- RIR, Aufwärm- und Supersätze, Körpermaße, Fortschrittsfotos, Wasser.
- Cloud-Sync, iPhone, Play Store.

## 7. Erfolgskriterien

1. Ein Freund installiert die App ohne Hilfe und hat nach dem Onboarding einen passenden Plan.
2. Ein echtes Training lässt sich komplett in der App aufzeichnen, auch bei Studiowechsel.
3. Ein voller Tag Essen ist per Suche und Barcode eingetragen.
4. Der Wochenbericht nennt Tipps, deren Zahlen mit den Rohdaten übereinstimmen.
5. Nach Neuinstallation und Wiederherstellung sind alle Daten wieder da.

## 8. Offene Punkte

| Punkt | Nötig vor |
|---|---|
| Anzeigename der App, Arbeitstitel „Gym“ (jederzeit änderbar) | Aufgabe 17 |
| Zugang für Freunde: Repo öffentlich machen oder APK direkt schicken, denn aus einem privaten Repo können sie nichts laden | Aufgabe 17 |
| Lizenz, Vorschlag MIT | Aufgabe 17 |
| Entwürfe der übrigen Seiten im Wärmebild-Look (Tagebuch, Kalender, Bericht, Plan) | jeweils vor der Aufgabe, die die Seite baut |
| Aufbau von Raster, Lichtform und Glut an Wärmebild angleichen | Aufgaben 32 bis 34 |
| Glut stärker von Wärmebild absetzen, beide sind orange | Aufgabe 34 |
| Helle und dunkle Variante je Theme, Vorschlag: keine in Version 1 | Aufgabe 32 |
