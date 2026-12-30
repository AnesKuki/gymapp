# 0003: Woher Kalorien- und Proteinziel kommen

**Status:** angenommen
**Datum:** 25.12.2026, Fett und Kohlenhydrate ergänzt am 30.12.2026

## Frage
Passen die Startwerte aus SPEC Abschnitt 4 zu dem, was Fachquellen empfehlen?

## Ergebnis

| Wert | In der App | Quelle |
|---|---|---|
| Grundumsatz | Mifflin-St Jeor | [Mifflin 1990](https://pubmed.ncbi.nlm.nih.gov/2305711/): dieselbe Formel, gemessen an 498 gesunden Menschen von 19 bis 78 Jahren. In einem [Vergleich von 2013](https://pubmed.ncbi.nlm.nih.gov/23631843/) lag sie bei rund 82 % der Menschen nah genug am Messwert |
| Aktivität | 1,45 / 1,55 / 1,65 | [FAO/WHO/UNU](https://www.fao.org/4/Y5686e/y5686e07.htm): 1,40 bis 1,69 für einen Alltag mit wenig Bewegung. Alle drei Werte liegen in diesem Bereich |
| Muskelaufbau, Kraft | +10 %, +5 % | [Studie von 2023](https://pmc.ncbi.nlm.nih.gov/articles/PMC10620361/): Zwischen 5 und 15 % Überschuss brachte mehr vor allem mehr Fett |
| Abnehmen | −15 % | [ACSM](https://pubmed.ncbi.nlm.nih.gov/11740312/) nennt 500 bis 1000 kcal am Tag. −15 % sind meist 300 bis 500 kcal, also vorsichtiger |
| Protein | 1,4 bis 2,0 g/kg | [ISSN 2017](https://pubmed.ncbi.nlm.nih.gov/28642676/): 1,4 bis 2,0 g/kg für Menschen, die trainieren. [Morton 2018](https://pubmed.ncbi.nlm.nih.gov/28698222/): Über etwa 1,6 g/kg kommt im Schnitt keine Muskelmasse mehr dazu, 1,8 lässt etwas Luft |
| Fett | 30 % der Kalorien | [EFSA](https://www.efsa.europa.eu/en/press/news/nda100326): 20 bis 35 % für Erwachsene |
| Kohlenhydrate | Was nach Protein und Fett übrig ist | [EFSA](https://www.efsa.europa.eu/en/press/news/nda100326): 45 bis 60 % für Erwachsene. Je nach Proteinziel kann die App leicht darunter oder darüber liegen |

## Entscheidung
- Alle Startwerte bleiben, wie sie in der SPEC stehen.
- Die App kennt nur das Geburtsjahr. Ein Kaloriendefizit gibt es deshalb erst ab dem Jahr nach dem 18. Geburtstag.
- Das Ziel liegt mit diesen Werten immer über dem Grundumsatz, das kleinste Verhältnis ist 1,45 × 0,85 = 1,23. Ein Test prüft das für alle Kombinationen.

## Grenzen
- Die Formel stammt von Erwachsenen. Für 14- bis 18-Jährige ist sie ungenauer.
- Zu sehr großen Menschen haben wir keine eigene Untersuchung gefunden. Die Größe zählt in der Formel mit.
- Der Mittelwert −78 für „Divers oder keine Angabe“ ist unsere Annahme, keine Messung.
- Später korrigiert der Gewichtstrend das Kalorienziel (Aufgabe 23).
