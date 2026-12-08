package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.DevSettingsManager
import com.example.R
import com.example.ui.components.AdbPermissionCard
import com.example.ui.components.ExtraDevToolsCard
import com.example.ui.components.HeroToggleCard
import com.example.ui.components.QuickSettingsTileCard
import com.example.ui.components.WidgetPreviewCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    isDevEnabled: Boolean,
    isUsbDebuggingEnabled: Boolean,
    hasWriteSecurePermission: Boolean,
    onRefreshState: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    val config = LocalConfiguration.current
    val isExpandedWidth = config.screenWidthDp >= 600
    val stackTilePair = config.fontScale >= 1.3f

    fun showMessage(msg: String) {
        coroutineScope.launch {
            snackbarHostState.showSnackbar(msg)
        }
    }

    fun handleToggleDevSettings() {
        if (hasWriteSecurePermission) {
            val newState = !isDevEnabled
            coroutineScope.launch {
                val success = withContext(Dispatchers.IO) {
                    DevSettingsManager.setDevSettingsEnabled(context, newState)
                }
                if (success) {
                    onRefreshState()
                    showMessage(
                        context.getString(
                            if (newState) R.string.msg_dev_turned_on else R.string.msg_dev_turned_off
                        )
                    )
                } else {
                    showMessage(context.getString(R.string.msg_toggle_fallback))
                    DevSettingsManager.openDeveloperSettings(context)
                }
            }
        } else {
            showMessage(context.getString(R.string.msg_open_dev_needs_adb))
            DevSettingsManager.openDeveloperSettings(context)
        }
    }

    fun handleToggleUsbDebugging() {
        if (hasWriteSecurePermission) {
            val newState = !isUsbDebuggingEnabled
            coroutineScope.launch {
                val success = withContext(Dispatchers.IO) {
                    DevSettingsManager.setUsbDebuggingEnabled(context, newState)
                }
                if (success) {
                    onRefreshState()
                    showMessage(
                        context.getString(
                            if (newState) R.string.msg_usb_enabled else R.string.msg_usb_disabled
                        )
                    )
                } else {
                    DevSettingsManager.openDeveloperSettings(context)
                }
            }
        } else {
            DevSettingsManager.openDeveloperSettings(context)
        }
    }

    fun handleCopyAdbCommand() {
        val clipboard = context.getSystemService(ClipboardManager::class.java)
        clipboard?.setPrimaryClip(
            ClipData.newPlainText(
                context.getString(R.string.adb_terminal_label),
                DevSettingsManager.ADB_GRANT_COMMAND
            )
        )
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.S_V2) {
            showMessage(context.getString(R.string.msg_adb_copied))
        }
    }

    fun handlePinWidget() {
        val pinned = DevSettingsManager.requestPinWidget(context)
        if (!pinned) {
            showMessage(context.getString(R.string.msg_widget_pin_fallback))
        }
    }

    fun handleVerifyPermission() {
        onRefreshState()
        val verified = DevSettingsManager.canWriteSecureSettings(context)
        showMessage(
            context.getString(
                if (verified) R.string.msg_permission_granted else R.string.msg_permission_not_detected
            )
        )
    }

    fun handleOpenSystemSettings() {
        try {
            val intent = Intent(Settings.ACTION_SETTINGS).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            showMessage(context.getString(R.string.msg_open_settings_failed))
        }
    }

    @Composable
    fun ShortcutTilesGrid() {
        if (stackTilePair) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                WidgetPreviewCard(
                    isDevEnabled = isDevEnabled,
                    hasWriteSecurePermission = hasWriteSecurePermission,
                    onPinWidget = { handlePinWidget() },
                    onSimulateWidgetClick = { handleToggleDevSettings() }
                )
                QuickSettingsTileCard(
                    isDevEnabled = isDevEnabled,
                    onTileAddedFeedback = { msg -> showMessage(msg) }
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                WidgetPreviewCard(
                    isDevEnabled = isDevEnabled,
                    hasWriteSecurePermission = hasWriteSecurePermission,
                    onPinWidget = { handlePinWidget() },
                    onSimulateWidgetClick = { handleToggleDevSettings() },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                QuickSettingsTileCard(
                    isDevEnabled = isDevEnabled,
                    onTileAddedFeedback = { msg -> showMessage(msg) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Code,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            onRefreshState()
                            showMessage(context.getString(R.string.msg_status_refreshed))
                        },
                        modifier = Modifier.testTag("refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = stringResource(R.string.refresh_status_cd)
                        )
                    }
                },
                windowInsets = WindowInsets.safeDrawing.only(
                    WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                ),
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = if (isExpandedWidth) 1040.dp else 640.dp)
                    .padding(horizontal = 14.dp),
                contentPadding = PaddingValues(top = 4.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isExpandedWidth) {
                    item(key = "expanded_grid", contentType = "expanded_grid") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                HeroToggleCard(
                                    isDevEnabled = isDevEnabled,
                                    hasWriteSecurePermission = hasWriteSecurePermission,
                                    onToggle = { handleToggleDevSettings() },
                                    onOpenSettings = {
                                        DevSettingsManager.openDeveloperSettings(context)
                                    }
                                )
                                AdbPermissionCard(
                                    hasWriteSecurePermission = hasWriteSecurePermission,
                                    onCopyAdbCommand = { handleCopyAdbCommand() },
                                    onVerifyPermission = { handleVerifyPermission() }
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ShortcutTilesGrid()
                                ExtraDevToolsCard(
                                    isUsbDebuggingEnabled = isUsbDebuggingEnabled,
                                    hasWriteSecurePermission = hasWriteSecurePermission,
                                    onToggleUsbDebugging = { handleToggleUsbDebugging() },
                                    onOpenSystemSettings = { handleOpenSystemSettings() }
                                )
                            }
                        }
                    }
                } else {
                    item(key = "hero_toggle", contentType = "hero") {
                        HeroToggleCard(
                            isDevEnabled = isDevEnabled,
                            hasWriteSecurePermission = hasWriteSecurePermission,
                            onToggle = { handleToggleDevSettings() },
                            onOpenSettings = {
                                DevSettingsManager.openDeveloperSettings(context)
                            }
                        )
                    }

                    // Compact 2-column side-by-side tiles for Widget & Quick Settings
                    item(key = "shortcut_tiles", contentType = "tiles") {
                        ShortcutTilesGrid()
                    }

                    item(key = "extra_dev_tools", contentType = "controls") {
                        ExtraDevToolsCard(
                            isUsbDebuggingEnabled = isUsbDebuggingEnabled,
                            hasWriteSecurePermission = hasWriteSecurePermission,
                            onToggleUsbDebugging = { handleToggleUsbDebugging() },
                            onOpenSystemSettings = { handleOpenSystemSettings() }
                        )
                    }

                    item(key = "adb_permission", contentType = "permission") {
                        AdbPermissionCard(
                            hasWriteSecurePermission = hasWriteSecurePermission,
                            onCopyAdbCommand = { handleCopyAdbCommand() },
                            onVerifyPermission = { handleVerifyPermission() }
                        )
                    }
                }

                item(key = "footer", contentType = "footer") {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.footer_tagline),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
