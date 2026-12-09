package com.weartak.plugin.template.service

import android.content.ComponentName
import android.content.pm.PackageManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DebugManifestTest {
    @Test
    fun serviceUsesHostOwnedDevPermission() {
        val context = RuntimeEnvironment.getApplication()
        val packageManager = context.packageManager
        val service = packageManager.getServiceInfo(
            ComponentName(context, WearTakPluginTemplateService::class.java),
            0
        )
        val declared = packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS
        ).permissions.orEmpty().map { it.name }

        assertEquals("com.weartak.wearos.dev.permission.BIND_PLUGIN", service.permission)
        assertFalse(declared.contains("com.weartak.wearos.dev.permission.BIND_PLUGIN"))
        assertFalse(declared.contains("com.weartak.plugin.permission.BIND_PLUGIN"))
    }
}
