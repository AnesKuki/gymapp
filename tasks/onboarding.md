# Umbau: Onboarding

Entwurf vom 30.12.2026 zu den Aufgaben 38 bis 41 und 43 in [todo.md](todo.md). Die Welten hat der Nutzer am selben Tag alle bestätigt, nach einer wischbaren Skizze.

**Stand 30.12.2026:** Alles bis auf Aufgabe 41 ist gebaut und im Emulator durchgegangen. Offen sind Bildrate, Akku und TalkBack auf dem Testgerät.

**Ziel:** Das Onboarding hebt sich vom Rest der App ab. Jede Seite ist eine eigene Welt, und man tippt, zieht und reibt, statt Listen und Textfelder auszufüllen.

**Was gleich bleibt:** Die Fragen, die gespeicherten Werte und die Regeln für Plan und Zielwerte. Nur das Auswählen ändert sich.

## Die Seiten

Verbunden sind sie durch einen Lavastrom: Beim Weiterblättern steigt er, deckt die Seite zu und gibt die nächste frei. Schrift, Knöpfe und Zurück bleiben überall gleich und an derselben Stelle. Seiten mit * sind in der Skizze zu sehen.

| # | Seite | Welt | Was man tut | Bilder |
|---|---|---|---|---|
| 1 | Willkommen * | Schwarze Kruste mit glühenden Rissen | „Los geht’s“ oder „Backup wiederherstellen“ | keine |
| 2 | Ziel * | Nur Bilder, kein sichtbarer Titel | Einer von vier Streifen wächst, glüht auf und zeigt seine Erklärung | 4 |
| 3 | Was ist dir wichtig? * | Wärmekamera: Körper in kaltem Blau auf Schwarz | Muskeln warm reiben oder antippen, umdrehen für Rücken und Po | vorhanden |
| 4 | Zwickt etwas? | Seismograf: ruhige Linien auf Knochenweiß, Körper nur als Umriss | Schulter, unteren Rücken, Knie oder Handgelenk antippen, die Linien schlagen dort aus. „Nichts“ ist ein Knopf | vorhanden |
| 5 | Über dich, Größe * | Papierhell, eine einzige riesige Zahl | Geschlecht und Geburtsjahr wählen, die Größe hochziehen, die Zahl wächst mit | keine |
| 6 | Gewicht * | Ganz in Orange, eine Hantelstange | Zur Seite ziehen, Scheiben kommen dazu oder fallen weg. Umschalten zwischen jetzt und Ziel | keine |
| 7 | Dein Training | Woche als Kohlestücke, Dauer als Zündschnur | Kohlen antippen, bis so viele glühen wie Trainingstage, Schnur auf Länge ziehen, Erfahrung in drei Stufen | keine |
| 8 | Wo trainierst du? * | Röntgenbild: kaltes Negativ, was da ist, glüht | Ort wählen, ein Lichtstrahl schaltet die Geräte um, einzelne per Tipp | 4 |
| 9 | Schlaf * | Sonnenuntergang hinter dem Wecker | Nach unten ziehen, es wird Nacht. Samsung Health folgt als eigener Abschnitt | 1 |
| 10 | Tagesziele | Lava füllt die Seite bis zur Zahl | Zusehen, Kalorien und Protein zählen hoch | keine |

Der freiwillige Google-Schlüssel (Aufgabe 36) bleibt, wo er ist, und behält sein Aussehen.

## Lava

Kräftige Lava gibt es nur auf der Willkommensseite, beim Blättern im Onboarding und bei den Tageszielen.

**Unter dem Finger passiert nichts:** Erst war eine glühende Spur gedacht (viel zu stark), dann feine Wasserringe. Die Ringe hat der Nutzer am 31.12.2026 wieder streichen lassen.

**Technik:** `RuntimeShader` ab Android 13, darunter ein einfacher Farbverlauf. Ohne Animationen steht alles still. Wenn sich nichts bewegt, wird nichts gezeichnet. Akku und Bildrate zuerst auf dem Testgerät messen.

## Regeln

- **Körper:** Die App hat kein echtes 3D-Modell, sondern je ein Bild von vorn und hinten. Beim Drehen wird der Körper schmal, wechselt das Bild und wird wieder breit, das wirkt wie eine Drehung. Ein echtes Modell bräuchte eine 3D-Bibliothek und ein passendes Modell mit einzeln färbbaren Muskeln. Das lohnt sich dafür nicht.
- **Treffen:** Ein Tipp gilt für den nächstgelegenen Bereich, nicht nur für den genauen Punkt. Neben dem Körper stehen die Namen als Knöpfe von mindestens 48 dp. Sie wählen dasselbe aus und funktionieren auch mit Vorlesefunktion, großer Schrift und auf kleinen Bildschirmen.
- **Drehen:** Rücken und Po sieht man nur von hinten. Wählt man sie über den Namen, dreht sich der Körper von selbst.
- **Ziehen:** Ein Tipp auf die Zahl öffnet die Tastatur, damit genaue Werte schnell gehen. Startwerte sind blass und zählen erst, wenn man sie berührt hat. So übernimmt niemand aus Versehen falsche Angaben.
- **Gewicht:** Der Körper wird nie dicker oder dünner gezeichnet, und die App bewertet die Zahl nicht.
- **Weiter:** Es bleibt beim Knopf „Weiter“, keine Seite springt von selbst um. Ändern geht jederzeit über Zurück.
- **Profil ändern:** Die Seiten in den Einstellungen nutzen dieselben Bausteine.
- **Speichern:** Der offene Schritt steht mit seinem Namen in der Datenbank. Die alten Namen bleiben, neue kommen nur dazu. Dann ist keine Änderung am Schema nötig.
- **Zeichnen:** Kein `BlendMode.Multiply` auf ganzen Ebenen. Beim Wecker stürzte damit der Emulator ab, deshalb macht dort eine Farbmatrix den Bildgrund durchsichtig.
- **Themes:** Bilder kommen über das Theme wie bei `Photo`. Die blasse Fassung entsteht im Code aus demselben Bild, es braucht also nur ein Bild je Motiv.

## Bilder

Neun neue Bilder, seit dem 31.12.2026 alle in [onboarding-bilder](onboarding-bilder/) und in der App. Bei `gear_pullup` ist der dunkle Hintergrund aufgehellt, sonst leuchtet er im Röntgenbild. Für alle gilt:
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
| 3 | `goal_strength` | Kraft | one single huge round weight plate standing upright, seen exactly from the front, thick rim, steel bar end in the center hole, filling the frame (keine Hantel, sonst sieht es aus wie Nr. 1) |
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

1. **Aufgabe 43, Lava:** zuerst, weil alle Seiten darauf aufbauen und sich hier zeigt, ob es auf dem Handy flüssig läuft.
2. **Aufgabe 38, Körper:** braucht keine neuen Bilder.
3. **Aufgabe 40, Ziehen statt Tippen:** braucht nur den Wecker, der schon da ist.
4. **Aufgabe 39, Ziel und Geräte:** Bilder sind alle da.
5. **Aufgabe 41, weiblicher Körper:** freiwillig, zuletzt.

Nicht gleichzeitig mit anderen Aufgaben, die `ui/Form.kt` ändern. Vor Aufgabe 32, denn die fügt dem Onboarding eine Seite hinzu.
