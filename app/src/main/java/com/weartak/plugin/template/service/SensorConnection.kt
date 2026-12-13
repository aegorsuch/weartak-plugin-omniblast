package com.weartak.plugin.template.service

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import java.util.UUID

object SensorConnection {
    enum class State { IDLE, SCANNING, CONNECTING, CONNECTED }

    data class Device(val address: String, val name: String)
    data class Snapshot(
        val message: String,
        val devices: List<Device>,
        val state: State,
    ) {
        val connected: Boolean get() = state == State.CONNECTED
        val active: Boolean get() = state != State.IDLE
    }

    private val main = Handler(Looper.getMainLooper())
    private val notifyUuid = UUID.fromString("0000fe43-d7ad-4746-9072-1635ec5a9b34")
    private val devices = linkedMapOf<String, Device>()
    private val observers = mutableSetOf<(Snapshot) -> Unit>()
    private var message = ""
    private var connected = false
    private var scanner: android.bluetooth.le.BluetoothLeScanner? = null
    private var scanCallback: ScanCallback? = null
    private var gatt: BluetoothGatt? = null
    private var generation = 0
    private var scanTimeout: Runnable? = null
    private var connectTimeout: Runnable? = null

    fun observe(observer: (Snapshot) -> Unit) {
        observers.add(observer)
        observer(snapshot())
    }

    fun removeObserver(observer: (Snapshot) -> Unit) {
        observers.remove(observer)
    }

    fun scan(context: Context) {
        if (!hasPermissions(context)) {
            update("Bluetooth permissions are required")
            return
        }
        val adapter = context.getSystemService(BluetoothManager::class.java)?.adapter
        if (adapter == null) {
            update("Bluetooth LE is unavailable")
            return
        }
        val enabled = try {
            adapter.isEnabled
        } catch (e: SecurityException) {
            Log.w(TAG, "Cannot check Bluetooth state", e)
            update("Bluetooth permissions were revoked")
            return
        }
        if (!enabled) {
            update("Turn on Bluetooth in watch settings")
            return
        }
        stopScan()
        disconnectGatt()
        devices.clear()
        val leScanner = try {
            adapter.bluetoothLeScanner
        } catch (e: SecurityException) {
            Log.w(TAG, "Cannot access Bluetooth scanner", e)
            update("Bluetooth permissions were revoked")
            return
        }
        if (leScanner == null) {
            update("Bluetooth scanner is unavailable")
            return
        }
        val callback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                main.post {
                    if (scanCallback !== this) return@post
                    try {
                        val name = result.scanRecord?.deviceName ?: result.device.name ?: return@post
                        if (!name.startsWith("OBA+", ignoreCase = true)) return@post
                        val device = Device(result.device.address, name)
                        if (devices.put(device.address, device) != device) publish()
                    } catch (e: SecurityException) {
                        Log.w(TAG, "Bluetooth scan permission revoked", e)
                        stopScan()
                        update("Bluetooth permissions were revoked")
                    }
                }
            }

