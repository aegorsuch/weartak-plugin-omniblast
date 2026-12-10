package com.weartak.plugin.template.ui

import android.app.Activity
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.weartak.plugin.appteamplate.R
import com.weartak.plugin.template.service.SensorConnection

class SensorActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var devices: LinearLayout
    private lateinit var disconnect: Button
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
        })
        status = TextView(this).apply {
            gravity = Gravity.CENTER
            setPadding(0, padding / 2, 0, padding / 2)
        }
        content.addView(status)
        content.addView(Button(this).apply {
            text = getString(R.string.sensor_scan)
            setOnClickListener {
                if (SensorConnection.hasPermissions(this@SensorActivity)) {
                    SensorConnection.scan(this@SensorActivity)
                } else {
                    requestPermissions(SensorConnection.requiredPermissions(), REQUEST_BLUETOOTH)
                }
            }
        })
        devices = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(devices)
        disconnect = Button(this).apply {
            text = getString(R.string.sensor_disconnect)
            setOnClickListener { SensorConnection.disconnect() }
        }
        content.addView(disconnect)
        setContentView(ScrollView(this).apply { addView(content) })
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
        }
    }

    private fun render(snapshot: SensorConnection.Snapshot) {
        status.text = snapshot.message
        disconnect.isEnabled = snapshot.active
        devices.removeAllViews()
        snapshot.devices.forEach { device ->
            devices.addView(Button(this).apply {
                text = getString(R.string.sensor_device, device.name, device.address)
                setOnClickListener { SensorConnection.connect(this@SensorActivity, device.address) }
            })
        }
    }

    companion object {
        private const val REQUEST_BLUETOOTH = 1
    }
}
