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
import com.example.data.model.ThemeMode

private val BizFlowDarkColorScheme = darkColorScheme(
    primary = ChampagneGold,
    onPrimary = ObsidianBlack,
    primaryContainer = GoldContainerDark,
    onPrimaryContainer = BrightGold,
    secondary = NavyElevated,
    onSecondary = SnowPrimary,
    secondaryContainer = MidnightSlate,
    onSecondaryContainer = SnowPrimary,
    tertiary = EmeraldProfit,
    onTertiary = ObsidianBlack,
    tertiaryContainer = EmeraldContainerDark,
    onTertiaryContainer = EmeraldProfit,
    background = ObsidianBlack,
    onBackground = SnowPrimary,
    surface = CharcoalSurface,
    onSurface = SnowPrimary,
    surfaceVariant = MidnightSlate,
    onSurfaceVariant = SnowSecondary,
    outline = OutlineDark,
    outlineVariant = Color(0xFF1A2542),
    error = CrimsonExpense,
    onError = Color.White,
    errorContainer = CrimsonContainerDark,
    onErrorContainer = CrimsonExpense
)

private val BizFlowLightColorScheme = lightColorScheme(
    primary = DeepNavy,
    onPrimary = PureWhite,
    primaryContainer = GoldContainerLight,
    onPrimaryContainer = DeepNavy,
    secondary = ChampagneGold,
    onSecondary = ObsidianBlack,
    secondaryContainer = SoftSlateSurface,
    onSecondaryContainer = InkPrimary,
    tertiary = EmeraldProfit,
    onTertiary = PureWhite,
    tertiaryContainer = EmeraldContainerLight,
    onTertiaryContainer = Color(0xFF065F46),
    background = AlabasterBg,
    onBackground = InkPrimary,
    surface = PureWhite,
    onSurface = InkPrimary,
    surfaceVariant = SoftSlateSurface,
    onSurfaceVariant = InkSecondary,
    outline = OutlineLight,
    outlineVariant = Color(0xFFE5EAF3),
    error = CrimsonExpense,
    onError = PureWhite,
    errorContainer = CrimsonContainerLight,
    onErrorContainer = Color(0xFF991B1B)
)

val BizFlowShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BizFlowTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val useDarkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }
    val colorScheme = if (useDarkTheme) BizFlowDarkColorScheme else BizFlowLightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !useDarkTheme
                    isAppearanceLightNavigationBars = !useDarkTheme
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = BizFlowTypography,
        shapes = BizFlowShapes,
        content = content
    )
}
