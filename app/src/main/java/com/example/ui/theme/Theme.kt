package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.domain.model.ThemeMode

private val AquaLightColorScheme = lightColorScheme(
    primary = AquaPrimaryBlue,
    onPrimary = Color.White,
    primaryContainer = AquaLightBlue,
    onPrimaryContainer = AquaDeepBlue,
    secondary = AquaSecondaryCyan,
    onSecondary = Color.White,
    secondaryContainer = AquaCyanTint,
    onSecondaryContainer = Color(0xFF004E5A),
    tertiary = AquaSuccessGreen,
    onTertiary = Color.White,
    tertiaryContainer = AquaSuccessTint,
    onTertiaryContainer = Color(0xFF19531C),
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    error = AquaCoral,
    onError = Color.White
)

private val AquaDarkColorScheme = darkColorScheme(
    primary = Color(0xFF54B2FF),
    onPrimary = Color(0xFF002B4D),
    primaryContainer = Color(0xFF144272),
    onPrimaryContainer = Color(0xFFD6EEFF),
    secondary = Color(0xFF39D7EC),
    onSecondary = Color(0xFF00363E),
    secondaryContainer = Color(0xFF0B4E5C),
    onSecondaryContainer = Color(0xFFCFF7FC),
    tertiary = Color(0xFF66D16B),
    onTertiary = Color(0xFF09390C),
    tertiaryContainer = Color(0xFF1C4E20),
    onTertiaryContainer = Color(0xFFDDF5DF),
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    error = Color(0xFFFF7A76),
    onError = Color(0xFF4C0808)
)

val AquaShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun AquaTrackTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (isDark) AquaDarkColorScheme else AquaLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AquaTypography,
        shapes = AquaShapes,
        content = content
    )
}
