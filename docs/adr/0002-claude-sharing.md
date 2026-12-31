# 0002: Daten über das Teilen-Menü an die Claude-App geben

**Status:** angenommen
**Datum:** 24.12.2026

## Frage
Was nimmt die Claude-App über das Android-Teilen-Menü an?

## Ergebnis
Getestet mit erfundenen Trainingsdaten auf einem Galaxy S24 Ultra mit Android 17, bestätigt durch den Nutzer:

| Inhalt | Format | Kommt an |
|---|---|---|
| Text | `text/plain` | ja |
| Markdown-Datei | `text/markdown` | ja |
| Textdatei | `text/plain` | ja |
| Foto | `image/jpeg` | ja |
| Foto mit Frage | `image/jpeg` und Text | ja, beides |

## Entscheidung
- Der Export (Aufgabe 25) teilt eine Markdown-Datei.
- Essensfotos gingen auch zusammen mit der Frage in einem Schritt an Claude. Gebraucht wird das nicht mehr, sie laufen seit dem 31.12.2026 nur über den Google-Schlüssel (0005).
- Fotos werden vor dem Teilen verkleinert und neu gespeichert, ohne Aufnahmeort.

## Ausweichweg
Nimmt eine spätere Version der Claude-App etwas nicht mehr an: Inhalt als Text teilen oder kopieren, oder die Datei speichern und in Claude anhängen.
