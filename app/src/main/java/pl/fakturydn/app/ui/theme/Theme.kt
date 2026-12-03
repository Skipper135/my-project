package pl.fakturydn.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val BrandTeal = Color(0xFF0F5257)
val BrandTealDark = Color(0xFF0A3A3E)
val BrandTealContainer = Color(0xFFD4ECEE)
val BrandSecondary = Color(0xFF177E89)
val BrandSecondaryContainer = Color(0xFFD8F3F5)
val SurfaceBackground = Color(0xFFF5F7F8)
val SurfaceCard = Color(0xFFFFFFFF)
val OutlineSubtle = Color(0xFFDDE3E7)
val TextPrimary = Color(0xFF161E24)
val TextSecondary = Color(0xFF5A6772)

val StatusSafe = Color(0xFF157A46)
val StatusSafeBg = Color(0xFFE6F6ED)
val StatusWarning = Color(0xFFB56900)
val StatusWarningBg = Color(0xFFFFF4E0)
val StatusDanger = Color(0xFFB42318)
val StatusDangerBg = Color(0xFFFEECEC)
val StatusNeutral = Color(0xFF475467)
val StatusNeutralBg = Color(0xFFEAECF0)

private val LightColorScheme = lightColorScheme(
    primary = BrandTeal,
    onPrimary = Color.White,
    primaryContainer = BrandTealContainer,
    onPrimaryContainer = BrandTealDark,
    secondary = BrandSecondary,
    onSecondary = Color.White,
    secondaryContainer = BrandSecondaryContainer,
    onSecondaryContainer = BrandTealDark,
    background = SurfaceBackground,
    onBackground = TextPrimary,
    surface = SurfaceCard,
    onSurface = TextPrimary,
    surfaceVariant = Color(0xFFEBF0F2),
    onSurfaceVariant = TextSecondary,
    outline = OutlineSubtle,
    error = StatusDanger,
    onError = Color.White,
    errorContainer = StatusDangerBg,
    onErrorContainer = StatusDanger
)

private val AppTypography = Typography(
    headlineSmall = TextStyle(
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold,
        lineHeight = 28.sp,
        color = TextPrimary
    ),
    titleLarge = TextStyle(
        fontSize = 19.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 25.sp,
        color = TextPrimary
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 22.sp,
        color = TextPrimary
    ),
    bodyLarge = TextStyle(
        fontSize = 15.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 21.sp,
        color = TextPrimary
    ),
    bodyMedium = TextStyle(
        fontSize = 13.5.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 19.sp,
        color = TextSecondary
    ),
    labelLarge = TextStyle(
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 18.sp
    ),
    labelSmall = TextStyle(
        fontSize = 11.5.sp,
        fontWeight = FontWeight.Medium,
        lineHeight = 15.sp
    )
)

@Composable
fun FakturyDnTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = AppTypography,
        content = content
    )
}
