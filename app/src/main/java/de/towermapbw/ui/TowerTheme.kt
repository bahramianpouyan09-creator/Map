package de.towermapbw.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val NightScheme = darkColorScheme(
    primary = Color(0xFF58D9E8),
    onPrimary = Color(0xFF04252A),
    primaryContainer = Color(0xFF15343A),
    secondary = Color(0xFF72B8FF),
    secondaryContainer = Color(0xFF1A3045),
    tertiary = Color(0xFFF0BC67),
    background = Color(0xFF080D12),
    surface = Color(0xFF10181F),
    surfaceVariant = Color(0xFF1B2931),
    onSurface = Color(0xFFE7F0F3),
    onSurfaceVariant = Color(0xFFA8B7BE),
    outline = Color(0xFF33464F),
    error = Color(0xFFFF7777)
)

private val DayScheme = lightColorScheme(
    primary = Color(0xFF007E91),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD8F3F4),
    secondary = Color(0xFF176CB5),
    secondaryContainer = Color(0xFFDCEBFA),
    tertiary = Color(0xFF906019),
    background = Color(0xFFF3F7F8),
    surface = Color.White,
    surfaceVariant = Color(0xFFE4ECEF),
    onSurface = Color(0xFF152329),
    onSurfaceVariant = Color(0xFF455A62),
    outline = Color(0xFFB4C4C8)
)

private val TowerTypography = Typography(
    headlineSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 27.sp, lineHeight = 33.sp, letterSpacing = 0.sp),
    titleLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 21.sp, lineHeight = 27.sp, letterSpacing = 0.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 23.sp, letterSpacing = 0.sp),
    titleSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 21.sp, letterSpacing = 0.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.sp),
    labelSmall = TextStyle(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Medium, fontSize = 10.sp, lineHeight = 14.sp, letterSpacing = 0.sp)
)

@Composable
fun SidequestMapTheme(dark: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (dark) NightScheme else DayScheme, typography = TowerTypography, content = content)
}

fun heightColor(height: Double?): String = when {
    height == null -> "#8A969D"
    height < 20.0 -> "#32C878"
    height < 50.0 -> "#F4D44D"
    height < 100.0 -> "#F19A38"
    height <= 150.0 -> "#E95454"
    else -> "#A477EF"
}