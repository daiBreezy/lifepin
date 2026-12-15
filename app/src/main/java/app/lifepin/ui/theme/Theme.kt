package app.lifepin.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// ค่าชั่วคราวของเฟส 0 — โทนมืดเป็นหลัก สีเน้นเดียว (มิ้นต์) จะปรับละเอียดในเฟส 5
private val Accent = Color(0xFF3DF5B0)

private val DarkColors = darkColorScheme(
    primary = Accent,
    onPrimary = Color(0xFF00382A),
    background = Color(0xFF000000),
    onBackground = Color(0xFFEDEDED),
    surface = Color(0xFF111111),
    onSurface = Color(0xFFEDEDED),
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF006C4E),
    background = Color(0xFFFAFAFA),
    surface = Color(0xFFFFFFFF),
)

@Composable
fun LifePinTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
