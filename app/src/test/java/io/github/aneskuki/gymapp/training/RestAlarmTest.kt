package io.github.aneskuki.gymapp.training

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationManager
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import io.github.aneskuki.gymapp.GymApplication
import java.time.Instant
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "de")
class RestAlarmTest {
    private val app = ApplicationProvider.getApplicationContext<GymApplication>()
    private val alarms = app.getSystemService(AlarmManager::class.java)
    private val notifications = app.getSystemService(NotificationManager::class.java)
    private val alarm = RestAlarm(app)
    private val soon = Instant.ofEpochMilli(System.currentTimeMillis() + 180_000)

    @After
    fun allowAlarms() = ShadowAlarmManager.setCanScheduleExactAlarms(true)

    private fun titles() = notifications.activeNotifications.map { it.notification.extras.getCharSequence(Notification.EXTRA_TITLE).toString() }

    @Test
    fun `there is one alarm at the exact end, and it can be moved and turned off`() {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        alarm.set(soon)
        assertEquals(soon.toEpochMilli(), alarms.nextAlarmClock.triggerTime)
        alarm.set(soon.plusSeconds(15))
        assertEquals(soon.plusSeconds(15).toEpochMilli(), alarms.nextAlarmClock.triggerTime)
        assertEquals(1, shadowOf(alarms).scheduledAlarms.size)

        alarm.set(null)
        assertNull(alarms.nextAlarmClock)
        alarm.set(Instant.now().minusSeconds(5))
        assertNull(alarms.nextAlarmClock)
    }

    @Test
    fun `without the permission it still rings, only less exactly`() {
        ShadowAlarmManager.setCanScheduleExactAlarms(false)
        alarm.set(soon)
        assertNull(alarms.nextAlarmClock)
        assertEquals(soon.toEpochMilli(), shadowOf(alarms).scheduledAlarms.single().triggerAtMs)
    }

    @Test
    fun `the alarm shows a notification, and the next rest clears it`() {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        alarm.set(soon)
        shadowOf(alarms).fireAlarm(shadowOf(alarms).scheduledAlarms.single())
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(listOf("Pause vorbei"), titles())

        alarm.set(soon.plusSeconds(300))
        assertEquals(emptyList<String>(), titles())
    }
}
