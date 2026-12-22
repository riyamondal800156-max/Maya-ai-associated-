package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class MayaThemePreset(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val swatchPrimary: Color,
    val swatchSecondary: Color,
    val swatchSurface: Color
) {
    AURORA("aurora", "Obsidian Aurora", "Deep navy & luminous cyan", AuroraCyan, AuroraIndigo, AuroraSurfaceDark),
    EMERALD("emerald", "Emerald Pulse", "Forest slate & electric mint", EmeraldPrimary, EmeraldSecondary, EmeraldSurfaceDark),
    AMBER("amber", "Warm Amber", "Espresso dark & glowing gold", AmberPrimary, AmberSecondary, AmberSurfaceDark),
    VIOLET("violet", "Ultraviolet", "Plum charcoal & soft sky", VioletPrimary, VioletSecondary, VioletSurfaceDark);

    companion object {
        fun fromId(id: String?): MayaThemePreset =
            entries.firstOrNull { it.id == id } ?: AURORA
    }
}

enum class ThemeMode(val id: String, val label: String) {
    DARK("dark", "Dark"),
    LIGHT("light", "Light"),
    SYSTEM("system", "Auto");

    companion object {
        fun fromId(id: String?): ThemeMode =
            entries.firstOrNull { it.id == id } ?: DARK
    }
}

@Immutable
data class MayaExtendedColors(
    val isDark: Boolean,
    val glowPrimary: Color,
    val glowSecondary: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val glassSurface: Color,
    val glassBorder: Color,
    val heroScrim: Color,
    val ambientGlowEnabled: Boolean
)

val LocalMayaColors = staticCompositionLocalOf {
    MayaExtendedColors(
        isDark = true,
        glowPrimary = AuroraCyan,
        glowSecondary = AuroraIndigo,
        success = StatusSuccess,
        warning = StatusWarning,
        danger = StatusDanger,
        glassSurface = AuroraSurfaceDark.copy(alpha = 0.85f),
        glassBorder = AuroraOutlineDark.copy(alpha = 0.6f),
        heroScrim = AuroraBgDark,
        ambientGlowEnabled = true
    )
}

object MayaThemeTokens {
    val colors: MayaExtendedColors
        @Composable get() = LocalMayaColors.current
}

val MayaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

