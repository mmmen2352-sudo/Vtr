package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val LightColors = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldContainerLight,
    onPrimaryContainer = EmeraldOnContainerLight,
    secondary = TerracottaSecondary,
    onSecondary = Color.White,
    secondaryContainer = TerracottaContainerLight,
    onSecondaryContainer = TerracottaOnContainerLight,
    tertiary = LedgerBlueTertiary,
    onTertiary = Color.White,
    tertiaryContainer = LedgerBlueContainerLight,
    onTertiaryContainer = LedgerBlueOnContainerLight,
    background = WarmLinenBackground,
    onBackground = WarmInk,
    surface = WarmLinenBackground,
    onSurface = WarmInk,
    surfaceVariant = WarmLinenSurface,
    onSurfaceVariant = WarmInkMuted,
    surfaceContainerLowest = WarmLinenSurfaceCard,
    surfaceContainerLow = WarmLinenSurfaceLow,
    surfaceContainer = WarmLinenSurface,
    surfaceContainerHigh = WarmLinenSurfaceHigh,
    surfaceContainerHighest = WarmLinenSurfaceHighest,
    outline = WarmOutline,
    outlineVariant = WarmOutlineVariant,
    error = AlertRed,
    onError = Color.White,
    errorContainer = AlertRedContainer,
    onErrorContainer = OnAlertRedContainer
)

private val DarkColors = darkColorScheme(
    primary = EmeraldPrimaryDark,
    onPrimary = Color(0xFF063226),
    primaryContainer = EmeraldContainerDark,
    onPrimaryContainer = EmeraldOnContainerDark,
    secondary = TerracottaSecondaryDark,
    onSecondary = Color(0xFF471B05),
    secondaryContainer = TerracottaContainerDark,
    onSecondaryContainer = TerracottaOnContainerDark,
    tertiary = LedgerBlueTertiaryDark,
    onTertiary = Color(0xFF082A3E),
    tertiaryContainer = LedgerBlueContainerDark,
    onTertiaryContainer = LedgerBlueOnContainerDark,
    background = DarkPineBackground,
    onBackground = DarkPineInkText,
    surface = DarkPineBackground,
    onSurface = DarkPineInkText,
    surfaceVariant = DarkPineSurface,
    onSurfaceVariant = DarkPineInkMuted,
    surfaceContainerLowest = DarkPineSurfaceCard,
    surfaceContainerLow = DarkPineSurfaceLow,
    surfaceContainer = DarkPineSurface,
    surfaceContainerHigh = DarkPineSurfaceHigh,
    surfaceContainerHighest = DarkPineSurfaceHighest,
    outline = DarkPineOutline,
    outlineVariant = DarkPineOutlineVariant,
    error = AlertRedDark,
    onError = Color(0xFF601410),
    errorContainer = AlertRedContainerDark,
    onErrorContainer = OnAlertRedContainerDark
)

val ShelfLedgerShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ShelfLedgerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = ShelfLedgerTypography,
        shapes = ShelfLedgerShapes,
        content = content
    )
}
