package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val GrandmasterDarkColorScheme = darkColorScheme(
    primary = EmberGold,
    onPrimary = ObsidianBg,
    primaryContainer = EmberMutedContainer,
    onPrimaryContainer = EmberOnContainer,
    secondary = EmberCopper,
    onSecondary = Color(0xFFFFF5EE),
    secondaryContainer = Color(0xFF2B1C14),
    onSecondaryContainer = Color(0xFFF3C3A7),
    tertiary = StatusSage,
    onTertiary = Color(0xFF0E1B0D),
    tertiaryContainer = StatusSageContainer,
    onTertiaryContainer = Color(0xFFC8E2C5),
    background = ObsidianBg,
    onBackground = ParchmentInk,
    surface = ObsidianSurface,
    onSurface = ParchmentInk,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = ParchmentMuted,
    surfaceContainerLowest = Color(0xFF0A0908),
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianCard,
    surfaceContainerHigh = ObsidianElevated,
    surfaceContainerHighest = Color(0xFF2B2621),
    outline = ObsidianBorder,
    outlineVariant = Color(0xFF26221D),
    error = StatusCrimson,
    onError = Color(0xFF250806),
    errorContainer = StatusCrimsonContainer,
    onErrorContainer = Color(0xFFF4B8B4)
)

private val GrandmasterLightColorScheme = lightColorScheme(
    primary = GoldLightPrimary,
    onPrimary = Color(0xFFFFFBF2),
    primaryContainer = GoldLightContainer,
    onPrimaryContainer = GoldLightOnContainer,
    secondary = CopperLight,
    onSecondary = Color(0xFFFFF7F2),
    secondaryContainer = Color(0xFFF4DDD0),
    onSecondaryContainer = Color(0xFF3E1807),
    tertiary = Color(0xFF426A3F),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD8E8D6),
    onTertiaryContainer = Color(0xFF132D11),
    background = PaperBg,
    onBackground = InkPrimary,
    surface = PaperSurface,
    onSurface = InkPrimary,
    surfaceVariant = PaperSurfaceVariant,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = PaperSurface,
    surfaceContainer = Color(0xFFF2ECE0),
    surfaceContainerHigh = PaperSurfaceVariant,
    surfaceContainerHighest = Color(0xFFE3D8C6),
    outline = PaperBorder,
    outlineVariant = Color(0xFFE2D8C7),
    error = Color(0xFFA8322E),
    onError = Color.White,
    errorContainer = Color(0xFFF8DDD9),
    onErrorContainer = Color(0xFF410E0B)
)

val GrandmasterShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

enum class EditorThemePreset(val label: String) {
    STUDIO("Studio"),
    OBSIDIAN("Night"),
    SEPIA("Sepia"),
    PARCHMENT("Paper")
}

@Composable
fun GrandmasterTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) GrandmasterDarkColorScheme else GrandmasterLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = GrandmasterTypography,
        shapes = GrandmasterShapes,
        content = content
    )
}
