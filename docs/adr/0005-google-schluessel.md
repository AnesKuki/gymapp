# 0005: KI-Funktionen über einen eigenen Google-Schlüssel

**Status:** angenommen, umgesetzt in den Aufgaben 36, 37 und 27
**Datum:** 27.12.2026, neu geprüft am 30.12.2026, Vorschläge ergänzt am 31.12.2026

## Frage
Bisher kam die App ohne API-Schlüssel aus, Essensfotos sollten nur über die Claude-App laufen. Kann jeder optional einen eigenen Schlüssel von Google (Gemini API) hinterlegen, damit die App Fotos direkt schätzt?

## Was Google vorgibt
Gelesen am 27.12.2026 in den [Bedingungen](https://aistudio.google.com/docs/terms) (gültig seit 23.03.2026), bei den [Schlüsseln](https://aistudio.google.com/docs/api-key), [Modellen](https://aistudio.google.com/docs/models) und [Preisen](https://aistudio.google.com/docs/pricing):

| Punkt | Regel |
|---|---|
| Alter | Nutzung erst ab 18 Jahren |
| EU, Schweiz, Großbritannien | Apps für Nutzer dort dürfen nur den bezahlten Dienst verwenden, also ein Google-Projekt mit aktiver Abrechnung |
| Umgang mit Daten dort | Google verwendet Anfragen und Fotos nicht zum Verbessern seiner Produkte, speichert sie aber für begrenzte Zeit gegen Missbrauch |
| Zweck | Laut Bedingungen für berufliche Zwecke gedacht, nicht für Verbraucher, und nicht für medizinischen Rat |
| Schlüssel in Apps | Nie fest einbauen, weil er sich auslesen lässt |
| Eigener Schlüssel des Nutzers | Dazu sagen die Seiten nichts |

## Entscheidung
- Jeder nutzt seinen eigenen Schlüssel, freiwillig. In der App und im Repo steckt nie einer. Ohne Schlüssel funktioniert alles andere wie bisher.
- Der erste Zweck sind Essensfotos. Der Umweg über die Claude-App (Aufgabe 28) ist seit dem 31.12.2026 gestrichen.
- Das Modell steht an einer einzigen Stelle. Start mit `gemini-3.5-flash-lite` (laut Preisseite 0,30 $ je Million Tokens Eingabe und 2,50 $ Ausgabe). Schätzt es zu ungenau, kommt `gemini-3.6-flash`. Preise und Modelle ändern sich oft.
- Unter 18 zeigt die App die Funktion nicht an.

## Neu geprüft am 30.12.2026
Bedingungen, Modell und Preis sind unverändert. Beim Bauen kam dazu:

- **Schnittstelle:** Google empfiehlt die [Interactions API](https://ai.google.dev/api/interactions-api). Sie bewahrt Frage und Antwort von sich aus auf, im bezahlten Dienst 55 Tage. Die App schickt deshalb immer `store: false` mit.
- **Prüfen des Schlüssels:** mit einer winzigen echten Frage. Nur so fällt auch eine fehlende Abrechnung auf.
- **Fehler:** Google schickt sie in zwei Formen. Ein falscher Schlüssel kam im Test mit Code 400 und `API_KEY_INVALID`, nicht wie dokumentiert mit 401. Die App versteht beides.
- **Nährwerte pro 100 g:** Danach fragt die App, und die Summe rechnet sie selbst. Unmögliche Werte verwirft sie, dann gibt es lieber keine Schätzung.
- **Ablage:** AES im Android Keystore, die verschlüsselte Datei liegt in `noBackupFilesDir` und nicht in der Datenbank, denn die geht ganz ins Backup.

Ein Foto wird auf höchstens 1024 Pixel verkleinert und kostet damit nach der Preisseite weit unter einem Cent.

## Vorschläge für Plan und Ziele (31.12.2026)
- **Modell:** `gemini-helium`, laut [Modellseite](https://aistudio.google.com/docs/models/gemini-4-helium) stabil. Nach Googles eigenen Vergleichen ist es das stärkste Modell mit kostenlosem Kontingent. Essensfotos bleiben bei `gemini-3.5-flash-lite`.
- **Zuerst war es `gemini-4-carbon`:** Das gibt es nur mit Abrechnung. Ein Schlüssel ohne Abrechnung besteht trotzdem die Prüfung und scheitert erst beim Vorschlag. Die App unterscheidet das jetzt von einem echten Limit und zeigt Googles Begründung dazu.
- **Kosten:** laut [Preisseite](https://aistudio.google.com/docs/pricing) im kostenlosen Kontingent nichts, mit Abrechnung 1,50 $ je Million Tokens Eingabe und 7,50 $ Ausgabe, das Nachdenken zählt zur Ausgabe. Wir rechnen mit 5 bis 15 Cent je Vorschlag. Gemessen ist das noch nicht. Die Ausgabe ist auf 32.768 Tokens begrenzt, mehr als etwa 30 Cent kann eine Anfrage damit nicht kosten.
- **Daten im kostenlosen Kontingent:** Laut [Bedingungen](https://aistudio.google.com/docs/terms) gelten in der EU, der Schweiz und Großbritannien auch dort die Regeln des bezahlten Dienstes, Google verbessert damit also keine Produkte. Apps für Nutzer dort sollen aber nur den bezahlten Dienst verwenden, deshalb nennt die App die Abrechnung weiter als nötig.
- **Was gesendet wird:** derselbe Text wie beim Export für Claude, ohne Namen von Studios, dazu die Übungen zur Auswahl. Trainings, Essen, Körper und Schlaf sind einzeln abwählbar, und der ganze Text ist vorher lesbar.
- **Grenzen:** Die App prüft jede Antwort selbst. Neue Kalorien liegen höchstens 500 kcal neben dem jetzigen Ziel und nie unter dem Grundumsatz, Protein zwischen 1,2 und 2,4 g/kg. Unbekannte Übungen verwerfen den ganzen Plan. Übernommen wird nur nach Bestätigung.

## Offen
- Was ein Vorschlag wirklich kostet und wie gut er ist, zeigt der erste echte Versuch.
- Wie genau das Modell schätzt und was ein Foto wirklich kostet: zehn Teller, drei davon gewogen (Aufgabe 37).
- Ob ein privat genutzter eigener Schlüssel zu „nicht für Verbraucher“ passt, ist nicht geklärt. Vor der Weitergabe an Freunde noch einmal in den Bedingungen nachsehen.
