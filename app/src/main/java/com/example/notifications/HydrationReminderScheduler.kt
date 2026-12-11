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
import com.example.data.local.AquaTrackDatabase
import com.example.data.local.PreferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar

object HydrationReminderScheduler {
    const val CHANNEL_ID = "aquatrack_hydration_reminders"
    private const val NOTIFICATION_ID = 4201
    private const val REQUEST_CODE = 4200

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.reminder_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.reminder_channel_desc)
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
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

    fun scheduleReminders(context: Context, intervalMinutes: Int, enabled: Boolean, paused: Boolean) {
        ensureChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, HydrationReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        alarmManager.cancel(pendingIntent)
        if (!enabled || paused) return

        val intervalMs = intervalMinutes.coerceIn(15, 360) * 60_000L
        val triggerAt = System.currentTimeMillis() + intervalMs
        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            triggerAt,
            intervalMs,
            pendingIntent
        )
    }

    fun showHydrationNotification(
        context: Context,
        title: String = context.getString(R.string.reminder_notification_title),
        body: String = context.getString(R.string.reminder_notification_body)
    ): Boolean {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) return false

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun isWithinActiveWindow(
        nowHour: Int,
        nowMinute: Int,
        startStr: String,
        endStr: String,
        wakeStr: String,
        sleepStr: String
    ): Boolean {
        fun parseMinutes(hhmm: String, fallback: Int): Int {
            val parts = hhmm.split(":")
            if (parts.size != 2) return fallback
            val h = parts[0].toIntOrNull() ?: return fallback
            val m = parts[1].toIntOrNull() ?: return fallback
            return (h.coerceIn(0, 23) * 60) + m.coerceIn(0, 59)
        }
        val now = nowHour * 60 + nowMinute
        val start = parseMinutes(startStr, 8 * 60)
        val end = parseMinutes(endStr, 21 * 60)
        val wake = parseMinutes(wakeStr, 7 * 60)
        val sleep = parseMinutes(sleepStr, 22 * 60 + 30)

        fun inRange(target: Int, from: Int, to: Int): Boolean {
            return if (from <= to) target in from..to else target >= from || target <= to
        }

        return inRange(now, start, end) && inRange(now, wake, sleep)
    }
}

class HydrationReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = PreferencesDataStore(context)
                val settings = prefs.userSettingsFlow.first()
                if (!settings.reminderEnabled || settings.reminderPaused) return@launch

                val cal = Calendar.getInstance()
                val inWindow = HydrationReminderScheduler.isWithinActiveWindow(
                    nowHour = cal.get(Calendar.HOUR_OF_DAY),
                    nowMinute = cal.get(Calendar.MINUTE),
                    startStr = settings.reminderStartTime,
                    endStr = settings.reminderEndTime,
                    wakeStr = settings.wakeUpTime,
                    sleepStr = settings.sleepTime
                )
                if (!inWindow) return@launch

                val dao = AquaTrackDatabase.getInstance(context).aquaTrackDao()
                val sessions = dao.observeFocusSessions().first()
                val now = System.currentTimeMillis()
                val activeMeeting = sessions.any { !it.completed && it.mode == "MEETING" && it.endTimeMillis > now }
                if (activeMeeting) return@launch

                HydrationReminderScheduler.showHydrationNotification(context)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
