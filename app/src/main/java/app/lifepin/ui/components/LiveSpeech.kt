package app.lifepin.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.sp

/** รายการใหม่ที่กำลังรอให้ข้อความบินเข้าไป: ซ่อนชื่อในแถวและรายงานตำแหน่ง */
class FlightTarget(val itemId: Long, val reportRow: (Rect) -> Unit = {}, val report: (Rect) -> Unit)

val LocalFlightTarget = staticCompositionLocalOf<FlightTarget?> { null }

/** ตัวหนังสือที่กำลังพูด ตัวใหญ่กลางจอ คำใหม่ค่อยๆ ชัดขึ้น */
@Composable
fun LiveText(text: String, modifier: Modifier = Modifier) {
    var settled by remember { mutableStateOf("") }
    val fresh = remember { Animatable(0f) }
    LaunchedEffect(text) {
        fresh.snapTo(0f)
        fresh.animateTo(1f, tween(350))
        settled = text
    }
    val color = MaterialTheme.colorScheme.onBackground
    val keep = text.commonPrefixWith(settled).length
    Text(
        buildAnnotatedString {
            append(text.substring(0, keep))
            withStyle(SpanStyle(color = color.copy(alpha = fresh.value))) { append(text.substring(keep)) }
        },
        style = MaterialTheme.typography.bodyLarge.copy(
            fontSize = 38.sp,
            lineHeight = 55.sp,
            fontWeight = FontWeight.Medium,
            color = color,
            shadow = Shadow(Color.Black.copy(alpha = 0.45f), Offset(0f, 4f), 28f),
        ),
        modifier = modifier.fillMaxWidth(),
    )
}

/**
 * ข้อความบินจากกลางจอไปเป็นชื่อในแถวใหม่
 * [from] = มุมซ้ายบนของข้อความสด, [to] = กรอบชื่อในรายการ (พิกัดเดียวกัน)
 */
@Composable
fun FlyingText(title: String, from: Offset, to: Rect, onDone: () -> Unit) {
    val density = LocalDensity.current
    val style = MaterialTheme.typography.titleMedium
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(750, easing = CubicBezierEasing(.45f, 0f, .15f, 1f)))
        onDone()
    }
    val scale = with(density) { 38.sp.toPx() / style.fontSize.toPx() }
    val lineCenter = with(density) { 55.sp.toPx() / 2 }
    Text(
        title,
        style = style,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .offset { IntOffset(to.left.toInt(), to.top.toInt()) }
            .width(with(density) { to.width.toDp() })
            .graphicsLayer {
                val p = progress.value
                transformOrigin = TransformOrigin(0f, 0.5f)
                translationX = (from.x - to.left) * (1 - p)
                translationY = (from.y + lineCenter - to.center.y) * (1 - p)
                scaleX = 1 + (scale - 1) * (1 - p)
                scaleY = scaleX
                alpha = (p / .25f).coerceAtMost(1f)
            },
    )
}

/** ใช้กับชื่อรายการในแถว */
@Composable
fun Modifier.flightSlot(itemId: Long): Modifier {
    val target = LocalFlightTarget.current
    if (target == null || target.itemId != itemId) return this
    return this
        .onGloballyPositioned { target.report(it.boundsInRoot()) }
        .graphicsLayer { alpha = 0f }
}

/** ใช้กับกล่องแถวทั้งแถว: บอกตำแหน่งให้น้ำที่หดกลับรู้ว่าต้องรวมเป็นทรงไหน */
@Composable
fun Modifier.flightRow(itemId: Long): Modifier {
    val target = LocalFlightTarget.current
    if (target == null || target.itemId != itemId) return this
    return this.onGloballyPositioned { target.reportRow(it.boundsInRoot()) }
}
