package app.lifepin.ui.screens

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.foundation.layout.Spacer
import app.lifepin.ui.components.VerticalGap
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import app.lifepin.ui.components.FabButton
import androidx.activity.compose.BackHandler
import app.lifepin.domain.ItemRepository
import app.lifepin.ui.components.CheckSquare
import app.lifepin.ui.components.ConfirmDialog
import app.lifepin.ui.components.FolderSheet
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import app.lifepin.ui.components.LiveText
import app.lifepin.ui.components.FlyingText
import app.lifepin.ui.components.FlightTarget
import app.lifepin.ui.components.LocalFlightTarget
import kotlinx.coroutines.delay
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.sp
import app.lifepin.ui.components.PillButton
import app.lifepin.widget.WidgetColors
import app.lifepin.widget.widgetBackground
import app.lifepin.widget.widgetItemCount
import app.lifepin.R
import app.lifepin.data.FolderEntity
import app.lifepin.data.FolderWithCount
import app.lifepin.data.ItemEntity
import app.lifepin.domain.NoteText
import app.lifepin.settings.ThemeMode
import app.lifepin.ui.MainViewModel
import app.lifepin.ui.Route
import app.lifepin.ui.components.CardHeight
import app.lifepin.ui.components.FolderIcons
import app.lifepin.ui.components.FolderRow
import app.lifepin.ui.components.NoteCardGrid
import app.lifepin.ui.components.RowDivider
import app.lifepin.ui.components.IconAction
import app.lifepin.ui.components.LpIcons
import app.lifepin.ui.components.SectionLabel
import app.lifepin.ui.components.SwipeItemRow
import app.lifepin.ui.components.TitleBar
import app.lifepin.ui.components.dueLabel
import app.lifepin.ui.theme.LifePinTheme
import app.lifepin.voice.VoiceLanguage
import app.lifepin.voice.VoiceMessage
import app.lifepin.voice.VoiceState
import app.lifepin.widget.LifePinWidgetReceiver

private val ListPadding = PaddingValues(bottom = 24.dp)

/** ปุ่มรูปภาพของแถวรายการ (ถ่ายรูป / แนบรูป) ส่งต่อไปที่ Activity */
class PhotoActions(val camera: (Long) -> Unit, val gallery: (Long) -> Unit)

@Composable
private fun ItemList(
    vm: MainViewModel,
    items: List<ItemEntity>,
    photos: PhotoActions,
    modifier: Modifier = Modifier,
    bottomPadding: androidx.compose.ui.unit.Dp = 24.dp,
    header: @Composable () -> Unit = {},
) {
    val thumbs by vm.thumbs.collectAsStateWithLifecycle()
    val now = remember { System.currentTimeMillis() }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomPadding),
    ) {
        item { header() }
        items(items, key = { it.id }) { item ->
            SwipeItemRow(
                item = item,
                thumb = thumbs[item.id]?.let { vm.attachmentFile(it) },
                nowMs = now,
                onOpen = { vm.openNote(item.id) },
                onToggleDone = { vm.toggleDone(item.id) },
                onTogglePin = { vm.togglePin(item.id) },
                onArchive = { vm.archive(item.id) },
                onCamera = { photos.camera(item.id) },
                onGallery = { photos.gallery(item.id) },
            )
        }
    }
}

