package com.weartak.plugin.template.service

import android.Manifest
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattService
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanResult
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Looper
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.weartak.plugin.template.ui.SensorActivity
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SensorConnectionTest {
    private val context = RuntimeEnvironment.getApplication()
    private val adapter = context.getSystemService(BluetoothManager::class.java).adapter
    private lateinit var snapshot: SensorConnection.Snapshot
    private val observer: (SensorConnection.Snapshot) -> Unit = { snapshot = it }

    @Before
    fun setUp() {
        shadowOf(context).grantPermissions(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
        shadowOf(adapter).setEnabled(true)
        SensorConnection.disconnect()
        SensorConnection.observe(observer)
    }

    @After
    fun tearDown() {
        SensorConnection.disconnect()
        SensorConnection.removeObserver(observer)
    }

    @Test
    fun scanFiltersDevicesAndConnectsOnlyAfterCharacteristicVerification() {
        SensorConnection.scan(context)
        val callback = shadowOf(adapter.bluetoothLeScanner).scanCallbacks.single()
        val other = adapter.getRemoteDevice("01:02:03:04:05:06")
        val sensor = adapter.getRemoteDevice("01:02:03:04:05:07")
        shadowOf(other).setName("Headphones")
        shadowOf(sensor).setName("OBA+Test")
        callback.onScanResult(0, ScanResult(other, null, -40, 0))
        callback.onScanResult(0, ScanResult(sensor, null, -40, 0))
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(listOf("OBA+Test"), snapshot.devices.map { it.name })

        SensorConnection.connect(context, sensor.address)
        assertFalse(snapshot.connected)
        val connection = shadowOf(sensor).bluetoothGatts.single()
        val gattShadow = shadowOf(connection)
        val service = BluetoothGattService(UUID.randomUUID(), BluetoothGattService.SERVICE_TYPE_PRIMARY)
        service.addCharacteristic(
            BluetoothGattCharacteristic(
                UUID.fromString("0000fe43-d7ad-4746-9072-1635ec5a9b34"),
                BluetoothGattCharacteristic.PROPERTY_NOTIFY,
                0
            )
        )
        gattShadow.addDiscoverableService(service)
        gattShadow.gattCallback.onConnectionStateChange(connection, BluetoothGatt.GATT_SUCCESS, BluetoothProfile.STATE_CONNECTED)
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue(snapshot.connected)
        assertTrue(snapshot.message.contains("Event transfer is not implemented"))
        SensorConnection.disconnect()
        assertFalse(snapshot.connected)
        assertTrue(gattShadow.isClosed)
    }

    @Test
    fun missingCharacteristicClosesConnectionAndIgnoresLateCallbacks() {
        SensorConnection.scan(context)
        val callback = shadowOf(adapter.bluetoothLeScanner).scanCallbacks.single()
        val sensor = adapter.getRemoteDevice("01:02:03:04:05:08")
        shadowOf(sensor).setName("OBA+Unknown")
        callback.onScanResult(0, ScanResult(sensor, null, -40, 0))
        shadowOf(Looper.getMainLooper()).idle()
        SensorConnection.connect(context, sensor.address)
        val connection = shadowOf(sensor).bluetoothGatts.single()
        val gattShadow = shadowOf(connection)
        gattShadow.addDiscoverableService(
            BluetoothGattService(UUID.randomUUID(), BluetoothGattService.SERVICE_TYPE_PRIMARY)
        )
        gattShadow.gattCallback.onConnectionStateChange(connection, BluetoothGatt.GATT_SUCCESS, BluetoothProfile.STATE_CONNECTED)
        shadowOf(Looper.getMainLooper()).idle()
        assertFalse(snapshot.connected)
        assertTrue(gattShadow.isClosed)
        assertEquals("Device is missing the observed OmniBlast characteristic", snapshot.message)
        gattShadow.gattCallback.onServicesDiscovered(connection, BluetoothGatt.GATT_SUCCESS)
        shadowOf(Looper.getMainLooper()).idle()
        assertFalse(snapshot.connected)
    }

    @Test
    fun permissionDenialPreventsScanning() {
        shadowOf(context).denyPermissions(Manifest.permission.BLUETOOTH_SCAN)
        SensorConnection.scan(context)
        assertEquals("Bluetooth permissions are required", snapshot.message)
        assertFalse(snapshot.active)
    }

    @Test
    fun emptyScanTimesOutAndStopsScanner() {
        SensorConnection.scan(context)
        assertTrue(snapshot.active)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(16))
        assertEquals("No OmniBlast sensors found. Scan again.", snapshot.message)
        assertFalse(snapshot.active)
        assertTrue(shadowOf(adapter.bluetoothLeScanner).scanCallbacks.isEmpty())
    }

    @Test
    fun connectionTimeoutClosesGattAndIgnoresLateCallbacks() {
        SensorConnection.scan(context)
        val callback = shadowOf(adapter.bluetoothLeScanner).scanCallbacks.single()
        val sensor = adapter.getRemoteDevice("01:02:03:04:05:10")
        shadowOf(sensor).setName("OBA+Slow")
        callback.onScanResult(0, ScanResult(sensor, null, -40, 0))
        shadowOf(Looper.getMainLooper()).idle()
        SensorConnection.connect(context, sensor.address)
        val connection = shadowOf(sensor).bluetoothGatts.single()
        val gattShadow = shadowOf(connection)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(21))
        assertEquals("Connection timed out", snapshot.message)
        assertTrue(gattShadow.isClosed)
        gattShadow.gattCallback.onConnectionStateChange(connection, BluetoothGatt.GATT_SUCCESS, BluetoothProfile.STATE_CONNECTED)
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals("Connection timed out", snapshot.message)
        assertFalse(snapshot.connected)
    }

    @Test
    @Config(sdk = [30])
    fun android30RequiresLocationPermissionForScan() {
        shadowOf(context).denyPermissions(Manifest.permission.ACCESS_FINE_LOCATION)
        SensorConnection.scan(context)
        assertEquals("Bluetooth permissions are required", snapshot.message)
        assertFalse(snapshot.active)
    }

    @Test
    fun rejectsUnscannedAddress() {
        SensorConnection.connect(context, "01:02:03:04:05:09")
        assertEquals("Sensor no longer available. Scan again.", snapshot.message)
        assertFalse(snapshot.connected)
    }

    @Test
    fun singleActionHandlesScanningFailureAndDisconnect() {
        val controller = Robolectric.buildActivity(SensorActivity::class.java).setup()
        try {
            val activity = controller.get()
            val action = activity.findViewById<Button>(android.R.id.button1)
            val devices = activity.findViewById<LinearLayout>(android.R.id.list)
            val status = activity.findViewById<TextView>(android.R.id.message)
            val background = activity.findViewById<View>(android.R.id.content)
                .let { (it as android.view.ViewGroup).getChildAt(0).background as ColorDrawable }
            assertEquals(Color.BLACK, background.color)
            assertEquals(Color.rgb(174, 203, 250), action.backgroundTintList?.defaultColor)
            assertEquals("Scan", action.text)
            assertTrue(action.isEnabled)
            action.performClick()
            assertEquals("Stop scanning", action.text)
            assertTrue(action.isEnabled)
            assertEquals(View.VISIBLE, status.visibility)
            action.performClick()
            assertEquals("Scan", action.text)
            assertEquals("Scan stopped", status.text)
            assertTrue(shadowOf(adapter.bluetoothLeScanner).scanCallbacks.isEmpty())
            action.performClick()

            val callback = shadowOf(adapter.bluetoothLeScanner).scanCallbacks.single()
            val sensor = adapter.getRemoteDevice("01:02:03:04:05:11")
            shadowOf(sensor).setName("OBA+Test")
            callback.onScanResult(0, ScanResult(sensor, null, -40, 0))
            shadowOf(Looper.getMainLooper()).idle()
            assertEquals(1, devices.childCount)
            (devices.getChildAt(0) as Button).performClick()
            assertEquals("Cancel connection", action.text)
            assertTrue(action.isEnabled)
            assertEquals(0, devices.childCount)
            val cancelled = shadowOf(sensor).bluetoothGatts.last()
            action.performClick()
            assertTrue(shadowOf(cancelled).isClosed)
            assertEquals("Scan", action.text)
            (devices.getChildAt(0) as Button).performClick()
            val failed = shadowOf(sensor).bluetoothGatts.last()
            shadowOf(failed).gattCallback.onConnectionStateChange(failed, 133, BluetoothProfile.STATE_DISCONNECTED)
            shadowOf(Looper.getMainLooper()).idle()
            assertEquals("Connection failed (code 133)", snapshot.message)
            assertEquals("Scan", action.text)
            assertTrue(action.isEnabled)
            assertEquals(View.VISIBLE, status.visibility)

            (devices.getChildAt(0) as Button).performClick()
            val connection = shadowOf(sensor).bluetoothGatts.last()
            val service = BluetoothGattService(UUID.randomUUID(), BluetoothGattService.SERVICE_TYPE_PRIMARY)
            service.addCharacteristic(
                BluetoothGattCharacteristic(
                    UUID.fromString("0000fe43-d7ad-4746-9072-1635ec5a9b34"),
                    BluetoothGattCharacteristic.PROPERTY_NOTIFY,
                    0
                )
            )
            shadowOf(connection).addDiscoverableService(service)
            shadowOf(connection).gattCallback.onConnectionStateChange(
                connection, BluetoothGatt.GATT_SUCCESS, BluetoothProfile.STATE_CONNECTED
            )
            shadowOf(Looper.getMainLooper()).idle()
            assertEquals("Disconnect", action.text)
            assertTrue(action.isEnabled)
            action.performClick()
            assertTrue(shadowOf(connection).isClosed)
            assertEquals("Scan", action.text)
        } finally {
            controller.pause().stop().destroy()
        }
    }
}
