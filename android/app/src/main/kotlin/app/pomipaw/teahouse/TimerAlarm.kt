package app.pomipaw.teahouse

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build

class TimerAlarm : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (!allowed(context)) return
        val studio = runCatching { StudioDisk(context).read() }.getOrNull() ?: return
        val run = studio.run ?: return
        val deadline = run.deadline ?: return
        if (!studio.alerts || run.id != intent.getStringExtra("session")
            || deadline > System.currentTimeMillis()) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(channel, "Timer completion", NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE)
        val title = if (run.mode == SessionMode.Focus) "Your tea is ready!" else "Break complete"
        manager.notify(7, Notification.Builder(context, channel).setContentTitle(title)
            .setContentText("Pomi is waiting in the teahouse.").setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentIntent(open).setAutoCancel(true).build())
    }

    companion object {
        private const val channel = "pomipaw_timer"
        fun allowed(context: Context): Boolean = (Build.VERSION.SDK_INT < 33 ||
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) &&
            context.getSystemService(NotificationManager::class.java).areNotificationsEnabled()

        fun schedule(context: Context, studio: Studio) {
            val alarm = context.getSystemService(AlarmManager::class.java)
            val intent = Intent(context, TimerAlarm::class.java).putExtra("session", studio.run?.id)
            val pending = PendingIntent.getBroadcast(context, 7, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            alarm.cancel(pending)
            val deadline = studio.run?.deadline ?: return
            if (studio.alerts && allowed(context) && deadline > System.currentTimeMillis()) {
                alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, deadline, pending)
            }
        }
    }
}
