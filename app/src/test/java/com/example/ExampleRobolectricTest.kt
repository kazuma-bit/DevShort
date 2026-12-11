package com.example

import android.Manifest
import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.provider.Settings
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowToast

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

    private lateinit var app: Application

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        Settings.Global.putInt(app.contentResolver, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0)
        @Suppress("DEPRECATION")
        Settings.Secure.putInt(app.contentResolver, Settings.Secure.DEVELOPMENT_SETTINGS_ENABLED, 0)
        Settings.Global.putInt(app.contentResolver, Settings.Global.ADB_ENABLED, 0)
        ShadowToast.reset()
    }

    @Test
    fun `dev settings manager toggles both global and secure flags`() {
        assertFalse(DevSettingsManager.isDevSettingsEnabled(app))

        assertTrue(DevSettingsManager.setDevSettingsEnabled(app, true))
        assertTrue(DevSettingsManager.isDevSettingsEnabled(app))
        @Suppress("DEPRECATION")
        assertEquals(
            1,
            Settings.Secure.getInt(app.contentResolver, Settings.Secure.DEVELOPMENT_SETTINGS_ENABLED, 0)
        )

        assertTrue(DevSettingsManager.setDevSettingsEnabled(app, false))
        assertFalse(DevSettingsManager.isDevSettingsEnabled(app))
        @Suppress("DEPRECATION")
        assertEquals(
            0,
            Settings.Secure.getInt(app.contentResolver, Settings.Secure.DEVELOPMENT_SETTINGS_ENABLED, 1)
        )
    }

    @Test
    fun `usb debugging manager reads and writes adb flag`() {
        assertFalse(DevSettingsManager.isUsbDebuggingEnabled(app))
        assertTrue(DevSettingsManager.setUsbDebuggingEnabled(app, true))
        assertTrue(DevSettingsManager.isUsbDebuggingEnabled(app))
        assertTrue(DevSettingsManager.setUsbDebuggingEnabled(app, false))
        assertFalse(DevSettingsManager.isUsbDebuggingEnabled(app))
    }

    @Test
    fun `permission check reflects WRITE_SECURE_SETTINGS grant`() {
        assertFalse(DevSettingsManager.canWriteSecureSettings(app))
        shadowOf(app).grantPermissions(Manifest.permission.WRITE_SECURE_SETTINGS)
        assertTrue(DevSettingsManager.canWriteSecureSettings(app))
    }

    @Test
    fun `widget toggle receiver is non-exported and exported provider ignores toggle broadcast`() {
        val toggleInfo = app.packageManager.getReceiverInfo(
            ComponentName(app, WidgetToggleReceiver::class.java),
            0
        )
        assertFalse("WidgetToggleReceiver must not be exported", toggleInfo.exported)

        shadowOf(app).grantPermissions(Manifest.permission.WRITE_SECURE_SETTINGS)
        val provider = DevToggleWidgetProvider()
        provider.onReceive(app, Intent(WidgetToggleReceiver.ACTION_TOGGLE))

        assertFalse(
            "Exported AppWidgetProvider must ignore spoofed toggle broadcasts",
            DevSettingsManager.isDevSettingsEnabled(app)
        )
    }

    @Test
    fun `widget toggle receiver toggles setting only when permission is granted`() {
        val receiver = WidgetToggleReceiver()
        val toggleIntent = Intent(WidgetToggleReceiver.ACTION_TOGGLE)

        receiver.onReceive(app, toggleIntent)
        assertFalse(DevSettingsManager.isDevSettingsEnabled(app))
        assertEquals(app.getString(R.string.msg_widget_needs_adb), ShadowToast.getTextOfLatestToast())

        shadowOf(app).grantPermissions(Manifest.permission.WRITE_SECURE_SETTINGS)
        receiver.onReceive(app, toggleIntent)
        assertTrue(DevSettingsManager.isDevSettingsEnabled(app))
        assertEquals(app.getString(R.string.msg_widget_dev_on), ShadowToast.getTextOfLatestToast())

        receiver.onReceive(app, toggleIntent)
        assertFalse(DevSettingsManager.isDevSettingsEnabled(app))
        assertEquals(app.getString(R.string.msg_widget_dev_off), ShadowToast.getTextOfLatestToast())
    }

    @Test
    fun `widget click launches settings activity directly when permission is missing`() {
        val appWidgetManager = AppWidgetManager.getInstance(app)
        val shadowWidgetManager = shadowOf(appWidgetManager)
        val widgetId = shadowWidgetManager.createWidget(
            DevToggleWidgetProvider::class.java,
            R.layout.widget_dev_toggle
        )

        DevToggleWidgetProvider.updateAppWidget(app, appWidgetManager, widgetId)

        val view = shadowWidgetManager.getViewFor(widgetId)
        val subtitle = view.findViewById<TextView>(R.id.widget_subtitle)
        assertEquals(app.getString(R.string.tap_to_open), subtitle.text.toString())

        view.performClick()
        val startedActivity = shadowOf(app).nextStartedActivity
        assertNotNull("Widget tap without permission should launch Settings directly", startedActivity)
        assertTrue(
            startedActivity.action == Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS ||
                startedActivity.action == Settings.ACTION_SETTINGS
        )
    }

    @Test
    fun `widget click sends private broadcast when permission is granted`() {
        shadowOf(app).grantPermissions(Manifest.permission.WRITE_SECURE_SETTINGS)
        val appWidgetManager = AppWidgetManager.getInstance(app)
        val shadowWidgetManager = shadowOf(appWidgetManager)
        val widgetId = shadowWidgetManager.createWidget(
            DevToggleWidgetProvider::class.java,
            R.layout.widget_dev_toggle
        )

        DevToggleWidgetProvider.updateAppWidget(app, appWidgetManager, widgetId)

        val view = shadowWidgetManager.getViewFor(widgetId)
        val subtitle = view.findViewById<TextView>(R.id.widget_subtitle)
        assertEquals(app.getString(R.string.tap_to_turn_on), subtitle.text.toString())

        view.performClick()
        val broadcast = shadowOf(app).broadcastIntents.lastOrNull()
        assertNotNull("Widget tap with permission should broadcast to WidgetToggleReceiver", broadcast)
        assertEquals(WidgetToggleReceiver.ACTION_TOGGLE, broadcast!!.action)
        assertEquals(WidgetToggleReceiver::class.java.name, broadcast.component?.className)
    }

    @Test
    fun `tile service toggles setting with permission and prompts without permission`() {
        val service = Robolectric.buildService(DevToggleTileService::class.java).create().get()

        service.onClick()
        assertFalse(DevSettingsManager.isDevSettingsEnabled(app))
        assertEquals(app.getString(R.string.msg_tile_needs_adb), ShadowToast.getTextOfLatestToast())

        shadowOf(app).grantPermissions(Manifest.permission.WRITE_SECURE_SETTINGS)
        service.onClick()
        assertTrue(DevSettingsManager.isDevSettingsEnabled(app))
        assertEquals(app.getString(R.string.msg_widget_dev_on), ShadowToast.getTextOfLatestToast())
    }
}
