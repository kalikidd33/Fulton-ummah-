package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.CommunityEvent
import com.example.data.PrayerMethod
import com.example.data.PrayerName

object NotificationHelper {
    const val CHANNEL_PRAYER = "prayer_times_channel"
    const val CHANNEL_EVENTS = "community_events_channel"

    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_BODY = "extra_body"
    const val EXTRA_CHANNEL = "extra_channel"
    const val EXTRA_NOTIF_ID = "extra_notif_id"

    private const val PREFS_NAME = "fulton_ummah_notif_prefs"
    private const val KEY_METHOD = "prayer_method"
    private const val KEY_HANAFI = "asr_hanafi"
    private const val KEY_LEAD_MINUTES = "lead_minutes"
    private const val KEY_PRAYERS_ENABLED = "prayers_enabled"
    private const val KEY_EVENTS_ENABLED = "events_enabled"
    private const val KEY_MUTED_PRAYERS = "muted_prayers"

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            val prayerChannel = NotificationChannel(
                CHANNEL_PRAYER,
                context.getString(R.string.notif_channel_prayer_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notif_channel_prayer_desc)
            }
            val eventChannel = NotificationChannel(
                CHANNEL_EVENTS,
                context.getString(R.string.notif_channel_event_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notif_channel_event_desc)
            }
            manager.createNotificationChannel(prayerChannel)
            manager.createNotificationChannel(eventChannel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun savePreferences(
        context: Context,
        method: PrayerMethod,
        asrHanafi: Boolean,
        leadMinutes: Int,
        prayersEnabled: Boolean,
        eventsEnabled: Boolean,
        mutedPrayers: Set<String>
    ) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_METHOD, method.id)
            .putBoolean(KEY_HANAFI, asrHanafi)
            .putInt(KEY_LEAD_MINUTES, leadMinutes)
            .putBoolean(KEY_PRAYERS_ENABLED, prayersEnabled)
            .putBoolean(KEY_EVENTS_ENABLED, eventsEnabled)
            .putStringSet(KEY_MUTED_PRAYERS, mutedPrayers)
            .apply()
    }

    fun loadMutedPrayers(context: Context): Set<String> {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getStringSet(KEY_MUTED_PRAYERS, setOf(PrayerName.SUNRISE.name))
            ?: setOf(PrayerName.SUNRISE.name)
    }

    fun scheduleDailyPrayerAlarms(
        context: Context,
        method: PrayerMethod,
        asrHanafi: Boolean,
        leadMinutes: Int,
        enabled: Boolean,
        mutedPrayers: Set<String>
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val now = System.currentTimeMillis()
        val schedule = PrayerTimeCalculator.calculateSchedule(now, method, asrHanafi)

        PrayerName.entries.forEachIndexed { idx, prayer ->
            val requestCode = 1000 + idx
            val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
                putExtra(EXTRA_TITLE, "${prayer.displayName} Prayer • Fulton, MO")
                putExtra(
                    EXTRA_BODY,
                    if (leadMinutes > 0) {
                        "${prayer.displayName} begins in $leadMinutes minutes."
                    } else {
                        "It is time for ${prayer.displayName} prayer in Fulton, Missouri."
                    }
                )
                putExtra(EXTRA_CHANNEL, CHANNEL_PRAYER)
                putExtra(EXTRA_NOTIF_ID, requestCode)
            }
            val pending = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            alarmManager.cancel(pending)

            if (!enabled || prayer == PrayerName.SUNRISE || mutedPrayers.contains(prayer.name)) {
                return@forEachIndexed
            }

            val entry = schedule.entries.firstOrNull { it.prayer == prayer } ?: return@forEachIndexed
            var triggerAt = entry.epochMillis - (leadMinutes * 60_000L)
            if (triggerAt <= now) {
                // Schedule next day approximation for continuous daily alerts
                triggerAt += 24L * 60L * 60L * 1000L
            }

            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
        }
    }

    fun scheduleEventReminder(context: Context, event: CommunityEvent): Boolean {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        val triggerAt = event.eventEpochMillis - (60L * 60L * 1000L) // 1 hour before
        if (triggerAt <= System.currentTimeMillis()) {
            showNotification(
                context = context,
                notificationId = (event.id.hashCode() and 0x7FFFFFFF),
                channelId = CHANNEL_EVENTS,
                title = "Event Reminder: ${event.title}",
                body = "${event.eventDateText} at ${event.eventTimeText} • ${event.location}"
            )
            return true
        }
        val requestCode = 5000 + (event.id.hashCode() and 0x0FFF)
        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            putExtra(EXTRA_TITLE, "Starting in 1 hr: ${event.title}")
            putExtra(EXTRA_BODY, "${event.location} • ${event.eventTimeText}")
            putExtra(EXTRA_CHANNEL, CHANNEL_EVENTS)
            putExtra(EXTRA_NOTIF_ID, requestCode)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
        return true
    }

    fun sendTestPrayerNotification(context: Context, nextPrayerLabel: String, nextTime: String) {
        createChannels(context)
        showNotification(
            context = context,
            notificationId = 9001,
            channelId = CHANNEL_PRAYER,
            title = "Prayer Alert Active • Fulton, MO",
            body = "Next prayer: $nextPrayerLabel at $nextTime. Notifications are ready!"
        )
    }

    fun showCommunityEventNotification(context: Context, event: CommunityEvent) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_EVENTS_ENABLED, true)) return
        createChannels(context)
        showNotification(
            context = context,
            notificationId = 7000 + (event.id.hashCode() and 0x0FFF),
            channelId = CHANNEL_EVENTS,
            title = "New Fulton Event: ${event.title}",
            body = "${event.eventDateText} at ${event.eventTimeText} • ${event.location}"
        )
    }

    fun showNotification(
        context: Context,
        notificationId: Int,
        channelId: String,
        title: String,
        body: String
    ) {
        if (!hasNotificationPermission(context)) return
        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val tapPending = PendingIntent.getActivity(
            context,
            notificationId,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(
                if (channelId == CHANNEL_PRAYER) NotificationCompat.PRIORITY_HIGH
                else NotificationCompat.PRIORITY_DEFAULT
            )
            .setAutoCancel(true)
            .setContentIntent(tapPending)

        try {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
        } catch (_: SecurityException) {
            // Permission revoked at runtime
        }
    }

    fun rescheduleFromPrefs(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val method = PrayerMethod.fromId(prefs.getString(KEY_METHOD, PrayerMethod.ISNA.id) ?: PrayerMethod.ISNA.id)
        val hanafi = prefs.getBoolean(KEY_HANAFI, false)
        val lead = prefs.getInt(KEY_LEAD_MINUTES, 10)
        val enabled = prefs.getBoolean(KEY_PRAYERS_ENABLED, true)
        val muted = prefs.getStringSet(KEY_MUTED_PRAYERS, setOf(PrayerName.SUNRISE.name)) ?: setOf(PrayerName.SUNRISE.name)
        scheduleDailyPrayerAlarms(context, method, hanafi, lead, enabled, muted)
    }
}

class PrayerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(NotificationHelper.EXTRA_TITLE) ?: "Prayer Time"
        val body = intent.getStringExtra(NotificationHelper.EXTRA_BODY) ?: "It is time for prayer in Fulton, MO."
        val channel = intent.getStringExtra(NotificationHelper.EXTRA_CHANNEL) ?: NotificationHelper.CHANNEL_PRAYER
        val notifId = intent.getIntExtra(NotificationHelper.EXTRA_NOTIF_ID, 1001)
        NotificationHelper.createChannels(context)
        NotificationHelper.showNotification(context, notifId, channel, title, body)
        if (channel == NotificationHelper.CHANNEL_PRAYER) {
            NotificationHelper.rescheduleFromPrefs(context)
        }
    }
}

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            NotificationHelper.createChannels(context)
            NotificationHelper.rescheduleFromPrefs(context)
        }
    }
}
