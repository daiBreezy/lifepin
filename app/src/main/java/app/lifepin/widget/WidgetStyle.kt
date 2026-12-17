package app.lifepin.widget

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import androidx.compose.ui.graphics.Color
import java.io.File

/** สีของ Widget ตามธีมของแอป ชุดเดียวกับ Prototype */
data class WidgetColors(val bg: Color, val text: Color, val muted: Color, val primary: Color, val onPrimary: Color, val line: Color) {
    companion object {
        private val Dark = WidgetColors(Color(0xFF18191D), Color(0xFFD4D6DA), Color(0xBFD4D6DA), Color(0xFF3DF5B0), Color(0xFF00261B), Color(0x14FFFFFF))
        private val Light = WidgetColors(Color(0xFFF2F7F5), Color(0xFF16201C), Color(0xB816201C), Color(0xFF00795A), Color(0xFFDDE0E3), Color(0x1F16201C))

        /** บนพื้นรูปถ่ายใช้ตัวหนังสือสีอ่อนเสมอ */
        fun of(dark: Boolean, onPhoto: Boolean): WidgetColors {
            val base = if (dark) Dark else Light
            return if (onPhoto) base.copy(text = Color(0xFFDDE0E3), muted = Color(0xFFDDDDDD), line = Color(0x24FFFFFF)) else base
        }
    }
}

/** ย่อรูปแล้วไล่สีดำทับ (บนเข้ม ล่างจาง) ให้ตัวหนังสืออ่านออก คืน null ถ้าเปิดรูปไม่ได้ */
fun widgetBackground(file: File): Bitmap? = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.path, bounds)
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 480) sample *= 2
    val source = BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample })
    val out = source.copy(Bitmap.Config.ARGB_8888, true)
    val paint = Paint()
    paint.shader = LinearGradient(
        0f, 0f, 0f, out.height.toFloat(),
        intArrayOf(0xC7000000.toInt(), 0x80000000.toInt(), 0x40000000),
        floatArrayOf(0f, .55f, 1f),
        Shader.TileMode.CLAMP,
    )
    Canvas(out).drawRect(0f, 0f, out.width.toFloat(), out.height.toFloat(), paint)
    out
}.getOrNull()
