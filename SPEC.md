# Spezifikation: Fitness-App (Arbeitstitel)

Stand: 24.12.2026. Freigegeben als Grundlage für [tasks/plan.md](tasks/plan.md) und [tasks/todo.md](tasks/todo.md).

> Das Repo `gymapp` ist zum Veröffentlichen gedacht. Persönliche Werte (Größe, Gewicht, Gesundheitsdaten) gehören nicht hinein.

## 1. Ziel

Eine Android-App, die Samsung-Health-Daten, Trainingsplanung, Kalorienzählen und Auswertung verbindet. Sie läuft komplett auf dem Handy, kostet nichts im Betrieb und lässt sich als APK an Freunde weitergeben.

**Nutzer:** eine Person als Hauptnutzer, dazu Freunde, die die App über GitHub installieren und per Onboarding selbst einrichten.

## 2. Entscheidungen

| Thema | Entschieden |
|---|---|
| Plattform | Nur Android ab Version 9 (API 28), Kotlin und Jetpack Compose |
| Verteilung | Signierte APK über GitHub Releases im selben Repo wie der Code, [gymapp](https://github.com/AnesKuki/gymapp), MIT-Lizenz. Ablauf: `docs/release.md` |
| App-ID | `io.github.aneskuki.gymapp`, nach dem ersten Release nicht mehr änderbar |
| Daten | Nur lokal, kein Login, kein Server, Backup als Datei |
| Sprache | Deutsch und Englisch ab Version 1, auch bei Übungen und Lebensmitteln |
| Ernährung | Diese App ist die einzige Quelle für Kalorien. Ernährungsdaten aus Samsung Health werden nicht importiert |
| Studios | Maschinen haben pro Studio einen eigenen Verlauf, freie Gewichte und Körpergewicht einen gemeinsamen |
| Plan, Berichte, Tipps | Feste, nachvollziehbare Regeln, die offline laufen |
| Claude | Kein API-Schlüssel. Markdown-Export für die Claude-App |
| Google-Schlüssel | Freiwillig und pro Nutzer, für KI-Funktionen in der App (A15). Ohne Schlüssel fehlen nur die Fotoschätzung und die KI-Vorschläge |
| Design | Vier wählbare Themes: Wärmebild (Standard), Raster, Lichtform, Glut. Gleicher Aufbau, anderer Look. Details in A11 |

## 3. Anforderungen

### A1 Onboarding
- Fragt ab: Ziel (Muskelaufbau, Abnehmen, Kraft, Fitness), Geschlecht (männlich, weiblich, divers/keine Angabe), Geburtsjahr, Größe, Gewicht, Zielgewicht, Trainingserfahrung, Trainingstage pro Woche, Dauer pro Einheit, Trainingsort und Geräte, Schwerpunkte, Beschwerden, Schlafziel.
- Jede Seite ist eine eigene Welt. Man tippt, zieht und reibt, jede Zahl lässt sich auch eintippen. Startwerte sind blass und zählen erst nach einer Berührung.
- Wer schon ein Backup hat, stellt es gleich auf der ersten Seite wieder her.
- Alle Angaben sind später änderbar.
- Sobald es mehr als ein Theme gibt, beginnt das Onboarding mit der Theme-Auswahl (A11).
- Am Ende lässt sich ein Google-Schlüssel für KI-Funktionen hinterlegen (A15). Der Schritt ist freiwillig und mit einem Tipp übersprungen.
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
- Eine Mahlzeit besteht aus mehreren Lebensmitteln mit Gewicht. Einmal zusammengestellt, ist sie danach mit einem Tipp als Ganzes eingetragen, auch als halbe oder doppelte Portion.
- Mit hinterlegtem Google-Schlüssel auch per Foto (A15).

### A7 Berichte
- Woche, Monat und Quartal, jeweils mit Vergleich zum Zeitraum davor.
- Höchstens drei Tipps. Jeder nennt die Zahl, auf der er beruht.
- Reichen die Daten nicht, steht das im Bericht statt eines Tipps.
- Greifen mehr als drei Regeln, zählt die Reihenfolge der Tabelle.
- Essen und Schritte zählen erst, wenn der Tag vorbei ist.

| Tipp | Regel (Startwert, wird an Checkpoint G justiert) |
|---|---|
| Öfter trainieren | Weniger Einheiten als geplant. Zählt ab dem ersten Training, frühestens nach 7 Tagen und erst, wenn der Zeitraum vorbei ist |
| Mehr Protein | Schnitt unter 90 % des Ziels bei mindestens 4 eingetragenen Tagen |
| Mehr Schlaf | Schnitt mehr als 30 min unter dem Ziel oder 3 Nächte je Woche unter 6 h, bei mindestens 4 Nächten |
| Kalorien anpassen | Der Gewichtsschnitt der letzten 7 Tage gegen die 7 davor (je mindestens 2 Messungen) liegt neben dem Zieltempo. Ein Schritt ist höchstens 300 kcal, geändert wird erst nach Bestätigung, danach sind zwei Wochen Pause. Grenzen und Quellen stehen in ADR 0003 |
| Gewicht erhöhen | Regeln aus A13. Im Bericht steht, welche Übung bereit ist |
| Plateau | 4 Wochen und mindestens 4 Einheiten ohne besseres 1RM: leichtere Woche oder anderer Wiederholungsbereich |

### A8 Claude und Teilen
- Export als Markdown mit wählbarem Zeitraum und wählbaren Kategorien, per Teilen-Menü oder als Datei.
- Trainingspläne lassen sich als Datei oder QR-Code mit Freunden teilen. Passt ein Plan nicht in einen QR-Code, geht er nur als Datei. Beim Übernehmen kommen eigene Übungen mit, und für fehlende Geräte schlägt die App Ersatz vor.

### A9 Datenschutz und Sicherheit
- Kein automatisches Google-Backup der Gesundheitsdaten (`allowBackup` aus).
- Hinweis vor jedem Export, dass Gesundheitsdaten das Handy verlassen.
- Unter 18 Jahren keine Vorschläge zum Kaloriendefizit. Die App kennt nur das Geburtsjahr, deshalb gilt das bis zum Ende des Jahres, in dem jemand 18 wird.
- Das Kalorienziel liegt nie unter dem Grundumsatz.
- Sichtbarer Hinweis, dass die App keinen medizinischen Rat gibt.
- Ins Internet geht die App nur für zwei Dinge: Beim ersten Scan eines Produkts fragt sie Open Food Facts nach dem Barcode, und mit eigenem Schlüssel schickt sie Essensfotos und, nur auf Wunsch, Daten für KI-Vorschläge an Google (A15). Der Scanner selbst gehört zu den Google-Play-Diensten und meldet Google Angaben zu Gerät und Nutzung.

### A10 Komfort
- Drei Widgets: ein großes mit Kalorien, Protein, Schritten und nächstem Training, ein kleines nur mit Kalorien und Protein und ein schlichtes dunkles, das auch auf dem Sperrbildschirm und im Always-on-Display lesbar ist, soweit das Handy dort Widgets erlaubt.
- Erinnerungen für Training, Essen und neuen Bericht, einzeln einschaltbar mit eigener Uhrzeit. Anfangs sind alle aus.
- Ans Training erinnert die App nur an geplanten Wochentagen ohne Training, ans Essen nur, wenn im Tagebuch noch etwas fehlt.

### A11 Themes
- Vier Themes: **Wärmebild** (warm, orange-rot, große dünne Schrift), **Raster** (Rot und Schwarz, Halbton und Pixelzahlen), **Lichtform** (leuchtende Verläufe, Serifenschrift), **Glut** (Orange, Sand und Braun, schräge fette Zahlen).
- Auswahl im Onboarding durch Wischen mit echter Vorschau, Wärmebild ist vorausgewählt. Später jederzeit in den Einstellungen änderbar.
- Ein Wechsel wirkt sofort, ohne Neustart, und ändert keine Daten. Die Wahl ist im Backup enthalten.
- In allen Themes sitzen Knöpfe, Werte und Abläufe an derselben Stelle. Es wechseln nur Farben, Schrift, Formen, Motiv, Fortschrittsbalken und die Darstellung des Pausentimers.
- Kleine Schrift hat in jedem Theme mindestens 4,5:1 Kontrast, große mindestens 3:1. Große Systemschrift schneidet nichts ab, bei reduzierten Animationen steht das Motiv still.
- Jeder Tab ist ein großes Motiv mit senkrechtem Titel, jede Unterseite beginnt mit einem Bild. Wo es um Übungen geht, ist das ein Körper, auf dem die trainierten Muskeln glühen. Im Onboarding und beim Ändern des Profils wählt man an Bildern, am Körper und durch Ziehen aus, Textfelder sind nur der genaue Weg daneben.
- Die Wireframes legen fest, was wo sitzt, nicht wie es aussieht.
- Das Widget übernimmt die Farben des gewählten Themes.
- Schriften und Bilder liegen in der App, ohne Nachladen. Ihre Lizenzen und Herkunft stehen in `NOTICE.md`.

### A12 Bewegung
- Jeder Druck antwortet sofort: Die Fläche gibt nach und glüht unter dem Finger, eine Auswahl gibt dazu einen feinen Ruck in der Hand.
- Unterseiten schieben sich von rechts herein und gehen denselben Weg zurück. Tabs kommen aus der Richtung, in der sie liegen.
- Wichtige Zahlen zählen hoch, geänderte laufen vom alten zum neuen Wert. Vorgelesen wird sofort der Endwert.
- Was lädt, zeigt Platzhalter genau dort, wo gleich die Werte stehen.
- Am Rand zieht sich eine Seite ein Stück weiter und federt zurück.
- Kräftige Lava gibt es nur beim Willkommen, beim Blättern im Onboarding und bei den ersten Tageszielen. Sie braucht Android 13, darunter gibt es einen einfachen Farbverlauf.
- Große Momente (Ergebnis, Rekord) dürfen auffallen. Was man ständig tut, zum Beispiel Sätze eintragen, bewegt sich nur kurz und hält nie auf.
- Kurven und Zeiten stehen in `ui/Motion.kt`. Sind Animationen im Handy ausgeschaltet, ist alles sofort da.

### A13 Gewicht steigern
Die App sagt, wann mehr Gewicht dran ist und wie viel. Gerechnet wird in Prozent, denn 2,5 kg sind beim Bankdrücken wenig und an der Schulter viel. Alle Zahlen sind Startwerte, geprüft in `docs/adr/0006-gewicht-steigern.md`.

**Wann**
- Zwei Trainings hintereinander alle Sätze am oberen Ende des Wiederholungsbereichs. Nach jeder Steigerung zählt das neu.
- Mit dem neuen Gewicht muss man rechnerisch (Epley, Abschnitt 4) noch im Bereich landen. Ist der Sprung dafür zu groß, nennt die App zuerst das nötige Ziel, zum Beispiel „Schaff 16, dann nimm die 12er“. Über 12 Wiederholungen ist das nur ein Richtwert.
- Deutlich zu leicht: Lagen alle Sätze mindestens 3 Wiederholungen über dem Bereich, kommt der Vorschlag schon nach einem Training. Das hilft vor allem bei den ersten Gewichten.
- Belastet die Übung eine Beschwerde aus dem Profil, braucht es drei Trainings statt zwei.

**Wie viel**
- Höchstens etwa 5 % am Oberkörper und 10 % an den Beinen, immer auf eine Stufe des Geräts gerundet. Mehr nur, wenn es keine kleinere Stufe gibt.
- Nie über das Höchstgewicht des Geräts. Dort fragt die App, ob das Gerät mehr kann, und schlägt sonst mehr Wiederholungen vor.
- Ab etwa 15 % Sprung weist sie auf kleinere Stufen oder Zusatzscheiben hin.
- Mit dem eigenen Körper gibt es erst mehr Wiederholungen, dann Zusatzgewicht oder eine schwerere Variante.
- Keine feste Obergrenze in Kilo pro Person.

**Wann weniger**
- Zweimal hintereinander die meisten Sätze unter dem Bereich: zurück zum Gewicht davor.
- Nach etwa drei Wochen Pause: keine Steigerung, sondern ein etwa 10 % leichterer Einstieg.

**Wie es aussieht**
- Der Vorschlag steht vor dem ersten Satz und nennt seinen Grund. Ein Tipp nimmt ihn an, ohne Tipp bleibt das alte Gewicht. Abgelehnt kommt er erst nach dem nächsten guten Training wieder.
- Vorher ist zu sehen, wie nah man dran ist, zum Beispiel „Noch ein gutes Training bis 82,5 kg“.
- An einer Maschine in einem neuen Studio steht der Wert aus dem anderen Studio als Anhaltspunkt da, nicht als Vorschlag.

### A14 Bedienung
Im Training soll man trainieren, nicht tippen.
- Von „Heute“ bis zum ersten Satz sind es höchstens drei Tipps. Ein Satz mit den vorgeschlagenen Werten ist ein Tipp.
- Der Zurückknopf steht auf jeder Unterseite oben links und bleibt beim Scrollen dort. Ist der große Titel weg, steht er klein daneben.
- Jeder Knopf hat eine feste Fläche und einen Rahmen, auch auf Bildern, und ist mindestens 48 dp groß. Nur Text ist kein Knopf. Umgekehrt lässt sich antippen, was wie ein Knopf aussieht.
- Beenden und Abbrechen sind während des Trainings immer zu sehen. Geschaffte Sätze gehen dabei nie ohne Nachfrage verloren.
- Was man im Training ständig braucht, liegt unten in Reichweite des Daumens.

### A15 KI-Funktionen mit eigenem Google-Schlüssel
Wer will, hinterlegt einen eigenen Schlüssel von Google (Gemini API). Damit schätzt die App Essensfotos direkt, ohne Umweg über eine andere App. Hintergrund und Regeln von Google stehen in `docs/adr/0005-google-schluessel.md`.

**Schlüssel**
- Eingeben im Onboarding oder jederzeit in den Einstellungen, dort auch ändern und löschen. Eine kurze Anleitung verlinkt die Seite bei Google.
- Beim Speichern prüft die App ihn mit einer Anfrage und sagt klar, was nicht stimmt.
- Er liegt verschlüsselt auf dem Handy. Er steht nie in Backup, Export, Protokollen oder Fehlermeldungen, und die App zeigt nur die letzten vier Zeichen.
- Er geht nur an Google. In der App selbst und im Repo ist keiner enthalten.
- Vorher steht da: Fotos gehen an Google, die Kosten trägt das eigene Google-Konto, und in der EU ist ein Projekt mit aktiver Abrechnung nötig.
- Unter 18 fehlen Schritt und Einstellung, weil Google die Nutzung erst ab 18 erlaubt.

**Essensfoto**
- Foto aufnehmen oder auswählen, bei Bedarf ein Satz dazu, zum Beispiel „mit viel Öl“. Zurück kommen Lebensmittel mit Menge, Kalorien, Protein, Kohlenhydraten und Fett.
- Alles ist änderbar und wird erst nach Bestätigung eingetragen, markiert als Schätzung.
- Google bekommt nur das verkleinerte Foto ohne Aufnahmeort und den Satz dazu, keine Werte aus dem Profil.
- Ohne Internet, bei falschem Schlüssel, erreichtem Limit oder unbrauchbarer Antwort sagt die App, was los ist, und bietet die Handeingabe an.

**Vorschläge für Plan und Ziele**
- Wer will, fragt die KI, was sich am Plan oder an den Tageszielen ändern soll, auf Wunsch mit einem eigenen Satz dazu.
- Vorher ist wählbar und lesbar, was an Google geht. Name und Schlüssel stehen nie darin. Die ungefähren Kosten stehen dabei.
- Die Antwort erscheint als alt gegen neu mit Begründung. Übernommen wird erst nach Bestätigung, einzeln wählbar. Der alte Plan bleibt, der neue liegt daneben und wird aktiv.
- Die Grenzen aus A9 gelten auch hier. Unbekannte Übungen, unmögliche Sätze oder Ziele außerhalb der Grenzen ändern nichts, und die App nennt den Grund.

## 4. Berechnungen (Startwerte, Quellen für die Tagesziele in `docs/adr/0003-zielwerte.md`)

- **Grundumsatz** nach Mifflin-St Jeor: `10 × kg + 6,25 × cm − 5 × Alter`, dazu `+5` (männlich) oder `−161` (weiblich). Bei divers/keine Angabe der Mittelwert `−78`. Liegt ein Grundumsatz aus der Körpermessung der Uhr vor, bietet die App ihn als Alternative an, wenn er mindestens 25 kcal von der Formel abweicht und zwischen 70 und 130 % davon liegt. Dasselbe gilt für das Gewicht, sobald der 7-Tage-Schnitt mindestens 1 kg neben dem Profil liegt. Das Kalorienziel ändert sich erst nach Bestätigung.
- **Aktivität** nach Trainingstagen: 2-3 Tage 1,45, 4 Tage 1,55, 5-6 Tage 1,65. Danach korrigiert der Gewichtstrend.
- **Ziel:** Abnehmen −15 %, Muskelaufbau +10 %, Kraft +5 %, Fitness ±0.
- **Protein:** Abnehmen 2,0 g/kg, Muskelaufbau und Kraft 1,8 g/kg, Fitness 1,4 g/kg. Bezug ist das Zielgewicht, falls es unter dem aktuellen Gewicht liegt. Ein bestätigter KI-Vorschlag kann davon abweichen, zwischen 1,2 und 2,4 g/kg.
- **1RM** nach Epley: `Gewicht × (1 + Wiederholungen / 30)`, nur bis 12 Wiederholungen. Geprüft in `docs/adr/0006-gewicht-steigern.md`.

## 5. Datenquellen

| Quelle | Wofür | Lizenz und Pflichten |
|---|---|---|
| [Health Connect](https://developer.android.com/health-and-fitness/health-connect/data-types) | Schritte, Schlaf, Gewicht, Körperfett, Grundumsatz, Puls, Blutsauerstoff, VO2max, Workouts ([Samsungs Zuordnung](https://developer.samsung.com/health/blog/en/accessing-samsung-health-data-through-health-connect)) | Rechte einzeln anfragen, Verlaufsrecht für Daten älter als 30 Tage |
| [BLS 4.0](https://www.blsdb.de/) | 7.140 Lebensmittel ohne Barcode, deutsch und englisch | CC BY 4.0, Max Rubner-Institut nennen |
| [Open Food Facts](https://openfoodfacts.github.io/openfoodfacts-server/api) | Produkte per Barcode | ODbL, Quelle nennen, eigener User-Agent, 15 Produktabfragen pro Minute und IP |
| [Gemini API](https://aistudio.google.com/docs/terms) | Essensfotos schätzen und Vorschläge machen, nur mit eigenem Schlüssel des Nutzers | Ab 18, in der EU nur mit aktiver Abrechnung, siehe `docs/adr/0005-google-schluessel.md` |
| [free-exercise-db](https://github.com/yuhonas/free-exercise-db) | 892 Übungen, nur englisch, deutsche Namen von uns | Unlicense, Bilder sind nicht übernommen, ihre Herkunft wäre vorher zu prüfen |

## 6. Nicht in Version 1

- Coach-Chat in der App und KI-formulierter Berichtstext. Mit Claude bräuchten beide einen API-Schlüssel, weil Anthropic [fremden Apps keinen Login mit dem Claude-Abo erlaubt](https://code.claude.com/docs/en/legal-and-compliance). Vorgemerkt für später: Coach mit Claude Opus 5.6 (Aufwand mittel, umschaltbar auf hoch) und eigenem Schlüssel pro Nutzer, oder beides über den Google-Schlüssel aus A15.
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
| Passt ein privat genutzter Google-Schlüssel zu Googles Bedingungen („nicht für Verbraucher“)? | Weitergabe von Aufgabe 37 an Freunde |
| Entwürfe der übrigen Seiten im Wärmebild-Look (Tagebuch, Kalender, Bericht, Plan) | jeweils vor der Aufgabe, die die Seite baut |
| Aufbau von Raster, Lichtform und Glut an Wärmebild angleichen | Aufgaben 32 bis 34 |
| Glut stärker von Wärmebild absetzen, beide sind orange | Aufgabe 34 |
| Helle und dunkle Variante je Theme, Vorschlag: keine in Version 1 | Aufgabe 32 |
