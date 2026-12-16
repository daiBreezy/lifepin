package app.lifepin.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.lifepin.R
import app.lifepin.data.ItemEntity
import app.lifepin.domain.NoteText
import app.lifepin.ui.MainViewModel
import app.lifepin.ui.screens.PhotoActions
import app.lifepin.ui.theme.LifePinTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** มุมมองการ์ด 2 คอลัมน์ การ์ดสูงคงที่ */
@Composable
fun NoteCardGrid(vm: MainViewModel, items: List<ItemEntity>, photoActions: PhotoActions, bottomPadding: Dp) {
    val photos by vm.photos.collectAsStateWithLifecycle()
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = bottomPadding),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(items, key = { it.id }) { item ->
            NoteCard(vm, item, photos[item.id].orEmpty(), photoActions)
        }
    }
}

@Composable
private fun NoteCard(vm: MainViewModel, item: ItemEntity, photos: List<String>, photoActions: PhotoActions) {
    val c = LifePinTheme.colors
    var menu by remember { mutableStateOf(false) }
    var sharing by remember { mutableStateOf(false) }
    var picking by remember { mutableStateOf(false) }
    if (sharing) {
        val parsed = NoteText.parse(item.text)
        ShareSheet(NoteText.share(item.text), parsed.count { it.image != null }, parsed.count { it.file != null }) { sharing = false }
    }
    val lines = NoteText.parse(item.text).filter { it.image == null && (it.text.isNotBlank() || it.checked != null) }
    val first = lines.firstOrNull()
    val date = remember(item.createdAt) { SimpleDateFormat("d MMM yy", Locale.getDefault()).format(Date(item.createdAt)) }
    val progress = NoteText.progress(item.text)?.let { " · ☑ ${it.first}/${it.second}" }.orEmpty()
    val shareLabel = stringResource(R.string.action_share)

    val thumbs = photos.filter { it != item.cover }
    Box(
        Modifier
            .fillMaxWidth()
            .height(208.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(c.card)
            .clickable(role = Role.Button) { vm.openNote(item.id) },
    ) {
        item.cover?.let { cover ->
            CoverImage(
                vm.attachmentFile(cover), item.coverX, item.coverY, item.coverScale,
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = 0.16f; compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        drawRect(Brush.verticalGradient(listOf(Color.Black, Color.Black.copy(alpha = 0.01f))), blendMode = BlendMode.DstIn)
                    },
            )
        }
        Column(
            Modifier
                .fillMaxSize()
                .padding(14.dp)
                .wrapContentHeight(Alignment.Top, unbounded = true),
        ) {
            Text(
                first?.text?.trim().orEmpty().ifEmpty { stringResource(R.string.untitled) },
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textDecoration = if (first?.checked == true) TextDecoration.LineThrough else null,
                modifier = Modifier.padding(end = 20.dp),
            )
            if (thumbs.isNotEmpty()) {
                Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(3) { i ->
                        val file = thumbs.getOrNull(i)
                        Box(Modifier.weight(1f).aspectRatio(1f)) {
                            if (file != null) {
                                val bmp = rememberImage(vm.attachmentFile(file))
                                if (bmp != null) {
                                    Image(
                                        bmp, stringResource(R.string.photo_description),
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)),
                                    )
                                }
                                if (i == 2 && thumbs.size > 3) {
                                    Text("+${thumbs.size - 3}", color = Color.White, modifier = Modifier.align(Alignment.Center))
                                }
                            }
                        }
                    }
                }
            }
            // ทุกบรรทัดแสดงแบบเดียวกับในโน้ต ส่วนที่เกินจะจางหายใต้ข้อมูลวันที่
            lines.drop(1).take(10).forEach { line ->
                val done = line.checked == true
                Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (line.checked != null || line.bullet) {
                        Text(if (line.bullet) "•" else if (done) "☑" else "☐", style = MaterialTheme.typography.bodySmall, color = c.muted)
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        line.text,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.muted.copy(alpha = if (done) 0.6f else 1f),
                        textDecoration = if (done) TextDecoration.LineThrough else null,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Row(
            Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .background(Brush.verticalGradient(0f to c.card.copy(alpha = 0f), 0.45f to c.card, 1f to c.card))
                .padding(start = 14.dp, end = 14.dp, top = 22.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (item.pinned) {
                Icon(LpIcons.Pin, null, tint = c.accent, modifier = Modifier.size(12.dp))
                Spacer(Modifier.width(4.dp))
            }
            Text(date + progress, style = MaterialTheme.typography.labelSmall, color = c.muted, maxLines = 1)
        }
        Box(Modifier.align(Alignment.TopEnd)) {
            IconAction(LpIcons.More, stringResource(R.string.action_more), { menu = true }, tint = c.muted)
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(if (item.pinned) R.string.action_unpin else R.string.action_pin)) },
                    onClick = { menu = false; vm.togglePin(item.id) },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.action_photo)) },
                    onClick = { menu = false; picking = true },
                )
                DropdownMenuItem(
                    text = { Text(shareLabel) },
                    onClick = { menu = false; sharing = true },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.action_delete)) },
                    onClick = { menu = false; vm.archive(item.id) },
                )
            }
            DropdownMenu(expanded = picking, onDismissRequest = { picking = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.action_camera)) },
                    onClick = { picking = false; photoActions.camera(item.id) },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.action_gallery)) },
                    onClick = { picking = false; photoActions.gallery(item.id) },
                )
            }
        }
    }
}
