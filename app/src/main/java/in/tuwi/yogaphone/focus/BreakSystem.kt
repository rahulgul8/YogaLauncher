package `in`.tuwi.yogaphone.focus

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
import `in`.tuwi.yogaphone.MainActivity
import `in`.tuwi.yogaphone.R
import `in`.tuwi.yogaphone.YogaApplication
import `in`.tuwi.yogaphone.data.db.PlannedBreakEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

class BreakSystem(private val context: Context) {
    private val alarms = context.getSystemService(AlarmManager::class.java)
    private fun intent(value: PlannedBreakEntity) = PendingIntent.getBroadcast(
        context,
        value.id.hashCode(),
        Intent(context, BreakReceiver::class.java).setAction(ACTION_ENDING).putExtra(EXTRA_ID, value.id),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    fun schedule(value: PlannedBreakEntity) {
        cancel(value)
        val at = value.endMillis - TEN_MINUTES
        if (at <= System.currentTimeMillis()) return
        if (Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms()) alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent(value))
        else alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent(value))
    }

    fun cancel(value: PlannedBreakEntity) = alarms.cancel(intent(value))

    companion object {
        const val ACTION_ENDING = "in.tuwi.yogaphone.PLANNED_BREAK_ENDING"
        const val EXTRA_ID = "planned_break_id"
        const val TEN_MINUTES = 10 * 60_000L
    }
}

class BreakReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != BreakSystem.ACTION_ENDING) return
        val id = intent.getLongExtra(BreakSystem.EXTRA_ID, 0L).takeIf { it != 0L } ?: return
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as YogaApplication
                val value = app.database.plannedBreakDao().get(id) ?: return@launch
                val now = System.currentTimeMillis()
                if (value.endedEarlyAt != null || now !in (value.endMillis - BreakSystem.TEN_MINUTES - 60_000L)..value.endMillis) return@launch
                val manager = context.getSystemService(NotificationManager::class.java)
                manager.createNotificationChannel(NotificationChannel(CHANNEL, "Planned breaks", NotificationManager.IMPORTANCE_LOW))
                if ((Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) ||
                    !manager.areNotificationsEnabled()) return@launch
                val time = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(value.endMillis))
                val text = "${value.name} ends at $time"
                val open = PendingIntent.getActivity(context, 40, Intent(context, MainActivity::class.java).setAction(MainActivity.ACTION_PLAN_BREAK),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                manager.notify("break:$id", NOTIFICATION_ID, NotificationCompat.Builder(context, CHANNEL)
                    .setSmallIcon(R.drawable.ic_notification).setContentTitle("Yoga · Planned break")
                    .setContentText(text).setSilent(true).setPriority(NotificationCompat.PRIORITY_LOW)
                    .setAutoCancel(true).setContentIntent(open).build())
            } finally { pending.finish() }
        }
    }

    private companion object {
        const val CHANNEL = "planned_breaks"
        const val NOTIFICATION_ID = 241
    }
}
