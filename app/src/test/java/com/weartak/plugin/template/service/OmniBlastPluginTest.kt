package com.weartak.plugin.template.service

import android.os.Bundle
import com.weartak.plugin.sdk.lifecycle.PluginLifecycleEvent
import com.weartak.plugin.sdk.lifecycle.PluginLifecycleMachine
import com.weartak.plugin.sdk.model.PluginLifecycleState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OmniBlastPluginTest {
    @Test
    fun exposesUnconfiguredSensorWithoutTemplateDemoActions() {
        val lifecycle = PluginLifecycleMachine()
        lifecycle.dispatch(PluginLifecycleEvent.BIND_ATTACHED)
        val plugin = TemplatePluginBinder(lifecycle)
        plugin.initializePluginV2(null, null, null)
        plugin.startPlugin()

        assertEquals("OmniBlast", plugin.pluginInfo.displayName)
        assertEquals("com.weartak.plugin.omniblast", plugin.pluginInfo.pluginId)
        assertEquals(PluginLifecycleState.RUNNING, plugin.status.state)
        assertTrue(plugin.capabilities.hostedMainUi)
        assertFalse(plugin.capabilities.hostedSettingsUi)
        assertFalse(plugin.capabilities.externalMainActivity)
        assertEquals(listOf("Bluetooth sensor"), plugin.mainUiSchema.cards.map { it.title })
        assertEquals("Not configured", plugin.mainUiSchema.cards.first().subtitle)
        assertTrue(plugin.settingsSchema.fields.isEmpty())
        assertFalse(plugin.applySettingsWithResult(Bundle(), 0).success)
        plugin.invokeMainUiAction("alert.run", Bundle())
        assertTrue(plugin.mainUiState.isEmpty)
    }
}
