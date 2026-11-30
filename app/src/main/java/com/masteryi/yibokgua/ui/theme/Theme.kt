package com.masteryi.yibokgua.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography as MaterialTypography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.text.TextStyle
import com.masteryi.yibokgua.settings.ThemeMode

/**
 * 全域方框 Tokens：對齊墨紙系 [YiShape]。
 */
val YibokguaShapes = Shapes(
    extraSmall = YiShape.tiny,
    small = YiShape.small,
    medium = YiShape.medium,
    large = YiShape.large,
    extraLarge = YiShape.large
)

/**
 * 將墨紙色票映射到 Material3 角色。
 *
 * primary 保持墨色而非硃砂紅，避免全域元件誤用強調色；
 * 硃砂紅僅由首頁以 [YiColors] 顯式取用。
 */
private fun yiColorScheme(palette: YiPalette, dark: Boolean) = if (dark) {
    darkColorScheme(
        primary = palette.ink,
        onPrimary = palette.paper,
        primaryContainer = palette.paperMuted,
        onPrimaryContainer = palette.ink,
        secondary = palette.inkSecondary,
        onSecondary = palette.paper,
        secondaryContainer = palette.paperMuted,
        onSecondaryContainer = palette.ink,
        tertiary = palette.inkTertiary,
        onTertiary = palette.paper,
        tertiaryContainer = palette.paperMuted,
        onTertiaryContainer = palette.ink,
        background = palette.paper,
        onBackground = palette.ink,
        surface = palette.paperElevated,
        onSurface = palette.ink,
        surfaceVariant = palette.paperMuted,
        onSurfaceVariant = palette.inkSecondary,
        surfaceTint = palette.ink,
        inverseSurface = palette.ink,
        inverseOnSurface = palette.paper,
        inversePrimary = palette.paper,
        outline = palette.outline,
        outlineVariant = palette.outlineVariant,
        scrim = palette.ink.copy(alpha = 0.6f),
        error = palette.inkSecondary,
        onError = palette.paper,
        errorContainer = palette.paperMuted,
        onErrorContainer = palette.ink
    )
} else {
    lightColorScheme(
        primary = palette.ink,
        onPrimary = palette.paper,
        primaryContainer = palette.paperMuted,
        onPrimaryContainer = palette.ink,
        secondary = palette.inkSecondary,
        onSecondary = palette.paper,
        secondaryContainer = palette.paperMuted,
        onSecondaryContainer = palette.ink,
        tertiary = palette.inkTertiary,
        onTertiary = palette.paper,
        tertiaryContainer = palette.paperMuted,
        onTertiaryContainer = palette.ink,
        background = palette.paper,
        onBackground = palette.ink,
        surface = palette.paperElevated,
        onSurface = palette.ink,
        surfaceVariant = palette.paperMuted,
        onSurfaceVariant = palette.inkSecondary,
        surfaceTint = palette.ink,
        inverseSurface = palette.ink,
        inverseOnSurface = palette.paper,
        inversePrimary = palette.paper,
        outline = palette.outline,
        outlineVariant = palette.outlineVariant,
        scrim = palette.ink.copy(alpha = 0.6f),
        error = palette.inkSecondary,
        onError = palette.paper,
        errorContainer = palette.paperMuted,
        onErrorContainer = palette.ink
    )
}

@Composable
fun YibokguaTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    fontSizeScale: Float = 1.0f,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val palette = remember(darkTheme) {
        if (darkTheme) YiDarkPalette else YiLightPalette
    }
    val colorScheme = remember(darkTheme) {
        yiColorScheme(palette, darkTheme)
    }
    val scaledTypography = remember(fontSizeScale) { yibokguaTypography(fontSizeScale) }
    val motion = remember { ZenMotion() }
    CompositionLocalProvider(
        LocalYiColors provides palette,
        LocalMotion provides motion
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = scaledTypography,
            shapes = YibokguaShapes,
            content = content
        )
    }
}

/** 全域統一使用系統字型，並依倍率縮放所有字級。 */
private fun yibokguaTypography(scale: Float): MaterialTypography {
    val base = MaterialTypography()
    fun TextStyle.scaled() = copy(
        fontFamily = YiType.fontFamily,
        fontSize = fontSize * scale
    )
    return MaterialTypography(
        displayLarge = base.displayLarge.scaled(),
        displayMedium = base.displayMedium.scaled(),
        displaySmall = base.displaySmall.scaled(),
        headlineLarge = base.headlineLarge.scaled(),
        headlineMedium = base.headlineMedium.scaled(),
        headlineSmall = base.headlineSmall.scaled(),
        titleLarge = base.titleLarge.scaled(),
        titleMedium = base.titleMedium.scaled(),
        titleSmall = base.titleSmall.scaled(),
        bodyLarge = base.bodyLarge.scaled(),
        bodyMedium = base.bodyMedium.scaled(),
        bodySmall = base.bodySmall.scaled(),
        labelLarge = base.labelLarge.scaled(),
        labelMedium = base.labelMedium.scaled(),
        labelSmall = base.labelSmall.scaled()
    )
}
