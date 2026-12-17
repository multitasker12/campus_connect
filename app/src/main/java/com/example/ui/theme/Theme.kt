package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val WhitePinkBackgroundBrush: Brush
    @Composable
    get() = if (isSystemInDarkTheme()) {
        Brush.verticalGradient(
            colors = listOf(DeepPlumBg, DeepPlumCard, DeepPlumBg)
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(PureWhite, BlushTint, SoftPinkWash)
        )
    }

private val DarkColorScheme = darkColorScheme(
    primary = RoseLight,
    onPrimary = DeepPlumBg,
    primaryContainer = Color(0xFF4B213A),
    onPrimaryContainer = Color(0xFFFFD9E5),
    secondary = BlushLight,
    onSecondary = Color(0xFF3E1125),
    secondaryContainer = Color(0xFF56233A),
    onSecondaryContainer = Color(0xFFFFDCE6),
    tertiary = SageLight,
    onTertiary = Color(0xFF003828),
    tertiaryContainer = Color(0xFF0C513C),
    onTertiaryContainer = Color(0xFFA7F3D7),
    background = DeepPlumBg,
    onBackground = PearlText,
    surface = DeepPlumCard,
    onSurface = PearlText,
    surfaceVariant = DeepPlumElevated,
    onSurfaceVariant = MutedRoseText,
    outline = Color(0xFF4D3549),
    outlineVariant = Color(0xFF362433)
)

private val LightColorScheme = lightColorScheme(
    primary = DeepRoseAccent,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDFE9),
    onPrimaryContainer = Color(0xFF4A0D23),
    secondary = RosePlumInk,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF6E6EE),
    onSecondaryContainer = RosePlumInk,
    tertiary = SageEmerald,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD9F5EA),
    onTertiaryContainer = Color(0xFF0A4933),
    background = PureWhite,
    onBackground = RosePlumInk,
    surface = RoseCard,
    onSurface = RosePlumInk,
    surfaceVariant = SoftPinkWash,
    onSurfaceVariant = PlumMuted,
    outline = SoftRoseOutline,
    outlineVariant = Color(0xFFF2DCE5)
)

val CampusShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun CampusConnectTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = CampusTypography,
        shapes = CampusShapes,
        content = content
    )
}
