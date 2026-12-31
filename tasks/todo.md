# Aufgabenliste: Fitness-App

Hintergrund in [plan.md](plan.md), Anforderungen (A1 bis A11) in [SPEC.md](../SPEC.md).

**Gilt für jede Aufgabe:**
- `./gradlew test lint assembleDebug` läuft ohne Fehler.
- Alle neuen Texte sind auf Deutsch und Englisch vorhanden.
- Neue Seiten nutzen nur Farben, Schriften und Formen aus dem Theme, keine festen Werte.
- Neue Seiten bewegen sich nach SPEC A12, mit den Bausteinen aus `ui/Motion.kt`.
- Zurück, Knöpfe und kurze Wege halten sich an SPEC A14.
- Der genannte Handtest klappt auf dem Testgerät.

Umfang: S = 1-2 Dateien, M = 3-5 Dateien. Pfade beginnen in `app/src/main/…/` oder `domain/src/main/…/`.

---

## Phase 0: Fundament und Risiken

### [x] Aufgabe 1: Grundgerüst
Projekt mit den Modulen `:app` und `:domain`, Navigation, Theme-Schnittstelle mit Wärmebild als erstem Theme und zwei Sprachen.
- [x] App startet auf dem Testgerät mit leeren Tabs
- [x] Sprache ist in der App umschaltbar
- [x] Farben, Schriften, Formen, Motiv und Timer-Darstellung kommen aus einem austauschbaren `AppTheme`
- [x] Eine fehlende Übersetzung bricht den Build ab
- **Prüfen:** `./gradlew test lint assembleDebug`, danach testweise eine Übersetzung löschen
- **Braucht:** nichts · **Umfang:** M
- **Dateien:** `settings.gradle.kts`, `app/build.gradle.kts`, `domain/build.gradle.kts`, `MainActivity.kt`, `ui/theme/AppTheme.kt`, `ui/theme/Waermebild.kt`

### [ ] Aufgabe 2: Health-Connect-Test
Klärt, ob eine APK ohne Store Samsung-Daten lesen darf.
- [ ] Signierte Release-APK wurde als Datei installiert, nicht über Android Studio oder ADB
- [x] Schritte, Schlaf und Gewicht aus Samsung Health erscheinen, auch älter als 30 Tage
- [x] Ergebnis steht in `docs/adr/0001-health-connect.md`
- **Prüfen:** Werte mit Samsung Health vergleichen
- **Braucht:** 1 · **Umfang:** S
- **Dateien:** `health/HealthConnectReader.kt`, `AndroidManifest.xml`

### [x] Aufgabe 3: Claude-App-Test
Klärt, was die Claude-App über das Teilen-Menü annimmt.
- [x] Markdown-Datei, reiner Text und Foto sind einzeln getestet
- [x] Ergebnis und Ausweichweg stehen in `docs/adr/0002-claude-sharing.md`
- **Prüfen:** Testdatei teilen und Claude eine Frage dazu stellen
- **Braucht:** 1 · **Umfang:** S
- **Dateien:** `exchange/ShareSheet.kt`

### [ ] Checkpoint A
- [ ] Aufgabe 2 erfolgreich. Falls nicht: stoppen und die Datenanbindung neu entscheiden

---

## Phase 1: Training

### [x] Aufgabe 4: Onboarding und Profil
- [x] Alle Felder aus A1 werden gespeichert und sind später änderbar
- [x] Größen von 120 bis 230 cm funktionieren, unsinnige Werte werden mit Hinweis abgelehnt
- [x] Ein Abbruch mitten im Onboarding verliert keine Eingaben
- **Prüfen:** Onboarding mit normaler und sehr großer Person, App dazwischen beenden
- **Braucht:** 1 · **Umfang:** M
- **Dateien:** `onboarding/OnboardingScreen.kt`, `onboarding/ProfileViewModel.kt`, `data/AppDatabase.kt`, `domain/profile/Profile.kt`

### [x] Aufgabe 5: Zielwerte
Kalorien- und Proteinziel nach SPEC Abschnitt 4, Startwerte dabei gegen Quellen prüfen.
- [x] Tests für 150 bis 210 cm und alle Geschlechtsangaben bestehen
- [x] Unter 18 gibt es kein Defizit, das Ziel liegt nie unter dem Grundumsatz
- [x] Ergebnisseite erklärt, wie die Zahlen entstehen
- **Prüfen:** `./gradlew :domain:test`
- **Braucht:** 4 · **Umfang:** S
- **Dateien:** `domain/targets/TargetCalculator.kt`, `onboarding/TargetsScreen.kt`

