package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class NoctisExtendedColors(
    val isDark: Boolean,
    val accentGlow: Color,
    val cardBorder: Color,
    val narratorBg: Color,
    val narratorBorder: Color,
    val userBubbleStart: Color,
    val userBubbleEnd: Color,
    val navPillBg: Color,
    val navActiveBg: Color,
    val navActiveContent: Color,
    val navInactiveContent: Color,
    val subtleSurface: Color
) {
    val accentGradient: Brush
        get() = Brush.linearGradient(listOf(userBubbleStart, userBubbleEnd))
}

val LocalNoctisColors = staticCompositionLocalOf {
    NoctisExtendedColors(
        isDark = true,
        accentGlow = AccentPalette.VIOLET.colors.glow,
        cardBorder = ObsidianBorder,
        narratorBg = Color(0xFF161028),
        narratorBorder = Color(0xFF423070),
        userBubbleStart = Color(0xFF7C4DFF),
        userBubbleEnd = Color(0xFFA77BFF),
        navPillBg = Color(0xEE140F23),
        navActiveBg = Color(0xFF9B6BFF),
        navActiveContent = Color(0xFF0A0712),
        navInactiveContent = Color(0xFFABA0C7),
        subtleSurface = Color(0xFF19132A)
    )
}

val NoctisShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun NoctisTheme(
    darkTheme: Boolean = true,
    accentPalette: AccentPalette = AccentPalette.VIOLET,
    content: @Composable () -> Unit
) {
    val accent = accentPalette.colors
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = accent.primaryDark,
            onPrimary = Color(0xFF0A0712),
            primaryContainer = accent.containerDark,
            onPrimaryContainer = SoftLavenderText,
            secondary = accent.secondaryDark,
            onSecondary = Color(0xFF120C21),
            secondaryContainer = ElevatedPlum,
            onSecondaryContainer = SoftLavenderText,
            tertiary = CyanSpark,
            onTertiary = Color(0xFF052026),
            background = VoidObsidian,
            onBackground = SoftLavenderText,
            surface = DeepNightSurface,
            onSurface = SoftLavenderText,
            surfaceVariant = ElevatedPlum,
            onSurfaceVariant = MutedSlateText,
            surfaceContainerLowest = VoidObsidian,
            surfaceContainerLow = Color(0xFF100C1B),
            surfaceContainer = DeepNightSurface,
            surfaceContainerHigh = ElevatedPlum,
            surfaceContainerHighest = HighestPlum,
            outline = ObsidianBorder,
            outlineVariant = Color(0xFF231B3B),
            error = RoseError,
            onError = Color(0xFF2C060E)
        )
    } else {
        lightColorScheme(
            primary = accent.primaryLight,
            onPrimary = Color.White,
            primaryContainer = accent.containerLight,
            onPrimaryContainer = CrispInkText,
            secondary = accent.secondaryLight,
            onSecondary = Color.White,
            secondaryContainer = SoftLilacContainer,
            onSecondaryContainer = CrispInkText,
            tertiary = Color(0xFF0891B2),
            onTertiary = Color.White,
            background = PearlLavenderBg,
            onBackground = CrispInkText,
            surface = PureWhiteSurface,
            onSurface = CrispInkText,
            surfaceVariant = SoftLilacContainer,
            onSurfaceVariant = MutedInkText,
            surfaceContainerLowest = PureWhiteSurface,
            surfaceContainerLow = Color(0xFFFAF8FE),
            surfaceContainer = SoftLilacContainer,
            surfaceContainerHigh = DeepLilacContainer,
            surfaceContainerHighest = Color(0xFFD5C8F5),
            outline = LightOutline,
            outlineVariant = Color(0xFFE7E0F6),
            error = Color(0xFFE11D48),
            onError = Color.White
        )
    }

    val extended = if (darkTheme) {
        NoctisExtendedColors(
            isDark = true,
            accentGlow = accent.glow,
            cardBorder = ObsidianBorder,
            narratorBg = Color(0xFF17112B),
            narratorBorder = accent.primaryDark.copy(alpha = 0.35f),
            userBubbleStart = accent.glow.copy(alpha = 0.9f),
            userBubbleEnd = accent.primaryDark,
            navPillBg = Color(0xF0120D20),
            navActiveBg = accent.primaryDark,
            navActiveContent = Color(0xFF090611),
            navInactiveContent = MutedSlateText,
            subtleSurface = Color(0xFF181229)
        )
    } else {
        NoctisExtendedColors(
            isDark = false,
            accentGlow = accent.glow,
            cardBorder = LightOutline,
            narratorBg = accent.containerLight.copy(alpha = 0.55f),
            narratorBorder = accent.primaryLight.copy(alpha = 0.28f),
            userBubbleStart = accent.primaryLight,
            userBubbleEnd = accent.glow,
            navPillBg = FloatingPillDark,
            navActiveBg = Color.White,
            navActiveContent = CrispInkText,
            navInactiveContent = Color(0xFFABA3C0),
            subtleSurface = Color(0xFFF1ECFC)
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(LocalNoctisColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NoctisTypography,
            shapes = NoctisShapes,
            content = content
        )
    }
}
