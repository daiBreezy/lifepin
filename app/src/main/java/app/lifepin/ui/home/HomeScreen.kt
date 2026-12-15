package app.lifepin.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.lifepin.R
import app.lifepin.data.ItemEntity
import app.lifepin.data.ItemType
import app.lifepin.voice.VoiceLanguage
import app.lifepin.voice.VoiceMessage
import app.lifepin.voice.VoiceState

private sealed interface DialogState {
    data object Add : DialogState
    data class Edit(val item: ItemEntity) : DialogState
}

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    voiceState: VoiceState,
    voiceMessage: VoiceMessage?,
    micDenied: Boolean,
    onMicPress: (ItemType) -> Unit,
    onMicRelease: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val todos by viewModel.todos.collectAsStateWithLifecycle()
    val voiceLanguage by viewModel.voiceLanguage.collectAsStateWithLifecycle()
    var dialog by remember { mutableStateOf<DialogState?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            VoiceBar(
                state = voiceState,
                message = voiceMessage,
                micDenied = micDenied,
                onPress = onMicPress,
                onRelease = onMicRelease,
                onOpenSettings = onOpenSettings,
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { dialog = DialogState.Add },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ) { Text(stringResource(R.string.add_by_typing)) }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(padding),
            // ช่องว่างด้านล่างเผื่อไม่ให้ปุ่ม "เพิ่ม" ทับรายการสุดท้าย
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(R.string.app_name),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    // ตัวเลือกภาษาเสียงชั่วคราว จะย้ายไปหน้าตั้งค่าในเฟส 5
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = voiceLanguage == VoiceLanguage.TH,
                            onClick = { viewModel.setVoiceLanguage(VoiceLanguage.TH) },
                            label = { Text(stringResource(R.string.voice_lang_th)) },
                        )
                        FilterChip(
                            selected = voiceLanguage == VoiceLanguage.EN,
                            onClick = { viewModel.setVoiceLanguage(VoiceLanguage.EN) },
                            label = { Text(stringResource(R.string.voice_lang_en)) },
                        )
                    }
                }
            }
            item { SectionTitle(stringResource(R.string.section_notes)) }
            if (notes.isEmpty()) item { EmptyHint(stringResource(R.string.empty_notes)) }
            items(notes, key = { "n${it.id}" }) { item ->
                ItemRow(
                    item = item,
                    onClick = { dialog = DialogState.Edit(item) },
                    onToggle = {},
                    onArchive = { viewModel.archive(item.id) },
                )
            }
            item { SectionTitle(stringResource(R.string.section_todos)) }
            if (todos.isEmpty()) item { EmptyHint(stringResource(R.string.empty_todos)) }
            items(todos, key = { "t${it.id}" }) { item ->
                ItemRow(
                    item = item,
                    onClick = { dialog = DialogState.Edit(item) },
                    onToggle = { viewModel.toggleDone(item.id) },
                    onArchive = { viewModel.archive(item.id) },
                )
            }
        }
    }

    when (val d = dialog) {
        DialogState.Add -> ItemDialog(
            initialText = "",
            initialType = ItemType.NOTE,
            typeEditable = true,
            onDismiss = { dialog = null },
            onSave = { type, text ->
                viewModel.add(type, text)
                dialog = null
            },
        )
        is DialogState.Edit -> ItemDialog(
            initialText = d.item.text,
            initialType = d.item.type,
            typeEditable = false,
            onDismiss = { dialog = null },
            onSave = { _, text ->
                viewModel.edit(d.item.id, text)
                dialog = null
            },
        )
        null -> Unit
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        modifier = Modifier.padding(top = 16.dp),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun EmptyHint(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
    )
}

@Composable
private fun ItemRow(
    item: ItemEntity,
    onClick: () -> Unit,
    onToggle: () -> Unit,
    onArchive: () -> Unit,
) {
    val done = item.doneAt != null
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .clickable(onClick = onClick)
                .heightIn(min = 56.dp)
                .padding(start = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (item.type == ItemType.TODO) {
                Checkbox(checked = done, onCheckedChange = { onToggle() })
            }
            Text(
                item.text,
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 12.dp),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (done) 0.5f else 1f),
                textDecoration = if (done) TextDecoration.LineThrough else null,
            )
            TextButton(onClick = onArchive) { Text(stringResource(R.string.action_archive)) }
        }
    }
}

@Composable
private fun ItemDialog(
    initialText: String,
    initialType: ItemType,
    typeEditable: Boolean,
    onDismiss: () -> Unit,
    onSave: (ItemType, String) -> Unit,
) {
    var text by rememberSaveable { mutableStateOf(initialText) }
    var type by rememberSaveable { mutableStateOf(initialType) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(if (typeEditable) R.string.dialog_add_title else R.string.dialog_edit_title))
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (typeEditable) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = type == ItemType.NOTE,
                            onClick = { type = ItemType.NOTE },
                            label = { Text(stringResource(R.string.type_note)) },
                        )
                        FilterChip(
                            selected = type == ItemType.TODO,
                            onClick = { type = ItemType.TODO },
                            label = { Text(stringResource(R.string.type_todo)) },
                        )
                    }
                }
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(type, text) }, enabled = text.isNotBlank()) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}
