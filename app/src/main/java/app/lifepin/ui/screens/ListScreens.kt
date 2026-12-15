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
import app.lifepin.data.ItemEntity
import app.lifepin.domain.NoteText
import app.lifepin.settings.ThemeMode
import app.lifepin.ui.MainViewModel
import app.lifepin.ui.Route
import app.lifepin.ui.components.AuroraBackground
import app.lifepin.ui.components.CardGap
import app.lifepin.ui.components.CardHeight
import app.lifepin.ui.components.CardShape
import app.lifepin.ui.components.DashedCardButton
import app.lifepin.ui.components.FolderCard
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
        verticalArrangement = Arrangement.spacedBy(CardGap),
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

    Column(Modifier.fillMaxSize()) {
        TitleBar(stringResource(R.string.app_name))
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = ListPadding,
            verticalArrangement = Arrangement.spacedBy(CardGap),
        ) {
            item { SectionLabel(stringResource(R.string.section_folders)) }
            items(folders, key = { it.folder.id }) { f ->
                FolderCard(
                    LpIcons.Folder,
                    f.folder.name,
                    pluralStringResource(R.plurals.item_count, f.count, f.count),
                ) { vm.go(Route.Folder(f.folder.id)) }
            }
            item {
                FolderCard(
                    LpIcons.Archive,
                    stringResource(R.string.archive_title),
                    pluralStringResource(R.plurals.item_count, archivedCount, archivedCount),
                ) { vm.go(Route.Archive) }
            }
            item { DashedCardButton(stringResource(R.string.new_folder)) { creating = true } }
        }
    }

    if (creating) NewFolderDialog(onDismiss = { creating = false }, onCreate = { vm.createFolder(it); creating = false })
}

@Composable
private fun NewFolderDialog(onDismiss: () -> Unit, onCreate: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.new_folder_title)) },
        text = {
            androidx.compose.material3.OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                placeholder = { Text(stringResource(R.string.folder_name_hint)) },
            )
        },
        confirmButton = {
            TextButton(onClick = { onCreate(name) }, enabled = name.isNotBlank()) {
                Text(stringResource(R.string.action_create))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@Composable
fun FolderScreen(vm: MainViewModel, folderId: Long, photos: PhotoActions) {
    val folder by vm.folder(folderId).collectAsStateWithLifecycle(null)
    val items by vm.itemsIn(folderId).collectAsStateWithLifecycle(emptyList())
    val c = LifePinTheme.colors
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            TitleBar(folder?.name.orEmpty(), onBack = { vm.back() }, backDescription = stringResource(R.string.action_back))
            if (items.isEmpty()) {
                Text(
                    stringResource(R.string.empty_folder),
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.muted,
                    modifier = Modifier.padding(20.dp),
                )
            }
            ItemList(vm, items, photos, bottomPadding = 100.dp)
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
        LazyColumn(Modifier.fillMaxSize(), contentPadding = ListPadding, verticalArrangement = Arrangement.spacedBy(CardGap)) {
            items(items, key = { it.id }) { item ->
                Row(
                    Modifier
                        .padding(horizontal = 20.dp)
                        .fillMaxWidth()
                        .height(CardHeight)
                        .clip(CardShape)
                        .background(c.card)
                        .border(BorderStroke(1.dp, c.line), CardShape)
                        .clickable(role = Role.Button) { vm.openNote(item.id) }
                        .padding(start = 16.dp, end = 4.dp),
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
    val c = LifePinTheme.colors
    val recording = voiceState is VoiceState.Listening || voiceState is VoiceState.Starting
    val micSize = 76.dp
    val dockBottom = 44.dp
    Box(Modifier.fillMaxSize()) {
        AuroraBackground(recording, micCenterFromBottom = dockBottom + micSize / 2, modifier = Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize()) {
            TitleBar(stringResource(R.string.quick_title))
            if (items.isEmpty()) {
                Text(stringResource(R.string.quick_empty), style = MaterialTheme.typography.bodyMedium, color = c.muted, modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp))
            }
            ItemList(vm, items, photos, bottomPadding = dockBottom + micSize + 40.dp)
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
