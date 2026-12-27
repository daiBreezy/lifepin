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
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import app.lifepin.ui.components.LocalFloodAnchor
import app.lifepin.ui.components.LocalPageDim
import app.lifepin.ui.components.LocalThemeReveal
import app.lifepin.ui.components.MicButton
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import app.lifepin.ui.components.FlightTarget
import app.lifepin.ui.components.LocalFlightTarget
import kotlinx.coroutines.delay
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.painterResource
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
import app.lifepin.widget.LIFEPIN_WIDGET_RECEIVERS
import app.lifepin.widget.LifePinWidgetReceiver
import app.lifepin.voice.VoiceLanguage
import app.lifepin.voice.VoiceMessage
import app.lifepin.voice.VoiceState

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
    onScanSign: () -> Unit,
) {
    val items by vm.quickNotes.collectAsStateWithLifecycle()
    val cardView by vm.cardView.collectAsStateWithLifecycle()
    val c = LifePinTheme.colors
    val sim = LocalFloodAnchor.current.simulating
    val recording = voiceState is VoiceState.Listening || voiceState is VoiceState.Starting || sim
    val micSize = 60.dp
    val dockBottom = 48.dp
    val speaking = recording || voiceState is VoiceState.Processing
    val flight by vm.flight.collectAsStateWithLifecycle()
    var target by remember(flight) { mutableStateOf<Rect?>(null) }
    var origin by remember { mutableStateOf(Offset.Zero) }
    var liveAt by remember { mutableStateOf<Offset?>(null) }
    val density = LocalDensity.current
    val anchor = LocalFloodAnchor.current
    // หน้าเดิมหรี่ลงตอนอัด (เห็นน้ำชัด) แล้วค่อยๆ ชัดกลับตามน้ำที่ไหลกลับ ไม่กระโดดกลับทันที
    val dimmed = speaking
    val dim by animateFloatAsState(
        if (dimmed) .08f else 1f,
        if (dimmed) tween(700, easing = FastOutSlowInEasing) else tween(1900, easing = CubicBezierEasing(.55f, 0f, .35f, 1f)),
        label = "pageDim",
    )
    LaunchedEffect(flight) { if (flight != null) anchor.newId = flight?.first }
    // หาแถวใหม่ไม่เจอ (เช่น อยู่นอกจอ) ให้จบไปเลย
    LaunchedEffect(flight) {
        if (flight != null) {
            delay(1400)
            vm.flight.value = null
            vm.notify(R.string.toast_saved)
        }
    }
    Box(Modifier.fillMaxSize().onGloballyPositioned { origin = it.positionInRoot() }) {
        CompositionLocalProvider(LocalPageDim provides { dim }) {
        Column(Modifier.fillMaxSize()) {
            val debuggable = (LocalContext.current.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0
            val simScope = rememberCoroutineScope()
            Box(
                Modifier
                    .graphicsLayer { alpha = dim }
                    // build debug เท่านั้น: แตะชื่อหน้าเพื่อจำลองอัดเสียง 4 วินาทีแล้วบันทึกโน้ต
                    .then(if (debuggable) Modifier.clickable {
                        simScope.launch {
                            anchor.simulating = true
                            delay(4000)
                            anchor.simulating = false
                            vm.addQuick("ทดสอบจำลองการอัดเสียง", "th")
                        }
                    } else Modifier),
            ) {
                Column {
                    TitleBar(stringResource(R.string.quick_title)) { ViewToggle(cardView) { vm.setCardView(!cardView) } }
                    if (items.isNotEmpty()) SectionLabel(stringResource(R.string.section_latest))
                }
            }
            if (items.isEmpty()) {
                Text(stringResource(R.string.quick_empty), style = MaterialTheme.typography.bodyMedium, color = c.muted, modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp))
            }
            if (cardView) {
                Box(Modifier.graphicsLayer { alpha = dim }) {
                    NoteCardGrid(vm, items, photos, bottomPadding = dockBottom + micSize + 40.dp)
                }
            } else {
                CompositionLocalProvider(LocalFlightTarget provides flight?.let { f -> FlightTarget(f.first, reportRow = { anchor.row = it }) { if (target == null) target = it } }) {
                    ItemList(vm, items, photos, bottomPadding = dockBottom + micSize + 40.dp)
                }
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
            val scanDescription = stringResource(R.string.sign_scan_button)
            Row(verticalAlignment = Alignment.CenterVertically) {
            // ถ่ายรูปป้ายที่จอดรถแทนการพูด กดได้ทั้งก่อนอัดและระหว่างอัด (ระหว่างอัดจะเลิกอัดแล้วเปิดกล้อง)
            Box(
                Modifier
                    .padding(end = 14.dp)
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(c.cardAlt)
                    .clickable(role = Role.Button, onClick = onScanSign)
                    .semantics { contentDescription = scanDescription },
                contentAlignment = Alignment.Center,
            ) {
                Icon(LpIcons.Camera, null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(24.dp))
            }
            MicButton(
                recording = recording,
                size = micSize,
                modifier = Modifier
                    .onGloballyPositioned {
                        val b = it.boundsInRoot()
                        anchor.button = b.center
                        anchor.buttonRadius = b.width / 2f
                    }
                    .semantics { role = Role.Button; contentDescription = micDescription }
                    .pointerInput(Unit) {
                        detectTapGestures(onPress = {
                            onMicPress()
                            tryAwaitRelease()
                            onMicRelease()
                        })
                    },
            )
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
        ThemeMode.SYSTEM to stringResource(R.string.theme_system),
    )
    val languages = mapOf(
        VoiceLanguage.TH to stringResource(R.string.voice_lang_th),
        VoiceLanguage.EN to stringResource(R.string.voice_lang_en),
    )
    Column(Modifier.fillMaxSize()) {
        TitleBar(stringResource(R.string.settings_title))
        VerticalGap(12.dp)
        ChoiceRow(stringResource(R.string.settings_theme), themes, theme, reveal = true) { vm.setTheme(it) }
        ChoiceRow(stringResource(R.string.settings_voice_language), languages, language) { vm.setVoiceLanguage(it) }
        val dayOptions = listOf(7, 14, 30).associateWith { pluralStringResource(R.plurals.day_count, it, it) }
        ChoiceRow(stringResource(R.string.settings_quick_days), dayOptions, quickDays) { vm.setQuickDays(it) }
        WidgetRows()
        SettingRow(stringResource(R.string.settings_version_label), version)
    }
}

/** แถว Widget ในหน้าตั้งค่า: แสดง "ใช้/ไม่ใช้" แตะแล้วขอวาง Widget (ระบบถามยืนยัน) หรือบอกวิธีเอาออก */
@Composable
private fun WidgetRows() {
    val context = LocalContext.current
    val manager = remember { AppWidgetManager.getInstance(context) }
    val component = remember { ComponentName(context, LifePinWidgetReceiver::class.java) }
    // Widget มีหลายขนาด (receiver แยกกัน) ถือว่าใช้อยู่ถ้ามีขนาดใดก็ได้บนหน้าจอหลัก
    fun inUse() = LIFEPIN_WIDGET_RECEIVERS.any { manager.getAppWidgetIds(ComponentName(context, it)).isNotEmpty() }
    var used by remember { mutableStateOf(inUse()) }
    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME) { used = inUse() }
    var hint by remember { mutableStateOf(false) }
    SettingRow(
        label = stringResource(R.string.settings_widget),
        value = stringResource(if (used) R.string.widget_state_on else R.string.widget_state_off),
    ) {
        // Android ไม่ให้แอปลบ Widget เอง: ถ้ามีแล้วบอกวิธีเอาออก ถ้ายังไม่มีให้ขอวาง
        if (used || !manager.isRequestPinAppWidgetSupported) hint = !hint else manager.requestPinAppWidget(component, null, null)
    }
    if (hint) {
        Text(stringResource(if (used) R.string.widget_remove_hint else R.string.widget_add_manual), style = MaterialTheme.typography.bodyMedium, color = LifePinTheme.colors.muted, modifier = Modifier.padding(20.dp))
    }
}

/** แถวตั้งค่า: ชื่อทางซ้าย ค่าปัจจุบันทางขวา */
@Composable
private fun SettingRow(label: String, value: String, icon: ImageVector = LpIcons.UpDown, onClick: (() -> Unit)? = null) {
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
                Icon(icon, null, tint = c.muted, modifier = Modifier.padding(start = 12.dp).size(20.dp))
            } else {
                Spacer(Modifier.width(32.dp))
            }
        }
        RowDivider(Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun <T> ChoiceRow(label: String, options: Map<T, String>, selected: T, reveal: Boolean = false, onSelect: (T) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val themeReveal = LocalThemeReveal.current
    var spot by remember { mutableStateOf(Offset.Zero) }
    val density = LocalDensity.current
    Box(
        Modifier.onGloballyPositioned {
            val b = it.boundsInRoot()
            // กลางตัวหนังสือค่าที่เลือก (ชิดขวา)
            spot = Offset(b.right - with(density) { 56.dp.toPx() }, b.center.y)
        },
    ) {
        SettingRow(label, options[selected].orEmpty()) { open = true }
        Box(Modifier.align(Alignment.BottomEnd).padding(end = 20.dp)) {
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                options.forEach { (value, name) ->
                    DropdownMenuItem(
                        text = { Text(name) },
                        onClick = {
                            open = false
                            if (reveal && value != selected) themeReveal.start(spot) { onSelect(value) } else onSelect(value)
                        },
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
