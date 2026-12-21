package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Dark Obsidian & Neon Amethyst Palette (Syntra / Taiso inspired)
val VoidObsidian = Color(0xFF0A0712)
val DeepNightSurface = Color(0xFF130E20)
val ElevatedPlum = Color(0xFF1D1631)
val HighestPlum = Color(0xFF281F42)
val ObsidianBorder = Color(0xFF332656)
val SoftLavenderText = Color(0xFFF4F0FC)
val MutedSlateText = Color(0xFFA79CC2)
val SubtleTextDark = Color(0xFF756A91)

// Light Soft Pearl-Lavender Palette (Payro / Soft Lilac inspired)
val PearlLavenderBg = Color(0xFFF6F4FB)
val PureWhiteSurface = Color(0xFFFFFFFF)
val SoftLilacContainer = Color(0xFFECE6FA)
val DeepLilacContainer = Color(0xFFDFD5F8)
val LightOutline = Color(0xFFDAD1EE)
val CrispInkText = Color(0xFF171226)
val MutedInkText = Color(0xFF665D7D)
val FloatingPillDark = Color(0xFF120E1D)

// Status Colors
val EmeraldOk = Color(0xFF2DD4BF)
val RoseError = Color(0xFFFB7185)
val AmberWarn = Color(0xFFFBBF24)
val CyanSpark = Color(0xFF67E8F9)

// Accent Swatches for User Customization
data class AccentColors(
    val primaryDark: Color,
    val secondaryDark: Color,
    val containerDark: Color,
    val primaryLight: Color,
    val secondaryLight: Color,
    val containerLight: Color,
    val glow: Color,
    val displayName: String
)

enum class AccentPalette(val colors: AccentColors) {
    VIOLET(
        AccentColors(
            primaryDark = Color(0xFFA173FF),
            secondaryDark = Color(0xFFD0B2FF),
            containerDark = Color(0xFF2F1E5C),
            primaryLight = Color(0xFF6E3BFF),
            secondaryLight = Color(0xFF4F28A8),
            containerLight = Color(0xFFEAE1FF),
            glow = Color(0xFF8B5CF6),
            displayName = "Violeta Aether"
        )
    ),
    INDIGO(
        AccentColors(
            primaryDark = Color(0xFF818CF8),
            secondaryDark = Color(0xFFA5B4FC),
            containerDark = Color(0xFF1E2554),
            primaryLight = Color(0xFF4F46E5),
            secondaryLight = Color(0xFF3730A3),
            containerLight = Color(0xFFE0E7FF),
            glow = Color(0xFF6366F1),
            displayName = "Índigo Cósmico"
        )
    ),
    CRIMSON(
        AccentColors(
            primaryDark = Color(0xFFFB7185),
            secondaryDark = Color(0xFFFDA4AF),
            containerDark = Color(0xFF4C1427),
            primaryLight = Color(0xFFE11D48),
            secondaryLight = Color(0xFF9F1239),
            containerLight = Color(0xFFFFE4E6),
            glow = Color(0xFFF43F5E),
            displayName = "Carmesim Arcano"
        )
    ),
    EMERALD(
        AccentColors(
            primaryDark = Color(0xFF34D399),
            secondaryDark = Color(0xFF6EE7B7),
            containerDark = Color(0xFF0E3B2E),
            primaryLight = Color(0xFF059669),
            secondaryLight = Color(0xFF065F46),
            containerLight = Color(0xFFD1FAE5),
            glow = Color(0xFF10B981),
            displayName = "Esmeralda Runas"
        )
    ),
    AMBER(
        AccentColors(
            primaryDark = Color(0xFFFBBF24),
            secondaryDark = Color(0xFFFDE68A),
            containerDark = Color(0xFF422C0A),
            primaryLight = Color(0xFFD97706),
            secondaryLight = Color(0xFF92400E),
            containerLight = Color(0xFFFEF3C7),
            glow = Color(0xFFF59E0B),
            displayName = "Âmbar Solar"
        )
    ),
    CYAN(
        AccentColors(
            primaryDark = Color(0xFF22D3EE),
            secondaryDark = Color(0xFF67E8F9),
            containerDark = Color(0xFF0C3644),
            primaryLight = Color(0xFF0891B2),
            secondaryLight = Color(0xFF155E75),
            containerLight = Color(0xFFCFFAFE),
            glow = Color(0xFF06B6D4),
            displayName = "Ciano Cyber"
        )
    );

    companion object {
        fun safeParse(raw: String?): AccentPalette =
            entries.firstOrNull { it.name == raw } ?: VIOLET
    }
}
