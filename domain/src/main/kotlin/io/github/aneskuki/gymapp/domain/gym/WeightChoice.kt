package io.github.aneskuki.gymapp.domain.gym

import io.github.aneskuki.gymapp.domain.exercise.Exercise
import kotlin.math.ceil
import kotlin.math.floor

/** Das Gerät, dessen Gewicht man bei der Übung einstellt. `null`, wenn es keins gibt oder die App es nicht kennt. */
val Exercise.weightDevice: Device? get() = devices?.find { it.weights != null }

/** Für alles ohne bekanntes Gerät, zum Beispiel Zusatzgewicht am Gürtel. */
val AnyWeight = WeightSteps(0.0, 500.0, 2.5)

/** Für Maschinen, die die App nicht kennt. */
val AnyMachine = WeightSteps(5.0, 300.0, 2.5)

/** Die nächste Stufe über [kg]. Das Höchstgewicht zählt nicht, denn es ist oft nur geschätzt. */
fun WeightSteps.above(kg: Double) = if (kg < minKg) minKg else minKg + (floor((kg - minKg) / stepKg + Tiny) + 1) * stepKg

/** Die nächste Stufe unter [kg], am leichtesten Gewicht ist Schluss. */
fun WeightSteps.below(kg: Double) = if (kg <= minKg) kg else minKg + (ceil((kg - minKg) / stepKg - Tiny) - 1) * stepKg

/** Fängt Rundungsfehler ab, etwa bei Stufen von 1,1 kg. */
private const val Tiny = 1e-6
