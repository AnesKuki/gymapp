# Gym

*[English](README.md)*

![Gym auf drei Handys: nächstes Training, laufendes Training, Kalender mit Graph](docs/images/hero-de.jpg)

*Screenshots der englischen Fassung mit erfundenen Daten.*

Trainings-App für Android, auf Deutsch und Englisch. Ohne Konto, ohne Werbung, gespeichert wird nur auf deinem Handy.

- **Planvorschlag** nach Ziel, Erfahrung, Trainingstagen, Geräten und Beschwerden, oder eigene Pläne und Workouts
- **Training aufzeichnen** mit den Werten vom letzten Mal und einem Pausentimer, der auch bei gesperrtem Bildschirm meldet
- **Mehrere Studios** mit eigenen Geräten, Gewichtsstufen und Sitzeinstellungen
- **Verlauf** mit Kalender, Graphen, Rekorden und Vorschlägen, wann mehr Gewicht passt
- **Berichte** für Woche, Monat und Quartal, mit höchstens drei Tipps samt den Zahlen dahinter
- **Essenstagebuch** mit 7.000 Lebensmitteln, Barcode-Scanner, eigenen Mahlzeiten und auf Wunsch Schätzungen vom Foto
- **Samsung Health** für Schritte, Schlaf und Gewicht, mit einer Samsung-Uhr auch für Workouts, Puls und mehr
- **Pläne teilen** als Datei oder QR-Code, fehlende Geräte werden durch die aus deinem Studio ersetzt
- **KI-Vorschläge** für Plan und Ziele, wenn du magst. Geändert wird erst, was du bestätigst
- **Export** als Textdatei, zum Beispiel für Fragen an einen KI-Chat
- **Widgets und Erinnerungen** für Essen, Schritte, Training und Wochenbericht
- **Backup** als Datei, zum Beispiel für ein neues Handy

## Installieren

Du brauchst ein Handy mit Android 9 oder neuer. Öffne diese Seite direkt auf dem Handy.

1. Öffne die [neueste Version](https://github.com/AnesKuki/gymapp/releases/latest) und tippe unter „Assets“ auf die Datei `gym-….apk`.
2. Öffne die geladene Datei. Fragt Android, ob dein Browser Apps installieren darf, erlaube es, geh zurück und tippe auf „Installieren“.
3. Öffne „Gym“ und beantworte ein paar Fragen. Am Ende steht dein erster Planvorschlag.

**Klappt es nicht?**

- **Samsung blockiert die Installation:** Schalte unter Einstellungen > Sicherheit und Datenschutz > Automatische Sperre („Auto Blocker“) den Schutz kurz aus. **Schalte ihn danach wieder ein.**
- **Google Play Protect warnt:** Es kennt die App nicht, weil sie nicht aus dem Play Store kommt. Lade sie nur von dieser Seite.
- **„App nicht installiert“:** Auf dem Handy liegt wahrscheinlich eine Testversion mit anderer Signatur. Speichere darin zuerst ein Backup, siehe unten, und lösche sie erst dann.

## Aktualisieren

Lade die neueste Version genauso und installiere sie über die alte. **Lösche die alte App nicht vorher**, sonst sind deine Daten weg. Von selbst aktualisiert sich die App nicht.

## Backup

Unter Einstellungen > Backup speicherst du alles in eine Datei. Sie ist nicht verschlüsselt und enthält Angaben wie Größe, Gewicht und Beschwerden, also gib sie nicht weiter. Auf einem neuen Handy tippst du gleich auf der ersten Seite auf „Backup wiederherstellen“.

## Hinweise

- **Was dein Handy verlässt:** Beim ersten Scan eines Produkts geht der Barcode an [Open Food Facts](https://world.openfoodfacts.org). Der Scanner von Google behält die Bilder auf dem Handy, meldet Google aber Angaben zu Gerät und Nutzung. Essensfotos und die Daten, die du für KI-Vorschläge auswählst, gehen nur an Google, wenn du sie abschickst und einen eigenen Schlüssel für die Gemini API eingegeben hast. Das ist freiwillig, erst ab 18 und läuft über dein Google-Konto.
- Die App gibt keinen medizinischen Rat. Frag bei Schmerzen oder Erkrankungen eine Ärztin oder einen Arzt.
- [MIT-Lizenz](LICENSE). Schrift, Übungen, Lebensmittel und Bibliotheken: [Quellen und Lizenzen](NOTICE.md).
