package app.lifepin.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.rotate as rotateDraw
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.lifepin.ui.theme.LifePinTheme

/**
 * ปุ่มไมค์แบบเดียวกับ Prototype: หายใจเข้าออกช้าๆ มีแสงสีหมุนวนอยู่ข้างในปุ่ม (ไม่มีเงา)
 * ตอนอัดไอคอนไมค์หมุนหดหายแล้วไอคอนหยุด (สี่เหลี่ยมมุมมน) เด้งเข้ามาแทน
 */
@Composable
fun MicButton(recording: Boolean, size: Dp, modifier: Modifier = Modifier) {
    val c = LifePinTheme.colors
    val breathe = rememberInfiniteTransition(label = "breathe")
    val pulse by breathe.animateFloat(
        1f, 1.045f,
        infiniteRepeatable(tween(3800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse",
    )
    val live by animateFloatAsState(if (recording) 1f else 0f, tween(420, easing = FastOutSlowInEasing), label = "live")
    val spin = rememberInfiniteTransition(label = "spin")
    val slow by spin.animateFloat(0f, 360f, infiniteRepeatable(tween(6000, easing = LinearEasing)), label = "slow")
    val fast by spin.animateFloat(0f, 360f, infiniteRepeatable(tween(2200, easing = LinearEasing)), label = "fast")
    val back by spin.animateFloat(0f, 360f, infiniteRepeatable(tween(9000, easing = LinearEasing)), label = "back")
    val backFast by spin.animateFloat(0f, 360f, infiniteRepeatable(tween(3400, easing = LinearEasing)), label = "backFast")
    val scaleNow = (pulse - 1f) * (1f - live) + 1f + .08f * live
    Box(
        modifier
            .size(size)
            .graphicsLayer { scaleX = scaleNow; scaleY = scaleNow }
            .clip(CircleShape)
            .background(c.accent),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(size)) {
            val s = this.size.minDimension
            val mid = Offset(s / 2f, s / 2f)
            val big = s * 1.6f
            // ชั้นที่ 1: แสงมิ้นต์สว่าง + ฟ้าอมเขียว หมุนไปข้างหน้า
            rotateDraw(if (recording) fast else slow, mid) {
                drawCircle(
                    Brush.radialGradient(
                        listOf(Color(0xFFA8FFE0), Color(0x00A8FFE0)),
                        Offset(mid.x - big * .2f, mid.y - big * .2f), big * .55f,
                    ),
                    big * .55f, Offset(mid.x - big * .2f, mid.y - big * .2f),
                )
                drawCircle(
                    Brush.radialGradient(
                        listOf(Color(0xFF1FD3C6), Color(0x001FD3C6)),
                        Offset(mid.x + big * .18f, mid.y + big * .22f), big * .5f,
                    ),
                    big * .5f, Offset(mid.x + big * .18f, mid.y + big * .22f),
                )
            }
            // ชั้นที่ 2: ประกายขาวหมุนสวนทาง
            rotateDraw(-(if (recording) backFast else back), mid) {
                drawCircle(
                    Brush.radialGradient(
                        listOf(Color(0x8CFFFFFF), Color(0x00FFFFFF)),
                        Offset(mid.x + big * .15f, mid.y - big * .2f), big * .38f,
                    ),
                    big * .38f, Offset(mid.x + big * .15f, mid.y - big * .2f),
                )
            }
        }
        Icon(
            LpIcons.Mic, null, tint = c.onAccent,
            modifier = Modifier
                .size(28.dp)
                .graphicsLayer {
                    alpha = 1f - live
                    rotationZ = -90f * live
                    scaleX = 1f - .5f * live
                    scaleY = scaleX
                },
        )
        Box(
            Modifier
                .size(18.dp)
                .graphicsLayer {
                    alpha = live
                    rotationZ = 90f * (1f - live)
                    scaleX = .5f + .5f * live
                    scaleY = scaleX
                }
                .background(c.onAccent, RoundedCornerShape(4.dp)),
        )
    }
}
