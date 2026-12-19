package app.lifepin.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalView
import androidx.core.view.drawToBitmap
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

/** เปลี่ยนธีมแบบน้ำไหลออกจากจุดที่กด: จับภาพหน้าจอเดิมไว้ แล้วเจาะรูคลื่นขยายออกให้เห็นธีมใหม่ข้างใต้ */
class ThemeReveal(val start: (center: Offset, apply: () -> Unit) -> Unit)

val LocalThemeReveal = staticCompositionLocalOf { ThemeReveal { _, apply -> apply() } }

@Composable
fun ThemeRevealHost(content: @Composable (ThemeReveal) -> Unit) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    var snapshot by remember { mutableStateOf<ImageBitmap?>(null) }
    var center by remember { mutableStateOf(Offset.Zero) }
    val progress = remember { Animatable(0f) }
    var time by remember { mutableStateOf(0f) }
    val reveal = remember {
        ThemeReveal { at, apply ->
            if (snapshot != null) {
                apply()
                return@ThemeReveal
            }
            val shot = runCatching { view.rootView.drawToBitmap().asImageBitmap() }.getOrNull()
            if (shot == null) {
                apply()
                return@ThemeReveal
            }
            scope.launch {
                center = at
                progress.snapTo(0f)
                snapshot = shot
                withFrameNanos { }
                apply()
                // รอให้ธีมใหม่วาดเสร็จก่อนเริ่มเปิด
                withFrameNanos { }
                withFrameNanos { }
                progress.animateTo(1f, tween(2600, easing = CubicBezierEasing(.3f, 0f, .25f, 1f))) { time = value * 2.6f }
                snapshot = null
            }
        }
    }
    content(reveal)
    val shot = snapshot
    if (shot != null) {
        Canvas(Modifier.fillMaxSizeCompat()) {
            val p = progress.value
            val far = hypot(max(center.x, size.width - center.x), max(center.y, size.height - center.y)) * 1.25f
            val e = 1f - Math.pow((1f - p).toDouble(), 2.2).toFloat()
            val env = sin(PI.toFloat() * p)
            val n = 160
            val path = Path()
            for (i in 0 until n) {
                val th = i.toFloat() / n * 2f * PI.toFloat()
                val wave = sin(th * 3 + time * 3f) * .10f + sin(th * 5 - time * 4.2f) * .07f + sin(th * 8 + time * 5f) * .04f
                val r = far * e * (1f + wave * env * 2f)
                val x = center.x + cos(th) * r
                val y = center.y + sin(th) * r
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            clipPath(path, ClipOp.Difference) {
                drawImage(shot)
            }
        }
    }
}

private fun Modifier.fillMaxSizeCompat(): Modifier = this.then(Modifier.fillMaxSize())
