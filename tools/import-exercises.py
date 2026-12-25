"""Baut den Übungskatalog der App.

Quelle ist free-exercise-db (gemeinfrei), immer in genau dieser Fassung:
https://raw.githubusercontent.com/yuhonas/free-exercise-db/a304abf2afcf2d2e89db658431f2a1ae52b5ebf1/dist/exercises.json

Aufruf:  python tools/import-exercises.py <heruntergeladene exercises.json>

Die deutschen Namen stehen in tools/exercises-de.tsv: Kennung, "x" für gängige Übungen, Name.
Gleiche Eingaben ergeben immer dieselbe Datei. Fehlt etwas oder ist etwas unbekannt, bricht das Skript ab.
"""

import csv
import hashlib
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
GERMAN_NAMES = ROOT / "tools" / "exercises-de.tsv"
CATALOG = ROOT / "app" / "src" / "main" / "assets" / "exercises.json"
SOURCE_SHA256 = "92bc8e1dc8f083023edfdf3e10eae7e829e9f64d3d3631d7d268b438b38dc248"

# Stehen unter zwei Namen in der Quelle.
DUPLICATES = {
    "Incline_Dumbbell_Bench_With_Palms_Facing_In",
    "Neck_Press",
    "Seated_Leg_Tucks",
    "Smith_Machine_Decline_Press",
    "Triceps_Overhead_Extension_with_Rope",
}

MUSCLES = {
    "abdominals": "ABS",
    "abductors": "ABDUCTORS",
    "adductors": "ADDUCTORS",
    "biceps": "BICEPS",
    "calves": "CALVES",
    "chest": "CHEST",
    "forearms": "FOREARMS",
    "glutes": "GLUTES",
    "hamstrings": "HAMSTRINGS",
    "lats": "LATS",
    "lower back": "LOWER_BACK",
    "middle back": "MIDDLE_BACK",
    "neck": "NECK",
    "quadriceps": "QUADS",
    "shoulders": "SHOULDERS",
    "traps": "TRAPS",
    "triceps": "TRICEPS",
}

GEAR = {
    "bands": "BAND",
    "barbell": "BARBELL",
    "body only": "NONE",
    "cable": "CABLE",
    "dumbbell": "DUMBBELLS",
    "e-z curl bar": "BARBELL",
    "exercise ball": "OTHER",
    "foam roll": "OTHER",
    "kettlebells": "KETTLEBELL",
    "machine": "MACHINE",
    "medicine ball": "OTHER",
    "other": "OTHER",
}

# Die Quelle nimmt es bei diesen Geräten nicht genau. Es zählt der erste Treffer im deutschen Namen.
GEAR_BY_NAME = [
    (r"Multipresse", "MACHINE"),
    (r"Klimmzug|Muscle-up|Hängen", "PULL_UP_BAR"),
    (r"hängende[rs] (Beinheben|Pike|Knieheben)", "PULL_UP_BAR"),
    (r"^Dips für den Trizeps|Trap-Bar", "OTHER"),
    (r"^(Beinbeuger|Sit-up).* Bändern|^Beinbeuger.* Band$", "BAND"),
]

MOVEMENT_BY_CATEGORY = {"cardio": "CARDIO", "stretching": "STRETCH"}

MOVEMENT_BY_MUSCLE = {
    "ABDUCTORS": "SQUAT",
    "ABS": "CORE",
    "ADDUCTORS": "SQUAT",
    "BICEPS": "PULL",
    "CALVES": "SQUAT",
    "CHEST": "PUSH",
    "FOREARMS": "PULL",
    "GLUTES": "HINGE",
    "HAMSTRINGS": "HINGE",
    "LATS": "PULL",
    "LOWER_BACK": "HINGE",
    "MIDDLE_BACK": "PULL",
    "NECK": "CORE",
    "QUADS": "SQUAT",
    "SHOULDERS": "PUSH",
    "TRAPS": "PULL",
    "TRICEPS": "PUSH",
}

# Ausnahmen davon. Es zählt der erste Treffer im deutschen Namen.
MOVEMENT_BY_NAME = [
    (r"Kreuzheben|Rack Pull|Zug$|Umsetzen$|Umsetzen (von|in|mit)|Reißen|Clean$|Clean von|Snatch von|Hang Clean", "HINGE"),
    (r"Liegestütze|Turkish Get-up", "PUSH"),
    (r"[Ss]prung|[Ss]prünge|Box Jump|Kniebeuge|Sprint|Kasten|Kästen|Ausfallschritt|Step-up", "SQUAT"),
    (r"Reverse Fly|Reverse Butterfly|Face Pull|[Rr]udern|auseinanderziehen|Außenrotation|High Pull", "PULL"),
]

