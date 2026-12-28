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

private val LightColorScheme = lightColorScheme(
    primary = AegeanTeal,
    onPrimary = Color.White,
    primaryContainer = AegeanTealContainer,
    onPrimaryContainer = OnAegeanTealContainer,
    secondary = OudAmber,
    onSecondary = Color.White,
    secondaryContainer = OudAmberContainer,
    onSecondaryContainer = OnOudAmberContainer,
    tertiary = ConservatoryEmerald,
    onTertiary = Color.White,
    tertiaryContainer = ConservatoryEmeraldContainer,
    onTertiaryContainer = OnConservatoryEmeraldContainer,
    error = AlertCrimson,
    onError = Color.White,
    errorContainer = AlertCrimsonContainer,
    onErrorContainer = OnAlertCrimsonContainer,
    background = ParchmentLight,
    onBackground = EspressoInk,
    surface = ParchmentSurface,
    onSurface = EspressoInk,
    surfaceVariant = ParchmentSurfaceVariant,
    onSurfaceVariant = EspressoMuted,
    outline = ParchmentOutline,
    outlineVariant = ParchmentOutlineVariant
)

private val DarkColorScheme = darkColorScheme(
    primary = TealDarkPrimary,
    onPrimary = Color(0xFF002F38),
    primaryContainer = TealDarkContainer,
    onPrimaryContainer = OnTealDarkContainer,
    secondary = AmberDarkSecondary,
    onSecondary = Color(0xFF471F04),
    secondaryContainer = AmberDarkContainer,
    onSecondaryContainer = OnAmberDarkContainer,
    tertiary = EmeraldDarkTertiary,
    onTertiary = Color(0xFF003320),
    tertiaryContainer = EmeraldDarkContainer,
    onTertiaryContainer = OnEmeraldDarkContainer,
    error = ErrorDark,
    onError = Color(0xFF4F0E09),
    errorContainer = ErrorDarkContainer,
    onErrorContainer = Color(0xFFFFDAD6),
    background = WalnutDark,
    onBackground = IvoryInk,
    surface = WalnutSurface,
    onSurface = IvoryInk,
    surfaceVariant = WalnutSurfaceVariant,
    onSurfaceVariant = IvoryMuted,
    outline = WalnutOutline,
    outlineVariant = WalnutOutlineVariant
)

val PerdeNotaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun PerdeNotaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    // Deliberately prioritize our warm conservatory palette over dynamic wallpaper tinting
    // so Western (Aegean Teal) and Turkish (Oud Amber) worlds stay distinct and harmonious.
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = PerdeNotaShapes,
        content = content
    )
}
