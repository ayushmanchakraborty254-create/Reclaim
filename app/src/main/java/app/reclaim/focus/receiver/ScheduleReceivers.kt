package app.reclaim.focus.receiver

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import app.reclaim.focus.MainActivity
import java.util.Calendar

class ScheduleAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val name = intent.getStringExtra(EXTRA_NAME) ?: "Focus Schedule"
        val isStart = intent.getBooleanExtra(EXTRA_IS_START, true)

        val prefs = context.getSharedPreferences("reclaim_local_store", Context.MODE_PRIVATE)
        prefs.edit().putBoolean("schedule_active_flag", isStart).apply()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Focus Schedules",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            manager.createNotificationChannel(channel)
        }
        val openIntent = Intent(context, MainActivity::class.java)
        val pi = PendingIntent.getActivity(
            context, 0, openIntent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val text = if (isStart) "$name started — distractions paused." else "$name finished — nice work!"
        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("ReClaim Schedule")
            .setContentText(text)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        manager.notify(name.hashCode(), notif)
    }

    companion object {
        const val CHANNEL_ID = "reclaim_schedules"
        const val EXTRA_NAME = "extra_name"
        const val EXTRA_IS_START = "extra_is_start"

        fun scheduleDaily(context: Context, id: String, name: String, timeText: String, isStart: Boolean) {
            val (hour, minute) = parseTime(timeText) ?: return
            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
            }
            val intent = Intent(context, ScheduleAlarmReceiver::class.java).apply {
                putExtra(EXTRA_NAME, name)
                putExtra(EXTRA_IS_START, isStart)
            }
            val pi = PendingIntent.getBroadcast(
                context,
                (id + isStart).hashCode(),
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            runCatching {
                am.setRepeating(AlarmManager.RTC_WAKEUP, cal.timeInMillis, AlarmManager.INTERVAL_DAY, pi)
            }
        }

        private fun parseTime(text: String): Pair<Int, Int>? {
            val clean = text.trim().uppercase()
            val regex = Regex("""(\d{1,2}):(\d{2})\s*(AM|PM)?""")
            val match = regex.find(clean) ?: return null
            var h = match.groupValues[1].toIntOrNull() ?: return null
            val m = match.groupValues[2].toIntOrNull() ?: return null
            val ampm = match.groupValues[3]
            if (ampm == "PM" && h < 12) h += 12
            if (ampm == "AM" && h == 12) h = 0
            return (h.coerceIn(0, 23) to m.coerceIn(0, 59))
        }
    }
}

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED || intent.action == Intent.ACTION_TIMEZONE_CHANGED) {
            val prefs = context.getSharedPreferences("reclaim_local_store", Context.MODE_PRIVATE)
            val raw = prefs.getString("schedules_json", null) ?: return
            runCatching {
                val arr = org.json.JSONArray(raw)
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    if (o.optBoolean("isEnabled", true)) {
                        val id = o.getString("id")
                        val name = o.getString("name")
                        ScheduleAlarmReceiver.scheduleDaily(context, id, name, o.getString("startTime"), true)
                        ScheduleAlarmReceiver.scheduleDaily(context, id, name, o.getString("endTime"), false)
                    }
                }
            }
        }
    }
}
