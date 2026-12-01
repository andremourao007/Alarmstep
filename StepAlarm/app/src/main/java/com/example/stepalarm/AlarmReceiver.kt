package com.example.stepalarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (!Prefs.enabled(context)) return
        context.startForegroundService(Intent(context, AlarmService::class.java))
        // Reagenda para o dia seguinte (despertador diário).
        Scheduler.schedule(context, System.currentTimeMillis() + 60_000)
    }
}
