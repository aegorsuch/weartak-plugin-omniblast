package com.weartak.plugin.template.ui

import android.app.Activity
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.weartak.plugin.appteamplate.R
import com.weartak.plugin.template.service.SensorConnection

class SensorActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var devices: LinearLayout
    private lateinit var action: Button
    private var connectionState = SensorConnection.State.IDLE
    private val observer: (SensorConnection.Snapshot) -> Unit = { render(it) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val padding = (24 * resources.displayMetrics.density).toInt()
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(padding, padding, padding, padding)
        }
        content.addView(TextView(this).apply {
            text = getString(R.string.app_name)
            textSize = 20f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
        })
        status = TextView(this).apply {
            id = android.R.id.message
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setPadding(0, padding / 2, 0, padding / 2)
        }
        content.addView(status)
        action = Button(this).apply {
            id = android.R.id.button1
            backgroundTintList = getColorStateList(R.color.sensor_button_tint)
            setTextColor(getColorStateList(R.color.sensor_button_text))
            setOnClickListener {
                when (connectionState) {
                    SensorConnection.State.SCANNING -> SensorConnection.stopScanning()
                    SensorConnection.State.CONNECTING, SensorConnection.State.CONNECTED -> SensorConnection.disconnect()
                    SensorConnection.State.IDLE -> {
                        if (SensorConnection.hasPermissions(this@SensorActivity)) {
                            SensorConnection.scan(this@SensorActivity)
                        } else {
                            requestPermissions(SensorConnection.requiredPermissions(), REQUEST_BLUETOOTH)
                        }
                    }
                }
            }
        }
        content.addView(action)
        devices = LinearLayout(this).apply {
            id = android.R.id.list
            orientation = LinearLayout.VERTICAL
        }
        content.addView(devices)
        setContentView(ScrollView(this).apply {
            setBackgroundColor(Color.BLACK)
            addView(content)
        })
    }

    override fun onStart() {
        super.onStart()
        SensorConnection.observe(observer)
    }

    override fun onStop() {
        SensorConnection.removeObserver(observer)
        super.onStop()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != REQUEST_BLUETOOTH) return
        if (grantResults.isNotEmpty() && grantResults.all { it == PackageManager.PERMISSION_GRANTED } &&
            SensorConnection.hasPermissions(this)
        ) {
            SensorConnection.scan(this)
        } else {
            status.text = getString(R.string.sensor_permission_denied)
            status.visibility = View.VISIBLE
        }
    }

    private fun render(snapshot: SensorConnection.Snapshot) {
        status.text = snapshot.message
        status.visibility = if (snapshot.message.isEmpty()) View.GONE else View.VISIBLE
        connectionState = snapshot.state
        action.setText(
            when (snapshot.state) {
                SensorConnection.State.IDLE -> R.string.sensor_scan
                SensorConnection.State.SCANNING -> R.string.sensor_stop_scan
                SensorConnection.State.CONNECTING -> R.string.sensor_cancel_connection
                SensorConnection.State.CONNECTED -> R.string.sensor_disconnect
            }
        )
        devices.removeAllViews()
        if (snapshot.state == SensorConnection.State.IDLE || snapshot.state == SensorConnection.State.SCANNING) {
            snapshot.devices.forEach { device ->
                devices.addView(Button(this).apply {
                    text = getString(R.string.sensor_device, device.name, device.address)
                    setOnClickListener { SensorConnection.connect(this@SensorActivity, device.address) }
                })
            }
        }
    }

    companion object {
        private const val REQUEST_BLUETOOTH = 1
    }
}
