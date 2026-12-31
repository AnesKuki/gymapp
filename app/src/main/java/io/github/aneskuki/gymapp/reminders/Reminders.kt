package io.github.aneskuki.gymapp.reminders

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import io.github.aneskuki.gymapp.AppLink
import io.github.aneskuki.gymapp.GymApplication
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.data.Reminder
import io.github.aneskuki.gymapp.domain.reminder.ReminderKind
import io.github.aneskuki.gymapp.widget.DayFacts
import io.github.aneskuki.gymapp.widget.dayFacts
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private const val CHANNEL = "reminders"

/** Der Pausentimer hat die 1. */
private const val FIRST_NOTIFICATION = 10

/** Stellt für jede eingeschaltete Erinnerung einen Wecker auf das nächste Mal und die übrigen aus. */
class ReminderAlarms(private val context: Context) {
    private val alarms = context.getSystemService(AlarmManager::class.java)

    fun set(reminders: List<Reminder>, now: LocalDateTime = LocalDateTime.now()) {
        ReminderKind.entries.forEach { kind ->
            val ring = Intent(context, ReminderReceiver::class.java).setAction(kind.name)
                .let { PendingIntent.getBroadcast(context, 0, it, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE) }
            val reminder = reminders.find { it.kind == kind && it.isOn }
            if (reminder == null) {
                alarms.cancel(ring)
                return@forEach
            }
            val at = kind.next(now, reminder.minuteOfDay).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()) {
                alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, ring)
            } else {
                alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, ring)
            }
        }
    }
}

/** Meldet sich zur eingestellten Zeit, wenn es etwas zu sagen gibt. Nach Neustart, Update oder Zeitumstellung stellt er nur die Wecker neu. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as GymApplication
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                ring(app, ReminderKind.entries.find { it.name == intent.action })
            } finally {
                // In Tests ruft niemand über das System an, dann gibt es nichts zu beenden.
                pending?.finish()
            }
        }
    }
}

/** Ohne [kind] werden nur die Wecker neu gestellt. */
internal suspend fun ring(app: GymApplication, kind: ReminderKind?) {
    val reminders = app.database.reminderDao().all().first()
    ReminderAlarms(app).set(reminders)
    if (kind == null || reminders.none { it.kind == kind && it.isOn }) return
    val texts = ContextCompat.getContextForLanguage(app)
    val (title, text) = app.dayFacts().first()?.let { kind.message(it, texts) } ?: return
    notify(app, texts, kind, title, text)
}

/** Überschrift und Text, `null`, wenn es gerade nichts zu erinnern gibt. */
internal fun ReminderKind.message(facts: DayFacts, texts: Context): Pair<String, String>? = when (this) {
    ReminderKind.TRAINING -> facts.next?.takeIf { it.isToday && it.workout.weekday != null && !facts.hasTrainedToday }
        ?.let { texts.getString(R.string.reminder_training_title) to texts.getString(R.string.reminder_training_text, it.workout.name) }
    ReminderKind.FOOD -> when {
        facts.kcal == 0 -> texts.getString(R.string.reminder_food_title) to texts.getString(R.string.reminder_food_none)
        // Knapp darunter ist geschafft.
        facts.kcal < facts.kcalTarget * .9 -> texts.getString(R.string.reminder_food_title) to texts.getString(R.string.reminder_food_text, "${facts.kcal}", "${facts.kcalTarget}")
        else -> null
    }
    ReminderKind.REPORT -> if (facts.hasWeek) texts.getString(R.string.reminder_report_title) to texts.getString(R.string.reminder_report_text) else null
}

private val ReminderKind.page
    get() = when (this) {
        ReminderKind.TRAINING -> AppLink.Page.TRAINING
        ReminderKind.FOOD -> AppLink.Page.FOOD
        ReminderKind.REPORT -> AppLink.Page.REPORTS
    }

// Das Recht steckt schon in areNotificationsEnabled.
@SuppressLint("MissingPermission")
private fun notify(context: Context, texts: Context, kind: ReminderKind, title: String, text: String) {
    val manager = NotificationManagerCompat.from(context)
    if (!manager.areNotificationsEnabled()) return
    manager.createNotificationChannel(
        NotificationChannelCompat.Builder(CHANNEL, NotificationManagerCompat.IMPORTANCE_DEFAULT).setName(texts.getString(R.string.reminders)).build(),
    )
    val open = PendingIntent.getActivity(context, 0, AppLink(kind.page).intent(context), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    manager.notify(
        FIRST_NOTIFICATION + kind.ordinal,
        NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_timer)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build(),
    )
}