### [x] Aufgabe 6: Übungskatalog
- [x] Importskript erzeugt Übungen mit Bewegungsmuster, Gerätetyp, Muskeln und Namen in beiden Sprachen
- [x] Suche findet „Bankdrücken“ und „bench press“
- [x] Filter nach Muskel und Gerät funktionieren, eigene Übungen sind anlegbar
- **Prüfen:** Skript zweimal laufen lassen, Ergebnis ist identisch
- **Braucht:** 1 · **Umfang:** M
- **Dateien:** `tools/import-exercises`, `assets/exercises.json`, `exercises/ExerciseRepository.kt`, `exercises/ExerciseListScreen.kt`

### [x] Checkpoint B
- [x] Onboarding bis Zielwerte läuft
- [x] Deutsche Übungsnamen stichprobenartig vom Nutzer geprüft

### [x] Aufgabe 7: Studios und Geräte
- [x] Zwei Studios mit eigenen Geräten und Gewichtsstufen sind anlegbar
- [x] Sitzhöhe, Lehne und Polster sind pro Gerät speicherbar
- [x] Eine Vorlage „typisches Studio“ spart das Eintippen
- **Prüfen:** Studio aus Vorlage anlegen und ein Gerät entfernen
- **Braucht:** 6 · **Umfang:** M
- **Dateien:** `gyms/GymScreen.kt`, `gyms/DeviceScreen.kt`, `domain/gym/Device.kt`

### [x] Aufgabe 8: Pläne und eigene Workouts
- [x] Plan mit Tagen, Übungen, Sätzen, Wiederholungsbereich und Pause ist erstellbar
- [x] Pläne sind bearbeitbar, kopierbar und aktivierbar
- [x] Einzelne Workouts ohne Plan sind möglich
- **Prüfen:** Plan mit drei Tagen anlegen, kopieren, Original bleibt unverändert
- **Braucht:** 6 · **Umfang:** M
- **Dateien:** `plans/PlanRepository.kt`, `plans/PlanEditScreen.kt`, `domain/plan/Plan.kt`

### [x] Aufgabe 9: Planvorschlag
Ganzkörper bei 2-3 Tagen, Ober-/Unterkörper bei 4, Push/Pull/Beine gemischt bei 5-6.
- [x] Es kommen nur Übungen vor, für die Geräte vorhanden sind
- [x] Beschwerden schließen passende Übungen aus, Vorlieben ab 190 cm greifen
- [x] Vorschlag ist vor dem Übernehmen änderbar
- **Prüfen:** `./gradlew :domain:test` für jede Kombination aus Tagen und Ausstattung
- **Braucht:** 5, 7, 8 · **Umfang:** M
- **Dateien:** `domain/plan/PlanGenerator.kt`, `domain/plan/Templates.kt`, `onboarding/PlanSuggestionScreen.kt`

### [x] Checkpoint C
- [x] Der Nutzer bekommt nach dem Onboarding einen Plan, den er oder sie wirklich trainieren würde

### [x] Aufgabe 10: Training aufzeichnen
- [x] Ein Satz ist mit wenigen Tippern erfasst, die Werte vom letzten Mal sind vorausgefüllt
- [x] Übungen lassen sich während des Trainings tauschen, ergänzen und auslassen
- [x] Ein App-Abbruch verliert kein laufendes Training
- **Prüfen:** App mitten im Training zwangsweise beenden und wieder öffnen
- **Braucht:** 8 · **Umfang:** M
- **Dateien:** `domain/training/Training.kt`, `training/TrainingScreen.kt`, `training/TrainingViewModel.kt`, `training/TrainingRepository.kt`

### [x] Aufgabe 11: Pausentimer
- [x] Startet nach jedem Satz und ist verlängerbar oder abbrechbar
- [x] Meldet sich pünktlich bei gesperrtem Bildschirm
- **Prüfen:** 3 Minuten Pause mit gesperrtem Samsung-Gerät, dreimal hintereinander
- **Braucht:** 10 · **Umfang:** S
- **Dateien:** `training/RestTimer.kt`, `training/RestAlarm.kt`

### [x] Aufgabe 12: Studiowechsel
- [x] Beinpresse in Studio A und B hat getrennte Verläufe, Bankdrücken einen gemeinsamen
- [x] Fehlt ein Gerät, kommt eine Alternative mit gleichem Bewegungsmuster
- [x] Geräteeinstellungen des gewählten Studios sind sichtbar
- **Prüfen:** dasselbe Workout in zwei Studios starten
- **Braucht:** 7, 10 · **Umfang:** M
- **Dateien:** `domain/gym/ExerciseSubstitution.kt`, `domain/progress/HistoryKey.kt`, `training/StartScreen.kt`, `training/TrainingScreen.kt`, `data/TrainingDao.kt`

