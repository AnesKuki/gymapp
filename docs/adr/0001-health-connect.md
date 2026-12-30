# 0001: Samsung-Daten über Health Connect lesen

**Status:** angenommen, Installation als Datei noch offen
**Datum:** 24.12.2026, Abgleich und Uhr-Werte ergänzt am 30.12.2026

## Frage
Kann die App ohne Play Store Schritte, Schlaf und Gewicht aus Samsung Health lesen, auch älter als 30 Tage?

## Ergebnis
Getestet mit Version 0.0.3 (signierte Release-APK) auf einem Galaxy S24 Ultra mit Android 17, bestätigt durch den Nutzer:
- Schritte, Schlaf und Gewicht erscheinen und passen zu Samsung Health.
- Mit dem Verlaufsrecht kommen auch Werte an, die älter als 30 Tage sind.

**Noch nicht geprüft:** Die APK wurde per ADB installiert. Android kann Apps, die als Datei installiert werden, strenger behandeln. Dieser Test muss vor der Weitergabe an andere nachgeholt werden.

## Entscheidung
- Samsung-Daten kommen über Health Connect. Gelesen werden nur Einträge von Samsung Health.
- Die App fragt das Verlaufsrecht mit an. Ohne dieses Recht zeigt sie die letzten 30 Tage.
- Die Schritte eines Tages kommen aus der Tagessumme von Health Connect. Fehlt sie, zählt die App die Einträge von Samsung Health selbst zusammen.

- Die App liest bei jedem Öffnen und jedem Zurückkommen, denn Health Connect gibt Daten nur her, solange sie offen ist. Sie ersetzt dabei die letzten 7 Tage vor dem letzten Abgleich, weil eine Uhr oft später überträgt. So verdoppelt sich nichts, und Gelöschtes verschwindet.
- Fehlt ein Recht, bleiben die schon gelesenen Werte stehen, und die App sagt, dass der Zugriff fehlt.
- Je Tag gibt es einen Wert: beim Schlaf die Zeit aller Schlafphasen dieses Tages zusammen, bei Puls und Blutsauerstoff den Schnitt, sonst den neuesten. Von Hand eingetragenes Gewicht liegt daneben, es gilt das neuere.
- Ein Workout der Uhr gilt als dasselbe wie ein eigenes Training, wenn sich beide mindestens die Hälfte der kürzeren Zeit überschneiden.

Der Handytest mit Version 0.3.0 am 30.12.2026 war ohne Befund. **Nicht einzeln festgehalten** ist, welche Werte einer Samsung-Uhr dabei ankamen. Laut [Samsung](https://developer.samsung.com/health/blog/en/accessing-samsung-health-data-through-health-connect) sind es Körperfett, Grundumsatz, Puls, Blutsauerstoff, VO2max und Workouts mit Strecke und Kalorien.

## Warum die eigene Summe
Health Connect rechnet nur Apps zusammen, die dort unter „Datenquellen und Priorität“ stehen. Samsung Health fehlte dort im Test, die Tagessumme blieb leer. Niemand soll dafür etwas umstellen müssen.

Die eigene Summe erkennt keine überlappenden Einträge. Schreibt Samsung Health Schritte von Handy und Uhr getrennt, könnten sie doppelt zählen. Im Test fiel das nicht auf.
