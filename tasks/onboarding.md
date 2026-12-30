# Umbau: Onboarding

Entwurf vom 30.12.2026 zu den Aufgaben 38 bis 41 in [todo.md](todo.md).

**Ziel:** Das Onboarding soll sich wie der Rest der App anfühlen: Bilder antippen, ziehen und drehen statt Listen und Textfelder ausfüllen.

**Leitidee:** Am Anfang steht ein kalter, blasser Körper. Mit jeder Antwort wird er wärmer, am Ende glüht er. Das ersetzt den Fortschrittsbalken und zeigt von der ersten Sekunde an, was die App ausmacht.

**Was gleich bleibt:** Die Fragen, die gespeicherten Werte und die Regeln für Plan und Zielwerte. Nur das Auswählen ändert sich.

## Die Seiten

| # | Seite | Heute | Neu | Bilder |
|---|---|---|---|---|
| 1 | Willkommen | gibt es nicht | Der Körper steht groß und kalt da und wird einmal von unten nach oben warm. Darunter „Los geht’s“ und „Backup wiederherstellen“ | vorhanden |
| 2 | Ziel | Liste mit vier Punkten | Vier Bildstreifen übereinander. Der angetippte wächst, glüht auf und zeigt seine Erklärung, die anderen werden schmal und blass | 4 neue |
| 3 | Was ist dir wichtig? | sieben Knöpfe | Großer Körper zum Antippen. Der Bereich wird warm, ein zweiter Tipp kühlt ihn ab. Wischen oder ein Knopf dreht ihn auf den Rücken | vorhanden |
| 4 | Zwickt etwas? | fünf Knöpfe auf derselben Seite wie 3 | Derselbe Körper, hier tippt man Schulter, unteren Rücken, Knie oder Handgelenk an. Markiert wird mit einem dunklen Ring statt Glut, damit es nicht wie ein Schwerpunkt aussieht. „Nichts“ ist ein Knopf | vorhanden |
| 5 | Über dich | Knöpfe und vier Textfelder | Geschlecht und Geburtsjahr, dazu die Größe: Der Körper steht an einer Messlatte und wächst beim Ziehen mit | vorhanden |
| 6 | Gewicht | zwei der vier Textfelder | Ein Maßband mit zwei Marken, jetzt und Ziel. Dazwischen glüht der Unterschied, darüber steht er groß als Zahl | keine |
| 7 | Dein Training | drei Knopfreihen | Tage als Kästchen wie im Kalender, die sich füllen. Die Dauer als Ring um die Stoppuhr zum Ziehen. Die Erfahrung als drei Stufen | vorhanden |
| 8 | Wo trainierst du? | Knöpfe und Ankreuzliste | Kacheln mit Gerätebildern. Bei „Fitnessstudio“ gehen sie nacheinander an, bei „Zuhause“ aus, einzelne schaltet man per Tipp | 4 neue |
| 9 | Schlaf | Plus und Minus | Bogen vom Einschlafen bis zum Aufwachen zum Ziehen, dabei wird die Seite dunkler oder heller. Darunter wie bisher Samsung Health | 1 neues |
| 10 | Deine Tagesziele | Zahlen ohne Bild | Bild vom Shaker, der Körper glüht ganz, Kalorien und Protein zählen hoch | vorhanden |

## Regeln

