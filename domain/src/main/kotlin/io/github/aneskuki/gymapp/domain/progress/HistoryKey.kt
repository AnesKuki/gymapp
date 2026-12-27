package io.github.aneskuki.gymapp.domain.progress

import io.github.aneskuki.gymapp.domain.exercise.Exercise
import io.github.aneskuki.gymapp.domain.exercise.Gear
import io.github.aneskuki.gymapp.domain.gym.Device
import io.github.aneskuki.gymapp.domain.gym.devices

/**
 * Welche Sätze zusammen einen Verlauf bilden. Mit [isPerGym] zählen nur die aus dem Studio [gymId], oder ohne Studio, wenn
 * das `null` ist. Sonst zählt jedes Studio.
 */
data class HistoryKey(val exerciseId: String, val isPerGym: Boolean = false, val gymId: String? = null)

/** 50 kg sind an jeder Maschine und an jedem Kabelzug etwas anderes, Hanteln und der eigene Körper sind überall gleich. */
fun Exercise.historyKey(gymId: String?): HistoryKey {
    val isPerGym = gear == Gear.MACHINE || gear == Gear.CABLE || devices.orEmpty().any { it.group == Device.Group.MACHINES }
    return if (isPerGym) HistoryKey(id, isPerGym = true, gymId) else HistoryKey(id)
}
