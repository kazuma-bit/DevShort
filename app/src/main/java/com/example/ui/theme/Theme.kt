package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

@Immutable
data class DevToggleExtendedColors(
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val terminalSurface: Color,
    val terminalBorder: Color,
    val terminalText: Color,
    val terminalLabel: Color,
    val terminalAccent: Color
)

private val DarkExtendedColors = DevToggleExtendedColors(
    success = EmeraldPrimaryDark,
    onSuccess = EmeraldOnPrimaryDark,
    successContainer = EmeraldPrimaryContainerDark,
    onSuccessContainer = EmeraldOnPrimaryContainerDark,
    warning = AmberWarningDark,
    warningContainer = AmberWarningContainerDark,
    onWarningContainer = AmberOnWarningContainerDark,
    terminalSurface = TerminalSurfaceDark,
    terminalBorder = TerminalBorderDark,
    terminalText = TerminalTextDark,
    terminalLabel = TerminalLabelDark,
    terminalAccent = EmeraldPrimaryDark
)

private val LightExtendedColors = DevToggleExtendedColors(
    success = EmeraldPrimaryLight,
    onSuccess = EmeraldOnPrimaryLight,
    successContainer = EmeraldPrimaryContainerLight,
    onSuccessContainer = EmeraldOnPrimaryContainerLight,
    warning = AmberWarningLight,
    warningContainer = AmberWarningContainerLight,
    onWarningContainer = AmberOnWarningContainerLight,
    terminalSurface = TerminalSurfaceLight,
    terminalBorder = TerminalBorderLight,
    terminalText = TerminalTextLight,
    terminalLabel = TerminalLabelLight,
    terminalAccent = EmeraldPrimaryDark
)

val LocalExtendedColors = staticCompositionLocalOf { LightExtendedColors }

object DevToggleTheme {
    val extendedColors: DevToggleExtendedColors
        @Composable
        get() = LocalExtendedColors.current
}

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldPrimaryDark,
    onPrimary = EmeraldOnPrimaryDark,
    primaryContainer = EmeraldPrimaryContainerDark,
    onPrimaryContainer = EmeraldOnPrimaryContainerDark,
    secondary = CyanSecondaryDark,
    onSecondary = CyanOnSecondaryDark,
    secondaryContainer = CyanSecondaryContainerDark,
    onSecondaryContainer = CyanOnSecondaryContainerDark,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceVariant,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    onSurfaceVariant = DarkOnSurfaceVariant,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = OffRedDark,
    onError = OffRedOnErrorDark,
    errorContainer = OffRedContainerDark,
    onErrorContainer = OffRedOnContainerDark
)

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimaryLight,
    onPrimary = EmeraldOnPrimaryLight,
    primaryContainer = EmeraldPrimaryContainerLight,
    onPrimaryContainer = EmeraldOnPrimaryContainerLight,
    secondary = CyanSecondaryLight,
    onSecondary = CyanOnSecondaryLight,
    secondaryContainer = CyanSecondaryContainerLight,
    onSecondaryContainer = CyanOnSecondaryContainerLight,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    surfaceContainerLow = LightSurface,
    surfaceContainer = LightSurfaceVariant,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    onSurfaceVariant = LightOnSurfaceVariant,
    background = LightBackground,
    onBackground = LightOnSurface,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = OffRedLight,
    onError = OffRedOnErrorLight,
    errorContainer = OffRedContainerLight,
    onErrorContainer = OffRedOnContainerLight
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalExtendedColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
