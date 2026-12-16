package app.lifepin.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.lifepin.R
import app.lifepin.data.AttachmentEntity
import app.lifepin.domain.NoteLine
import app.lifepin.domain.NoteText
import app.lifepin.ui.MainViewModel
import app.lifepin.ui.components.CheckSquare
import app.lifepin.ui.components.IconAction
import app.lifepin.ui.components.LpIcons
import app.lifepin.ui.components.PhotoThumb
import app.lifepin.ui.components.shareNote
import app.lifepin.ui.components.rememberImage
import app.lifepin.ui.theme.LifePinTheme
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first

/** ตัวแทนบรรทัดหนึ่งในหน้าแก้ไข (เก็บสถานะเคอร์เซอร์แยกต่อบรรทัด) */
private class EditLine(val id: Long, text: String, checked: Boolean?) {
    var value by mutableStateOf(TextFieldValue(text))
    var checked by mutableStateOf(checked)
}

/** หน้าแก้ไขโน้ตแบบ Free-form ไม่มีกรอบ บรรทัดแรกเป็นหัวข้อใหญ่ แต่ละบรรทัดเป็นช่องติ๊กได้ */
@OptIn(FlowPreview::class)
@Composable
fun NoteScreen(vm: MainViewModel, id: Long, onCamera: (Long) -> Unit, onGallery: (Long) -> Unit) {
    val c = LifePinTheme.colors
    val lines = remember(id) { mutableStateListOf<EditLine>() }
    var nextId by remember(id) { mutableLongStateOf(1L) }
    var focusedId by remember(id) { mutableLongStateOf(-1L) }
    var pendingFocus by remember(id) { mutableStateOf<Pair<Long, Int>?>(null) }
    var loaded by remember(id) { mutableStateOf(false) }
    val requesters = remember(id) { HashMap<Long, FocusRequester>() }
    val item by vm.item(id).collectAsStateWithLifecycle(null)
    val attachments by vm.attachments(id).collectAsStateWithLifecycle(emptyList())
    var viewing by remember { mutableStateOf<AttachmentEntity?>(null) }

    fun newLine(text: String, checked: Boolean?) = EditLine(nextId++, text, checked)

    LaunchedEffect(id) {
        val saved = vm.item(id).first()
        val parsed = NoteText.parse(saved?.text.orEmpty())
        (if (parsed.isEmpty()) listOf(NoteLine("")) else parsed).forEach { lines.add(newLine(it.text, it.checked)) }
        loaded = true
        if (saved == null || NoteText.isBlank(saved.text)) pendingFocus = lines.first().id to 0
    }

    fun raw(): String = NoteText.serialize(lines.map { NoteLine(it.value.text, it.checked) })

    // เก็บข้อความล่าสุดไว้ให้ปุ่มย้อนกลับเซฟก่อนปิด และเซฟอัตโนมัติเมื่อหยุดพิมพ์
    LaunchedEffect(id, loaded) {
        if (!loaded) return@LaunchedEffect
        snapshotFlow { raw() }.debounce(400).collect { vm.saveText(id, it) }
    }
    LaunchedEffect(id, loaded) {
        if (!loaded) return@LaunchedEffect
        snapshotFlow { raw() }.collect { vm.editorRaw = it }
    }

    LaunchedEffect(pendingFocus) {
        val (target, cursor) = pendingFocus ?: return@LaunchedEffect
        val line = lines.firstOrNull { it.id == target } ?: return@LaunchedEffect
        line.value = line.value.copy(selection = TextRange(cursor.coerceIn(0, line.value.text.length)))
        androidx.compose.runtime.withFrameNanos { }
        requesters[target]?.runCatching { requestFocus() }
        pendingFocus = null
    }

    fun onChange(index: Int, nv: TextFieldValue) {
        val line = lines[index]
        if ('\n' !in nv.text) {
            line.value = nv
            return
        }
        // Enter บนช่องติ๊กที่ว่างอยู่ = เปลี่ยนกลับเป็นข้อความธรรมดา
        if (line.checked != null && line.value.text.isBlank() && nv.text.isBlank()) {
            line.checked = null
            line.value = TextFieldValue("")
            return
        }
        val parts = nv.text.split('\n')
        var acc = 0
        var partIdx = 0
        while (partIdx < parts.size - 1 && nv.selection.start > acc + parts[partIdx].length) {
            acc += parts[partIdx].length + 1
            partIdx++
        }
        val cursorInPart = nv.selection.start - acc
        line.value = TextFieldValue(parts[0])
        val inherit = line.checked?.let { false }
        val added = parts.drop(1).map { newLine(it, inherit) }
        lines.addAll(index + 1, added)
        val target = if (partIdx == 0) line.id else added[partIdx - 1].id
        pendingFocus = target to cursorInPart
    }

    fun onBackspaceAtStart(index: Int): Boolean {
        val line = lines[index]
        if (line.checked != null) {
            line.checked = null
            return true
        }
        if (index == 0) return false
        val prev = lines[index - 1]
        val joinAt = prev.value.text.length
        prev.value = TextFieldValue(prev.value.text + line.value.text)
        lines.removeAt(index)
        requesters.remove(line.id)
        pendingFocus = prev.id to joinAt
        return true
    }

    fun toggleCheckbox() {
        val line = lines.firstOrNull { it.id == focusedId } ?: lines.firstOrNull() ?: return
        line.checked = if (line.checked == null) false else null
        pendingFocus = line.id to line.value.selection.start
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconAction(LpIcons.Back, stringResource(R.string.action_back), { vm.back() })
            Spacer(Modifier.weight(1f))
            val pinned = item?.pinned == true
            IconAction(
                if (pinned) LpIcons.Pin else LpIcons.PinOutline,
                stringResource(if (pinned) R.string.action_unpin else R.string.action_pin),
                { vm.togglePin(id) },
                tint = if (pinned) c.accent else MaterialTheme.colorScheme.onBackground,
            )
            val context = LocalContext.current
            val shareLabel = stringResource(R.string.action_share)
            IconAction(LpIcons.Share, shareLabel, { shareNote(context, NoteText.share(raw()), shareLabel) })
            IconAction(LpIcons.Archive, stringResource(R.string.action_archive), { vm.archiveAndClose(id) })
        }

        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        ) {
            lines.forEachIndexed { index, line ->
                androidx.compose.runtime.key(line.id) {
                    val requester = requesters.getOrPut(line.id) { FocusRequester() }
                    val isTitle = index == 0 && line.checked == null
                    val done = line.checked == true
                    val base = if (isTitle) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyLarge
                    Row(Modifier.fillMaxWidth().padding(vertical = if (isTitle) 6.dp else 2.dp), verticalAlignment = Alignment.Top) {
                        if (line.checked != null) {
                            Box(
                                Modifier.size(36.dp).clickable { line.checked = !done },
                                contentAlignment = Alignment.CenterStart,
                            ) { CheckSquare(done) }
                        }
                        Box(Modifier.weight(1f)) {
                            if (isTitle && line.value.text.isEmpty()) {
                                Text(stringResource(R.string.note_title_hint), style = base, color = c.muted.copy(alpha = 0.6f))
                            }
                            BasicTextField(
                                value = line.value,
                                onValueChange = { nv -> lines.indexOf(line).takeIf { it >= 0 }?.let { onChange(it, nv) } },
                                textStyle = base.copy(
                                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = if (done) 0.5f else 1f),
                                    textDecoration = if (done) TextDecoration.LineThrough else null,
                                ),
                                cursorBrush = SolidColor(c.accent),
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = if (line.checked != null) 6.dp else 4.dp)
                                    .focusRequester(requester)
                                    .onFocusChanged { if (it.isFocused) focusedId = line.id }
                                    .onPreviewKeyEvent { e ->
                                        val at = lines.indexOf(line)
                                        e.type == KeyEventType.KeyDown && e.key == Key.Backspace &&
                                            line.value.selection.collapsed && line.value.selection.start == 0 &&
                                            at >= 0 && onBackspaceAtStart(at)
                                    },
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }

        if (attachments.isNotEmpty()) {
            LazyRow(
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 8.dp),
            ) {
                items(attachments, key = { it.id }) { a ->
                    PhotoThumb(
                        vm.attachmentFile(a.file), 64.dp, stringResource(R.string.photo_description),
                        Modifier.clickable { viewing = a },
                    )
                }
            }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 24.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(c.card)
                .border(androidx.compose.foundation.BorderStroke(1.dp, c.line), RoundedCornerShape(22.dp)),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            IconAction(LpIcons.CheckboxToggle, stringResource(R.string.action_toggle_checkbox), { toggleCheckbox() })
            IconAction(LpIcons.Camera, stringResource(R.string.action_camera), { onCamera(id) })
            IconAction(LpIcons.Image, stringResource(R.string.action_gallery), { onGallery(id) })
        }
    }

    viewing?.let { a ->
        Dialog(onDismissRequest = { viewing = null }) {
            val bmp = rememberImage(vm.attachmentFile(a.file))
            Column(
                Modifier.clip(RoundedCornerShape(22.dp)).background(c.card).padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (bmp != null) {
                    androidx.compose.foundation.Image(
                        bmp, stringResource(R.string.photo_description),
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)),
                        contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    androidx.compose.material3.TextButton(onClick = { vm.removeAttachment(a); viewing = null }) {
                        Text(stringResource(R.string.action_delete_photo), color = c.warn)
                    }
                    androidx.compose.material3.TextButton(onClick = { viewing = null }) {
                        Text(stringResource(R.string.action_close))
                    }
                }
            }
        }
    }
}