@Composable
fun HomeScreen(vm: MainViewModel) {
    val folders by vm.folders.collectAsStateWithLifecycle()
    val archivedCount by vm.archivedCount.collectAsStateWithLifecycle()
    var creating by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<FolderEntity?>(null) }
    var deleting by remember { mutableStateOf<FolderWithCount?>(null) }
    val c = LifePinTheme.colors

    val cardView by vm.cardView.collectAsStateWithLifecycle()
    val archiveTitle = stringResource(R.string.archive_title)

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            BrandBar { ViewToggle(cardView) { vm.setCardView(!cardView) } }
            if (cardView) {
                LazyVerticalGrid(
                    GridCells.Fixed(2),
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 120.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    gridItems(folders, key = { it.folder.id }) { f ->
                        FolderTile(
                            icon = FolderIcons.vector(f.folder.icon),
                            tint = FolderIcons.color(f.folder.color, c.accent),
                            title = f.folder.name,
                            subtitle = pluralStringResource(R.plurals.item_count, f.count, f.count),
                            onOpen = { vm.go(Route.Folder(f.folder.id)) },
                            onEdit = { renaming = f.folder },
                            onDelete = { deleting = f },
                        )
                    }
                    item {
                        FolderTile(
                            icon = LpIcons.Archive,
                            tint = c.accent,
                            title = archiveTitle,
                            subtitle = pluralStringResource(R.plurals.item_count, archivedCount, archivedCount),
                            onOpen = { vm.go(Route.Archive) },
                        )
                    }
                }
            } else {
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 120.dp)) {
                    item { SectionLabel(stringResource(R.string.section_folders)) }
                    items(folders, key = { it.folder.id }) { f ->
                        FolderRow(
                            icon = FolderIcons.vector(f.folder.icon),
                            tint = FolderIcons.color(f.folder.color, c.accent),
                            title = f.folder.name,
                            subtitle = pluralStringResource(R.plurals.item_count, f.count, f.count),
                            onOpen = { vm.go(Route.Folder(f.folder.id)) },
                            onEdit = { renaming = f.folder },
                            onDelete = { deleting = f },
                        )
                    }
                    item {
                        FolderRow(
                            icon = LpIcons.Archive,
                            tint = c.accent,
                            title = archiveTitle,
                            subtitle = pluralStringResource(R.plurals.item_count, archivedCount, archivedCount),
                            onOpen = { vm.go(Route.Archive) },
                        )
                    }
                }
            }
        }
        FabButton(LpIcons.Plus, stringResource(R.string.new_folder_title), Modifier.align(Alignment.BottomEnd)) { creating = true }
    }

    if (creating) {
        FolderSheet(
            title = stringResource(R.string.new_folder_title),
            initialName = "",
            initialIcon = null,
            initialColor = null,
            confirm = stringResource(R.string.action_create),
            onDismiss = { creating = false },
        ) { name, icon, color -> vm.createFolder(name, icon, color); creating = false }
    }
    renaming?.let { folder ->
        FolderSheet(
            title = stringResource(R.string.edit_folder_title),
            initialName = folder.name,
            initialIcon = folder.icon,
            initialColor = folder.color,
            confirm = stringResource(R.string.action_done),
            onDismiss = { renaming = null },
        ) { name, icon, color -> vm.updateFolder(folder.id, name, icon, color); renaming = null }
    }
    deleting?.let { f ->
        DeleteFolderDialog(f.folder.name, onDismiss = { deleting = null }) {
            vm.deleteFolder(f.folder.id)
            deleting = null
        }
    }
}

