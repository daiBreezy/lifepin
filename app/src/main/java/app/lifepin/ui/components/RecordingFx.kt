package app.lifepin.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas as NativeCanvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** ภาพตอนอัดเสียง 5 แบบเดียวกับ Prototype สุ่มให้ครบทุกแบบก่อนวนซ้ำ */
private class Effect(val blur: Float, val pace: Float, val draw: NativeCanvas.(Float, Float, Float, Paint) -> Unit)

private object FxBag {
    private var bag = mutableListOf<Int>()
    private var last = -1

    fun next(count: Int): Int {
        if (bag.isEmpty()) {
            bag = (0 until count).shuffled().toMutableList()
            if (bag.last() == last) bag.add(0, bag.removeAt(bag.lastIndex))
        }
        last = bag.removeAt(bag.lastIndex)
        return last
    }
}

private fun rnd(n: Int): Float = (abs(sin(n * 127.1 + 311.7) * 43758.5453) % 1).toFloat()

private fun hsl(h: Float, s: Float, l: Float, a: Float): Int =
    ColorUtils.setAlphaComponent(ColorUtils.HSLToColor(floatArrayOf(h % 360f, s, l)), (a.coerceIn(0f, 1f) * 255).toInt())

/** วงแสงไล่จางจากกลาง */
private fun NativeCanvas.blob(cx: Float, cy: Float, r: Float, h: Float, a: Float, p: Paint) {
    p.style = Paint.Style.FILL
    p.color = -1
    p.shader = RadialGradient(cx, cy, r.coerceAtLeast(1f), hsl(h, .85f, .58f, a), hsl(h, .85f, .58f, 0f), Shader.TileMode.CLAMP)
    drawRect(cx - r, cy - r, cx + r, cy + r, p)
    p.shader = null
}

private val Effects = listOf(
    // แสงเหนือ
    Effect(34f, .3f) { w, h, t, p ->
        for (k in 0..3) {
            val path = Path()
            path.moveTo(0f, h)
            var i = 0f
            while (i <= w + 20) {
                path.lineTo(i, h * (.3f + k * .16f) + sin(i / 90 + t * (1 + k * .3f) + k * 2) * 60 + sin(i / 47 - t * 1.4f) * 30)
                i += 20
            }
            path.lineTo(w, h)
            path.close()
            p.style = Paint.Style.FILL
            p.color = hsl(135f + k * 18, .8f, (52 - k * 4) / 100f, .34f)
            drawPath(path, p)
        }
    },
    // ดวงแสง
    Effect(26f, .55f) { w, h, t, p ->
        p.xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
        for (k in 0..10) {
            val cx = w * (rnd(k) + .16f * sin(t * (.5f + rnd(k + 9)) + k))
            val cy = h * (rnd(k + 20) + .12f * cos(t * (.4f + rnd(k + 5)) + k * 2))
            blob(cx, cy, 60 + rnd(k + 3) * 110, 130 + rnd(k + 7) * 60, .45f, p)
        }
    },
    // คลื่นวง (ออกจากปุ่มไมค์)
    Effect(18f, .17f) { w, h, t, p ->
        val cx = w - 78
        val cy = h - 148
        val reach = hypot(cx, cy) + 40
        blob(cx, cy, 220f, 155f, .5f, p)
        for (k in 0..6) {
            val phase = (t * .32f + k / 7f) % 1
            p.style = Paint.Style.STROKE
            p.strokeWidth = 3 + phase * 26
            p.color = hsl(145f + k * 5, .85f, .6f, .6f * (1 - phase))
            drawCircle(cx, cy, 30 + phase * reach, p)
        }
    },
    // ละอองลอย
    Effect(12f, .35f) { w, h, t, p ->
        blob(w / 2, h + 40, h * .6f, 155f, .5f, p)
        for (k in 0..109) {
            val phase = (rnd(k) + t * (.06f + rnd(k + 1) * .14f)) % 1
            p.style = Paint.Style.FILL
            p.color = hsl(135 + rnd(k + 4) * 45, .9f, .68f, .85f * sin(PI.toFloat() * phase))
            drawCircle(rnd(k + 2) * w + sin(t * 2 + k) * 14, h - phase * (h + 30), 6 + rnd(k + 3) * 11, p)
        }
    },
    // วังวน
    Effect(30f, .27f) { w, h, t, p ->
        p.xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
        for (k in 0..35) {
            val a = k * .7f + t * (.9f - k * .012f)
            val r = 20f + k * 11
            blob(w / 2 + cos(a) * r, h * .48f + sin(a) * r * 1.25f, 40 + k * 2.2f, 135 + k * 1.8f, .3f, p)
        }
    },
)

/** พื้นเขียวรองทุกแบบ ให้สีเขียวกินพื้นที่ส่วนใหญ่ */
private fun NativeCanvas.wash(w: Float, h: Float, t: Float, p: Paint) {
    drawColor(hsl(150f, .4f, .07f, 1f))
    for (k in 0..2) {
        blob(
            w * (.5f + .42f * sin(t * (.35f + k * .11f) + k * 2.1f)),
            h * (.2f + k * .31f + .08f * cos(t * .4f + k)),
            w * .6f, 142f + k * 9, .35f, p,
        )
    }
}

/**
 * พื้นหลังตอนอัดเสียง เต็มจอ จางเข้า-ออก
 * วาดลงภาพขนาดเล็กแล้วขยาย จึงได้ความเบลอแม้บน Android ที่ไม่มีฟิลเตอร์เบลอ
 */
@Composable
fun RecordingBackground(active: Boolean, modifier: Modifier = Modifier) {
    var index by remember { mutableIntStateOf(0) }
    var time by remember { mutableLongStateOf(0L) }
    val alpha by animateFloatAsState(if (active) 1f else 0f, tween(1100), label = "fxAlpha")
    LaunchedEffect(active) { if (active) index = FxBag.next(Effects.size) }
    val visible = active || alpha > 0.001f
    LaunchedEffect(visible) {
        while (visible) withFrameNanos { time = it }
    }
    if (!visible) return
    val effect = Effects[index]
    // ขนาด 1 หน่วย = 1dp เหมือน px ของ Prototype
    val step = (effect.blur / 6f).coerceAtLeast(2f)
    val cache = remember { arrayOfNulls<Bitmap>(1) }
    val paint = remember { Paint(Paint.ANTI_ALIAS_FLAG) }
    val soften = if (Build.VERSION.SDK_INT >= 31) Modifier.blur((effect.blur / 2).dp) else Modifier
    Canvas(modifier.then(soften)) {
        val w = size.width / density
        val h = size.height / density
        val bw = (w / step).toInt().coerceAtLeast(1)
        val bh = (h / step).toInt().coerceAtLeast(1)
        val bitmap = cache[0]?.takeIf { it.width == bw && it.height == bh }
            ?: Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888).also { cache[0] = it }
        val seconds = (time % 3_600_000_000_000L) / 1e9f
        NativeCanvas(bitmap).apply {
            scale(bw / w, bh / h)
            paint.reset()
            paint.isAntiAlias = true
            wash(w, h, seconds * .4f, paint)
            paint.reset()
            paint.isAntiAlias = true
            effect.draw(this, w, h, seconds * effect.pace, paint)
        }
        scale(1.2f) {
            drawIntoCanvas {
                paint.reset()
                paint.isFilterBitmap = true
                paint.alpha = (alpha * 255).toInt()
                it.nativeCanvas.drawBitmap(bitmap, null, android.graphics.RectF(0f, 0f, size.width, size.height), paint)
            }
        }
    }
}
