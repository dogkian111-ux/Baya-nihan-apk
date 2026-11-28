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

private val LightCivicColorScheme = lightColorScheme(
    primary = ForestGreenPrimary,
    onPrimary = Color.White,
    primaryContainer = SageContainer,
    onPrimaryContainer = OnSageContainer,
    secondary = EmeraldSecondary,
    onSecondary = Color.White,
    secondaryContainer = CivicTealContainer,
    onSecondaryContainer = OnCivicTealContainer,
    tertiary = WarmGoldAccent,
    onTertiary = Color.White,
    tertiaryContainer = WarmGoldContainer,
    onTertiaryContainer = OnWarmGoldContainer,
    background = LightGrayBackground,
    onBackground = SlateOnSurface,
    surface = PureWhiteSurface,
    onSurface = SlateOnSurface,
    surfaceVariant = SoftGraySurfaceVariant,
    onSurfaceVariant = MutedSlateVariant,
    outline = HairlineOutline,
    outlineVariant = HairlineOutline,
    error = AlertRed,
    onError = Color.White,
    errorContainer = AlertRedContainer,
    onErrorContainer = OnAlertRedContainer
)

private val DarkCivicColorScheme = darkColorScheme(
    primary = DarkPrimaryGreen,
    onPrimary = DarkOnPrimary,
    primaryContainer = ForestGreenDark,
    onPrimaryContainer = SageContainer,
    secondary = Color(0xFF66BB6A),
    onSecondary = DarkOnPrimary,
    secondaryContainer = Color(0xFF134E4A),
    onSecondaryContainer = CivicTealContainer,
    tertiary = Color(0xFFFBBF24),
    onTertiary = Color(0xFF451A03),
    tertiaryContainer = Color(0xFF78350F),
    onTertiaryContainer = WarmGoldContainer,
    background = DarkBackground,
    onBackground = Color(0xFFE6ECE7),
    surface = DarkSurface,
    onSurface = Color(0xFFE6ECE7),
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFB3C0B6),
    outline = Color(0xFF394A3D),
    error = Color(0xFFEF9A9A),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

val BayanihanShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BayanihanTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkCivicColorScheme else LightCivicColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = BayanihanTypography,
        shapes = BayanihanShapes,
        content = content
    )
}
