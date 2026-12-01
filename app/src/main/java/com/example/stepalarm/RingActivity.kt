package com.example.stepalarm

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView

class RingActivity : Activity() {
    private lateinit var info: TextView
    private lateinit var bar: ProgressBar
    private lateinit var fallback: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val pad = (24 * resources.displayMetrics.density).toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#111827"))
            setPadding(pad, pad, pad, pad)
        }
        root.addView(TextView(this).apply {
            text = "⏰ Acorde!"
            textSize = 36f; setTextColor(Color.WHITE); gravity = Gravity.CENTER
        })
        info = TextView(this).apply {
            textSize = 24f; setTextColor(Color.WHITE); gravity = Gravity.CENTER
            setPadding(0, pad, 0, pad)
        }
        root.addView(info)
        bar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal)
        root.addView(bar, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        fallback = Button(this).apply {
            text = "Sem sensor de passos: desligar"
            visibility = View.GONE
            setOnClickListener {
                startService(Intent(this@RingActivity, AlarmService::class.java).setAction(AlarmService.ACTION_STOP))
            }
        }
        root.addView(fallback)
        setContentView(root)
    }

    override fun onResume() {
        super.onResume()
        AlarmService.onChange = { runOnUiThread { refresh() } }
        refresh()
    }

    override fun onPause() {
        AlarmService.onChange = null
        super.onPause()
    }

    private fun refresh() {
        if (!AlarmService.ringing) { finish(); return }
        val t = AlarmService.target.coerceAtLeast(1)
        val s = AlarmService.steps.coerceIn(0, t)
        info.text = "Caminhe para desligar\n\n$s / $t passos"
        bar.max = t
        bar.progress = s
        fallback.visibility = if (AlarmService.sensorMissing) View.VISIBLE else View.GONE
    }

    @Deprecated("Bloqueado de propósito: só desliga andando.")
    override fun onBackPressed() { /* ignora */ }
}
