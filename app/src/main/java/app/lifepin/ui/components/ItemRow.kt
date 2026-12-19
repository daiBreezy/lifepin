package app.lifepin.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import app.lifepin.R
import app.lifepin.data.ItemEntity
import app.lifepin.domain.NoteText
import app.lifepin.ui.theme.LifePinTheme
import kotlinx.coroutines.launch
import java.io.File

private val RevealWidth = 156.dp

/** ข้อความสถานะอายุของรายการ + ใกล้ครบ 30 วันหรือไม่ (ใช้สีเตือน) */
@Composable
fun dueLabel(item: ItemEntity, nowMs: Long): Pair<String, Boolean> {
    val todoOpen = NoteText.isTodo(item.text) && !NoteText.isDone(item.text)
    val base = when {
        item.pinned -> stringResource(R.string.due_pinned) to false
        todoOpen -> "" to false
        else -> {
            val left = (((item.expiresAt ?: nowMs) - nowMs + DAY_MS - 1) / DAY_MS).toInt().coerceIn(0, 30)
            if (left <= 3) {
                pluralStringResource(R.plurals.due_archive_soon, left, left) to true
            } else {
                pluralStringResource(R.plurals.due_days_left, left, left) to false
            }
        }
    }
    val progress = NoteText.progress(item.text)?.let { "☑ ${it.first}/${it.second}" }.orEmpty()
    return listOf(base.first, progress).filter { it.isNotEmpty() }.joinToString(" · ") to base.second
}

private const val DAY_MS = 24L * 60 * 60 * 1000

/**
 * แถวรายการที่ปัดได้: ปัดซ้ายเผยปุ่ม Pin / Archive, ปัดขวาเผยปุ่มถ่ายรูป / แนบรูป
 * ตอนปัดตัวการ์ดจะหดความกว้างลง (ไม่ถูกตัด) ปุ่มอยู่ข้างๆ การ์ด
 */
@Composable
fun SwipeItemRow(
    item: ItemEntity,
    thumb: File?,
    nowMs: Long,
    onOpen: () -> Unit,
    onToggleDone: () -> Unit,
    onTogglePin: () -> Unit,
    onArchive: () -> Unit,
    onCamera: () -> Unit,
    onGallery: () -> Unit,
) {
    val c = LifePinTheme.colors
    val density = LocalDensity.current
    val revealPx = with(density) { RevealWidth.toPx() }
    val offset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val todo = NoteText.isTodo(item.text)
    val done = NoteText.isDone(item.text)
    val (due, warn) = dueLabel(item, nowMs)
    val checkLabel = stringResource(if (done) R.string.action_uncheck else R.string.action_check)

    fun close() = scope.launch { offset.animateTo(0f) }

    fun settle() = scope.launch {
        val target = when {
            offset.value < -revealPx / 4 -> -revealPx / 2
            offset.value > revealPx / 2 -> revealPx
            else -> 0f
        }
        offset.animateTo(target)
    }

    val pageDim = LocalPageDim.current
    val isNewRow = LocalFloodAnchor.current.newId == item.id
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(CardHeight)
            .flightRow(item.id)
            .graphicsLayer { alpha = if (isNewRow) 1f else pageDim() },
    ) {
        Row(Modifier.fillMaxSize()) {
            val leftW = with(density) { offset.value.coerceAtLeast(0f).toDp() }
            val rightW = with(density) { (-offset.value).coerceAtLeast(0f).toDp() }

            var picking by remember { mutableStateOf(false) }
            Row(Modifier.width(leftW).fillMaxHeight()) {
                RevealButton(
                    if (item.pinned) LpIcons.Pin else LpIcons.PinOutline,
                    stringResource(if (item.pinned) R.string.action_unpin else R.string.action_pin),
                    c.accent,
                    c.onAccent,
                    Modifier.weight(1f),
                ) { close(); onTogglePin() }
                Box(Modifier.weight(1f)) {
                    RevealButton(
                        LpIcons.Camera, stringResource(R.string.action_photo), c.cardAlt,
                        MaterialTheme.colorScheme.onSurface, Modifier.fillMaxSize(),
                    ) { picking = true }
                    DropdownMenu(expanded = picking, onDismissRequest = { picking = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_camera)) },
                            onClick = { picking = false; close(); onCamera() },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_gallery)) },
                            onClick = { picking = false; close(); onGallery() },
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    // แถวโปร่งใส ยกเว้นตอนกำลังปัด
                    .background(if (offset.value != 0f) MaterialTheme.colorScheme.background else Color.Transparent)
                    .pointerInput(revealPx) {
                        detectHorizontalDragGestures(
                            onDragEnd = { settle() },
                            onDragCancel = { settle() },
                        ) { change, dx ->
                            change.consume()
                            scope.launch { offset.snapTo((offset.value + dx).coerceIn(-revealPx / 2, revealPx)) }
                        }
                    }
                    .clickable(role = Role.Button) { if (offset.value != 0f) close() else onOpen() }
                    .padding(start = if (todo) 10.dp else 20.dp, end = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (todo) {
                    Box(
                        Modifier
                            .size(48.dp)
                            .clickable(role = Role.Checkbox) { if (offset.value != 0f) close() else onToggleDone() }
                            .semantics { contentDescription = checkLabel },
                        contentAlignment = Alignment.Center,
                    ) { CheckSquare(done) }
                    Spacer(Modifier.width(2.dp))
                }
                Column(Modifier.weight(1f)) {
                    val title = NoteText.title(item.text).ifEmpty { stringResource(R.string.untitled) }
                    Text(
                        title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (done) 0.5f else 1f),
                        textDecoration = if (done) TextDecoration.LineThrough else null,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth().flightSlot(item.id),
                    )
                    if (due.isNotEmpty()) Row(verticalAlignment = Alignment.CenterVertically) {
                        if (item.pinned) {
                            Icon(LpIcons.Pin, null, tint = c.accent, modifier = Modifier.size(12.dp))
                            Spacer(Modifier.width(4.dp))
                        }
                        Text(
                            due,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (warn) c.warn else c.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (thumb != null) {
                    Spacer(Modifier.width(8.dp))
                    PhotoThumb(thumb, 48.dp, stringResource(R.string.photo_description))
                }
            }

            Row(Modifier.width(rightW).fillMaxHeight()) {
                RevealButton(
                    LpIcons.Trash, stringResource(R.string.action_delete), c.cardAlt, c.warn, Modifier.weight(1f),
                ) { close(); onArchive() }
            }
        }
        RowDivider(Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
internal fun RevealButton(
    icon: ImageVector,
    label: String,
    background: Color,
    content: Color,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .background(background)
            .clickable(role = Role.Button, onClick = onClick),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(4.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = content,
            maxLines = 1,
            textAlign = TextAlign.Center,
            overflow = TextOverflow.Clip,
        )
    }
}

/** ช่องติ๊กขนาดเดียวกับใน Prototype (กรอบมน 24dp เติมสีเน้นเมื่อเสร็จ) */
@Composable
fun CheckSquare(checked: Boolean) {
    val c = LifePinTheme.colors
    Box(
        Modifier
            .size(24.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (checked) c.accent else Color.Transparent)
            .border(BorderStroke(2.dp, if (checked) c.accent else c.muted), RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) Icon(LpIcons.Tick, null, tint = c.onAccent, modifier = Modifier.size(15.dp))
    }
}
