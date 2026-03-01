package org.ichoose.app.core.design

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import org.ichoose.app.core.design.tokens.ColorTokens
import org.ichoose.app.core.design.tokens.IchscoTypography
import org.ichoose.app.core.design.tokens.ShapeTokens

private val LightColors = lightColorScheme(
    primary = ColorTokens.BrandPrimary,
    onPrimary = ColorTokens.White,
    primaryContainer = ColorTokens.BrandLight,
    onPrimaryContainer = ColorTokens.Neutral800,
    secondary = ColorTokens.BrandYellow,
    onSecondary = ColorTokens.White,
    tertiary = ColorTokens.BrandRed,
    onTertiary = ColorTokens.White,
    background = ColorTokens.Neutral100,
    onBackground = ColorTokens.Neutral900,
    surface = ColorTokens.White,
    onSurface = ColorTokens.Neutral900,
    surfaceVariant = ColorTokens.Neutral50,
    onSurfaceVariant = ColorTokens.Neutral600,
    outline = ColorTokens.Neutral300,
    error = ColorTokens.Danger,
    onError = ColorTokens.White,
    errorContainer = ColorTokens.BrandRedSoft,
    onErrorContainer = ColorTokens.Neutral900,
)

private val DarkColors = darkColorScheme(
    primary = ColorTokens.BrandLighter,
    onPrimary = Color(0xFF3F2400),
    secondary = Color(0xFFD1D5DB),
    onSecondary = Color(0xFF111827),
    tertiary = Color(0xFF86EFAC),
    onTertiary = Color(0xFF052E16),
    background = Color(0xFF111827),
    onBackground = Color(0xFFE5E7EB),
    surface = Color(0xFF1F2937),
    onSurface = Color(0xFFE5E7EB),
    surfaceVariant = Color(0xFF374151),
    onSurfaceVariant = Color(0xFFE5E7EB),
    outline = Color(0xFF6B7280),
    error = Color(0xFFFCA5A5),
    onError = Color(0xFF450A0A),
)

@Immutable
data class SemanticColors(
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val muted: Color,
    val mutedContainer: Color,
)

private val LocalSemanticColors = staticCompositionLocalOf {
    SemanticColors(
        success = ColorTokens.Success,
        successContainer = ColorTokens.SuccessContainer,
        warning = ColorTokens.Warning,
        warningContainer = ColorTokens.WarningContainer,
        danger = ColorTokens.Danger,
        dangerContainer = ColorTokens.DangerContainer,
        info = ColorTokens.Info,
        infoContainer = ColorTokens.InfoContainer,
        muted = ColorTokens.Neutral600,
        mutedContainer = ColorTokens.Neutral100,
    )
}

object IchscoThemeTokens {
    val semantic: SemanticColors
        @Composable
        get() = LocalSemanticColors.current
}

@Composable
fun IchscoTheme(content: @Composable () -> Unit) {
    val isDark = isSystemInDarkTheme()
    val colors = if (isDark) DarkColors else LightColors

    MaterialTheme(
        colorScheme = colors,
        typography = IchscoTypography,
        shapes = androidx.compose.material3.Shapes(
            small = ShapeTokens.Sm,
            medium = ShapeTokens.Md,
            large = ShapeTokens.Lg,
        ),
        content = content,
    )
}
