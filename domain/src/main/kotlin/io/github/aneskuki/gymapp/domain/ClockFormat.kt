package io.github.aneskuki.gymapp.domain

/** Zeigt Sekunden als Uhr, z.B. 92 als "1:32". Negative Werte ergeben "0:00". */
fun formatClock(totalSeconds: Int): String {
    val seconds = totalSeconds.coerceAtLeast(0)
    return "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"
}
