package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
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

@Immutable
data class MentorExtendedColors(
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val headerNavy: Color,
    val headerOnNavy: Color
)

val LocalMentorColors = staticCompositionLocalOf {
    MentorExtendedColors(
        success = SemanticSuccess,
        successContainer = SemanticSuccessBgLight,
        warning = SemanticWarning,
        warningContainer = SemanticWarningBgLight,
        danger = SemanticError,
        dangerContainer = SemanticErrorBgLight,
        info = SemanticInfo,
        infoContainer = SemanticInfoBgLight,
        headerNavy = FabNavy,
        headerOnNavy = Color.White
    )
}

private val LightColors = lightColorScheme(
    primary = FabNavy,
    onPrimary = Color.White,
    primaryContainer = FabSkyContainerLight,
    onPrimaryContainer = FabNavyDark,
    secondary = FabSky,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDCEEFB),
    onSecondaryContainer = FabNavy,
    tertiary = SemanticInfo,
    onTertiary = Color.White,
    tertiaryContainer = SemanticInfoBgLight,
    onTertiaryContainer = Color(0xFF1E1B4B),
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = SemanticError,
    onError = Color.White,
    errorContainer = SemanticErrorBgLight,
    onErrorContainer = Color(0xFF881337)
)

private val DarkColors = darkColorScheme(
    primary = FabSkyBright,
    onPrimary = Color(0xFF041C32),
    primaryContainer = FabSkyContainerDark,
    onPrimaryContainer = Color(0xFFBAE6FD),
    secondary = Color(0xFF7DD3FC),
    onSecondary = Color(0xFF05243D),
    secondaryContainer = Color(0xFF163554),
    onSecondaryContainer = Color(0xFFE0F2FE),
    tertiary = SemanticInfoDark,
    onTertiary = Color(0xFF101338),
    tertiaryContainer = SemanticInfoBgDark,
    onTertiaryContainer = Color(0xFFE0E7FF),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = SemanticErrorDark,
    onError = Color(0xFF4C0519),
    errorContainer = SemanticErrorBgDark,
    onErrorContainer = Color(0xFFFFD6DD)
)

private val MentorShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MentorEaoapTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    val extendedColors = if (darkTheme) {
        MentorExtendedColors(
            success = SemanticSuccessDark,
            successContainer = SemanticSuccessBgDark,
            warning = SemanticWarningDark,
            warningContainer = SemanticWarningBgDark,
            danger = SemanticErrorDark,
            dangerContainer = SemanticErrorBgDark,
            info = SemanticInfoDark,
            infoContainer = SemanticInfoBgDark,
            headerNavy = FabNavyDark,
            headerOnNavy = Color(0xFFF8FAFC)
        )
    } else {
        MentorExtendedColors(
            success = SemanticSuccess,
            successContainer = SemanticSuccessBgLight,
            warning = SemanticWarning,
            warningContainer = SemanticWarningBgLight,
            danger = SemanticError,
            dangerContainer = SemanticErrorBgLight,
            info = SemanticInfo,
            infoContainer = SemanticInfoBgLight,
            headerNavy = FabNavy,
            headerOnNavy = Color.White
        )
    }

    CompositionLocalProvider(LocalMentorColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MentorTypography,
            shapes = MentorShapes,
            content = content
        )
    }
}
