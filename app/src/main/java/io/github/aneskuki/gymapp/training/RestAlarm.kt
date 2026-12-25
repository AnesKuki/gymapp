package io.github.aneskuki.gymapp.training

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
import io.github.aneskuki.gymapp.MainActivity
import io.github.aneskuki.gymapp.R
import java.time.Instant

private const val CHANNEL = "rest"
private const val NOTIFICATION = 1

/** Der Wecker für das Ende der Satzpause. Er klingelt auch, wenn das Handy schläft oder Android die App beendet hat. */
class RestAlarm(private val context: Context) {
    private val alarms = context.getSystemService(AlarmManager::class.java)

    /** Es gibt immer nur einen, ein neuer ersetzt den alten. `null` stellt ihn aus. */
    fun set(endsAt: Instant?) {
        NotificationManagerCompat.from(context).cancel(NOTIFICATION)
        val ring = PendingIntent.getBroadcast(context, 0, Intent(context, RestAlarmReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        when {
            endsAt == null || endsAt <= Instant.now() -> alarms.cancel(ring)
            // Nur dieser Wecker kommt im Tiefschlaf immer pünktlich, die übrigen genauen höchstens alle neun Minuten.
            Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms() ->
                alarms.setAlarmClock(AlarmManager.AlarmClockInfo(endsAt.toEpochMilli(), openApp(context)), ring)
            // Auf Android 12 lässt sich das Recht entziehen. Dann kommt er vielleicht etwas später.
            else -> alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endsAt.toEpochMilli(), ring)
        }
    }
}

class RestAlarmReceiver : BroadcastReceiver() {
    // Das Recht steckt schon in areNotificationsEnabled.
    @SuppressLint("MissingPermission")
    override fun onReceive(context: Context, intent: Intent) {
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return
        // Bis Android 12 kennt sonst nur die offene App die gewählte Sprache.
        val texts = ContextCompat.getContextForLanguage(context)
        manager.createNotificationChannel(
            NotificationChannelCompat.Builder(CHANNEL, NotificationManagerCompat.IMPORTANCE_HIGH)
                .setName(texts.getString(R.string.rest_timer))
                .setVibrationEnabled(true)
                .setVibrationPattern(longArrayOf(0, 400, 200, 400))
                .build(),
        )
        manager.notify(
            NOTIFICATION,
            NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_timer)
                .setContentTitle(texts.getString(R.string.rest_over))
                .setContentText(texts.getString(R.string.rest_over_text))
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setContentIntent(openApp(context))
                .setAutoCancel(true)
                .build(),
        )
    }
}

/** Holt die App so nach vorn wie ein Tipp auf ihr Symbol. */
private fun openApp(context: Context): PendingIntent {
    val app = Intent(context, MainActivity::class.java).setAction(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return PendingIntent.getActivity(context, 0, app, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
}
