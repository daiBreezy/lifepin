package app.lifepin.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** สีเสริมที่ Material ไม่มีให้ ตามดีไซน์ Prototype */
@Immutable
data class LifePinColors(
    val card: Color,
    val cardAlt: Color,
    val line: Color,
    val muted: Color,
    val warn: Color,
    val accent: Color,
    val onAccent: Color,
)

val LocalLifePinColors = staticCompositionLocalOf {
    LifePinColors(Color.Unspecified, Color.Unspecified, Color.Unspecified, Color.Unspecified, Color.Unspecified, Color.Unspecified, Color.Unspecified)
}

/** พื้นหลังไม่ใช้ดำสนิทหรือขาวสุด สีเน้นเดียว (มิ้นต์) */
private val DarkPalette = LifePinColors(
    card = Color(0xFF18191D),
    cardAlt = Color(0xFF212329),
    line = Color(0x17FFFFFF),
    muted = Color(0xFFA0A3AB),
    warn = Color(0xFFFFB454),
    accent = Color(0xFF3DF5B0),
    onAccent = Color(0xFF00261B),
)

private val LightPalette = LifePinColors(
    card = Color(0xFFF4F5F7),
    cardAlt = Color(0xFFDEE1E5),
    line = Color(0x1A000000),
    muted = Color(0xFF565B63),
    warn = Color(0xFFA84300),
    accent = Color(0xFF00835C),
    onAccent = Color(0xFFFFFFFF),
)

private val DarkColors = darkColorScheme(
    primary = DarkPalette.accent,
    onPrimary = DarkPalette.onAccent,
    background = Color(0xFF101114),
    onBackground = Color(0xFFF2F2F2),
    surface = DarkPalette.card,
    onSurface = Color(0xFFF2F2F2),
    surfaceVariant = DarkPalette.cardAlt,
    onSurfaceVariant = DarkPalette.muted,
    outlineVariant = DarkPalette.line,
)

private val LightColors = lightColorScheme(
    primary = LightPalette.accent,
    onPrimary = LightPalette.onAccent,
    background = Color(0xFFE9EBEE),
    onBackground = Color(0xFF111214),
    surface = LightPalette.card,
    onSurface = Color(0xFF111214),
    surfaceVariant = LightPalette.cardAlt,
    onSurfaceVariant = LightPalette.muted,
    outlineVariant = LightPalette.line,
)

/** ตัวบางแบบมินิมอล: เนื้อความ Light, หัวข้อ Normal */
private val LifePinTypography = Typography(
    displaySmall = TextStyle(fontSize = 34.sp, fontWeight = FontWeight.Normal, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Normal),
    titleLarge = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.Normal),
    titleMedium = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.Normal),
    bodyLarge = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.Light, lineHeight = 25.sp),
    bodyMedium = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Light),
    bodySmall = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Light),
    labelLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal),
    labelMedium = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Normal, letterSpacing = 0.8.sp),
    labelSmall = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Light),
)

object LifePinTheme {
    val colors: LifePinColors
        @Composable get() = LocalLifePinColors.current
}

@Composable
fun LifePinTheme(
    dark: Boolean = true,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalLifePinColors provides if (dark) DarkPalette else LightPalette) {
        MaterialTheme(
            colorScheme = if (dark) DarkColors else LightColors,
            typography = LifePinTypography,
            content = content,
        )
    }
}