            override fun onScanFailed(errorCode: Int) {
                main.post {
                    if (scanCallback !== this) return@post
                    stopScan()
                    update("Scan failed (code $errorCode)")
                }
            }
        }
        scanner = leScanner
        scanCallback = callback
        try {
            leScanner.startScan(null, ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(), callback)
            update("Scanning for OmniBlast sensors...")
            scanTimeout = Runnable {
                stopScan()
                update(if (devices.isEmpty()) "No OmniBlast sensors found. Scan again." else "Select a sensor")
            }.also { main.postDelayed(it, SCAN_TIMEOUT_MS) }
        } catch (e: SecurityException) {
            Log.w(TAG, "Cannot start Bluetooth scan", e)
            stopScan()
            update("Bluetooth permissions were revoked")
        } catch (e: IllegalStateException) {
            Log.w(TAG, "Cannot start Bluetooth scan", e)
            stopScan()
            update("Bluetooth scanner is unavailable")
        }
    }

    fun connect(context: Context, address: String) {
        if (!hasPermissions(context)) {
            update("Bluetooth permissions are required")
            return
        }
        val selected = devices[address] ?: run {
            update("Sensor no longer available. Scan again.")
            return
        }
        val adapter = context.getSystemService(BluetoothManager::class.java)?.adapter
        if (adapter == null) {
            update("Bluetooth is unavailable or turned off")
            return
        }
        try {
            if (!adapter.isEnabled) {
                update("Bluetooth is unavailable or turned off")
                return
            }
        } catch (e: SecurityException) {
            Log.w(TAG, "Cannot check Bluetooth state", e)
            update("Bluetooth permissions were revoked")
            return
        }
        stopScan()
        disconnectGatt()
        val attempt = ++generation
        val callback = object : BluetoothGattCallback() {
            override fun onConnectionStateChange(connection: BluetoothGatt, status: Int, newState: Int) {
                main.post {
                    if (attempt != generation || gatt !== connection) return@post
                    if (status != BluetoothGatt.GATT_SUCCESS || newState == BluetoothProfile.STATE_DISCONNECTED) {
                        val reason = if (status == BluetoothGatt.GATT_SUCCESS) "Disconnected" else "Connection failed (code $status)"
                        disconnectGatt()
                        update(reason)
                    } else if (newState == BluetoothProfile.STATE_CONNECTED) {
                        try {
                            if (!connection.discoverServices()) {
                                disconnectGatt()
                                update("Could not start service discovery")
                            } else {
                                update("Checking sensor services...")
                            }
                        } catch (e: SecurityException) {
                            Log.w(TAG, "Cannot discover sensor services", e)
                            disconnectGatt()
                            update("Bluetooth permissions were revoked")
                        }
                    }
                }
            }

            override fun onServicesDiscovered(connection: BluetoothGatt, status: Int) {
                main.post {
                    if (attempt != generation || gatt !== connection) return@post
                    if (status != BluetoothGatt.GATT_SUCCESS) {
                        disconnectGatt()
                        update("Service discovery failed (code $status)")
                        return@post
                    }
                    val found = try {
                        connection.services.any { service ->
                            service.characteristics.any { it.uuid == notifyUuid }
                        }
                    } catch (e: SecurityException) {
                        Log.w(TAG, "Cannot inspect sensor services", e)
                        disconnectGatt()
                        update("Bluetooth permissions were revoked")
                        return@post
                    }
                    if (!found) {
                        disconnectGatt()
                        update("Device is missing the observed OmniBlast characteristic")
                        return@post
                    }
                    connectTimeout?.let(main::removeCallbacks)
                    connectTimeout = null
                    connected = true
                    update("Connected to ${selected.name}. Event transfer is not implemented.")
                }
            }
        }
        try {
            gatt = adapter.getRemoteDevice(address).connectGatt(context.applicationContext, false, callback, BluetoothDevice.TRANSPORT_LE)
            if (gatt == null) {
                update("Could not start sensor connection")
                return
            }
            connectTimeout = Runnable {
                if (attempt == generation) {
                    disconnectGatt()
                    update("Connection timed out")
                }
            }.also { main.postDelayed(it, CONNECT_TIMEOUT_MS) }
            update("Connecting to ${selected.name}...")
        } catch (e: SecurityException) {
            Log.w(TAG, "Cannot connect to sensor", e)
            disconnectGatt()
            update("Bluetooth permissions were revoked")
        } catch (e: IllegalArgumentException) {
            Log.w(TAG, "Invalid selected Bluetooth address", e)
            disconnectGatt()
            update("Invalid sensor address. Scan again.")
        }
    }

    fun disconnect() {
        stopScan()
        disconnectGatt()
        update("Disconnected")
    }

    fun stopScanning() {
        if (scanCallback == null) return
        stopScan()
        update(if (devices.isEmpty()) "Scan stopped" else "Select a sensor")
    }

    private fun stopScan() {
        scanTimeout?.let(main::removeCallbacks)
        scanTimeout = null
        val callback = scanCallback
        scanCallback = null
        try {
            if (callback != null) scanner?.stopScan(callback)
        } catch (e: SecurityException) {
            Log.w(TAG, "Cannot stop scan after permission was revoked", e)
        } catch (e: IllegalStateException) {
            Log.w(TAG, "Cannot stop Bluetooth scan", e)
        }
        scanner = null
    }

    fun hasPermissions(context: Context): Boolean = requiredPermissions().all {
        context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED
    }

    fun requiredPermissions(): Array<String> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
    } else {
        arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
    }

    private fun disconnectGatt() {
        generation++
        connectTimeout?.let(main::removeCallbacks)
        connectTimeout = null
        val old = gatt
        gatt = null
        connected = false
        if (old != null) {
            try {
                old.disconnect()
            } catch (e: SecurityException) {
                Log.w(TAG, "Cannot disconnect sensor after permission was revoked", e)
            } finally {
                try {
                    old.close()
                } catch (e: SecurityException) {
                    Log.w(TAG, "Cannot close sensor connection after permission was revoked", e)
                }
            }
        }
    }

    private fun update(value: String) {
        message = value
        publish()
    }

    private fun snapshot() = Snapshot(
        message,
        devices.values.toList(),
        when {
            connected -> State.CONNECTED
            gatt != null -> State.CONNECTING
            scanCallback != null -> State.SCANNING
            else -> State.IDLE
        }
    )

    private fun publish() {
        val value = snapshot()
        observers.toList().forEach { it(value) }
    }

    private const val TAG = "OmniBlastBle"
    private const val SCAN_TIMEOUT_MS = 15_000L
    private const val CONNECT_TIMEOUT_MS = 20_000L
}