- **Körper:** Die App hat kein echtes 3D-Modell, sondern je ein Bild von vorn und hinten. Beim Drehen wird der Körper schmal, wechselt das Bild und wird wieder breit, das wirkt wie eine Drehung. Ein echtes Modell bräuchte eine 3D-Bibliothek und ein passendes Modell mit einzeln färbbaren Muskeln. Das lohnt sich dafür nicht.
- **Treffen:** Ein Tipp gilt für den nächstgelegenen Bereich, nicht nur für den genauen Punkt. Neben dem Körper stehen die Namen als Knöpfe von mindestens 48 dp. Sie wählen dasselbe aus und funktionieren auch mit Vorlesefunktion, großer Schrift und auf kleinen Bildschirmen.
- **Drehen:** Rücken und Po sieht man nur von hinten. Wählt man sie über den Namen, dreht sich der Körper von selbst.
- **Maßbänder:** Ein Tipp auf die Zahl öffnet die Tastatur, damit genaue Werte schnell gehen. Startwerte sind blass und zählen erst, wenn man sie berührt hat. So übernimmt niemand aus Versehen falsche Angaben.
- **Gewicht:** Der Körper wird nie dicker oder dünner gezeichnet, und die App bewertet die Zahl nicht.
- **Weiter:** Es bleibt beim Knopf „Weiter“, keine Seite springt von selbst um. Ändern geht jederzeit über Zurück.
- **Profil ändern:** Die Seiten in den Einstellungen nutzen dieselben Bausteine.
- **Speichern:** Der offene Schritt steht mit seinem Namen in der Datenbank. Die alten Namen bleiben, neue kommen nur dazu. Dann ist keine Änderung am Schema nötig.
- **Themes:** Bilder kommen über das Theme wie bei `Photo`. Die blasse Fassung entsteht im Code aus demselben Bild, es braucht also nur ein Bild je Motiv.

## Bilder

Neun neue Bilder. Für alle gilt:
- quadratisch, mindestens 1024 × 1024
- ein einzelner Gegenstand, ganz im Bild, mittig, mit etwa 10 % Rand
- in einem schmalen waagerechten Streifen durch die Mitte noch zu erkennen, weil die Zielbilder zugeklappt so aussehen
- keine Menschen, keine Schrift, keine Logos

**Gemeinsamer Anfang für jeden Prompt:**

> Square product photo of a single object made of translucent orange-red acrylic, strongly backlit like an x-ray, inner parts visible as dark red silhouettes, soft dark vertical shadow band through the center, warm peach to cream background with a soft white glow around the object, minimal, centered, whole object visible with 10% margin, no people, no text, no logo. Object:

| # | Datei | Wofür | Ende des Prompts |
|---|---|---|---|
| 1 | `goal_muscle` | Muskelaufbau, auch Kachel „Kurzhanteln“ | a dumbbell lying horizontally, seen exactly from the side |
| 2 | `goal_lose` | Abnehmen | a round tape measure with the tape pulled out horizontally to the right, blank tape without numbers |
| 3 | `goal_strength` | Kraft | a heavily loaded barbell, seen from the front, several thick plates on both sides, short bar |
| 4 | `goal_fitness` | Fitness | a coiled jump rope, both handles lying horizontally in the center |
| 5 | `gear_bench` | Langhantel und Bank | a flat weight bench with a barbell on its rack, seen from the side |
| 6 | `gear_cable` | Kabelzug | a triangular cable machine handle hanging from a steel cable with a carabiner and a pulley above |
| 7 | `gear_pullup` | Klimmzugstange | a wall mounted pull-up bar with two brackets, seen from the front |
| 8 | `gear_trapbar` | Trap-Bar | a hexagonal trap bar with one plate on each side, seen from above |
| 9 | `sleep` | Schlaf | a classic round alarm clock with two bells, gears visible inside, blank dial without numbers |

Für „Maschinen“ reicht der Gewichtsblock aus den Einstellungen (`motif_settings`).

**Nur für Aufgabe 41, freiwillig:** ein weiblicher Körper von vorn und hinten, gleicher Stil wie `body_front.png` und `body_back.png`. Am besten diese beiden als Vorlage hochladen.

> Same gray 3D anatomy mannequin as the reference, same pose, same camera, same lighting, same framing, faceless, but an athletic female body wearing a plain sports top and training shorts, plain white background, full body from head to toe, no text. View: front / back

## Reihenfolge

1. **Aufgabe 38, Körper:** braucht keine neuen Bilder und bringt den größten Unterschied.
2. **Aufgabe 39, Bilder:** sobald die neun Bilder da sind.
3. **Aufgabe 40, Ziehen statt Tippen.**
4. **Aufgabe 41, weiblicher Körper:** freiwillig, zuletzt.

Nicht gleichzeitig mit anderen Aufgaben, die `ui/Form.kt` ändern. Am besten vor den Aufgaben 32 und 36, denn beide fügen dem Onboarding eine Seite hinzu.
