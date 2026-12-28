package app.groove.gtg.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val ForestGreen = Color(0xFF1B6B4A)
val MintGlow = Color(0xFF6BD4A2)
val SoftSage = Color(0xFFE3F2EA)
val DeepPine = Color(0xFF0E3E2A)
val WarmAmber = Color(0xFFC87A19)
val SoftAmber = Color(0xFFFCF0DC)
val WarmCanvas = Color(0xFFF7F7F5)
val SurfaceWhite = Color(0xFFFFFFFF)
val SlateInk = Color(0xFF191D1A)
val MutedSlate = Color(0xFF5D6660)
val HairlineLight = Color(0xFFE3E6E2)

val DarkCanvas = Color(0xFF101412)
val DarkSurface = Color(0xFF181E1B)
val DarkSurfaceElevated = Color(0xFF212925)
val DarkInk = Color(0xFFECF1ED)
val DarkMuted = Color(0xFF9EA9A2)
val DarkHairline = Color(0xFF2C3630)

private val LightColorScheme = lightColorScheme(
    primary = ForestGreen,
    onPrimary = Color.White,
    primaryContainer = SoftSage,
    onPrimaryContainer = DeepPine,
    secondary = WarmAmber,
    onSecondary = Color.White,
    secondaryContainer = SoftAmber,
    onSecondaryContainer = Color(0xFF5E3700),
    background = WarmCanvas,
    onBackground = SlateInk,
    surface = SurfaceWhite,
    onSurface = SlateInk,
    surfaceVariant = Color(0xFFECEFE9),
    onSurfaceVariant = MutedSlate,
    outlineVariant = HairlineLight
)

private val DarkColorScheme = darkColorScheme(
    primary = MintGlow,
    onPrimary = Color(0xFF072B1C),
    primaryContainer = Color(0xFF174934),
    onPrimaryContainer = Color(0xFFBFF0D7),
    secondary = Color(0xFFF0B35B),
    onSecondary = Color(0xFF3E2400),
    secondaryContainer = Color(0xFF4A3110),
    onSecondaryContainer = Color(0xFFFFDDA9),
    background = DarkCanvas,
    onBackground = DarkInk,
    surface = DarkSurface,
    onSurface = DarkInk,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkMuted,
    outlineVariant = DarkHairline
)

private val GrooveTypography = Typography(
    displaySmall = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 40.sp,
        lineHeight = 44.sp,
        letterSpacing = (-1).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.3).sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp
    )
)

@Composable
fun GrooveTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = GrooveTypography,
        content = content
    )
}
