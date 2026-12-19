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
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.Path as ComposePath
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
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

/** ตำแหน่งที่น้ำต้องไหลออกจาก (ปุ่มไมค์) และกลับไปรวม (แถวใหม่) พิกัดอ้างอิงรากของหน้าต่าง */
class FloodAnchor {
    var button by mutableStateOf<Offset?>(null)
    var buttonRadius by mutableFloatStateOf(0f)
    var row by mutableStateOf<Rect?>(null)
    /** แถวใหม่ที่ต้องชัดเต็มที่ตลอดช่วงน้ำค้างและจาง */
    var newId by mutableStateOf<Long?>(null)
    /** ใช้ทดสอบใน build debug เท่านั้น: ทำเหมือนกำลังอัดเสียง */
    var simulating by mutableStateOf(false)
}

val LocalFloodAnchor = staticCompositionLocalOf { FloodAnchor() }

/** ความจางของหน้าเดิมตอนอัด (1 = ปกติ) ใช้กับทุกแถวยกเว้นแถวใหม่ */
val LocalPageDim = staticCompositionLocalOf<() -> Float> { { 1f } }

private fun smooth(x: Float): Float {
    val u = x.coerceIn(0f, 1f)
    return u * u * (3 - 2 * u)
}

/** ระยะจากกึ่งกลางถึงขอบสี่เหลี่ยมมุมมน (กว้าง 2hw สูง 2hh มุม rc) ตามทิศ th */
private fun rrRadius(th: Float, hw: Float, hh: Float, rc: Float): Float {
    val dx = cos(th)
    val dy = sin(th)
    val ax = abs(dx)
    val ay = abs(dy)
    var t = minOf(if (ax > 1e-6f) hw / ax else 1e9f, if (ay > 1e-6f) hh / ay else 1e9f)
    val px = ax * t
    val py = ay * t
    val ccx = hw - rc
    val ccy = hh - rc
    if (px > ccx && py > ccy) {
        val b = ax * ccx + ay * ccy
        t = b + kotlin.math.sqrt(maxOf(0f, b * b - (ccx * ccx + ccy * ccy - rc * rc)))
    }
    return t
}

private class Morph(val m: Float, val hw: Float, val hh: Float, val rc: Float)