# Wer eines dieser Wörter sucht, findet auch die Übungen, die anders heißen.
SYNONYMS = {
    "Abduktorenmaschine": "Abduktion",
    "Adduktorenmaschine": "Adduktion",
    "Anfersen": "Butt Kicks",
    "Beinbeuger im": "Beincurl",
    "Beinstrecker": "Beinstrecken",
    "Butterfly": "Fliegende",
    "Crunch": "Bauchpresse",
    "Fahrradergometer": "Heimtrainer",
    "Fliegende": "Butterfly",
    "Glute Bridge": "Beckenheben",
    "Gymnastikball": "Pezziball",
    "Hip Thrust": "Beckenheben",
    "Latzug": "Latziehen",
    "Military Press": "Schulterdrücken Überkopfdrücken",
    "Multipresse": "Smith-Maschine",
    "Nordic Curl": "Beinbeuger",
    "Plank": "Unterarmstütz",
    "Reverse Fly": "Butterfly Reverse",
    "Rudergerät": "Rudern Rudermaschine",
    "Rückenstrecker": "Hyperextension",
    "SZ-Stange": "Curlstange",
    "Schulterdrücken": "Überkopfdrücken",
    "Scottcurl": "Scottbank",
    "Seitstütz": "Side Plank Unterarmstütz",
    "Shrugs": "Schulterheben",
    "Skull Crusher": "French Press Stirndrücken",
    "Treppensteiger": "Stepper",
    "Umsetzen": "Clean",
    "ausrollen": "Faszienrolle",
    "dehnen": "Dehnübung",
}

GEAR_WORDS = {
    "BAND": "Fitnessband Widerstandsband",
    "BARBELL": "Langhantel",
    "CABLE": "Kabelzug",
    "DUMBBELLS": "Kurzhantel",
    "KETTLEBELL": "Kugelhantel",
    "MACHINE": "Maschine",
    "NONE": "Körpergewicht",
    "OTHER": "",
    "PULL_UP_BAR": "Klimmzugstange",
}


def first_match(rules, name, fallback):
    return next((value for pattern, value in rules if re.search(pattern, name)), fallback)


def read_german_names():
    with GERMAN_NAMES.open(encoding="utf-8", newline="") as file:
        rows = list(csv.reader(file, delimiter="\t", quoting=csv.QUOTE_NONE))
    names = {key: (common == "x", name) for key, common, name in rows}
    if len(names) != len(rows) or len({name for _, name in names.values()}) != len(rows):
        sys.exit("In exercises-de.tsv steht eine Kennung oder ein Name doppelt.")
    return names


def convert(source, is_common, german):
    muscles = [MUSCLES[muscle] for muscle in source["primaryMuscles"]]
    movement = MOVEMENT_BY_CATEGORY.get(source["category"]) or first_match(
        MOVEMENT_BY_NAME, german, MOVEMENT_BY_MUSCLE[muscles[0]]
    )
    exercise = {
        "id": source["id"],
        "de": german,
        "en": source["name"],
        "muscles": muscles,
        "helpers": [MUSCLES[muscle] for muscle in source["secondaryMuscles"] if MUSCLES[muscle] not in muscles],
        "gear": first_match(GEAR_BY_NAME, german, GEAR[source["equipment"]]),
        "movement": movement,
    }
    if is_common:
        exercise["common"] = True
    synonyms = " ".join([words for part, words in SYNONYMS.items() if part in german] + [GEAR_WORDS[exercise["gear"]]]).strip()
    if synonyms:
        exercise["also"] = synonyms
    return exercise


def main():
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    content = Path(sys.argv[1]).read_bytes()
    if hashlib.sha256(content).hexdigest() != SOURCE_SHA256:
        sys.exit("Das ist nicht die erwartete Fassung der Quelle, siehe oben im Skript.")
    sources = [source for source in json.loads(content) if source["id"] not in DUPLICATES]
    names = read_german_names()
    differing = names.keys() ^ {source["id"] for source in sources}
    if differing:
        sys.exit(f"Name fehlt oder passt zu keiner Übung: {', '.join(sorted(differing))}")

    exercises = [convert(source, *names[source["id"]]) for source in sorted(sources, key=lambda source: source["id"])]
    # Eine Zeile je Übung, damit man Änderungen im Diff erkennt.
    lines = ",\n".join(json.dumps(exercise, ensure_ascii=False, separators=(",", ":")) for exercise in exercises)
    CATALOG.parent.mkdir(parents=True, exist_ok=True)
    CATALOG.write_bytes(f"[\n{lines}\n]\n".encode("utf-8"))
    print(f"{len(exercises)} Übungen, davon {sum('common' in exercise for exercise in exercises)} gängige")


if __name__ == "__main__":
    main()