### [ ] Checkpoint D
- [ ] Ein echtes Training im Studio komplett mit der App aufgezeichnet

### [x] Aufgabe 13: Kalender
- [x] Monatsansicht zeigt Trainings, ein Tipp öffnet die Einheit
- [x] Einheiten pro Woche gegen das eigene Ziel stimmen, auch über den Monatswechsel
- **Prüfen:** Test für Wochen, die in zwei Monaten liegen
- **Braucht:** 10 · **Umfang:** S
- **Dateien:** `calendar/CalendarScreen.kt`

### [x] Aufgabe 14: Übungsverlauf und Rekorde
- [x] Graph für Gewicht, Volumen und 1RM pro Übung mit wählbarem Zeitraum
- [x] Neue Rekorde erscheinen nach dem Training
- **Prüfen:** Testdaten über 12 Wochen, Rekord per Hand nachrechnen
- **Braucht:** 12 · **Umfang:** M
- **Dateien:** `progress/ExerciseProgressScreen.kt`, `domain/progress/Records.kt`, `ui/charts/LineChart.kt`

### [x] Aufgabe 15: Steigerung und Plateau
- [x] Alle Regeln aus A13 und die Plateau-Regel aus A7 haben je einen Test für „greift“ und „greift nicht“
- [x] Beispiele stimmen: Bankdrücken 80 → 82,5 kg nach 12 Wiederholungen, Kurzhantel 10 → 12 kg erst nach etwa 16
- [x] Der Vorschlag bleibt auf den Stufen des Geräts und unter seinem Höchstgewicht
- [x] Vor dem ersten Satz steht der Vorschlag mit Grund, ohne Tipp ändert sich nichts
- [x] Die Startwerte sind gegen Quellen geprüft und in `docs/adr/` begründet
- **Prüfen:** `./gradlew :domain:test`, danach zwei gute Trainings nachstellen und den Vorschlag annehmen
- **Braucht:** 12, für Plateau auch 14 · **Umfang:** M
- **Dateien:** `domain/progress/ProgressionRules.kt`, `training/TrainingScreen.kt`

### [ ] Aufgabe 16: Backup und Wiederherstellung
- [x] Export enthält alle Nutzerdaten in einer Datei mit Versionsnummer
- [ ] Export, Neuinstallation und Import ergeben denselben Stand
- [x] Eine beschädigte Datei ändert nichts am Bestand
- **Prüfen:** Rundlauf-Test und einmal per Hand mit echter Neuinstallation
- **Braucht:** 14 · **Umfang:** M
- **Dateien:** `backup/BackupService.kt`, `backup/BackupScreen.kt`

### [ ] Aufgabe 17: GitHub-Release
- [x] Repo mit Lizenz, Quellenangaben (auch für Schriften und Bilder) und README in beiden Sprachen, ohne persönliche Daten in der Historie
- [ ] GitHub Actions baut bei jedem Tag eine signierte APK, der Schlüssel liegt nur in den Secrets und an zwei Sicherungsorten
- [x] Ein Update über eine ältere Version behält alle Daten
- **Prüfen:** eine zweite Person installiert nur mit der README
- **Braucht:** 16, Lizenz, App-Name, Entscheidung privat oder öffentlich · **Umfang:** M
- **Dateien:** `.github/workflows/release.yml`, `README.md`, `README.de.md`, `LICENSE`, `NOTICE.md`

### [ ] Checkpoint E: Version 0.1
- [ ] Nutzer und Freunde trainieren damit

---

## Umbau: Onboarding

Entwurf aller Seiten, Regeln und Bilderliste in [onboarding.md](onboarding.md). Reihenfolge: 43, 38, 40, 39, 41. Nicht gleichzeitig mit Aufgaben, die `ui/Form.kt` ändern, und vor 32, denn die fügt dem Onboarding eine Seite hinzu.