@Composable
fun FolderScreen(vm: MainViewModel, folderId: Long, photos: PhotoActions) {
    val folder by vm.folder(folderId).collectAsStateWithLifecycle(null)
    val items by vm.itemsIn(folderId).collectAsStateWithLifecycle(emptyList())
    val cardView by vm.cardView.collectAsStateWithLifecycle()
    val c = LifePinTheme.colors
    var menu by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            TitleBar(folder?.name.orEmpty(), onBack = { vm.back() }, backDescription = stringResource(R.string.action_back)) {
                ViewToggle(cardView) { vm.setCardView(!cardView) }
                Box {
                    IconAction(LpIcons.More, stringResource(R.string.action_more), { menu = true })
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.edit_folder_title)) },
                            leadingIcon = { Icon(FolderIcons.vector(folder?.icon), null, Modifier.size(20.dp)) },
                            onClick = { menu = false; editing = true },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.delete_folder), color = c.warn) },
                            leadingIcon = { Icon(LpIcons.Trash, null, Modifier.size(20.dp), tint = c.warn) },
                            onClick = { menu = false; deleting = true },
                        )
                    }
                }
            }
            if (items.isEmpty()) {
                Text(
                    stringResource(R.string.empty_folder),
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.muted,
                    modifier = Modifier.padding(20.dp),
                )
            }
            if (cardView) {
                NoteCardGrid(vm, items, photos, bottomPadding = 120.dp)
            } else {
                ItemList(vm, items, photos, bottomPadding = 120.dp)
            }
        }
        FabButton(LpIcons.Plus, stringResource(R.string.new_note), Modifier.align(Alignment.BottomEnd)) { vm.newNote(folderId) }
    }
    val f = folder
    if (editing && f != null) {
        FolderSheet(
            title = stringResource(R.string.edit_folder_title),
            initialName = f.name,
            initialIcon = f.icon,
            initialColor = f.color,
            confirm = stringResource(R.string.action_done),
            onDismiss = { editing = false },
        ) { name, icon, color -> vm.updateFolder(f.id, name, icon, color); editing = false }
    }
    if (deleting && f != null) {
        DeleteFolderDialog(f.name, onDismiss = { deleting = false }) {
            deleting = false
            vm.deleteFolder(f.id)
            vm.back()
        }
    }
}

@Composable
private fun DeleteFolderDialog(name: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    ConfirmDialog(
        stringResource(R.string.delete_folder_title, name),
        stringResource(R.string.delete_folder_body),
        stringResource(R.string.action_delete),
        onDismiss,
        onConfirm,
    )
}

@Composable
private fun ViewToggle(cardView: Boolean, onToggle: () -> Unit) {
    IconAction(
        if (cardView) LpIcons.ListView else LpIcons.Widgets,
        stringResource(if (cardView) R.string.view_list else R.string.view_card),
        onToggle,
    )
}

/** หัวหน้าหลัก: Life + Pin สีเน้น */
@Composable
private fun BrandBar(actions: @Composable () -> Unit) {
    val name = stringResource(R.string.app_name)
    val accent = LifePinTheme.colors.accent
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 14.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            buildAnnotatedString {
                append(name.dropLast(3))
                withStyle(SpanStyle(color = accent)) { append(name.takeLast(3)) }
            },
            style = MaterialTheme.typography.displaySmall,
            modifier = Modifier.weight(1f),
        )
        actions()
    }
}

/** การ์ดโฟลเดอร์ในมุมมองการ์ด */
@Composable
private fun FolderTile(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    onOpen: () -> Unit,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
) {
    val c = LifePinTheme.colors
    var menu by remember { mutableStateOf(false) }
    Box(
        Modifier
            .fillMaxWidth()
            .height(128.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(c.card)
            .clickable(role = Role.Button, onClick = onOpen),
    ) {
        Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(28.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = c.muted)
            }
        }
        if (onEdit != null && onDelete != null) {
            Box(Modifier.align(Alignment.TopEnd)) {
                IconAction(LpIcons.More, stringResource(R.string.action_more), { menu = true }, tint = c.muted)
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text(stringResource(R.string.action_edit)) }, onClick = { menu = false; onEdit() })
                    DropdownMenuItem(text = { Text(stringResource(R.string.action_delete)) }, onClick = { menu = false; onDelete() })
                }
            }
        }
    }
}

