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
import app.lifepin.R
import app.lifepin.data.FolderEntity
import app.lifepin.data.FolderWithCount
import app.lifepin.data.ItemEntity
import app.lifepin.domain.NoteText
import app.lifepin.settings.ThemeMode
import app.lifepin.ui.MainViewModel
import app.lifepin.ui.Route
import app.lifepin.ui.components.AuroraBackground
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

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            TitleBar(stringResource(R.string.app_name))
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 100.dp)) {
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
                        title = stringResource(R.string.archive_title),
                        subtitle = pluralStringResource(R.plurals.item_count, archivedCount, archivedCount),
                        onOpen = { vm.go(Route.Archive) },
                    )
                }
            }
        }
        val newFolder = stringResource(R.string.new_folder_title)
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 32.dp, bottom = 32.dp)
                .size(60.dp)
                .clip(CircleShape)
                .background(c.accent)
                .clickable(role = Role.Button) { creating = true }
                .semantics { contentDescription = newFolder },
            contentAlignment = Alignment.Center,
        ) { Icon(LpIcons.Plus, null, tint = c.onAccent, modifier = Modifier.size(28.dp)) }
    }

    if (creating) {
        FolderDialog(
            title = stringResource(R.string.new_folder_title),
            initialName = "",
            initialIcon = null,
            initialColor = null,
            confirm = stringResource(R.string.action_create),
            onDismiss = { creating = false },
        ) { name, icon, color -> vm.createFolder(name, icon, color); creating = false }
    }
    renaming?.let { folder ->
        FolderDialog(
            title = stringResource(R.string.edit_folder_title),
            initialName = folder.name,
            initialIcon = folder.icon,
            initialColor = folder.color,
            confirm = stringResource(R.string.action_done),
            onDismiss = { renaming = null },
        ) { name, icon, color -> vm.updateFolder(folder.id, name, icon, color); renaming = null }
    }
    deleting?.let { f ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(R.string.delete_folder_title, f.folder.name)) },
            text = { Text(stringResource(R.string.delete_folder_body)) },
            confirmButton = {
                TextButton(onClick = { vm.deleteFolder(f.folder.id); deleting = null }) {
                    Text(stringResource(R.string.action_delete), color = c.warn)
                }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}

@Composable
private fun FolderDialog(
    title: String,
    initialName: String,
    initialIcon: String?,
    initialColor: Int?,
    confirm: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String?, Int?) -> Unit,
) {
    val c = LifePinTheme.colors
    var name by remember { mutableStateOf(initialName) }
    var icon by remember { mutableStateOf(initialIcon ?: "folder") }
    var color by remember { mutableStateOf(initialColor) }
    val iconLabel = stringResource(R.string.folder_icon)
    val colorLabel = stringResource(R.string.folder_color)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                androidx.compose.material3.OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(30) },
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.folder_name_hint)) },
                )
                Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FolderIcons.colors.forEachIndexed { i, value ->
                        Box(
                            Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable(role = Role.RadioButton) { color = value }
                                .semantics { contentDescription = "$colorLabel ${i + 1}" },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                Modifier
                                    .size(if (color == value) 32.dp else 22.dp)
                                    .clip(CircleShape)
                                    .background(FolderIcons.color(value, c.accent)),
                            )
                        }
                    }
                }
                LazyVerticalGrid(GridCells.Adaptive(44.dp), Modifier.padding(top = 8.dp).height(200.dp)) {
                    gridItems(FolderIcons.keys) { key ->
                        Box(
                            Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(if (key == icon) c.cardAlt else Color.Transparent)
                                .clickable(role = Role.RadioButton) { icon = key }
                                .semantics { contentDescription = "$iconLabel $key" },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                FolderIcons.vector(key),
                                null,
                                tint = if (key == icon) FolderIcons.color(color, c.accent) else c.muted,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(name, icon, color) }, enabled = name.isNotBlank()) { Text(confirm) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@Composable
fun FolderScreen(vm: MainViewModel, folderId: Long, photos: PhotoActions) {
    val folder by vm.folder(folderId).collectAsStateWithLifecycle(null)
    val items by vm.itemsIn(folderId).collectAsStateWithLifecycle(emptyList())
    val cardView by vm.cardView.collectAsStateWithLifecycle()
    val c = LifePinTheme.colors
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            TitleBar(folder?.name.orEmpty(), onBack = { vm.back() }, backDescription = stringResource(R.string.action_back)) {
                IconAction(
                    if (cardView) LpIcons.ListView else LpIcons.Widgets,
                    stringResource(if (cardView) R.string.view_list else R.string.view_card),
                    { vm.setCardView(!cardView) },
                )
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
                NoteCardGrid(vm, items, bottomPadding = 100.dp)
            } else {
                ItemList(vm, items, photos, bottomPadding = 100.dp)
            }
        }
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 20.dp)
                .height(52.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(c.accent)
                .clickable(role = Role.Button) { vm.newNote(folderId) }
                .padding(horizontal = 28.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(stringResource(R.string.new_note), style = MaterialTheme.typography.labelLarge, color = c.onAccent)
        }
    }
}