### [ ] Aufgabe 43: Lava
Willkommensseite, Lavastrom beim Blättern im Onboarding. Die Wasserringe unter dem Finger sind auf Wunsch wieder entfernt.
- [x] Unter Android 13 und ohne Animationen läuft alles ohne Lava, nichts fehlt zum Bedienen
- [x] In Ruhe wird nichts gezeichnet, nur die Lava auf der Willkommensseite fließt immer
- [ ] Auf dem Testgerät ruckelt nichts
- **Offen:** Bildrate und Akku auf dem Testgerät. Android 9 ist nur mit Robolectric gerendert, im Emulator noch nicht durchgegangen
- **Prüfen:** Bildrate und Akku auf dem Testgerät messen, danach auf Android 9 im Emulator durchgehen
- **Braucht:** 4 · **Umfang:** M
- **Dateien:** `ui/Lava.kt`, `ui/theme/Waermebild.kt`, `onboarding/OnboardingScreen.kt`

### [ ] Aufgabe 38: Körper zum Antippen
Schwerpunkte in der Wärmekamera, Beschwerden im Seismografen. Braucht keine neuen Bilder.
- [x] Muskeln werden durch Reiben oder Tippen warm
- [x] Alle sieben Schwerpunkte und vier Beschwerden lassen sich am Körper und über ihren Namen wählen, beides zeigt immer dasselbe
- [x] Der Körper dreht sich per Wischen und Knopf, bei Rücken und Po über den Namen von selbst
- [x] Beschwerden sind auf einen Blick von Schwerpunkten zu unterscheiden
- [x] Ein angefangenes Onboarding aus der alten Version geht ohne Fehler weiter
- **Offen:** mit TalkBack auf dem Testgerät durchgehen
- **Prüfen:** auf kleinem Bildschirm, mit doppelter Schrift und mit TalkBack jeden Bereich wählen
- **Braucht:** 43 · **Umfang:** M
- **Dateien:** `ui/BodyPicker.kt`, `ui/BodyPicture.kt`, `onboarding/OnboardingScreen.kt`, `domain/profile/Profile.kt`

### [x] Aufgabe 39: Ziel und Geräte als Bilder
- [x] Die vier Ziele sind Bildstreifen, der gewählte wächst und zeigt seine Erklärung
- [x] Geräte sind Röntgenbilder, die je nach Ort aufglühen und einzeln schaltbar bleiben
- [x] Bei den Tageszielen füllt Lava die Seite, die Zahlen zählen hoch und sind immer gut lesbar
- [x] Herkunft der neuen Bilder steht in `NOTICE.md`
- **Prüfen:** neben die Skizze halten, Text überall lesbar
- **Braucht:** 43 · **Umfang:** M
- **Dateien:** `ui/PictureChoice.kt`, `ui/theme/Waermebild.kt`, `onboarding/OnboardingScreen.kt`, `onboarding/TargetsScreen.kt`

### [ ] Aufgabe 40: Ziehen statt Tippen
Riesige Zahl für die Größe, Hantelscheiben für das Gewicht, Kohlen und Zündschnur für das Training, Sonnenuntergang für den Schlaf.
- [x] Jeder Wert lässt sich ziehen, mit Ruck bei jedem Schritt, und durch Tippen auf die Zahl genau eingeben
- [x] Startwerte zählen erst nach einer Berührung, Grenzen und Hinweise bleiben wie bisher
- [x] Die Seiten in den Einstellungen nutzen dieselben Bausteine
- **Prüfen:** 120 und 230 cm sowie 30 und 300 kg einstellen, Zeit für das ganze Onboarding auf dem Testgerät messen (noch offen)
- **Braucht:** 43 · **Umfang:** M
- **Dateien:** `ui/DragValue.kt`, `onboarding/OnboardingScreen.kt`

### [ ] Aufgabe 41: Weiblicher Körper (freiwillig)
- [ ] Bei „Weiblich“ zeigt die ganze App den weiblichen Körper, bei „Divers oder keine Angabe“ ist er wählbar
- [ ] Alle Muskeln glühen an der richtigen Stelle
- **Prüfen:** jeden Muskel an beiden Körpern ansehen
- **Braucht:** 38, zwei Bilder · **Umfang:** M
- **Dateien:** `ui/BodyPicture.kt`, `ui/BodyPicker.kt`

### [ ] Aufgabe 44: Trainings- und Essenszeiten im Onboarding
Gewünscht am 31.12.2026. Die Erinnerungen selbst gibt es seit Aufgabe 30, gespeichert werden sie über `ReminderDao`.
- [ ] Das Onboarding fragt, wann man meistens trainiert und wann man meistens isst. Beides ist freiwillig und mit einem Tipp übersprungen
- [ ] Die Antworten stellen die Uhrzeiten der Erinnerungen ein. Eingeschaltet werden sie nur, wenn man das auf der Seite ausdrücklich will, sonst bleiben alle aus
- [ ] Erst dann fragt die App nach dem Recht für Mitteilungen
- **Prüfen:** Onboarding mit und ohne Antwort durchgehen, danach die Seite „Erinnerungen“ in den Einstellungen ansehen
- **Braucht:** 30, 40 · **Umfang:** S
- **Dateien:** `onboarding/OnboardingScreen.kt`, `reminders/`

