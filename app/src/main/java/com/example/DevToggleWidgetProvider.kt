package com.example

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.widget.RemoteViews
import androidx.core.content.ContextCompat

class DevToggleWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    companion object {
        fun updateAllWidgets(context: Context) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val thisWidget = ComponentName(context, DevToggleWidgetProvider::class.java)
            val allWidgetIds = appWidgetManager.getAppWidgetIds(thisWidget)
            for (id in allWidgetIds) {
                updateAppWidget(context, appWidgetManager, id)
            }
        }

        fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val isEnabled = DevSettingsManager.isDevSettingsEnabled(context)
            val hasPermission = DevSettingsManager.canWriteSecureSettings(context)

            val views = RemoteViews(context.packageName, R.layout.widget_dev_toggle)

            if (isEnabled) {
                views.setTextViewText(R.id.widget_status_badge, context.getString(R.string.status_on))
                views.setInt(
                    R.id.widget_status_badge,
                    "setBackgroundResource",
                    R.drawable.widget_status_pill_on
                )
                views.setTextColor(
                    R.id.widget_status_badge,
                    ContextCompat.getColor(context, R.color.dev_green)
                )
                views.setInt(
                    R.id.widget_power_icon,
                    "setBackgroundResource",
                    R.drawable.widget_btn_bg_on
                )
            } else {
                views.setTextViewText(R.id.widget_status_badge, context.getString(R.string.status_off))
                views.setInt(
                    R.id.widget_status_badge,
                    "setBackgroundResource",
                    R.drawable.widget_status_pill_off
                )
                views.setTextColor(
                    R.id.widget_status_badge,
                    ContextCompat.getColor(context, R.color.dev_gray)
                )
                views.setInt(
                    R.id.widget_power_icon,
                    "setBackgroundResource",
                    R.drawable.widget_btn_bg_off
                )
            }

            if (hasPermission) {
                views.setTextViewText(
                    R.id.widget_subtitle,
                    context.getString(if (isEnabled) R.string.tap_to_turn_off else R.string.tap_to_turn_on)
                )
            } else {
                views.setTextViewText(
                    R.id.widget_subtitle,
                    context.getString(R.string.tap_to_open)
                )
            }

            views.setContentDescription(
                R.id.widget_root,
                context.getString(
                    if (isEnabled) R.string.widget_a11y_state_on else R.string.widget_a11y_state_off
                )
            )

            val pendingIntent = if (hasPermission) {
                val toggleIntent = Intent(context, WidgetToggleReceiver::class.java).apply {
                    action = WidgetToggleReceiver.ACTION_TOGGLE
                }
                PendingIntent.getBroadcast(
                    context,
                    appWidgetId,
                    toggleIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            } else {
                // Launch Settings directly via getActivity so Android 14+ BAL rules do not block it
                val devIntent = Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                val openIntent = if (devIntent.resolveActivity(context.packageManager) != null) {
                    devIntent
                } else {
                    Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                PendingIntent.getActivity(
                    context,
                    appWidgetId,
                    openIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            }

            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
