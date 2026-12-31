package com.nhantuthanh.multidroid.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

enum class MultiDroidThemeOption(val label: String) {
    OBSIDIAN_MICA("Option 1: Obsidian Mica"),
    CARBON_STUDIO("Option 2: Carbon Studio"),
    STITCH_AURORA("Option 3: Stitch Aurora")
}

private val ObsidianScheme = darkColorScheme(
    primary = Color(0xFF38BDF8),
    secondary = Color(0xFF22D3EE),
    background = Color(0xFF0B0F17),
    surface = Color(0xFF121826),
    surfaceVariant = Color(0xFF1A2234),
    onPrimary = Color(0xFF090D16),
    onBackground = Color(0xFFF1F5F9),
    onSurface = Color(0xFFF1F5F9)
)

private val CarbonScheme = darkColorScheme(
    primary = Color(0xFF10B981),
    secondary = Color(0xFF34D399),
    background = Color(0xFF111318),
    surface = Color(0xFF181B22),
    surfaceVariant = Color(0xFF20242E),
    onPrimary = Color(0xFF090D16),
    onBackground = Color(0xFFF8FAFC),
    onSurface = Color(0xFFF8FAFC)
)

private val StitchAuroraScheme = darkColorScheme(
    primary = Color(0xFF818CF8),
    secondary = Color(0xFF2DD4BF),
    background = Color(0xFF0F111A),
    surface = Color(0xFF171A27),
    surfaceVariant = Color(0xFF212538),
    onPrimary = Color(0xFF090D16),
    onBackground = Color(0xFFEEF2FF),
    onSurface = Color(0xFFEEF2FF)
)

@Composable
fun MultiDroidTheme(
    option: MultiDroidThemeOption = MultiDroidThemeOption.OBSIDIAN_MICA,
    content: @Composable () -> Unit
) {
    val colors = when (option) {
        MultiDroidThemeOption.OBSIDIAN_MICA -> ObsidianScheme
        MultiDroidThemeOption.CARBON_STUDIO -> CarbonScheme
        MultiDroidThemeOption.STITCH_AURORA -> StitchAuroraScheme
    }
    MaterialTheme(colorScheme = colors, content = content)
}