---

## Phase 2: Ernährung

### [x] Aufgabe 18: Tagebuch mit BLS-Suche
- [x] „Haferflocken“ und die englische Suche treffen offline
- [x] Tagesansicht zeigt Kalorien und Makros gegen das Ziel
- [x] Einträge sind änderbar, löschbar und in Gramm oder Portionen möglich
- **Prüfen:** drei Lebensmittel mit den BLS-Werten vergleichen
- **Braucht:** 5 · **Umfang:** M
- **Dateien:** `tools/import-bls`, `nutrition/FoodRepository.kt`, `nutrition/DiaryScreen.kt`, `nutrition/FoodSearchScreen.kt`

### [x] Aufgabe 19: Barcode
- [x] Bekannte Produkte laden nach dem ersten Scan aus dem lokalen Speicher
- [x] Unbekannte und unvollständige Produkte sowie fehlendes Internet führen zur Handeingabe
- [x] User-Agent nennt App und Repo, keine persönlichen Daten
- **Prüfen:** fünf Produkte aus dem Haushalt, einmal im Flugmodus
- **Braucht:** 18 · **Umfang:** M
- **Dateien:** `nutrition/BarcodeScanner.kt`, `nutrition/OpenFoodFactsClient.kt`

### [x] Aufgabe 20: Eigene Lebensmittel und Mahlzeiten
- [x] Eigene Lebensmittel sind speicherbar
- [x] Eine Mahlzeit entsteht einmal aus mehreren Lebensmitteln mit Gewicht, zum Beispiel Overnight Oats, und ist später änderbar
- [x] Was schon im Tagebuch steht, lässt sich direkt als Mahlzeit speichern
- [x] Beim Eintragen geht auch eine halbe oder doppelte Portion, ohne die Zutaten einzeln anzufassen
- [x] Favoriten und Mahlzeiten sind in zwei Tippern eingetragen
- **Prüfen:** Frühstück speichern und am nächsten Tag eintragen
- **Braucht:** 18 · **Umfang:** M
- **Dateien:** `nutrition/MealEditScreen.kt`, `nutrition/FoodEditScreen.kt`, `nutrition/FoodSearchScreen.kt`

### [x] Aufgabe 36: Google-Schlüssel hinterlegen
Freiwillig, nach A15. Vorher Modelle, Preise und Bedingungen aus `docs/adr/0005-google-schluessel.md` neu prüfen.
- [x] Schlüssel lässt sich am Ende des Onboardings und in den Einstellungen eingeben, ändern und löschen, das Onboarding geht auch ohne
- [x] Beim Speichern wird er geprüft. Falscher Schlüssel, fehlendes Internet und fehlende Abrechnung haben je eine eigene Meldung
- [x] Er liegt verschlüsselt im Android Keystore. Ein Test zeigt, dass er in Backup, Export und Protokoll nicht vorkommt
- [x] Unter 18 erscheint die Funktion nirgends
- **Prüfen:** Schlüssel auf dem Handy eingeben, App neu starten, löschen. Der Schlüssel wird nie in den Chat oder ins Repo kopiert
- **Braucht:** 4, 16 · **Umfang:** M
- **Dateien:** `ai/KeyStore.kt`, `ai/GeminiClient.kt`, `ai/KeyScreen.kt`, `onboarding/OnboardingScreen.kt`

### [ ] Aufgabe 37: Essensfoto direkt schätzen
- [x] Foto aufnehmen oder auswählen, nach der Antwort stehen Lebensmittel mit Menge und Nährwerten da
- [x] Jeder Wert ist änderbar, eingetragen wird erst nach Bestätigung und mit der Markierung „Schätzung“
- [x] Das Foto geht verkleinert und ohne Aufnahmeort an Google, sonst nur der Satz dazu
- [x] Tests für gute, kaputte und leere Antwort, falschen Schlüssel, erreichtes Limit und kein Internet. Jeder Fehler führt zur Handeingabe
- **Prüfen:** zehn Teller schätzen, drei davon vorher abwiegen, Abweichung und Kosten pro Foto in ADR 0005 notieren
- **Braucht:** 18, 20, 36 · **Umfang:** M
- **Dateien:** `ai/GeminiClient.kt`, `nutrition/PhotoEstimateScreen.kt`, `domain/food/FoodEstimate.kt`

