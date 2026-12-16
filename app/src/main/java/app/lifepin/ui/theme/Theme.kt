package app.lifepin.ui.theme

import androidx.compose.material3.LocalContentColor
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import android.content.res.Resources
import android.graphics.Typeface
import android.graphics.fonts.FontStyle
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.TextUnit
import app.lifepin.R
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
    onBackground = Color(0xFFD4D6DA),
    surface = DarkPalette.card,
    onSurface = Color(0xFFD4D6DA),
    surfaceVariant = DarkPalette.cardAlt,
    onSurfaceVariant = DarkPalette.muted,
    outlineVariant = DarkPalette.line,
    surfaceContainer = Color(0xFF1C1D22),
    surfaceContainerHigh = Color(0xFF1C1D22),
    surfaceContainerLow = Color(0xFF1C1D22),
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
    surfaceContainer = Color(0xFFF1F2F4),
    surfaceContainerHigh = Color(0xFFF1F2F4),
    surfaceContainerLow = Color(0xFFF1F2F4),
)

/**
 * ฟอนต์เดียวกับ Prototype: Space Grotesk (อังกฤษ/ตัวเลข) ต่อด้วย Noto Sans Thai (ไทย)
 * การต่อฟอนต์สำรองเองทำได้ตั้งแต่ Android 10 เครื่องเก่ากว่าใช้ฟอนต์ระบบ
 */
private fun appFont(resources: Resources, weight: Int): FontFamily {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return FontFamily.Default
    fun family(id: Int) = android.graphics.fonts.FontFamily.Builder(
        android.graphics.fonts.Font.Builder(resources, id)
            .setFontVariationSettings("'wght' $weight")
            .setWeight(weight)
            .build(),
    ).build()
    val typeface = Typeface.CustomFallbackBuilder(family(R.font.space_grotesk))
        .addCustomFallback(family(R.font.noto_sans_thai))
        .setStyle(FontStyle(weight, FontStyle.FONT_SLANT_UPRIGHT))
        .build()
    return FontFamily(typeface)
}

/** ตัวบางแบบมินิมอล: เนื้อความ Light, หัวข้อ Normal */
private fun lifePinTypography(light: FontFamily, normal: FontFamily): Typography {
    fun thin(size: TextUnit, line: TextUnit = TextUnit.Unspecified) =
        TextStyle(fontFamily = light, fontWeight = FontWeight.Light, fontSize = size, lineHeight = line)
    fun regular(size: TextUnit, spacing: TextUnit = TextUnit.Unspecified) =
        TextStyle(fontFamily = normal, fontWeight = FontWeight.Normal, fontSize = size, letterSpacing = spacing)
    return Typography(
        displaySmall = regular(34.sp, (-0.5).sp),
        headlineMedium = regular(28.sp, (-0.5).sp),
        titleLarge = regular(26.sp),
        titleMedium = regular(17.sp),
        bodyLarge = thin(17.sp, 26.sp),
        bodyMedium = thin(15.sp),
        bodySmall = thin(13.sp),
        labelLarge = regular(14.sp),
        labelMedium = regular(13.sp, 0.8.sp),
        labelSmall = thin(12.sp),
    )
}

private val LocalBoldFamily = staticCompositionLocalOf<FontFamily> { FontFamily.Default }

object LifePinTheme {
    val colors: LifePinColors
        @Composable get() = LocalLifePinColors.current

    /** ฟอนต์ตัวหนา (ฟอนต์ที่ฝังไว้ไม่ทำตัวหนาให้เอง ต้องเลือกน้ำหนักตรงๆ) */
    val boldFamily: FontFamily
        @Composable get() = LocalBoldFamily.current
}

@Composable
fun LifePinTheme(
    dark: Boolean = true,
    content: @Composable () -> Unit,
) {
    val resources = LocalContext.current.resources
    val typography = remember(resources) { lifePinTypography(appFont(resources, 300), appFont(resources, 400)) }
    CompositionLocalProvider(
        LocalLifePinColors provides if (dark) DarkPalette else LightPalette,
        // ไม่มี Surface ครอบทั้งแอป ถ้าไม่กำหนด ข้อความที่ไม่ระบุสีจะเป็นสีดำ
        LocalBoldFamily provides remember(resources) { appFont(resources, 700) },
        LocalContentColor provides if (dark) DarkColors.onBackground else LightColors.onBackground,
    ) {
        MaterialTheme(
            colorScheme = if (dark) DarkColors else LightColors,
            typography = typography,
            shapes = Shapes(extraSmall = RoundedCornerShape(18.dp), extraLarge = RoundedCornerShape(24.dp)),
            content = content,
        )
    }
}