/** รูปทรงน้ำ: ทุกทิศไหลพร้อมกัน ขอบเป็นคลื่นนุ่ม (เหมือน Prototype) */
private fun floodPath(t: Float, w: Float, h: Float, cx: Float, cy: Float, br: Float, time: Float, d: Float, morph: Morph?): ComposePath {
    val far = hypot(maxOf(cx, w - cx), maxOf(cy, h - cy)) + 60f * d
    val n = if (morph != null && morph.m > 0f) 720 else 96
    val e = 1f - Math.pow((1f - t.coerceIn(0f, 1f)).toDouble(), 2.4).toFloat()
    val env = sin(PI.toFloat() * t.coerceIn(0f, 1f))
    val path = ComposePath()
    for (i in 0 until n) {
        val th = i.toFloat() / n * 2f * PI.toFloat()
        val ripple = sin(th * 3 + time * 2.6f) * .018f + sin(th * 5 - time * 3.4f) * .010f
        var r = br + (far - br) * e * (1 + ripple * env * 2.2f) + sin(th * 4 + time * 3f) * 5f * d * env
        if (morph != null) r += (rrRadius(th, morph.hw, morph.hh, morph.rc) - r) * morph.m
        val x = cx + cos(th) * r
        val y = cy + sin(th) * r
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

/**
 * พื้นหลังตอนอัดเสียง: น้ำไหลออกจากปุ่มไมค์ท่วมจอ พอปล่อยจะหดไปรวมเป็นทรงเดียวกับแถวใหม่ ค้าง 1 วินาที แล้วจางหาย
 * วาดลงภาพขนาดเล็กแล้วขยาย จึงได้ความเบลอแม้บน Android ที่ไม่มีฟิลเตอร์เบลอ
 */
@Composable
fun RecordingBackground(active: Boolean, modifier: Modifier = Modifier) {
    val anchor = LocalFloodAnchor.current
    var index by remember { mutableIntStateOf(0) }
    var time by remember { mutableLongStateOf(0L) }
    // 0 ว่าง, 1 ไหลออก/ท่วมจอ, 2 หดกลับ, 3 ค้างเป็นทรงแถว, 4 จาง
    var phase by remember { mutableIntStateOf(0) }
    var flood by remember { mutableFloatStateOf(0f) }
    var alpha by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(active) {
        if (active) {
            if (phase == 0) index = FxBag.next(Effects.size)
            phase = 1
            alpha = 1f
            var last = withFrameNanos { it }
            while (flood < 1f) {
                val now = withFrameNanos { it }
                flood = minOf(1f, flood + (now - last) / 1e9f / 1.7f)
                last = now
            }
        } else if (phase != 0) {
            phase = 2
            var last = withFrameNanos { it }
            while (flood > 0f) {
                val now = withFrameNanos { it }
                flood = maxOf(0f, flood - (now - last) / 1e9f / 1.25f)
                last = now
            }
            if (anchor.row == null) {
                // ไม่มีแถวใหม่ให้รวม (เช่น มุมมองการ์ด): หดเข้าปุ่มแล้วจางเร็ว
                phase = 4
                val t0 = withFrameNanos { it }
                var el = 0f
                while (el < .5f) { el = (withFrameNanos { it } - t0) / 1e9f; alpha = 1f - smooth(el / .5f) }
            } else {
                phase = 3
                val t0 = withFrameNanos { it }
                var el = 0f
                while (el < 2.8f) {
                    el = (withFrameNanos { it } - t0) / 1e9f
                    if (el > 1f) phase = 4
                    alpha = if (el <= 1f) 1f else 1f - smooth((el - 1f) / 1.8f)
                }
            }
            phase = 0
            alpha = 0f
            anchor.row = null
            anchor.newId = null
        }
    }
    val visible = phase != 0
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
    // ตัดรูปทรงน้ำนอกชั้นเบลอ เพื่อให้ขอบคมตรงกับแถว/การ์ดจริง
    val clipper = Modifier.drawWithContent {
        val seconds = (time % 3_600_000_000_000L) / 1e9f
        // รูปทรงน้ำ
        var cx = anchor.button?.x ?: (size.width - 78.dp.toPx())
        var cy = anchor.button?.y ?: (size.height - 148.dp.toPx())
        val br = (if (anchor.buttonRadius > 0f) anchor.buttonRadius * .9f else 27.dp.toPx())
        var morph: Morph? = null
        var shrinkR = br
        val row = anchor.row
        if (flood < 1f || phase != 1) {
            if (phase >= 2 && row != null) {
                val pad = 20.dp.toPx()
                val tx = (row.left + pad + row.right - pad) / 2f
                val ty = (row.top + row.bottom) / 2f
                val q = maxOf(0f, (flood - .2f) / .8f)
                val k = q * q
                cx = tx + (cx - tx) * k
                cy = ty + (cy - ty) * k
                shrinkR = 26.dp.toPx()
                val m = smooth((.72f - flood) / .52f)
                morph = Morph(m, (row.width - 2 * pad) / 2f, row.height / 2f, 8.dp.toPx())
            }
        }
        val clip = if (phase == 1 && flood >= 1f) null else floodPath(flood, size.width, size.height, cx, cy, shrinkR, seconds, density, morph)
        if (clip != null) clipPath(clip) { this@drawWithContent.drawContent() } else drawContent()
    }
    Canvas(modifier.then(clipper).then(soften)) {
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
                paint.alpha = (alpha * .8f * 255).toInt().coerceIn(0, 255)
                it.nativeCanvas.drawBitmap(bitmap, null, android.graphics.RectF(0f, 0f, size.width, size.height), paint)
            }
        }
    }
}
