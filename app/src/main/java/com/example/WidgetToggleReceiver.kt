package com.example

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast

/**
 * Non-exported receiver for home screen widget toggle clicks.
 * Kept private (android:exported="false") so external apps cannot invoke
 * DevToggle's WRITE_SECURE_SETTINGS privilege via spoofed broadcasts.
 */
class WidgetToggleReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_TOGGLE) return

        val hasPermission = DevSettingsManager.canWriteSecureSettings(context)
        if (hasPermission) {
            val isCurrentlyOn = DevSettingsManager.isDevSettingsEnabled(context)
            val newState = !isCurrentlyOn
            val success = DevSettingsManager.setDevSettingsEnabled(context, newState)
            val messageRes = if (success) {
                if (newState) R.string.msg_widget_dev_on else R.string.msg_widget_dev_off
            } else {
                R.string.msg_toggle_failed
            }
            Toast.makeText(context, context.getString(messageRes), Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(
                context,
                context.getString(R.string.msg_widget_needs_adb),
                Toast.LENGTH_LONG
            ).show()
        }
        DevToggleWidgetProvider.updateAllWidgets(context)
    }

    companion object {
        const val ACTION_TOGGLE = "com.devshort.app.ACTION_TOGGLE"
    }
}
