package com.dayspace.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.dayspace.app.domain.model.AppThemeMode

@Immutable
data class DaySpaceExtendedColors(
    val surfaceSubtle: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val divider: Color,
    val folderAmber: Color,
    val success: Color,
    val warning: Color,
    val pinPad: Color
)

private val LightExtendedColors = DaySpaceExtendedColors(
    surfaceSubtle = OneDriveSurfaceSubtleLight,
    textPrimary = OneDriveTextPrimaryLight,
    textSecondary = OneDriveTextSecondaryLight,
    divider = OneDriveDividerLight,
    folderAmber = OneDriveFolderAmber,
    success = OneDriveSuccessGreen,
    warning = OneDriveWarningOrange,
    pinPad = OneDrivePinPadLight
)

private val DarkExtendedColors = DaySpaceExtendedColors(
    surfaceSubtle = OneDriveSurfaceSubtleDark,
    textPrimary = OneDriveTextPrimaryDark,
    textSecondary = OneDriveTextSecondaryDark,
    divider = OneDriveDividerDark,
    folderAmber = OneDriveFolderAmber,
    success = OneDriveSuccessGreenDark,
    warning = OneDriveWarningOrange,
    pinPad = OneDrivePinPadDark
)

private val WarmPaperExtendedColors = DaySpaceExtendedColors(
    surfaceSubtle = WarmPaperSurfaceSubtle,
    textPrimary = WarmPaperTextPrimary,
    textSecondary = WarmPaperTextSecondary,
    divider = WarmPaperDivider,
    folderAmber = OneDriveFolderAmber,
    success = WarmPaperSuccess,
    warning = WarmPaperWarning,
    pinPad = WarmPaperPinPad
)

private val MidnightAuroraExtendedColors = DaySpaceExtendedColors(
    surfaceSubtle = AuroraSurfaceSubtle,
    textPrimary = AuroraTextPrimary,
    textSecondary = AuroraTextSecondary,
    divider = AuroraDivider,
    folderAmber = OneDriveFolderAmber,
    success = AuroraSuccess,
    warning = AuroraWarning,
    pinPad = AuroraPinPad
)

val LocalDaySpaceColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColorScheme = lightColorScheme(
    primary = OneDriveBlue,
    onPrimary = Color.White,
    primaryContainer = OneDriveBlueContainerLight,
    onPrimaryContainer = OneDriveBlue,
    secondary = OneDriveBlue,
    onSecondary = Color.White,
    secondaryContainer = OneDriveSurfaceVariantLight,
    onSecondaryContainer = OneDriveTextPrimaryLight,
    background = OneDriveBackgroundLight,
    onBackground = OneDriveTextPrimaryLight,
    surface = OneDriveSurfaceLight,
    onSurface = OneDriveTextPrimaryLight,
    surfaceVariant = OneDriveSurfaceVariantLight,
    onSurfaceVariant = OneDriveTextSecondaryLight,
    outline = OneDriveDividerLight,
    error = OneDriveErrorRed,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = OneDriveBlueDarkMode,
    onPrimary = Color(0xFF002F5C),
    primaryContainer = OneDriveBlueContainerDark,
    onPrimaryContainer = Color(0xFFD0E4FF),
    secondary = OneDriveBlueDarkMode,
    onSecondary = Color(0xFF002F5C),
    secondaryContainer = OneDriveSurfaceVariantDark,
    onSecondaryContainer = OneDriveTextPrimaryDark,
    background = OneDriveBackgroundDark,
    onBackground = OneDriveTextPrimaryDark,
    surface = OneDriveSurfaceDark,
    onSurface = OneDriveTextPrimaryDark,
    surfaceVariant = OneDriveSurfaceVariantDark,
    onSurfaceVariant = OneDriveTextSecondaryDark,
    outline = OneDriveDividerDark,
    error = OneDriveErrorRedDark,
    onError = Color(0xFF4A0007)
)

private val WarmPaperColorScheme = lightColorScheme(
    primary = WarmPaperPrimary,
    onPrimary = Color.White,
    primaryContainer = WarmPaperPrimaryContainer,
    onPrimaryContainer = WarmPaperOnPrimaryContainer,
    secondary = WarmPaperPrimary,
    onSecondary = Color.White,
    secondaryContainer = WarmPaperSurfaceVariant,
    onSecondaryContainer = WarmPaperTextPrimary,
    background = WarmPaperBackground,
    onBackground = WarmPaperTextPrimary,
    surface = WarmPaperSurface,
    onSurface = WarmPaperTextPrimary,
    surfaceVariant = WarmPaperSurfaceVariant,
    onSurfaceVariant = WarmPaperTextSecondary,
    outline = WarmPaperDivider,
    error = WarmPaperError,
    onError = Color.White
)

private val MidnightAuroraColorScheme = darkColorScheme(
    primary = AuroraPrimary,
    onPrimary = AuroraOnPrimary,
    primaryContainer = AuroraPrimaryContainer,
    onPrimaryContainer = AuroraOnPrimaryContainer,
    secondary = AuroraPrimary,
    onSecondary = AuroraOnPrimary,
    secondaryContainer = AuroraSurfaceVariant,
    onSecondaryContainer = AuroraTextPrimary,
    background = AuroraBackground,
    onBackground = AuroraTextPrimary,
    surface = AuroraSurface,
    onSurface = AuroraTextPrimary,
    surfaceVariant = AuroraSurfaceVariant,
    onSurfaceVariant = AuroraTextSecondary,
    outline = AuroraDivider,
    error = AuroraError,
    onError = Color(0xFF450A0A)
)

@Composable
fun DaySpaceTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    themeModeName: String = if (darkTheme) AppThemeMode.DARK.name else AppThemeMode.LIGHT.name,
    content: @Composable () -> Unit
) {
    val (colorScheme, extendedColors) = when (themeModeName) {
        AppThemeMode.WARM_PAPER.name -> WarmPaperColorScheme to WarmPaperExtendedColors
        AppThemeMode.MIDNIGHT_AURORA.name -> MidnightAuroraColorScheme to MidnightAuroraExtendedColors
        AppThemeMode.DARK.name -> DarkColorScheme to DarkExtendedColors
        AppThemeMode.LIGHT.name -> LightColorScheme to LightExtendedColors
        else -> if (darkTheme) {
            DarkColorScheme to DarkExtendedColors
        } else {
            LightColorScheme to LightExtendedColors
        }
    }

    CompositionLocalProvider(LocalDaySpaceColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}

object DaySpaceTheme {
    val colors: DaySpaceExtendedColors
        @Composable get() = LocalDaySpaceColors.current
}