@Composable
fun ArchiveScreen(vm: MainViewModel) {
    val items by vm.archived.collectAsStateWithLifecycle()
    val folders by vm.folders.collectAsStateWithLifecycle()
    val quickDays by vm.quickDays.collectAsStateWithLifecycle()
    val since by vm.purgeSince.collectAsStateWithLifecycle()
    val c = LifePinTheme.colors
    val now = remember { System.currentTimeMillis() }
    var menu by remember { mutableStateOf(false) }
    var selecting by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf(emptySet<Long>()) }
    var confirm by remember { mutableStateOf(emptySet<Long>()) }
    val stopSelecting = { selecting = false; selected = emptySet() }
    BackHandler(enabled = selecting) { stopSelecting() }

    Column(Modifier.fillMaxSize()) {
        TitleBar(
            stringResource(if (selecting) R.string.select_to_delete else R.string.archive_title),
            onBack = { if (selecting) stopSelecting() else vm.back() },
            backDescription = stringResource(R.string.action_back),
        ) {
            if (selecting) {
                TextButton(onClick = { confirm = selected }, enabled = selected.isNotEmpty()) {
                    Text(stringResource(R.string.delete_count, selected.size), color = if (selected.isEmpty()) c.muted else c.warn)
                }
            } else if (items.isNotEmpty()) {
                Box {
                    IconAction(LpIcons.More, stringResource(R.string.action_more), { menu = true })
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.select_to_delete)) },
                            leadingIcon = { Icon(LpIcons.CheckboxToggle, null, Modifier.size(20.dp)) },
                            onClick = { menu = false; selecting = true },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.delete_all), color = c.warn) },
                            leadingIcon = { Icon(LpIcons.Trash, null, Modifier.size(20.dp), tint = c.warn) },
                            onClick = { menu = false; confirm = items.map { it.id }.toSet() },
                        )
                    }
                }
            }
        }
        Text(
            stringResource(R.string.archive_info, quickDays),
            style = MaterialTheme.typography.bodyMedium,
            color = c.muted,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
        )
        if (items.isEmpty()) {
            Text(stringResource(R.string.empty_archive), style = MaterialTheme.typography.bodyMedium, color = c.muted, modifier = Modifier.padding(20.dp))
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = ListPadding) {
            items(items, key = { it.id }) { item ->
                val on = item.id in selected
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(CardHeight)
                        .clickable(role = Role.Button) {
                            if (selecting) selected = if (on) selected - item.id else selected + item.id else vm.openNote(item.id)
                        }
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (selecting) {
                        CheckSquare(on)
                        Spacer(Modifier.width(14.dp))
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            NoteText.title(item.text).ifEmpty { stringResource(R.string.untitled) },
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val origin = when (val folderId = item.folderId) {
                            null -> stringResource(R.string.quick_title)
                            else -> folders.firstOrNull { it.folder.id == folderId }?.folder?.name
                                ?: stringResource(R.string.deleted_folder)
                        }
                        val days = ItemRepository.daysUntilPurge(item, quickDays, since, now)
                        Text(
                            pluralStringResource(R.plurals.purge_days_left, days, days) + " · " + origin,
                            style = MaterialTheme.typography.bodySmall,
                            color = c.muted,
                            maxLines = 1,
                        )
                    }
                    if (!selecting) Icon(LpIcons.Chevron, null, tint = c.muted, modifier = Modifier.size(20.dp))
                }
                RowDivider()
            }
        }
    }

    if (confirm.isNotEmpty()) {
        ConfirmDialog(
            stringResource(R.string.purge_title, confirm.size),
            stringResource(R.string.delete_photo_body),
            stringResource(R.string.action_delete),
            onDismiss = { confirm = emptySet() },
        ) { vm.deleteForever(confirm); confirm = emptySet(); stopSelecting() }
    }
}

