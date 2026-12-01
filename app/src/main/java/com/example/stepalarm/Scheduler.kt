package com.example.stepalarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.util.Calendar

object Scheduler {
    /** Agenda o próximo disparo diário. `after` evita reagendar para o mesmo minuto. */
    fun schedule(c: Context, after: Long = System.currentTimeMillis()) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, Prefs.hour(c))
            set(Calendar.MINUTE, Prefs.minute(c))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            while (timeInMillis <= after) add(Calendar.DAY_OF_YEAR, 1)
        }
        val am = c.getSystemService(AlarmManager::class.java)
        val fire = PendingIntent.getBroadcast(
            c, 1, Intent(c, AlarmReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val show = PendingIntent.getActivity(
            c, 2, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        // setAlarmClock: preciso, atravessa o modo Doze e não exige permissão extra.
        am.setAlarmClock(AlarmManager.AlarmClockInfo(cal.timeInMillis, show), fire)
    }

    fun cancel(c: Context) {
        val am = c.getSystemService(AlarmManager::class.java)
        val fire = PendingIntent.getBroadcast(
            c, 1, Intent(c, AlarmReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        am.cancel(fire)
    }
}