### [ ] Checkpoint F: Version 0.2
- [ ] Ein ganzer Tag Essen eingetragen

---

## Phase 3: Samsung-Daten und Berichte

### [x] Aufgabe 21: Samsung-Sync
Zuerst mit einer Uhr prüfen, welche Werte wirklich ankommen. Samsungs Liste kann sich je nach Version ändern.
- [x] Schritte, Schlaf, Gewicht, Körperfett und Puls sind nach dem Öffnen aktuell
- [x] Grundumsatz, VO2max und Blutsauerstoff kommen dazu, fehlende Werte stören nicht
- [x] Der gemessene Grundumsatz ändert das Kalorienziel erst nach Bestätigung
- [x] Mehrfacher Sync verdoppelt nichts, entzogene Rechte führen zu einem klaren Hinweis
- [x] Gewicht ist auch per Hand eintragbar, bei mehreren Werten am Tag gilt der neueste
- **Prüfen:** Tageswerte mit Samsung Health vergleichen, Sync dreimal auslösen
- **Braucht:** 2, 4 · **Umfang:** M
- **Dateien:** `health/HealthSync.kt`, `health/HealthRepository.kt`, `health/TodayScreen.kt`

### [x] Aufgabe 22: Trends und importierte Workouts
- [x] Graphen für Gewicht (mit 7-Tage-Schnitt), Schlaf und Schritte, mit Uhr auch Körperfett, Puls, Blutsauerstoff und VO2max
- [x] Gehen, Laufen und Ähnliches stehen als eigene Einträge mit Dauer, Strecke, Kalorien und Puls im Kalender und zählen nicht als Krafttraining
- [x] Ein mit der Uhr mitgetracktes Training zählt nur einmal im Kalender
- **Prüfen:** Test mit überlappenden Zeiträumen
- **Braucht:** 13, 14, 21 · **Umfang:** M
- **Dateien:** `progress/TrendsScreen.kt`, `domain/health/WorkoutMatcher.kt`

### [x] Aufgabe 23: Berichtsregeln
- [x] Jede Regel aus A7 hat Tests für „greift“, „greift nicht“ und „zu wenig Daten“
- [x] Höchstens drei Tipps, nach Wichtigkeit sortiert, jeder mit seiner Zahl
- **Prüfen:** `./gradlew :domain:test`
- **Braucht:** 15, 18, 21 · **Umfang:** M
- **Dateien:** `domain/report/ReportBuilder.kt`, `domain/report/TipRules.kt`

### [x] Aufgabe 24: Berichtsansicht
- [x] Woche, Monat und Quartal mit Vergleich zum Zeitraum davor
- [x] Graphen und begründete Tipps, ältere Berichte bleiben abrufbar
- **Prüfen:** Zahlen eines Berichts per Hand mit den Rohdaten vergleichen
- **Braucht:** 23 · **Umfang:** M
- **Dateien:** `reports/ReportScreen.kt`, `reports/ReportFacts.kt`, `reports/ReportLabels.kt`

### [ ] Checkpoint G: Version 0.3
- [ ] Erster echter Wochenbericht gelesen, Startwerte der Regeln justiert

---

## Phase 4: Claude und Teilen

### [ ] Aufgabe 25: Markdown-Export
- [x] Zeitraum und Kategorien sind wählbar, vor dem Teilen kommt ein Datenschutzhinweis
- [x] Datei enthält Profil, Ziele, Plan, Verlauf, Schlaf, Ernährung und den letzten Bericht
- [ ] Claude beantwortet „Warum stagniert mein Bankdrücken?“ mit den richtigen Zahlen
- **Prüfen:** Export mit der Claude-App testen
- **Braucht:** 3, 24 · **Umfang:** M
- **Dateien:** `exchange/MarkdownExporter.kt`, `exchange/ExportScreen.kt`

### [ ] Aufgabe 26: Pläne teilen
- [x] Plan geht als Datei oder QR-Code, zu große Pläne nur als Datei
- [x] Beim Import werden fehlende Geräte ersetzt und eigene Übungen mitgenommen
- **Prüfen:** Plan zwischen zwei Handys übertragen
- **Braucht:** 8, 12 · **Umfang:** M
- **Dateien:** `exchange/PlanFormat.kt`, `exchange/PlanShareScreen.kt`, `exchange/PlanImportScreen.kt`

