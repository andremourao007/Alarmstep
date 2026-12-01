package com.example.stepalarm

import android.content.Context

object Prefs {
    private fun p(c: Context) = c.getSharedPreferences("alarm", Context.MODE_PRIVATE)

    fun save(c: Context, hour: Int, minute: Int, steps: Int, enabled: Boolean) {
        p(c).edit().putInt("h", hour).putInt("m", minute).putInt("s", steps)
            .putBoolean("e", enabled).apply()
    }
    fun hour(c: Context) = p(c).getInt("h", 7)
    fun minute(c: Context) = p(c).getInt("m", 0)
    fun steps(c: Context) = p(c).getInt("s", 50)
    fun enabled(c: Context) = p(c).getBoolean("e", false)
    fun setEnabled(c: Context, v: Boolean) = p(c).edit().putBoolean("e", v).apply()
}
