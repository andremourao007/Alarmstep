package com.example.stepalarm

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.TimePicker
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var picker: TimePicker
    private lateinit var stepsInput: EditText
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pad = (20 * resources.displayMetrics.density).toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
        }
        root.addView(TextView(this).apply { text = "Despertador de Passos"; textSize = 26f })

        picker = TimePicker(this).apply {
            setIs24HourView(true)
            hour = Prefs.hour(this@MainActivity)
            minute = Prefs.minute(this@MainActivity)
        }
        root.addView(picker)

        root.addView(TextView(this).apply { text = "Passos necessários para desligar:" })
        stepsInput = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            setText(Prefs.steps(this@MainActivity).toString())
        }
        root.addView(stepsInput)

        root.addView(Button(this).apply {
            text = "Ativar alarme"
            setOnClickListener { activate() }
        })
        root.addView(Button(this).apply {
            text = "Cancelar alarme"
            setOnClickListener {
                Prefs.setEnabled(this@MainActivity, false)
                Scheduler.cancel(this@MainActivity)
                refresh()
            }
        })
        root.addView(Button(this).apply {
            text = "Testar agora"
            setOnClickListener {
                val n = readSteps() ?: return@setOnClickListener
                if (!hasPermissions()) { requestPermissionsNow(); return@setOnClickListener }
                Prefs.save(this@MainActivity, picker.hour, picker.minute, n, Prefs.enabled(this@MainActivity))
                startForegroundService(Intent(this@MainActivity, AlarmService::class.java))
                startActivity(Intent(this@MainActivity, RingActivity::class.java))
            }
        })
        status = TextView(this).apply { textSize = 16f; setPadding(0, pad, 0, 0) }
        root.addView(status)

        setContentView(ScrollView(this).apply { addView(root) })
        refresh()
    }

    private fun readSteps(): Int? {
        val n = stepsInput.text.toString().toIntOrNull()
        if (n == null || n < 1) {
            Toast.makeText(this, "Informe um número de passos maior que 0", Toast.LENGTH_SHORT).show()
            return null
        }
        return n
    }

    private fun activate() {
        val n = readSteps() ?: return
        if (!hasPermissions()) { requestPermissionsNow(); return }
        Prefs.save(this, picker.hour, picker.minute, n, true)
        Scheduler.schedule(this)
        refresh()
    }

    private fun neededPermissions(): List<String> {
        val l = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= 29) l += Manifest.permission.ACTIVITY_RECOGNITION
        if (Build.VERSION.SDK_INT >= 33) l += Manifest.permission.POST_NOTIFICATIONS
        return l
    }

    private fun hasPermissions() = neededPermissions().all {
        checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED
    }

    private fun requestPermissionsNow() {
        requestPermissions(neededPermissions().toTypedArray(), 1)
    }

    override fun onRequestPermissionsResult(code: Int, perms: Array<out String>, results: IntArray) {
        super.onRequestPermissionsResult(code, perms, results)
        val msg = if (hasPermissions()) "Permissões concedidas. Toque novamente."
        else "Sem as permissões de atividade física e notificações o alarme não funciona corretamente."
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
    }

    private fun refresh() {
        status.text = if (Prefs.enabled(this))
            "Alarme ativo às %02d:%02d — %d passos".format(Prefs.hour(this), Prefs.minute(this), Prefs.steps(this))
        else "Nenhum alarme ativo"
    }
}