### [ ] Aufgabe 27: KI-Vorschläge über den Google-Schlüssel
Statt Antworten aus der Claude-App zurückzuholen, fragt die App Google direkt (entschieden am 31.12.2026), mit dem stärksten Modell aus dem kostenlosen Kontingent.
- [x] Vorher ist zu sehen und wählbar, was an Google geht und was es ungefähr kostet
- [x] Planänderungen und neue Zielwerte erscheinen als alt gegen neu, übernommen wird erst nach Bestätigung. Der alte Plan bleibt, der neue liegt daneben und wird aktiv
- [x] Ungültige oder unpassende Antworten ändern nichts und nennen den Grund
- [x] Die Grenzen aus A9 gelten auch für Vorschläge
- **Prüfen:** Tests mit gültigen, kaputten und unsinnigen Antworten, einmal echt mit eigenem Schlüssel
- **Braucht:** 25, 36 · **Umfang:** M
- **Dateien:** `ai/SuggestScreen.kt`, `ai/GeminiClient.kt`, `domain/suggest/Review.kt`

### Aufgabe 28: Essensfoto über die Claude-App
Gestrichen am 31.12.2026, Essensfotos laufen nur über den Google-Schlüssel (Aufgabe 37).

### [ ] Checkpoint H
- [ ] Export und Frage an Claude, dazu ein KI-Vorschlag über Google, einmal komplett

---

## Phase 5: Abrunden

### [ ] Aufgabe 29: Widgets
- [x] Ein großes zeigt Kalorien, Protein, Schritte und nächstes Training, ein kleines nur Kalorien und Protein
- [ ] Ein schlichtes dunkles mit dünner heller Schrift ist für den Sperrbildschirm und das Always-on-Display gedacht. Am 31.12.2026 fehlte es in Samsungs Auswahl. Dafür gibt es jetzt eine kleine Fassung mit Samsungs eigenen, nicht dokumentierten Angaben (`widget_lock.xml`), sonst bleibt der Weg über LockStar in Good Lock
- [ ] Sie aktualisieren sich nach Einträgen und Sync, ein Tipp öffnet die passende Seite
- [ ] Sie übernehmen die Farben des gewählten Themes
- **Prüfen:** Widget auf den Homescreen legen und Essen eintragen
- **Braucht:** 20, 21 · **Umfang:** M
- **Dateien:** `widget/Widgets.kt`, `widget/DayFacts.kt`

### [ ] Aufgabe 30: Erinnerungen
- [x] Training, Essen und neuer Bericht sind einzeln einschaltbar, die Uhrzeit ist wählbar, anfangs sind alle aus
- [x] Training meldet sich nur an geplanten Tagen ohne Training, Essen nur, wenn noch etwas fehlt
- [ ] Nach einem Neustart des Handys laufen sie weiter
- **Prüfen:** Erinnerung setzen, Handy neu starten
- **Braucht:** 24 · **Umfang:** S
- **Dateien:** `reminders/Reminders.kt`, `reminders/RemindersScreen.kt`, `domain/reminder/Reminder.kt`

### [ ] Aufgabe 31: Übungsanleitungen auf Deutsch
In Paketen zu etwa 100 Übungen.
- [ ] Jede Übung hat eine deutsche und eine englische Anleitung
- [ ] Pro Paket sind zehn zufällige Übungen geprüft
- **Prüfen:** Skript meldet null fehlende Anleitungen
- **Braucht:** 6 · **Umfang:** M
- **Dateien:** `assets/exercises.json`

### [ ] Aufgabe 32: Theme-Auswahl und Raster
Auswahl nach A11 mit Wärmebild und Raster.
- [ ] Das Onboarding beginnt mit der Auswahl, Wärmebild ist vorausgewählt, die Vorschau zeigt die echte Startseite
- [ ] In den Einstellungen wirkt ein Wechsel sofort, bleibt nach einem Neustart erhalten und ändert keine Daten
- [ ] Die Wahl steckt im Backup. Ein unbekanntes Theme in einer Sicherung führt zu Wärmebild statt zu einem Fehler
- [ ] Bildvergleichstests decken jede Hauptseite in beiden Themes ab, auch mit großer Systemschrift
- **Prüfen:** Theme mitten in einem laufenden Training mit aktivem Pausentimer wechseln
- **Braucht:** 4, 16, Checkpoint E · **Umfang:** M
- **Dateien:** `onboarding/ThemePickerScreen.kt`, `settings/ThemeSettings.kt`, `ui/theme/ThemeStore.kt`, `ui/theme/Raster.kt`