/** หน้า Quick Note: รายการโน้ตเสียงล่าสุด + ไมค์เล็กด้านล่าง กดค้างเพื่ออัด มีออโรราจางๆ ขณะอัด */
@Composable
fun QuickScreen(
    vm: MainViewModel,
    photos: PhotoActions,
    voiceState: VoiceState,
    voiceMessage: VoiceMessage?,
    micDenied: Boolean,
    partial: String,
    onMicPress: () -> Unit,
    onMicRelease: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val items by vm.quickNotes.collectAsStateWithLifecycle()
    val cardView by vm.cardView.collectAsStateWithLifecycle()
    val c = LifePinTheme.colors
    val recording = voiceState is VoiceState.Listening || voiceState is VoiceState.Starting
    val micSize = 60.dp
    val dockBottom = 48.dp
    val speaking = recording || voiceState is VoiceState.Processing
    val flight by vm.flight.collectAsStateWithLifecycle()
    var target by remember(flight) { mutableStateOf<Rect?>(null) }
    var origin by remember { mutableStateOf(Offset.Zero) }
    var liveAt by remember { mutableStateOf<Offset?>(null) }
    val density = LocalDensity.current
    // หาแถวใหม่ไม่เจอ (เช่น อยู่นอกจอ) ให้จบไปเลย
    LaunchedEffect(flight) {
        if (flight != null) {
            delay(1400)
            vm.flight.value = null
            vm.notify(R.string.toast_saved)
        }
    }
    Box(Modifier.fillMaxSize().onGloballyPositioned { origin = it.positionInRoot() }) {
        Column(Modifier.fillMaxSize()) {
            TitleBar(stringResource(R.string.quick_title)) { ViewToggle(cardView) { vm.setCardView(!cardView) } }
            if (items.isNotEmpty()) SectionLabel(stringResource(R.string.section_latest))
            if (items.isEmpty()) {
                Text(stringResource(R.string.quick_empty), style = MaterialTheme.typography.bodyMedium, color = c.muted, modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp))
            }
            if (cardView) {
                NoteCardGrid(vm, items, photos, bottomPadding = dockBottom + micSize + 40.dp)
            } else {
                CompositionLocalProvider(LocalFlightTarget provides flight?.let { f -> FlightTarget(f.first) { if (target == null) target = it } }) {
                    ItemList(vm, items, photos, bottomPadding = dockBottom + micSize + 40.dp)
                }
            }
        }
        if (speaking && partial.isNotEmpty()) {
            Box(
                Modifier.fillMaxSize().padding(start = 32.dp, end = 32.dp, top = 96.dp, bottom = 156.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                LiveText(partial, Modifier.onGloballyPositioned { liveAt = it.positionInRoot() })
            }
        }
        val f = flight
        val to = target
        if (f != null && to != null) {
            val from = liveAt ?: (origin + with(density) { Offset(32.dp.toPx(), 220.dp.toPx()) })
            FlyingText(NoteText.title(f.second), from - origin, to.translate(-origin)) {
                vm.flight.value = null
                liveAt = null
                vm.notify(R.string.toast_saved)
            }
        }
        Column(
            Modifier.align(Alignment.BottomEnd).padding(bottom = dockBottom, end = dockBottom),
            horizontalAlignment = Alignment.End,
        ) {
            val status = when {
                recording -> stringResource(R.string.voice_listening)
                voiceState is VoiceState.Processing -> stringResource(R.string.voice_processing)
                micDenied -> stringResource(R.string.voice_no_permission)
                voiceMessage != null -> stringResource(voiceMessage.textRes)
                else -> null
            }
            if (status != null) {
                Text(
                    status,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (recording) c.accent else c.muted,
                    modifier = Modifier.padding(start = 48.dp, bottom = 8.dp),
                )
            }
            if (micDenied) {
                TextButton(onClick = onOpenSettings) { Text(stringResource(R.string.open_settings)) }
            }
            val micDescription = stringResource(R.string.mic_note_description)
            Box(
                Modifier
                    .size(micSize)
                    .shadow(8.dp, CircleShape)
                    .clip(CircleShape)
                    .background(c.accent)
                    .semantics { role = Role.Button; contentDescription = micDescription }
                    .pointerInput(Unit) {
                        detectTapGestures(onPress = {
                            onMicPress()
                            tryAwaitRelease()
                            onMicRelease()
                        })
                    },
                contentAlignment = Alignment.Center,
            ) { Icon(LpIcons.Mic, null, tint = c.onAccent, modifier = Modifier.size(28.dp)) }
        }
    }
}