private fun buildColorScheme(preset: MayaThemePreset, dark: Boolean): ColorScheme {
    return if (dark) {
        when (preset) {
            MayaThemePreset.AURORA -> darkColorScheme(
                primary = AuroraCyan,
                onPrimary = Color(0xFF041C24),
                primaryContainer = Color(0xFF0C3444),
                onPrimaryContainer = Color(0xFFB3F3FF),
                secondary = AuroraIndigo,
                onSecondary = Color(0xFF10123A),
                secondaryContainer = Color(0xFF1E2252),
                onSecondaryContainer = Color(0xFFDDE1FF),
                tertiary = AuroraMint,
                background = AuroraBgDark,
                onBackground = AuroraTextDark,
                surface = AuroraSurfaceDark,
                onSurface = AuroraTextDark,
                surfaceVariant = AuroraSurfaceHighDark,
                onSurfaceVariant = AuroraMutedDark,
                outline = AuroraOutlineDark,
                outlineVariant = Color(0xFF1D2940),
                error = StatusDanger,
                onError = Color(0xFF3A0A0A)
            )
            MayaThemePreset.EMERALD -> darkColorScheme(
                primary = EmeraldPrimary,
                onPrimary = Color(0xFF022015),
                primaryContainer = Color(0xFF0B3B2B),
                onPrimaryContainer = Color(0xFFB7FBE0),
                secondary = EmeraldSecondary,
                onSecondary = Color(0xFF042220),
                secondaryContainer = Color(0xFF0F3834),
                onSecondaryContainer = Color(0xFFBAF7EF),
                tertiary = AmberPrimary,
                background = EmeraldBgDark,
                onBackground = Color(0xFFE9F7F2),
                surface = EmeraldSurfaceDark,
                onSurface = Color(0xFFE9F7F2),
                surfaceVariant = EmeraldSurfaceHighDark,
                onSurfaceVariant = Color(0xFF8AB5A8),
                outline = EmeraldOutlineDark,
                outlineVariant = Color(0xFF18312C),
                error = StatusDanger,
                onError = Color(0xFF3A0A0A)
            )
            MayaThemePreset.AMBER -> darkColorScheme(
                primary = AmberPrimary,
                onPrimary = Color(0xFF281402),
                primaryContainer = Color(0xFF472A07),
                onPrimaryContainer = Color(0xFFFFE4B5),
                secondary = AmberSecondary,
                onSecondary = Color(0xFF2B1002),
                secondaryContainer = Color(0xFF4A210B),
                onSecondaryContainer = Color(0xFFFFDEC4),
                tertiary = EmeraldPrimary,
                background = AmberBgDark,
                onBackground = Color(0xFFFAF2EA),
                surface = AmberSurfaceDark,
                onSurface = Color(0xFFFAF2EA),
                surfaceVariant = AmberSurfaceHighDark,
                onSurfaceVariant = Color(0xFFB8A392),
                outline = AmberOutlineDark,
                outlineVariant = Color(0xFF31261E),
                error = StatusDanger,
                onError = Color(0xFF3A0A0A)
            )
            MayaThemePreset.VIOLET -> darkColorScheme(
                primary = VioletPrimary,
                onPrimary = Color(0xFF1B0E3E),
                primaryContainer = Color(0xFF2F205C),
                onPrimaryContainer = Color(0xFFE8DEFF),
                secondary = VioletSecondary,
                onSecondary = Color(0xFF042030),
                secondaryContainer = Color(0xFF0D324D),
                onSecondaryContainer = Color(0xFFC5EBFF),
                tertiary = EmeraldPrimary,
                background = VioletBgDark,
                onBackground = Color(0xFFF1EEFA),
                surface = VioletSurfaceDark,
                onSurface = Color(0xFFF1EEFA),
                surfaceVariant = VioletSurfaceHighDark,
                onSurfaceVariant = Color(0xFF9F96BA),
                outline = VioletOutlineDark,
                outlineVariant = Color(0xFF282145),
                error = StatusDanger,
                onError = Color(0xFF3A0A0A)
            )
        }
    } else {
        when (preset) {
            MayaThemePreset.AURORA -> lightColorScheme(
                primary = AuroraCyanDark,
                onPrimary = Color.White,
                primaryContainer = Color(0xFFCFF6FC),
                onPrimaryContainer = Color(0xFF053342),
                secondary = AuroraIndigoDark,
                onSecondary = Color.White,
                secondaryContainer = Color(0xFFE2E5FF),
                onSecondaryContainer = Color(0xFF1B1954),
                tertiary = StatusSuccessLight,
                background = AuroraBgLight,
                onBackground = AuroraTextLight,
                surface = AuroraSurfaceLight,
                onSurface = AuroraTextLight,
                surfaceVariant = AuroraSurfaceHighLight,
                onSurfaceVariant = AuroraMutedLight,
                outline = AuroraOutlineLight,
                outlineVariant = Color(0xFFDEE7F0),
                error = StatusDangerLight,
                onError = Color.White
            )
            MayaThemePreset.EMERALD -> lightColorScheme(
                primary = EmeraldPrimaryDark,
                onPrimary = Color.White,
                primaryContainer = Color(0xFFD1FAE5),
                onPrimaryContainer = Color(0xFF023825),
                secondary = EmeraldSecondaryDark,
                onSecondary = Color.White,
                secondaryContainer = Color(0xFFCCFBF1),
                onSecondaryContainer = Color(0xFF043B35),
                tertiary = AmberPrimaryDark,
                background = EmeraldBgLight,
                onBackground = Color(0xFF0A241C),
                surface = EmeraldSurfaceLight,
                onSurface = Color(0xFF0A241C),
                surfaceVariant = EmeraldSurfaceHighLight,
                onSurfaceVariant = Color(0xFF426B5E),
                outline = EmeraldOutlineLight,
                outlineVariant = Color(0xFFD4EAE2),
                error = StatusDangerLight,
                onError = Color.White
            )
            MayaThemePreset.AMBER -> lightColorScheme(
                primary = AmberPrimaryDark,
                onPrimary = Color.White,
                primaryContainer = Color(0xFFFEF3C7),
                onPrimaryContainer = Color(0xFF3E2004),
                secondary = AmberSecondaryDark,
                onSecondary = Color.White,
                secondaryContainer = Color(0xFFFFEDD5),
                onSecondaryContainer = Color(0xFF431A04),
                tertiary = StatusSuccessLight,
                background = AmberBgLight,
                onBackground = Color(0xFF281C12),
                surface = AmberSurfaceLight,
                onSurface = Color(0xFF281C12),
                surfaceVariant = AmberSurfaceHighLight,
                onSurfaceVariant = Color(0xFF6E5847),
                outline = AmberOutlineLight,
                outlineVariant = Color(0xFFEDE1D5),
                error = StatusDangerLight,
                onError = Color.White
            )
            MayaThemePreset.VIOLET -> lightColorScheme(
                primary = VioletPrimaryDark,
                onPrimary = Color.White,
                primaryContainer = Color(0xFFEDE9FE),
                onPrimaryContainer = Color(0xFF28105D),
                secondary = VioletSecondaryDark,
                onSecondary = Color.White,
                secondaryContainer = Color(0xFFE0F2FE),
                onSecondaryContainer = Color(0xFF05334F),
                tertiary = StatusSuccessLight,
                background = VioletBgLight,
                onBackground = Color(0xFF1A1430),
                surface = VioletSurfaceLight,
                onSurface = Color(0xFF1A1430),
                surfaceVariant = VioletSurfaceHighLight,
                onSurfaceVariant = Color(0xFF5D5378),
                outline = VioletOutlineLight,
                outlineVariant = Color(0xFFE3DDF5),
                error = StatusDangerLight,
                onError = Color.White
            )
        }
    }
}

@Composable
fun MayaTheme(
    preset: MayaThemePreset = MayaThemePreset.AURORA,
    themeMode: ThemeMode = ThemeMode.DARK,
    ambientGlowEnabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = buildColorScheme(preset, isDark)
    val extendedColors = MayaExtendedColors(
        isDark = isDark,
        glowPrimary = colorScheme.primary,
        glowSecondary = colorScheme.secondary,
        success = if (isDark) StatusSuccess else StatusSuccessLight,
        warning = if (isDark) StatusWarning else StatusWarningLight,
        danger = if (isDark) StatusDanger else StatusDangerLight,
        glassSurface = if (isDark) colorScheme.surface.copy(alpha = 0.88f) else colorScheme.surface.copy(alpha = 0.94f),
        glassBorder = colorScheme.outline.copy(alpha = if (isDark) 0.55f else 0.7f),
        heroScrim = colorScheme.background,
        ambientGlowEnabled = ambientGlowEnabled
    )

    CompositionLocalProvider(LocalMayaColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MayaTypography,
            shapes = MayaShapes,
            content = content
        )
    }
}