### [ ] Aufgabe 33: Theme Lichtform
- [ ] Alle Hauptseiten laufen in Lichtform, ohne dass eine Seite dafür geändert wurde
- [ ] Die Sanduhr im Pausentimer zeigt die echte Restzeit
- [ ] Kontrastwerte aus A11 sind eingehalten, Verläufe ruckeln beim Scrollen nicht
- **Prüfen:** Bildvergleichstests, danach ein Training auf dem Testgerät
- **Braucht:** 32 · **Umfang:** S
- **Dateien:** `ui/theme/Lichtform.kt`

### [ ] Aufgabe 34: Theme Glut
- [ ] Glut ist auf einen Blick von Wärmebild zu unterscheiden
- [ ] Alle Hauptseiten laufen in Glut, ohne dass eine Seite dafür geändert wurde
- [ ] Kontrastwerte aus A11 sind eingehalten
- **Prüfen:** Bildvergleichstests, danach alle vier Themes nacheinander auf dem Testgerät
- **Braucht:** 32, angepasster Entwurf · **Umfang:** S
- **Dateien:** `ui/theme/Glut.kt`

### [ ] Aufgabe 35: Bedienung am Ende prüfen
Einmal durch die ganze App nach A14, wenn alle Funktionen da sind.
- [ ] Tipps sind gezählt für: Training starten, Satz eintragen, Essen eintragen, Bericht öffnen. Was sich sparen lässt, ist gespart
- [ ] Ein Tipp auf das Kästchen des jetzigen Satzes trägt ihn ein, so wie „Satz geschafft“
- [ ] Jede Seite hält sich an die Regeln für Zurück und Knöpfe aus A14
- [ ] Jemand, der die App nicht kennt, startet und beendet ein Training ohne Hilfe
- **Prüfen:** ein Training mit einer Hand, danach ein Freund ohne Erklärung
- **Braucht:** 24, 30, 34 · **Umfang:** M
- **Dateien:** je nach Fund

### [ ] Checkpoint I: Version 1.0
- [ ] Abschlussprüfung aus [plan.md](plan.md) bestanden

---

## Ganz am Ende, optional

### [ ] Aufgabe 42: Ranked-System mit Elo (optional)
Ligen zum Hocharbeiten wie in League of Legends, zum Beispiel Bronze, Silber und Gold. Wer trainiert und die Vorgaben einhält, gewinnt Elo und steigt auf. Wer Training, Eintragen oder Kalorienziel auslässt, verliert Elo.

**Vor dem Bauen den Nutzer fragen, ausdrücklich so gewünscht:**
- Welche Ligen gibt es, mit Stufen darin (Bronze III bis I) oder ohne, und wie lange soll der Weg nach oben dauern?
- Was zählt wie viel: Training, vollständig eingetragener Plan, Kalorien, Protein, Schlaf, Rekorde?
- Wie genau müssen die Kalorien stimmen, und was gilt für Tage ohne Eintrag?
- Kann man absteigen, und gibt es davor einen Schutz? Was gilt bei Krankheit, Urlaub und geplanten Ruhetagen?
- Gibt es Saisons mit Neustart, und womit fängt man an?
- Wo ist der Rang zu sehen: „Heute“, Fortschritt, Zusammenfassung nach dem Training, Widget?
- Nur für sich allein oder auch mit Freunden vergleichen? Die App hat kein Konto und keinen Server.
- Welche Bilder braucht es, zum Beispiel ein Abzeichen je Liga und eines für den Aufstieg? Liste mit fertigen Prompts wie in [onboarding.md](onboarding.md).

**Vorschläge dazu, noch nicht entschieden:**
- Zu wenig essen bringt nie Elo, und unter 18 zählen Kalorien gar nicht. Mehr Training als geplant bringt nichts extra, damit niemand Ruhetage auslässt.
- Das System lässt sich ausschalten.
- Elo wird aus den vorhandenen Daten berechnet, jede Änderung nennt ihren Grund. Nachgetragenes zählt mit.
- Eigene Namen und Abzeichen im Stil der App, nichts aus League of Legends übernehmen.

- [ ] Fragen sind beantwortet und die Regeln stehen in SPEC.md
- [ ] Tests für Gewinn, Verlust, Aufstieg, Abstieg und fehlende Daten
- **Prüfen:** mit den echten Daten der letzten Wochen nachrechnen, ob der Rang sich fair anfühlt
- **Braucht:** Checkpoint I, 18, 24 · **Umfang:** wird nach den Fragen festgelegt
- **Dateien:** werden nach den Fragen festgelegt
