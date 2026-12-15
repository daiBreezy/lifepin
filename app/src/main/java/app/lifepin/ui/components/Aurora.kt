package app.lifepin.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.hypot
import kotlin.math.sin

private val Mint = Color(0xFF3DF5B0)
private val Violet = Color(0xFF7C5CFF)
private val Cyan = Color(0xFF3DD5F5)

/**
 * พื้นหลังออโรรา ขณะอัดเสียง: แสงสีมินต์/ม่วง/ฟ้าขยายออกจากปุ่มไมค์เป็นวง แล้วไหลเป็นคลื่นช้าๆ
 * จางเข้า-จางออกนุ่มๆ ความเข้มต่ำ ไม่แย่งสายตาจากรายการ
 * [micCenterFromBottom] คือระยะจากขอบล่างถึงศูนย์กลางปุ่มไมค์
 */
@Composable
fun AuroraBackground(active: Boolean, micCenterFromBottom: Dp, modifier: Modifier = Modifier) {
    val spread by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = tween(if (active) 2200 else 0),
        label = "auroraSpread",
    )
    val alpha by animateFloatAsState(
        targetValue = if (active) 0.4f else 0f,
        animationSpec = tween(if (active) 1200 else 1000),
        label = "auroraAlpha",
    )
    val transition = rememberInfiniteTransition(label = "aurora")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(7000, easing = LinearEasing), RepeatMode.Reverse),
        label = "auroraPhase",
    )
    val line by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing)),
        label = "auroraLine",
    )
    if (alpha <= 0.001f) return

    Canvas(modifier) {
        val cx = size.width / 2
        val cy = size.height - micCenterFromBottom.toPx()
        val reach = hypot(size.width, size.height) * (if (active) spread else 1f).coerceAtLeast(0.05f)
        fun blob(color: Color, dx: Float, dy: Float, radius: Float, a: Float) {
            val center = Offset(cx + dx, cy + dy)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(color.copy(alpha = a * alpha / 0.4f), Color.Transparent),
                    center = center,
                    radius = radius.coerceAtLeast(1f),
                ),
                radius = radius.coerceAtLeast(1f),
                center = center,
            )
        }
        val w = size.width
        val wave = sin(phase * Math.PI.toFloat() * 2)
        blob(Mint, -w * 0.28f * phase + w * 0.1f, -reach * 0.05f, reach * 0.55f, 0.55f)
        blob(Violet, w * 0.30f * (1 - phase) - w * 0.1f, -reach * 0.12f, reach * 0.5f, 0.5f)
        blob(Cyan, w * 0.12f * wave, -reach * 0.22f, reach * 0.45f, 0.42f)
        // เส้นบางๆ ไล่สีวิ่งตามขอบล่าง
        val shift = size.width * 2 * line
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, Mint, Violet, Cyan, Mint, Color.Transparent),
                startX = -size.width + shift,
                endX = size.width + shift,
            ),
            topLeft = Offset(0f, size.height - 3.dp.toPx()),
            size = androidx.compose.ui.geometry.Size(size.width, 3.dp.toPx()),
            alpha = alpha / 0.4f * 0.6f,
        )
    }
}
