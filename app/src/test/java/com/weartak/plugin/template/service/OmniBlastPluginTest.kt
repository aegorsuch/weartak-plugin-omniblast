package com.weartak.plugin.template.service

import android.content.ComponentName
import android.content.pm.PackageManager
import android.content.pm.PermissionInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.os.Bundle
import com.weartak.plugin.appteamplate.BuildConfig
import com.weartak.plugin.appteamplate.HostTarget
import com.weartak.plugin.appteamplate.MainActivity
import com.weartak.plugin.appteamplate.R
import com.weartak.plugin.template.ui.SensorActivity
import com.weartak.plugin.sdk.lifecycle.PluginLifecycleEvent
import com.weartak.plugin.sdk.lifecycle.PluginLifecycleMachine
import com.weartak.plugin.sdk.model.PluginLifecycleState
import com.weartak.plugin.sdk.model.PluginInitParcel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OmniBlastPluginTest {
    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun applicationIconKeepsArtworkVisibleOnDarkHostBackground() {
        val context = RuntimeEnvironment.getApplication()
        val packageManager = context.packageManager
        val activity = packageManager.getActivityInfo(
            ComponentName(context, SensorActivity::class.java),
            0
        )
        val service = packageManager.getServiceInfo(
            ComponentName(context, WearTakPluginTemplateService::class.java),
            0
        )

        assertEquals(R.drawable.omniblast_icon, context.applicationInfo.icon)
        assertEquals(0, activity.icon)
        assertEquals(0, service.icon)
        for (size in listOf(48, 96)) {
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.BLACK)
            val icon = requireNotNull(context.getDrawable(context.applicationInfo.icon))
            icon.setBounds(0, 0, size, size)
            icon.draw(canvas)

            assertEquals(Color.BLACK, bitmap.getPixel(0, 0))
            assertEquals(Color.WHITE, bitmap.getPixel(size / 2, size / 4))
            val artworkPixels = (size / 3 until size * 2 / 3).sumOf { y ->
                (size / 4 until size * 3 / 4).count { x ->
                    Color.red(bitmap.getPixel(x, y)) < 128
                }
            }
            assertTrue("Logo must remain visible at $size pixels", artworkPixels > size)
            bitmap.recycle()
        }
    }

    @Test
    fun exposesUnconfiguredSensorWithoutTemplateDemoActions() {
        val lifecycle = PluginLifecycleMachine()
        lifecycle.dispatch(PluginLifecycleEvent.BIND_ATTACHED)
        val plugin = TemplatePluginBinder(lifecycle)
        val hostPackage = if (BuildConfig.DEBUG) "com.weartak.wearos.dev" else "com.weartak.wearos"
        plugin.initializePluginV2(
            PluginInitParcel(
                hostPackageName = hostPackage,
                hostUid = 12345,
                pluginIdExpected = BuildConfig.APPLICATION_ID
            ),
            null,
            null
        )
        plugin.startPlugin()

        assertEquals(if (BuildConfig.DEBUG) "OmniBlast Dev" else "OmniBlast", plugin.pluginInfo.displayName)
        assertEquals(BuildConfig.VERSION_NAME, plugin.pluginInfo.versionName)
        assertEquals(BuildConfig.APPLICATION_ID, plugin.pluginInfo.pluginId)
        assertEquals(BuildConfig.APPLICATION_ID, plugin.pluginInfo.packageName)
        assertEquals(hostPackage, HostTarget.hostPackageName)
        assertEquals(12345, TemplatePluginRuntime.currentSnapshot().hostUid)
        assertEquals(PluginLifecycleState.RUNNING, plugin.status.state)
        assertFalse(plugin.capabilities.hostedMainUi)
        assertFalse(plugin.capabilities.hostedSettingsUi)
        assertTrue(plugin.capabilities.externalMainActivity)
        assertEquals(listOf("Bluetooth sensor"), plugin.mainUiSchema.cards.map { it.title })
        assertEquals("Not configured", plugin.mainUiSchema.cards.first().subtitle)
        assertTrue(plugin.settingsSchema.fields.isEmpty())
        assertFalse(plugin.applySettingsWithResult(Bundle(), 0).success)
        plugin.invokeMainUiAction("alert.run", Bundle())
        assertTrue(plugin.mainUiState.isEmpty)
    }

    @Test
    fun variantIdentityAndBindingProtectionMatchManifest() {
        val context = RuntimeEnvironment.getApplication()
        val packageManager = context.packageManager
        val expectedPackage = if (BuildConfig.DEBUG) {
            "com.weartak.plugin.omniblast.dev"
        } else {
            "com.weartak.plugin.omniblast"
        }
        val expectedLabel = if (BuildConfig.DEBUG) "OmniBlast Dev" else "OmniBlast"
        val expectedPermission = if (BuildConfig.DEBUG) {
            "com.weartak.wearos.dev.permission.BIND_PLUGIN"
        } else {
            "com.weartak.plugin.permission.BIND_PLUGIN"
        }
        val activity = packageManager.getActivityInfo(
            ComponentName(context, MainActivity::class.java),
            PackageManager.MATCH_DISABLED_COMPONENTS
        )
        val service = packageManager.getServiceInfo(
            ComponentName(context, WearTakPluginTemplateService::class.java),
            0
        )
        val permissions = packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS
        ).permissions.orEmpty()

        assertEquals(expectedPackage, context.packageName)
        assertEquals(expectedLabel, context.applicationInfo.loadLabel(packageManager).toString())
        assertEquals(expectedLabel, activity.loadLabel(packageManager).toString())
        assertFalse(activity.enabled)
        assertEquals(
            SensorActivity::class.java.name,
            packageManager.getLaunchIntentForPackage(context.packageName)?.component?.className
        )
        assertEquals(expectedPermission, service.permission)
        assertTrue(service.exported)
        assertFalse(permissions.any { it.name == "com.weartak.wearos.dev.permission.BIND_PLUGIN" })
        if (BuildConfig.DEBUG) {
            assertFalse(permissions.any { it.name == "com.weartak.plugin.permission.BIND_PLUGIN" })
        } else {
            assertEquals(
                PermissionInfo.PROTECTION_SIGNATURE,
                permissions.single { it.name == expectedPermission }.protectionLevel
            )
        }
    }
}
