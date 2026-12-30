package io.github.aneskuki.gymapp.domain.exercise

import io.github.aneskuki.gymapp.domain.plan.substitutesFor
import io.github.aneskuki.gymapp.domain.profile.FocusArea
import java.text.Collator
import java.text.Normalizer
import java.util.Locale

/** Alle Übungen, sortiert nach dem Namen in der Sprache der App. */
class ExerciseCatalog(exercises: List<Exercise>, isGerman: Boolean) {
    private class Entry(val exercise: Exercise, val name: String, val everything: String)

    private val entries = exercises
        .sortedWith(compareBy<Exercise> { it.group }.thenBy(Collator.getInstance(if (isGerman) Locale.GERMAN else Locale.ENGLISH)) { it.name(isGerman) })
        .map { Entry(it, plain(it.name(isGerman)), plain("${it.german} ${it.english} ${it.synonyms}")) }

    val size = entries.size

    operator fun get(id: String): Exercise? = entries.find { it.exercise.id == id }?.exercise

    /** Zuerst, was im Planvorschlag denselben Platz hat, danach ähnliche Übungen für denselben Hauptmuskel, eigene und gängige zuerst. */
    fun alternatives(id: String, isPossible: (Exercise) -> Boolean = { true }): List<Exercise> {
        val old = get(id) ?: return emptyList()
        fun isSimilar(other: Exercise) = other.movement == old.movement &&
            if (old.muscles.isEmpty() || other.muscles.isEmpty()) other.areas.any { it in old.areas } else other.muscles.first() == old.muscles.first()
        return (substitutesFor(id).mapNotNull(::get) + entries.map { it.exercise }.filter(::isSimilar)).distinct().filter { it.id != id && isPossible(it) }.take(8)
    }

    /**
     * Sucht in beiden Sprachen. Eigene und gängige Übungen stehen immer vor den übrigen. Innerhalb davon kommt zuerst,
     * was mit dem ersten Wort beginnt, und dann, was alle Wörter im Namen hat.
     */
    fun find(text: String = "", area: FocusArea? = null, gear: Gear? = null): List<Exercise> {
        val words = plain(text).split(' ').filter { it.isNotEmpty() }.map(::withoutEnding)
        val start = words.firstOrNull().orEmpty()
        return entries
            .filter { entry ->
                (area == null || area in entry.exercise.areas) &&
                    (gear == null || gear == entry.exercise.gear) &&
                    words.all { it in entry.everything }
            }
            .sortedWith(
                compareBy<Entry> { it.exercise.group }.thenBy { entry ->
                    when {
                        entry.name.startsWith(start) -> 0
                        words.all { it in entry.name } -> 1
                        else -> 2
                    }
                },
            )
            .map { it.exercise }
    }
}

private val Accents = Regex("\\p{M}+")

/** Klein, ohne Umlaute und Bindestriche, damit „bankdruecken“ und „situp“ auch treffen. */
internal fun plain(text: String): String =
    Normalizer.normalize(text.lowercase(Locale.ROOT).replace("ß", "ss"), Normalizer.Form.NFD)
        .replace(Accents, "")
        .replace("ae", "a").replace("oe", "o").replace("ue", "u")
        .filter { it.isLetterOrDigit() || it == ' ' }

/** Damit „Kniebeugen“ die „Kniebeuge“ findet und „squats“ den „Squat“. */
internal fun withoutEnding(word: String) = if (word.length > 4 && word.last() in "ens") word.dropLast(1) else word
