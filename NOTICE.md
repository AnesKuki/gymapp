# Quellen und Lizenzen

| Was | Herkunft | Lizenz |
|---|---|---|
| Schrift Host Grotesk (`app/src/main/res/font/host_grotesk.ttf`) | [The Host Grotesk Project Authors](https://github.com/Element-Type/HostGrotesk), Fassung aus [Google Fonts](https://github.com/google/fonts/tree/main/ofl/hostgrotesk) | [SIL Open Font License 1.1](licenses/HostGrotesk-OFL.txt) |
| Übungen (`app/src/main/assets/exercises.json`) | [free-exercise-db](https://github.com/yuhonas/free-exercise-db), umgewandelt mit `tools/import-exercises.py`, deutsche Namen mit KI erstellt. Bilder sind nicht enthalten | [Unlicense](https://github.com/yuhonas/free-exercise-db/blob/main/LICENSE), gemeinfrei |
| Lebensmittel (`app/src/main/assets/foods.tsv`) | Max Rubner-Institut (2025): Bundeslebensmittelschlüssel (BLS), Version 4.0 – Deutsche Nährstoffdatenbank. Karlsruhe. [DOI: 10.25826/Data20251217-134202-0](https://doi.org/10.25826/Data20251217-134202-0). Auszug mit `tools/import-bls.py`: nur Name, Kalorien, Protein, Kohlenhydrate und Fett, gerundet. Kurze Namen und Portionen für alltägliche Lebensmittel sind eigene Ergänzungen | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/deed.de) |
| Produkte beim Scannen, nicht in der App enthalten | [Open Food Facts](https://world.openfoodfacts.org) und alle, die dort eintragen. Die App fragt beim ersten Scan eines Produkts nach und speichert Name, Nährwerte und Portion auf dem Handy | [Open Database License 1.0](https://opendatacommons.org/licenses/odbl/1-0/), Inhalte unter der [Database Contents License](https://opendatacommons.org/licenses/dbcl/1-0/) |
| Motive und Körper im Theme Wärmebild (`motif_*.jpg`, `body_*.png`, `goal_*.webp`, `gear_*.webp` und `sleep.webp` in `app/src/main/res/drawable-nodpi/`) | Für dieses Projekt mit KI erzeugt, zeigen keine echte Person | Teil dieses Projekts |
| AndroidX, Jetpack Compose, Room, Glance und Health Connect Client | [Android Open Source Project](https://developer.android.com/jetpack) | [Apache License 2.0](licenses/Apache-2.0.txt) |
| Google Code Scanner (`play-services-code-scanner`) mit ML Kit und Teilen der Google-Play-Dienste | [Google](https://developers.google.com/ml-kit/code-scanner). Die Bilder bleiben auf dem Handy, ML Kit schickt aber [Angaben zu Gerät und Nutzung](https://developers.google.com/ml-kit/android-data-disclosure) an Google | [ML Kit Terms](https://developers.google.com/ml-kit/terms) und [Android SDK License](https://developer.android.com/studio/terms) |
| ZXing Core, zeichnet die QR-Codes | [ZXing-Projekt](https://github.com/zxing/zxing) | [Apache License 2.0](licenses/Apache-2.0.txt) |
| Kotlin und Kotlin Coroutines | [JetBrains](https://kotlinlang.org) | [Apache License 2.0](licenses/Apache-2.0.txt) |

Alles andere gehört zu diesem Projekt und steht unter der [MIT-Lizenz](LICENSE).
