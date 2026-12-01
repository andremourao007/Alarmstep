package com.example.stepalarm

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator

class AlarmService : Service(), SensorEventListener {

    companion object {
        const val ACTION_STOP = "com.example.stepalarm.STOP"
        private const val CHANNEL = "alarm_channel"
        private const val NOTIF_ID = 42

        @Volatile var ringing = false
        @Volatile var steps = 0
        @Volatile var target = 0
        @Volatile var sensorMissing = false
        @Volatile var onChange: (() -> Unit)? = null
    }

    private var player: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var sensorManager: SensorManager? = null
    private var baseline = -1f

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) { dismiss(); return START_NOT_STICKY }
        if (ringing) return START_NOT_STICKY

        target = Prefs.steps(this)
        steps = 0
        baseline = -1f
        ringing = true

        createChannel()
        val n = buildNotification()
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else startForeground(NOTIF_ID, n)

        startSound()
        startVibration()
        startStepSensor()
        onChange?.invoke()
        return START_NOT_STICKY
    }

    private fun createChannel() {
        val ch = NotificationChannel(CHANNEL, "Despertador", NotificationManager.IMPORTANCE_HIGH)
        ch.setSound(null, null)
        ch.enableVibration(false)
        getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
    }

    private fun buildNotification(): Notification {
        val open = PendingIntent.getActivity(
            this, 3,
            Intent(this, RingActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return Notification.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Despertador")
            .setContentText("Caminhe $target passos para desligar ($steps/$target)")
            .setCategory(Notification.CATEGORY_ALARM)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(open)
            .setFullScreenIntent(open, true)
            .build()
    }

    private fun startSound() {
        try {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(this@AlarmService, uri)
                isLooping = true
                prepare()
                start()
            }
        } catch (_: Exception) { }
    }

    private fun startVibration() {
        vibrator = getSystemService(Vibrator::class.java)
        vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 600, 400), 0))
    }

    private fun startStepSensor() {
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR)
        val permOk = Build.VERSION.SDK_INT < 29 ||
            checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED
        sensorMissing = sensor == null || !permOk
        if (sensor != null && permOk) {
            sensorManager?.registerListener(this, sensor, SensorManager.SENSOR_DELAY_UI)
        }
    }

    override fun onSensorChanged(e: SensorEvent) {
        if (!ringing) return
        if (e.sensor.type == Sensor.TYPE_STEP_COUNTER) {
            if (baseline < 0) baseline = e.values[0]
            steps = (e.values[0] - baseline).toInt()
        } else {
            steps += 1
        }
        getSystemService(NotificationManager::class.java).notify(NOTIF_ID, buildNotification())
        onChange?.invoke()
        if (steps >= target) dismiss()
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    private fun dismiss() {
        ringing = false
        sensorManager?.unregisterListener(this)
        try { player?.stop() } catch (_: Exception) { }
        player?.release(); player = null
        vibrator?.cancel()
        onChange?.invoke()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        if (ringing) dismiss()
        super.onDestroy()
    }
}