@Composable
fun WidgetScreen(vm: MainViewModel, dark: Boolean) {
    val context = LocalContext.current
    val c = LifePinTheme.colors
    val items by vm.quickNotes.collectAsStateWithLifecycle()
    val photos by vm.photos.collectAsStateWithLifecycle()
    val latest = items.sortedByDescending { it.createdAt }
    val wall = if (dark) {
        listOf(Color(0xFF16382E), Color(0xFF0E1F1B), Color(0xFF12302C))
    } else {
        listOf(Color(0xFFB5E3D2), Color(0xFFD3ECE4), Color(0xFFEEF2E6))
    }
    val heading = if (dark) Color(0xFFDDE0E3) else Color(0xFF16201C)
    Column(
        Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(wall))
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 10.dp)) {
            Text(stringResource(R.string.widget_mock_title), style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp), color = heading)
            Text("2×1 · 2×2 · 4×2 · 4×4", style = MaterialTheme.typography.bodySmall, color = heading.copy(alpha = 0.66f))
        }
        Column(Modifier.width(328.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                WidgetPreview(vm, latest, photos, dark, 156, 150)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    WidgetPreview(vm, latest, photos, dark, 156, 72)
                    WidgetPreview(vm, latest.drop(1), photos, dark, 156, 72)
                }
            }
            WidgetPreview(vm, latest, photos, dark, 328, 150)
            WidgetPreview(vm, latest, photos, dark, 328, 310)
        }
        val manager = AppWidgetManager.getInstance(context)
        if (manager.isRequestPinAppWidgetSupported) {
            Box(Modifier.padding(top = 20.dp)) {
                PillButton(stringResource(R.string.widget_add), filled = c.accent, textColor = c.onAccent) {
                    manager.requestPinAppWidget(ComponentName(context, LifePinWidgetReceiver::class.java), null, null)
                }
            }
        } else {
            Text(stringResource(R.string.widget_add_manual), style = MaterialTheme.typography.bodyMedium, color = heading, modifier = Modifier.padding(20.dp))
        }
        Text(
            stringResource(R.string.widget_note),
            style = MaterialTheme.typography.bodySmall,
            color = heading.copy(alpha = 0.62f),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
        )
    }
}