@Composable
fun ArchiveScreen(vm: MainViewModel) {
    val items by vm.archived.collectAsStateWithLifecycle()
    val c = LifePinTheme.colors
    Column(Modifier.fillMaxSize()) {
        TitleBar(stringResource(R.string.archive_title), onBack = { vm.back() }, backDescription = stringResource(R.string.action_back))
        if (items.isEmpty()) {
            Text(stringResource(R.string.empty_archive), style = MaterialTheme.typography.bodyMedium, color = c.muted, modifier = Modifier.padding(20.dp))
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = ListPadding) {
            items(items, key = { it.id }) { item ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(CardHeight)
                        .clickable(role = Role.Button) { vm.openNote(item.id) }
                        .padding(start = 20.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        NoteText.title(item.text).ifEmpty { stringResource(R.string.untitled) },
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { vm.restore(item.id) }) { Text(stringResource(R.string.action_restore)) }
                }
                RowDivider()
            }
        }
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
    onMicPress: () -> Unit,
    onMicRelease: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val items by vm.quickNotes.collectAsStateWithLifecycle()
    val cardView by vm.cardView.collectAsStateWithLifecycle()
    val c = LifePinTheme.colors
    val recording = voiceState is VoiceState.Listening || voiceState is VoiceState.Starting
    val micSize = 76.dp
    val dockBottom = 44.dp
    Box(Modifier.fillMaxSize()) {
        AuroraBackground(recording, micCenterFromBottom = dockBottom + micSize / 2, modifier = Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize()) {
            TitleBar(stringResource(R.string.quick_title)) {
                IconAction(
                    if (cardView) LpIcons.ListView else LpIcons.Widgets,
                    stringResource(if (cardView) R.string.view_list else R.string.view_card),
                    { vm.setCardView(!cardView) },
                )
            }
            if (items.isEmpty()) {
                Text(stringResource(R.string.quick_empty), style = MaterialTheme.typography.bodyMedium, color = c.muted, modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp))
            }
            if (cardView) {
                NoteCardGrid(vm, items, bottomPadding = dockBottom + micSize + 40.dp)
            } else {
                ItemList(vm, items, photos, bottomPadding = dockBottom + micSize + 40.dp)
            }
        }
        Column(
            Modifier.align(Alignment.BottomCenter).padding(bottom = dockBottom),
            horizontalAlignment = Alignment.CenterHorizontally,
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
                    modifier = Modifier.padding(horizontal = 32.dp, vertical = 8.dp),
                )
            }
            if (micDenied) {
                TextButton(onClick = onOpenSettings) { Text(stringResource(R.string.open_settings)) }
            }
            val micDescription = stringResource(R.string.mic_note_description)
            Box(
                Modifier
                    .size(micSize)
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
            ) { Icon(LpIcons.Mic, null, tint = c.onAccent, modifier = Modifier.size(32.dp)) }
        }
    }
}

@Composable
fun WidgetScreen() {
    val context = LocalContext.current
    val c = LifePinTheme.colors
    Column(Modifier.fillMaxSize()) {
        TitleBar(stringResource(R.string.widget_title))
        Text(
            stringResource(R.string.widget_body),
            style = MaterialTheme.typography.bodyLarge,
            color = c.muted,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
        )
        val manager = AppWidgetManager.getInstance(context)
        if (manager.isRequestPinAppWidgetSupported) {
            Box(
                Modifier
                    .padding(20.dp)
                    .height(52.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(c.accent)
                    .clickable(role = Role.Button) {
                        manager.requestPinAppWidget(ComponentName(context, LifePinWidgetReceiver::class.java), null, null)
                    }
                    .padding(horizontal = 28.dp),
                contentAlignment = Alignment.Center,
            ) { Text(stringResource(R.string.widget_add), style = MaterialTheme.typography.labelLarge, color = c.onAccent) }
        } else {
            Text(stringResource(R.string.widget_add_manual), style = MaterialTheme.typography.bodyMedium, color = c.muted, modifier = Modifier.padding(20.dp))
        }
    }
}

@Composable
fun SettingsScreen(vm: MainViewModel) {
    val language by vm.voiceLanguage.collectAsStateWithLifecycle()
    val theme by vm.theme.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize()) {
        TitleBar(stringResource(R.string.settings_title))
        SectionLabel(stringResource(R.string.settings_voice_language))
        Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Chip(stringResource(R.string.voice_lang_th), language == VoiceLanguage.TH) { vm.setVoiceLanguage(VoiceLanguage.TH) }
            Chip(stringResource(R.string.voice_lang_en), language == VoiceLanguage.EN) { vm.setVoiceLanguage(VoiceLanguage.EN) }
        }
        SectionLabel(stringResource(R.string.settings_theme))
        Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Chip(stringResource(R.string.theme_dark), theme == ThemeMode.DARK) { vm.setTheme(ThemeMode.DARK) }
            Chip(stringResource(R.string.theme_light), theme == ThemeMode.LIGHT) { vm.setTheme(ThemeMode.LIGHT) }
        }
        val context = LocalContext.current
        val version = remember { context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty() }
        Text(
            stringResource(R.string.settings_version, version),
            style = MaterialTheme.typography.bodyMedium,
            color = LifePinTheme.colors.muted,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp),
        )
    }
}

@Composable
private fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    val c = LifePinTheme.colors
    Box(
        Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(if (selected) c.accent else c.card)
            .border(BorderStroke(1.dp, if (selected) c.accent else c.line), RoundedCornerShape(24.dp))
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = if (selected) c.onAccent else MaterialTheme.colorScheme.onSurface)
    }
}
