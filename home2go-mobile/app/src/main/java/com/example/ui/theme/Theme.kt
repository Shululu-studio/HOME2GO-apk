package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class Home2GoExtendedColors(
    val deepWell: Color = DeepWell,
    val border: Color = BorderLine,
    val cyan: Color = PrimaryCyan,
    val orange: Color = ActionOrange,
    val textPrimary: Color = TextPrimary,
    val textSecondary: Color = TextSecondary
)

val LocalHome2GoColors = staticCompositionLocalOf { Home2GoExtendedColors() }

private val Home2GoColorScheme = darkColorScheme(
    primary = PrimaryCyan,
    onPrimary = BackgroundCanvas,
    primaryContainer = DeepWell,
    onPrimaryContainer = PrimaryCyan,
    secondary = ActionOrange,
    onSecondary = TextPrimary,
    secondaryContainer = DeepWell,
    onSecondaryContainer = ActionOrange,
    tertiary = PrimaryCyan,
    onTertiary = BackgroundCanvas,
    background = BackgroundCanvas,
    onBackground = TextPrimary,
    surface = CardSurface,
    onSurface = TextPrimary,
    surfaceVariant = DeepWell,
    onSurfaceVariant = TextSecondary,
    outline = BorderLine,
    outlineVariant = BorderLine,
    error = ActionOrange,
    onError = TextPrimary,
    errorContainer = DeepWell,
    onErrorContainer = ActionOrange
)

private val Home2GoShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun Home2GoTheme(
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalHome2GoColors provides Home2GoExtendedColors()) {
        MaterialTheme(
            colorScheme = Home2GoColorScheme,
            typography = Home2GoTypography,
            shapes = Home2GoShapes,
            content = content
        )
    }
}

object Home2GoTokens {
    val colors: Home2GoExtendedColors
        @Composable get() = LocalHome2GoColors.current
}
