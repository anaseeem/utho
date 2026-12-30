package com.nasu.utho

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar

object Reminders {
    fun schedule(ctx: Context, enabled: Boolean, morning: String, evening: String) {
        val p = ctx.getSharedPreferences("utho_native", Context.MODE_PRIVATE)
        p.edit().putBoolean("reminders", enabled).putString("remind1", morning).putString("remind2", evening).apply()
        scheduleOne(ctx, 1, morning, "Utho, Nasu. Two minutes in bed counts.", enabled)
        scheduleOne(ctx, 2, evening, "Rescue time. A tiny session beats a zero day.", enabled)
    }

    fun reschedule(ctx: Context) {
        val p = ctx.getSharedPreferences("utho_native", Context.MODE_PRIVATE)
        schedule(
            ctx, p.getBoolean("reminders", false),
            p.getString("remind1", "09:00") ?: "09:00",
            p.getString("remind2", "19:00") ?: "19:00"
        )
    }

    private fun scheduleOne(ctx: Context, code: Int, hhmm: String, text: String, enabled: Boolean) {
        val intent = Intent(ctx, ReminderReceiver::class.java).putExtra("text", text).putExtra("code", code)
        val pi = PendingIntent.getBroadcast(
            ctx, code, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (!enabled) { am.cancel(pi); return }
        val parts = hhmm.split(":")
        val c = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, parts.getOrNull(0)?.toIntOrNull() ?: 9)
            set(Calendar.MINUTE, parts.getOrNull(1)?.toIntOrNull() ?: 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
        }
        am.setInexactRepeating(AlarmManager.RTC_WAKEUP, c.timeInMillis, AlarmManager.INTERVAL_DAY, pi)
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val text = intent.getStringExtra("text") ?: "Two minutes counts."
        val code = intent.getIntExtra("code", 1)
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(
                NotificationChannel("utho", "Daily nudges", NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
        val open = Intent(ctx, MainActivity::class.java)
            .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val pi = PendingIntent.getActivity(
            ctx, code, open,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(ctx, "utho") else Notification.Builder(ctx)
        nm.notify(
            code, builder.setSmallIcon(R.drawable.ic_launcher)
                .setContentTitle("Utho.").setContentText(text)
                .setContentIntent(pi).setAutoCancel(true).build()
        )
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) Reminders.reschedule(ctx)
    }
}
