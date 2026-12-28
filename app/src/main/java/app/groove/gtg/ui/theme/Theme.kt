package app.groove.gtg.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Solo Leveling inspired crisp Hunter System palette
val SystemAzure = Color(0xFF38BDF8)
val SystemAzureDeep = Color(0xFF0284C7)
val SystemAzureBg = Color(0xFF0F2940)
val QuestEmerald = Color(0xFF22C55E)
val QuestEmeraldDeep = Color(0xFF16A34A)
val QuestEmeraldBg = Color(0xFF103121)
val RecoveryAmber = Color(0xFFF59E0B)
val RecoveryAmberBg = Color(0xFF36250B)
val RankViolet = Color(0xFFA78BFA)

val ObsidianCanvas = Color(0xFF0B0F17)
val PanelDark = Color(0xFF121926)
val PanelDarkElevated = Color(0xFF1A2436)
val InkLight = Color(0xFFF1F5F9)
val MutedSteel = Color(0xFF8FA1B8)
val BorderDark = Color(0xFF22314A)

val CrispLightCanvas = Color(0xFFF4F7FB)
val PanelLight = Color(0xFFFFFFFF)
val PanelLightSubtle = Color(0xFFE9EFF6)
val InkDark = Color(0xFF0F172A)
val MutedLight = Color(0xFF64748B)
val BorderLight = Color(0xFFDCE4EE)

private val HunterDarkColorScheme = darkColorScheme(
    primary = SystemAzure,
    onPrimary = Color(0xFF041D2E),
    primaryContainer = SystemAzureBg,
    onPrimaryContainer = Color(0xFFBAE6FD),
    secondary = QuestEmerald,
    onSecondary = Color(0xFF052412),
    secondaryContainer = QuestEmeraldBg,
    onSecondaryContainer = Color(0xFFBBF7D0),
    tertiary = RecoveryAmber,
    onTertiary = Color(0xFF2B1800),
    tertiaryContainer = RecoveryAmberBg,
    onTertiaryContainer = Color(0xFFFDE68A),
    background = ObsidianCanvas,
    onBackground = InkLight,
    surface = PanelDark,
    onSurface = InkLight,
    surfaceVariant = PanelDarkElevated,
    onSurfaceVariant = MutedSteel,
    outlineVariant = BorderDark
)

private val HunterLightColorScheme = lightColorScheme(
    primary = SystemAzureDeep,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0F2FE),
    onPrimaryContainer = Color(0xFF0C4A6E),
    secondary = QuestEmeraldDeep,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDCFCE7),
    onSecondaryContainer = Color(0xFF14532D),
    tertiary = Color(0xFFD97706),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF78350F),
    background = CrispLightCanvas,
    onBackground = InkDark,
    surface = PanelLight,
    onSurface = InkDark,
    surfaceVariant = PanelLightSubtle,
    onSurfaceVariant = MutedLight,
    outlineVariant = BorderLight
)

private val GrooveTypography = Typography(
    displaySmall = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 42.sp,
        lineHeight = 46.sp,
        letterSpacing = (-1).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.5.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.4.sp
    )
)

@Composable
fun GrooveTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) HunterDarkColorScheme else HunterLightColorScheme,
        typography = GrooveTypography,
        content = content
    )
}
