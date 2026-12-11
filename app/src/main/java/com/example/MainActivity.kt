package com.example

import android.database.ContentObserver
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.example.ui.MainScreen
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    private var isDevEnabled by mutableStateOf(false)
    private var isUsbDebuggingEnabled by mutableStateOf(false)
    private var hasWriteSecurePermission by mutableStateOf(false)

    private var settingsObserver: ContentObserver? = null
    private var refreshJob: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Register content observer for system settings changes
        settingsObserver = DevSettingsManager.registerSettingsObserver(this) {
            refreshState()
        }

        setContent {
            MyApplicationTheme {
                MainScreen(
                    isDevEnabled = isDevEnabled,
                    isUsbDebuggingEnabled = isUsbDebuggingEnabled,
                    hasWriteSecurePermission = hasWriteSecurePermission,
                    onRefreshState = { refreshState() }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshState()
    }

    override fun onDestroy() {
        super.onDestroy()
        settingsObserver?.let {
            DevSettingsManager.unregisterSettingsObserver(this, it)
        }
    }

    private fun refreshState() {
        refreshJob?.cancel()
        refreshJob = lifecycleScope.launch {
            val (devEnabled, usbEnabled, hasPerm) = withContext(Dispatchers.IO) {
                val dev = DevSettingsManager.isDevSettingsEnabled(this@MainActivity)
                val usb = DevSettingsManager.isUsbDebuggingEnabled(this@MainActivity)
                val perm = DevSettingsManager.canWriteSecureSettings(this@MainActivity)
                DevToggleWidgetProvider.updateAllWidgets(this@MainActivity)
                Triple(dev, usb, perm)
            }
            isDevEnabled = devEnabled
            isUsbDebuggingEnabled = usbEnabled
            hasWriteSecurePermission = hasPerm
        }
    }
}
