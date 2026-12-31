package com.multidroid.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

enum class MultiDroidThemeOption(val label: String, val shortLabel: String) {
    OBSIDIAN_MICA("Option 1: Obsidian Mica", "Obsidian"),
    CARBON_STUDIO("Option 2: Carbon Studio", "Carbon"),
    STITCH_AURORA("Option 3: Stitch Aurora", "Aurora"),
    AMOLED("AMOLED đen tuyệt đối", "AMOLED")
}

/** Mau ngu nghia dung chung cho toan bo UI (khong phu thuoc theme). */
object MdColors {
    val success = Color(0xFF34D399)
    val warning = Color(0xFFF59E0B)
    val danger = Color(0xFFF87171)
    val info = Color(0xFF60A5FA)
    val favorite = Color(0xFFFBBF24)
    val systemTag = Color(0xFF94A3B8)
}

private val ObsidianScheme = darkColorScheme(
    primary = Color(0xFF38BDF8),
    onPrimary = Color(0xFF04121C),
    secondary = Color(0xFF22D3EE),
    onSecondary = Color(0xFF04121C),
    tertiary = Color(0xFFA78BFA),
    background = Color(0xFF0B0F17),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF121826),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF1A2234),
    onSurfaceVariant = Color(0xFF9FB0C7),
    outline = Color(0xFF2C3A52),
    error = Color(0xFFF87171)
)

private val CarbonScheme = darkColorScheme(
    primary = Color(0xFF10B981),
    onPrimary = Color(0xFF04140F),
    secondary = Color(0xFF34D399),
    onSecondary = Color(0xFF04140F),
    tertiary = Color(0xFF60A5FA),
    background = Color(0xFF111318),
    onBackground = Color(0xFFF8FAFC),
    surface = Color(0xFF181B22),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF20242E),
    onSurfaceVariant = Color(0xFFA3AEBF),
    outline = Color(0xFF323945),
    error = Color(0xFFF87171)
)

private val StitchAuroraScheme = darkColorScheme(
    primary = Color(0xFF818CF8),
    onPrimary = Color(0xFF0A0F1F),
    secondary = Color(0xFF2DD4BF),
    onSecondary = Color(0xFF0A0F1F),
    tertiary = Color(0xFFF0ABFC),
    background = Color(0xFF0F111A),
    onBackground = Color(0xFFEEF2FF),
    surface = Color(0xFF171A27),
    onSurface = Color(0xFFEEF2FF),
    surfaceVariant = Color(0xFF212538),
    onSurfaceVariant = Color(0xFFAEB6D6),
    outline = Color(0xFF333A55),
    error = Color(0xFFF87171)
)

private val AmoledScheme = darkColorScheme(
    primary = Color(0xFF38BDF8),
    onPrimary = Color(0xFF00131F),
    secondary = Color(0xFF22D3EE),
    onSecondary = Color(0xFF00131F),
    tertiary = Color(0xFFA78BFA),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF8FAFC),
    surface = Color(0xFF0A0A0A),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF141414),
    onSurfaceVariant = Color(0xFF9BA3AF),
    outline = Color(0xFF2A2A2A),
    error = Color(0xFFF87171)
)

fun MultiDroidThemeOption.colorScheme() = when (this) {
    MultiDroidThemeOption.OBSIDIAN_MICA -> ObsidianScheme
    MultiDroidThemeOption.CARBON_STUDIO -> CarbonScheme
    MultiDroidThemeOption.STITCH_AURORA -> StitchAuroraScheme
    MultiDroidThemeOption.AMOLED -> AmoledScheme
}

@Composable
fun MultiDroidTheme(
    option: MultiDroidThemeOption = MultiDroidThemeOption.OBSIDIAN_MICA,
    content: @Composable () -> Unit
) {
    MaterialTheme(colorScheme = option.colorScheme(), content = content)
}
