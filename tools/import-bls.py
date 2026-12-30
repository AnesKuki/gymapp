"""Baut die Lebensmittel der App.

Quelle ist der Bundeslebensmittelschlüssel 4.0 des Max Rubner-Instituts (CC BY 4.0), immer in genau dieser Fassung:
https://www.blsdb.de/assets/uploads/BLS_4_0_2025_DE.zip

Aufruf:  python tools/import-bls.py <heruntergeladene ZIP-Datei>

In die App kommen nur Name, Kalorien, Protein, Kohlenhydrate und Fett je 100 g. Für alltägliche Lebensmittel steht in
tools/foods-common.tsv ein kurzer Name: Kennung, Gramm einer Portion, deutsch, englisch, weitere Suchwörter.
Der BLS kennt keine Portionen. Alle Portionen sind eigene, grobe Annahmen.
Gleiche Eingaben ergeben immer dieselbe Datei. Fehlt etwas oder ist etwas unbekannt, bricht das Skript ab.
"""

import hashlib
import io
import sys
import xml.etree.ElementTree as ElementTree
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
COMMON_FOODS = ROOT / "tools" / "foods-common.tsv"
FOODS = ROOT / "app" / "src" / "main" / "assets" / "foods.tsv"
SOURCE_SHA256 = "12b7a6ba62807ec9b301eb276f897dc85f99b2292311618dec3749a12d984c91"
TABLE = "BLS_4_0_2025_DE/BLS_4_0_Daten_2025_DE.xlsx"
TAG = "{http://schemas.openxmlformats.org/spreadsheetml/2006/main}"

COLUMNS = {
    "A": "BLS Code",
    "B": "Lebensmittelbezeichnung",
    "C": "Food name",
    "G": "ENERCC Energie (Kilokalorien) [kcal/100g]",
    "M": "PROT625 Protein (Nx6,25) [g/100g]",
    "S": "CHO Kohlenhydrate, verfügbar [g/100g]",
    "P": "FAT Fett [g/100g]",
}

# Spuren und Werte unter der Messgrenze.
NEARLY_NOTHING = {"TR", "<LOD", "<LOQ", "<LOD or <LOQ"}

# Zusatzstoffe, bei denen der Fettwert fehlt.
WITHOUT_VALUES = {"R172000", "R411000", "R421300"}

# Portionen nach dem Anfang der Kennung, der längste Treffer zählt.
PORTIONS = {
    "B": 50, "C": 60, "D": 60, "E": 100, "F": 125, "G": 150, "H": 50, "K": 200, "M": 30, "M1": 200, "M2": 150, "M7": 100,
    "N": 200, "P": 200, "Q": 10, "R": 20, "S": 25, "T": 150, "U": 150, "V": 150, "W": 30, "X": 300, "Y": 300,
}


def read_table(content):
    with zipfile.ZipFile(io.BytesIO(zipfile.ZipFile(io.BytesIO(content)).read(TABLE))) as book:
        texts = []
        for _, element in ElementTree.iterparse(book.open("xl/sharedStrings.xml")):
            if element.tag == TAG + "si":
                texts.append("".join(part.text or "" for part in element.iter(TAG + "t")))
                element.clear()
        for _, element in ElementTree.iterparse(book.open("xl/worksheets/sheet1.xml")):
            if element.tag != TAG + "row":
                continue
            row = {}
            for cell in element:
                column = cell.get("r").rstrip("0123456789")
                if column in COLUMNS:
                    value = cell.findtext(TAG + "v")
                    row[column] = texts[int(value)] if cell.get("t") == "s" else value
            element.clear()
            yield row


def amount(text):
    number = 0.0 if text in NEARLY_NOTHING else float(text)
    if not 0 <= number <= 1000:
        sys.exit(f"Unmöglicher Wert: {text}")
    return f"{number:.1f}".replace(".0", "")


def portion(code):
    return next(PORTIONS[code[:length]] for length in (2, 1) if code[:length] in PORTIONS)


def main():
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    content = Path(sys.argv[1]).read_bytes()
    if hashlib.sha256(content).hexdigest() != SOURCE_SHA256:
        sys.exit("Das ist nicht die erwartete Fassung der Quelle, siehe oben im Skript.")
    rows = read_table(content)
    if next(rows) != COLUMNS:
        sys.exit("Die Spalten der Quelle sind anders als erwartet.")

    lines = [line.split("\t") for line in COMMON_FOODS.read_text(encoding="utf-8").splitlines()]
    common = {code: rest for code, *rest in lines}
    if len(common) != len(lines) or any(len({line[at] for line in lines}) != len(lines) for at in (2, 3)):
        sys.exit("In foods-common.tsv steht eine Kennung oder ein Name doppelt.")

    foods = []
    for row in rows:
        code, german, english = (row[column].strip() for column in "ABC")
        if code in WITHOUT_VALUES:
            continue
        values = [str(round(float(row["G"])))] + [amount(row[column]) for column in "MSP"]
        if code in common:
            grams, short_german, short_english, words = common.pop(code)
            foods.append([code, short_german, short_english, *values, grams, f"{german} {english} {words}".strip()])
        else:
            foods.append([code, german, english, *values, str(portion(code)), ""])
    if common:
        sys.exit(f"Kennt die Quelle nicht: {', '.join(common)}")
    if any("\t" in field or "\n" in field for food in foods for field in food):
        sys.exit("Ein Name enthält einen Tabulator oder Zeilenumbruch.")

    foods.sort()
    FOODS.write_bytes("".join("\t".join(food) + "\n" for food in foods).encode("utf-8"))
    print(f"{len(foods)} Lebensmittel, davon {len(lines)} alltägliche")


main()
