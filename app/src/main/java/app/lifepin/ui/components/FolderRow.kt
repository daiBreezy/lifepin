package app.lifepin.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.lifepin.R
import app.lifepin.ui.theme.LifePinTheme
import kotlinx.coroutines.launch

/** แถวโฟลเดอร์ (และ Archive) ถ้าให้ [onEdit] / [onDelete] จะปัดซ้ายได้ */
@Composable
fun FolderRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onOpen: () -> Unit,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    tint: Color? = null,
) {
    val c = LifePinTheme.colors
    val density = LocalDensity.current
    val swipeable = onEdit != null && onDelete != null
    val revealPx = with(density) { 156.dp.toPx() }
    val offset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    fun close() = scope.launch { offset.animateTo(0f) }
    fun settle() = scope.launch { offset.animateTo(if (offset.value < -revealPx / 2) -revealPx else 0f) }

    Box(Modifier.fillMaxWidth().height(CardHeight)) {
        Row(Modifier.fillMaxSize()) {
            Row(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(if (offset.value != 0f) MaterialTheme.colorScheme.background else Color.Transparent)
                    .then(
                        if (!swipeable) {
                            Modifier
                        } else {
                            Modifier.pointerInput(revealPx) {
                                detectHorizontalDragGestures(
                                    onDragEnd = { settle() },
                                    onDragCancel = { settle() },
                                ) { change, dx ->
                                    change.consume()
                                    scope.launch { offset.snapTo((offset.value + dx).coerceIn(-revealPx, 0f)) }
                                }
                            }
                        },
                    )
                    .clickable(role = Role.Button) { if (offset.value != 0f) close() else onOpen() }
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(icon, null, tint = tint ?: c.muted, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = c.muted)
                }
                Icon(LpIcons.Chevron, null, tint = c.muted, modifier = Modifier.size(20.dp))
            }
            val rightW = with(density) { (-offset.value).coerceAtLeast(0f).toDp() }
            Row(Modifier.width(rightW).fillMaxHeight()) {
                if (swipeable) {
                    RevealButton(
                        LpIcons.Pencil, stringResource(R.string.action_edit), c.cardAlt,
                        MaterialTheme.colorScheme.onSurface, Modifier.weight(1f),
                    ) { close(); onEdit?.invoke() }
                    RevealButton(
                        LpIcons.Trash, stringResource(R.string.action_delete), c.cardAlt,
                        c.warn, Modifier.weight(1f),
                    ) { close(); onDelete?.invoke() }
                }
            }
        }
        RowDivider(Modifier.align(Alignment.BottomCenter))
    }
}