/** ตัวอย่าง Widget ขนาด [w]×[h] จากรายการจริง */
@Composable
private fun WidgetPreview(vm: MainViewModel, items: List<ItemEntity>, photos: Map<Long, List<String>>, dark: Boolean, w: Int, h: Int) {
    val mini = h < 100
    val side = mini || w >= 200
    val count = if (mini) 1 else widgetItemCount(w.toFloat(), h.toFloat())
    val shown = items.take(count)
    val file = shown.firstNotNullOfOrNull { photos[it.id]?.firstOrNull() }
    val background = remember(file) { file?.let { widgetBackground(vm.photoFile(it))?.asImageBitmap() } }
    val colors = WidgetColors.of(dark, onPhoto = background != null)
    val mic: @Composable () -> Unit = {
        Box(Modifier.size(48.dp).background(colors.primary, CircleShape), contentAlignment = Alignment.Center) {
            Icon(LpIcons.Mic, null, tint = colors.onPrimary, modifier = Modifier.size(24.dp))
        }
    }
    val list: @Composable (Modifier) -> Unit = { modifier ->
        Column(modifier, verticalArrangement = if (mini) Arrangement.Center else Arrangement.spacedBy(2.dp)) {
            if (shown.isEmpty()) {
                Text(stringResource(R.string.widget_empty), style = MaterialTheme.typography.bodySmall, color = colors.muted, maxLines = if (mini) 2 else 4)
            }
            shown.forEach { item ->
                val done = NoteText.isDone(item.text)
                Row(Modifier.fillMaxWidth().heightIn(min = 32.dp), verticalAlignment = if (mini) Alignment.CenterVertically else Alignment.Top) {
                    if (NoteText.isTodo(item.text)) {
                        Box(
                            Modifier
                                .padding(top = if (mini) 0.dp else 6.dp, end = 6.dp)
                                .size(20.dp)
                                .background(if (done) colors.primary else Color.Transparent, RoundedCornerShape(6.dp))
                                .border(2.dp, colors.primary, RoundedCornerShape(6.dp)),
                        )
                    }
                    Text(
                        NoteText.title(item.text).ifEmpty { stringResource(R.string.untitled) },
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = if (mini) 13.sp else 14.sp),
                        color = if (done) colors.muted else colors.text,
                        textDecoration = if (done) TextDecoration.LineThrough else null,
                        maxLines = if (mini) 1 else 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(horizontal = 4.dp, vertical = if (mini) 0.dp else 6.dp),
                    )
                    if (item.pinned && !mini) Icon(LpIcons.Pin, null, tint = colors.primary, modifier = Modifier.padding(top = 9.dp).size(14.dp))
                }
            }
        }
    }
    Box(Modifier.size(w.dp, h.dp).shadow(10.dp, RoundedCornerShape(24.dp)).clip(RoundedCornerShape(24.dp)).background(colors.bg)) {
        if (background != null) {
            androidx.compose.foundation.Image(background, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
        if (side) {
            Row(Modifier.fillMaxSize().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                list(Modifier.weight(1f).fillMaxHeight())
                Box(Modifier.fillMaxHeight(), contentAlignment = if (mini) Alignment.Center else Alignment.BottomCenter) { mic() }
            }
        } else {
            Column(Modifier.fillMaxSize().padding(12.dp)) {
                list(Modifier.weight(1f).fillMaxWidth())
                Box(Modifier.align(Alignment.End)) { mic() }
            }
        }
    }
}

@Composable
fun SettingsScreen(vm: MainViewModel) {
    val language by vm.voiceLanguage.collectAsStateWithLifecycle()
    val theme by vm.theme.collectAsStateWithLifecycle()
    val quickDays by vm.quickDays.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val version = remember { context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty() }
    val themes = mapOf(
        ThemeMode.DARK to stringResource(R.string.theme_dark),
        ThemeMode.LIGHT to stringResource(R.string.theme_light),
    )
    val languages = mapOf(
        VoiceLanguage.TH to stringResource(R.string.voice_lang_th),
        VoiceLanguage.EN to stringResource(R.string.voice_lang_en),
    )
    Column(Modifier.fillMaxSize()) {
        TitleBar(stringResource(R.string.settings_title))
        VerticalGap(12.dp)
        ChoiceRow(stringResource(R.string.settings_theme), themes, theme) { vm.setTheme(it) }
        ChoiceRow(stringResource(R.string.settings_voice_language), languages, language) { vm.setVoiceLanguage(it) }
        val dayOptions = listOf(7, 14, 30).associateWith { pluralStringResource(R.plurals.day_count, it, it) }
        ChoiceRow(stringResource(R.string.settings_quick_days), dayOptions, quickDays) { vm.setQuickDays(it) }
        SettingRow(stringResource(R.string.settings_version_label), version)
    }
}

/** แถวตั้งค่า: ชื่อทางซ้าย ค่าปัจจุบันทางขวา */
@Composable
private fun SettingRow(label: String, value: String, onClick: (() -> Unit)? = null) {
    val c = LifePinTheme.colors
    Box(Modifier.fillMaxWidth().height(CardHeight)) {
        Row(
            Modifier
                .fillMaxSize()
                .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Text(value, style = MaterialTheme.typography.bodyMedium, color = c.muted)
            if (onClick != null) {
                Icon(LpIcons.UpDown, null, tint = c.muted, modifier = Modifier.padding(start = 12.dp).size(20.dp))
            } else {
                Spacer(Modifier.width(32.dp))
            }
        }
        RowDivider(Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun <T> ChoiceRow(label: String, options: Map<T, String>, selected: T, onSelect: (T) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        SettingRow(label, options[selected].orEmpty()) { open = true }
        Box(Modifier.align(Alignment.BottomEnd).padding(end = 20.dp)) {
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                options.forEach { (value, name) ->
                    DropdownMenuItem(
                        text = { Text(name) },
                        onClick = { open = false; onSelect(value) },
                        trailingIcon = if (value == selected) {
                            { Icon(LpIcons.Tick, null, modifier = Modifier.size(16.dp)) }
                        } else {
                            null
                        },
                    )
                }
            }
        }
    }
}
