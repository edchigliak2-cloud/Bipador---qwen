package com.seunome.bipador

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat

class MainActivity : AppCompatActivity() {

    private lateinit var tvInterval: TextView
    private lateinit var tvUnit: TextView
    private lateinit var seekBar: SeekBar
    private lateinit var btnStartStop: Button
    private lateinit var btnStopAll: Button

    private var intervalMinutes: Int = 30
    private var isRunning = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvInterval = findViewById(R.id.tvInterval)
        tvUnit = findViewById(R.id.tvUnit)
        seekBar = findViewById(R.id.seekBar)
        btnStartStop = findViewById(R.id.btnStartStop)
        btnStopAll = findViewById(R.id.btnStopAll)

        seekBar.max = 179
        seekBar.progress = 29
        updateLabel()

        seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                intervalMinutes = progress + 1
                updateLabel()
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })

        btnStartStop.setOnClickListener {
            if (isRunning) {
                stopBeepService()
            } else {
                requestNotificationPermission()
                startBeepService()
            }
        }

        btnStopAll.setOnClickListener {
            stopBeepService()
        }

        updateButtonState()
    }

    override fun onResume() {
        super.onResume()
        isRunning = BeepService.isRunning
        updateButtonState()
    }

    private fun updateLabel() {
        if (intervalMinutes < 60) {
            tvInterval.text = "$intervalMinutes"
            tvUnit.text = "minuto(s)"
        } else {
            val h = intervalMinutes / 60
            val m = intervalMinutes % 60
            tvInterval.text = if (m == 0) "$h" else "$h:${m.toString().padStart(2, '0')}"
            tvUnit.text = if (m == 0) "hora(s)" else "hora(s) e minuto(s)"
        }
    }

    private fun updateButtonState() {
        btnStartStop.text = if (isRunning) "⏹  Parar" else "▶  Iniciar"
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ActivityCompat.checkSelfPermission(
                    this, Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    1001
                )
            }
        }
    }

    private fun startBeepService() {
        val intent = Intent(this, BeepService::class.java).apply {
            action = BeepService.ACTION_START
            putExtra(BeepService.EXTRA_INTERVAL_MINUTES, intervalMinutes)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
        isRunning = true
        updateButtonState()
    }

    private fun stopBeepService() {
        val intent = Intent(this, BeepService::class.java).apply {
            action = BeepService.ACTION_STOP
        }
        startService(intent)
        isRunning = false
        updateButtonState()
    }
}
