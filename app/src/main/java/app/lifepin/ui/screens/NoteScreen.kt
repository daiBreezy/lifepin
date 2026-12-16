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
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.toSize
import kotlin.math.roundToInt
import app.lifepin.R
import app.lifepin.data.AttachmentEntity
import app.lifepin.domain.NoteLine
import app.lifepin.domain.NoteText
import app.lifepin.ui.MainViewModel
import app.lifepin.ui.components.CheckSquare
import app.lifepin.ui.components.IconAction
import app.lifepin.ui.components.LpIcons
import app.lifepin.ui.components.CoverCropDialog
import app.lifepin.ui.components.CoverImage
import app.lifepin.ui.components.shareNote
import app.lifepin.ui.components.rememberImage
import app.lifepin.ui.theme.LifePinTheme
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first

/** ตัวแทนบรรทัดหนึ่งในหน้าแก้ไข (เก็บสถานะเคอร์เซอร์แยกต่อบรรทัด) */
private class EditLine(val id: Long, line: NoteLine) {
    var value by mutableStateOf(TextFieldValue(line.text))
    var checked by mutableStateOf(line.checked)
    var bullet by mutableStateOf(line.bullet)
    val image = line.image
    fun toNoteLine() = NoteLine(value.text, checked, bullet, image)
}

/** ตำแหน่งที่จะวางบรรทัดที่กำลังลาก [index] นับในรายการก่อนย้าย [cursor] คือเส้นบอกตำแหน่ง */
private class DropSpot(val index: Int, val cursor: Rect)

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
    var cropping by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf<AttachmentEntity?>(null) }
    val bounds = remember(id) { HashMap<Long, Rect>() }
    var dragId by remember(id) { mutableLongStateOf(-1L) }
    var pointer by remember { mutableStateOf(Offset.Zero) }
    var grab by remember { mutableStateOf(Offset.Zero) }
    var sway by remember { mutableFloatStateOf(0f) }
    var origin by remember { mutableStateOf(Offset.Zero) }
    var area by remember { mutableStateOf(Rect.Zero) }
    val scroll = rememberScrollState()
    val haptic = LocalHapticFeedback.current

    fun newLine(line: NoteLine) = EditLine(nextId++, line)

    LaunchedEffect(id) {
        val saved = vm.item(id).first()
        val parsed = NoteText.parse(saved?.text.orEmpty())
        (if (parsed.isEmpty()) listOf(NoteLine("")) else parsed).forEach { lines.add(newLine(it)) }
        if (lines.last().image != null) lines.add(newLine(NoteLine("")))
        loaded = true
        if (saved == null || NoteText.isBlank(saved.text)) pendingFocus = lines.first().id to 0
    }

    fun raw(): String = NoteText.serialize(lines.map { it.toNoteLine() })

    /** ให้มีบรรทัดพิมพ์ต่อใต้รูปเสมอ */
    fun keepTrailingLine() {
        if (lines.isEmpty() || lines.last().image != null) lines.add(newLine(NoteLine("")))
    }

    // รูปแนบที่ยังไม่อยู่ในเนื้อโน้ต (เพิ่งถ่าย/แนบ หรือแนบจากหน้าลิสต์) ใส่เป็นบรรทัดรูป
    LaunchedEffect(loaded, attachments) {
        if (!loaded) return@LaunchedEffect
        val used = lines.mapNotNull { it.image }.toSet()
        val missing = attachments.filter { it.file !in used }
        if (missing.isEmpty()) return@LaunchedEffect
        val focused = lines.indexOfFirst { it.id == focusedId }
        var at = when {
            focused < 0 -> if (lines.last().value.text.isEmpty() && lines.last().checked == null) lines.lastIndex else lines.size
            lines[focused].value.text.isEmpty() && lines[focused].checked == null && !lines[focused].bullet -> focused
            else -> focused + 1
        }
        missing.forEach { lines.add(at++, newLine(NoteLine("", image = it.file))) }
        keepTrailingLine()
    }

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
        // Enter บนช่องติ๊กหรือหัวข้อย่อยที่ว่างอยู่ = เปลี่ยนกลับเป็นข้อความธรรมดา
        if ((line.checked != null || line.bullet) && line.value.text.isBlank() && nv.text.isBlank()) {
            line.checked = null
            line.bullet = false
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
        val added = parts.drop(1).map { newLine(NoteLine(it, inherit, line.bullet)) }
        lines.addAll(index + 1, added)
        val target = if (partIdx == 0) line.id else added[partIdx - 1].id
        pendingFocus = target to cursorInPart
    }

    fun onBackspaceAtStart(index: Int): Boolean {
        val line = lines[index]
        if (line.checked != null || line.bullet) {
            line.checked = null
            line.bullet = false
            return true
        }
        if (index == 0) return false
        val prev = lines[index - 1]
        if (prev.image != null) {
            // ลบบรรทัดว่างใต้รูปได้ ยกเว้นบรรทัดสุดท้าย
            if (line.value.text.isNotEmpty() || index == lines.lastIndex) return false
            lines.removeAt(index)
            return true
        }
        val joinAt = prev.value.text.length
        prev.value = TextFieldValue(prev.value.text + line.value.text)
        lines.removeAt(index)
        requesters.remove(line.id)
        pendingFocus = prev.id to joinAt
        return true
    }

    fun currentTextLine(): EditLine? =
        lines.firstOrNull { it.id == focusedId && it.image == null } ?: lines.firstOrNull { it.image == null }

    fun toggleCheckbox() {
        val line = currentTextLine() ?: return
        line.checked = if (line.checked == null) false else null
        line.bullet = false
        pendingFocus = line.id to line.value.selection.start
    }

    fun toggleBullet() {
        val line = currentTextLine() ?: return
        line.bullet = !line.bullet
        if (line.bullet) line.checked = null
        pendingFocus = line.id to line.value.selection.start
    }

    fun dropSpot(): DropSpot? {
        val dragged = lines.firstOrNull { it.id == dragId } ?: return null
        val candidates = lines.withIndex().filter { it.value.id != dragId && bounds[it.value.id] != null }
        val target = candidates.minByOrNull { (_, l) ->
            val r = bounds.getValue(l.id)
            val dy = maxOf(r.top - pointer.y, pointer.y - r.bottom, 0f)
            val dx = maxOf(r.left - pointer.x, pointer.x - r.right, 0f)
            dy * 1000f + dx
        } ?: return null
        val r = bounds.getValue(target.value.id)
        return if (dragged.image != null && target.value.image != null) {
            val after = pointer.x > r.center.x
            val x = if (after) r.right else r.left
            DropSpot(target.index + if (after) 1 else 0, Rect(x - 3f, r.top, x + 3f, r.bottom))
        } else {
            val after = pointer.y > r.center.y
            val y = if (after) r.bottom else r.top
            DropSpot(target.index + if (after) 1 else 0, Rect(r.left, y - 3f, r.right, y + 3f))
        }
    }

    fun drop() {
        val spot = dropSpot()
        val from = lines.indexOfFirst { it.id == dragId }
        dragId = -1L
        sway = 0f
        if (spot == null || from < 0) return
        val line = lines.removeAt(from)
        lines.add((if (spot.index > from) spot.index - 1 else spot.index).coerceIn(0, lines.size), line)
        keepTrailingLine()
    }

    /** กดค้างแล้วลากเพื่อย้ายบรรทัด (ใช้กับรูป ช่องติ๊ก และจุดหัวข้อย่อย) */
    fun dragHandle(lineId: Long, at: () -> Offset): Modifier = Modifier.pointerInput(lineId) {
        detectDragGesturesAfterLongPress(
            onDragStart = { local ->
                val rect = bounds[lineId] ?: return@detectDragGesturesAfterLongPress
                pointer = at() + local
                grab = pointer - rect.topLeft
                dragId = lineId
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            },
            onDrag = { change, amount ->
                change.consume()
                pointer += amount
                // แกว่งตามแรงลากเบาๆ ไม่เกิน 7 องศา
                sway = (sway * 0.8f - amount.x * 0.12f).coerceIn(-7f, 7f)
            },
            onDragEnd = { drop() },
            onDragCancel = { dragId = -1L; sway = 0f },
        )
    }

    // เลื่อนหน้าอัตโนมัติเมื่อลากใกล้ขอบบนหรือล่าง
    LaunchedEffect(dragId) {
        while (dragId >= 0) {
            val edge = 120f
            if (pointer.y > area.bottom - edge) scroll.scrollBy(14f)
            if (pointer.y < area.top + edge) scroll.scrollBy(-14f)
            androidx.compose.runtime.withFrameNanos { }
        }
    }

    val coverName = item?.cover
    val density = LocalDensity.current
    val coverMax = 250.dp
    val coverMin = 72.dp
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    // ปกย่อลงตามการเลื่อน พื้นที่ด้านบนที่กันไว้คงที่ เนื้อหาจึงไม่กระโดด
    val coverHeight = with(density) { (coverMax - scroll.value.toDp()).coerceAtLeast(coverMin) }

    Box(Modifier.fillMaxSize().onGloballyPositioned { origin = it.positionInRoot() }) {
        Column(Modifier.fillMaxSize().navigationBarsPadding().imePadding()) {
            Box(Modifier.weight(1f).fillMaxWidth().onGloballyPositioned { area = it.boundsInRoot() }) {
                BoxWithConstraints(
                    Modifier
                        .fillMaxSize()
                        .then(if (coverName == null) Modifier.padding(top = statusTop + 60.dp) else Modifier),
                ) {
                    val viewport = maxHeight
                    Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                // โน้ตสั้นก็ต้องเลื่อนย่อปกได้
                                .heightIn(min = if (coverName != null) viewport + (coverMax - coverMin) else 0.dp)
                                .padding(horizontal = 20.dp),
                        ) {
                            if (coverName != null) Spacer(Modifier.height(coverMax + statusTop + 12.dp))
                            val firstText = lines.indexOfFirst { it.image == null }
                            var index = 0
                            while (index < lines.size) {
                                val line = lines[index]
                                if (line.image != null) {
                                    // รูปที่อยู่ติดกันเรียงต่อกันแถวละ 3
                                    val row = lines.drop(index).takeWhile { it.image != null }.take(3)
                                    androidx.compose.runtime.key("row", row.first().id) {
                                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            row.forEach { cell ->
                                                androidx.compose.runtime.key(cell.id) {
                                                    var at by remember { mutableStateOf(Offset.Zero) }
                                                    val file = vm.attachmentFile(cell.image!!)
                                                    val bmp = rememberImage(file)
                                                    val label = stringResource(R.string.photo_description)
                                                    Box(
                                                        Modifier
                                                            .weight(1f)
                                                            .aspectRatio(1f)
                                                            .onGloballyPositioned { at = it.positionInRoot(); bounds[cell.id] = Rect(it.positionInRoot(), it.size.toSize()) }
                                                            .alpha(if (dragId == cell.id) 0.25f else 1f)
                                                            .clip(RoundedCornerShape(14.dp))
                                                            .background(c.cardAlt)
                                                            .then(dragHandle(cell.id) { at })
                                                            .pointerInput(cell.id) {
                                                                detectTapGestures(
                                                                    onLongPress = {},
                                                                    onTap = { viewing = attachments.firstOrNull { it.file == cell.image } },
                                                                )
                                                            }
                                                            .semantics { contentDescription = label },
                                                    ) {
                                                        if (bmp != null) Image(bmp, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                                    }
                                                }
                                            }
                                            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                                        }
                                    }
                                    index += row.size
                                    continue
                                }
                                val at0 = index
                                androidx.compose.runtime.key(line.id) {
                                    val requester = requesters.getOrPut(line.id) { FocusRequester() }
                                    val isTitle = at0 == firstText && line.checked == null && !line.bullet
                                    val done = line.checked == true
                                    val base = if (isTitle) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyLarge
                                    var rowAt by remember { mutableStateOf(Offset.Zero) }
                                    Row(
                                        Modifier
                                            .fillMaxWidth()
                                            .onGloballyPositioned { rowAt = it.positionInRoot(); bounds[line.id] = Rect(it.positionInRoot(), it.size.toSize()) }
                                            .alpha(if (dragId == line.id) 0.25f else 1f)
                                            .padding(vertical = if (isTitle) 6.dp else 2.dp),
                                        verticalAlignment = Alignment.Top,
                                    ) {
                                        if (line.checked != null) {
                                            Box(
                                                Modifier
                                                    .size(36.dp)
                                                    .then(dragHandle(line.id) { rowAt })
                                                    .pointerInput(line.id) { detectTapGestures(onLongPress = {}, onTap = { line.checked = line.checked != true }) },
                                                contentAlignment = Alignment.CenterStart,
                                            ) { CheckSquare(done) }
                                        } else if (line.bullet) {
                                            Box(Modifier.size(width = 28.dp, height = 33.dp).then(dragHandle(line.id) { rowAt }), contentAlignment = Alignment.Center) {
                                                Box(Modifier.size(6.dp).background(c.muted, CircleShape))
                                            }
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
                                index++
                            }
                            Spacer(Modifier.height(24.dp))
                        }
                    }
                }

                // ปกและแถบปุ่มด้านบน
                if (coverName != null) {
                    Box(Modifier.fillMaxWidth().height(coverHeight + statusTop).background(c.card)) {
                        CoverImage(
                            vm.attachmentFile(coverName), item?.coverX ?: 50f, item?.coverY ?: 50f, item?.coverScale ?: 1f,
                            Modifier.fillMaxSize().clickable { viewing = attachments.firstOrNull { it.file == coverName } },
                        )
                        val bg = MaterialTheme.colorScheme.background
                        Box(
                            Modifier.fillMaxWidth().height(statusTop + 72.dp)
                                .background(Brush.verticalGradient(listOf(bg.copy(alpha = 0.88f), Color.Transparent))),
                        )
                        if (coverHeight > 190.dp) {
                            Box(
                                Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(12.dp)
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Color.Black.copy(alpha = 0.5f))
                                    .clickable(role = Role.Button) { cropping = true }
                                    .padding(horizontal = 14.dp),
                                contentAlignment = Alignment.Center,
                            ) { Text(stringResource(R.string.action_adjust_cover), style = MaterialTheme.typography.labelSmall, color = Color.White) }
                        }
                    }
                }
                Row(
                    Modifier.fillMaxWidth().padding(top = statusTop).padding(horizontal = 8.dp, vertical = 6.dp),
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
                IconAction(LpIcons.ListView, stringResource(R.string.action_bullet), { toggleBullet() })
                IconAction(LpIcons.Camera, stringResource(R.string.action_camera), { onCamera(id) })
                IconAction(LpIcons.Image, stringResource(R.string.action_gallery), { onGallery(id) })
            }
        }

        // เส้นบอกตำแหน่งวาง และสำเนาที่ลอยตามนิ้ว
        val dragged = lines.firstOrNull { it.id == dragId }
        val rect = bounds[dragId]
        if (dragged != null && rect != null) {
            val spot = dropSpot()
            val accent = c.accent
            androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                if (spot != null) {
                    val r = spot.cursor.translate(-origin)
                    drawRoundRect(accent, r.topLeft, r.size, CornerRadius(3f))
                    drawCircle(accent, 9f, Offset(r.left + if (r.width > r.height) 0f else 3f, if (r.width > r.height) r.center.y else r.top))
                }
            }
            val angle by animateFloatAsState(sway, spring(dampingRatio = 0.5f, stiffness = 60f), label = "sway")
            val topLeft = pointer - grab - origin
            Box(
                Modifier
                    .offset { IntOffset(topLeft.x.roundToInt(), topLeft.y.roundToInt()) }
                    .size(with(density) { rect.width.toDp() }, with(density) { rect.height.toDp() })
                    .graphicsLayer {
                        transformOrigin = TransformOrigin((grab.x / rect.width).coerceIn(0f, 1f), (grab.y / rect.height).coerceIn(0f, 1f))
                        rotationZ = if (dragged.image != null) angle else angle * 0.3f
                        scaleX = 1.06f
                        scaleY = 1.06f
                    }
                    .shadow(16.dp, RoundedCornerShape(14.dp))
                    .background(c.card),
            ) {
                val image = dragged.image
                if (image != null) {
                    rememberImage(vm.attachmentFile(image))?.let { Image(it, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
                } else {
                    Text(
                        dragged.value.text,
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.align(Alignment.CenterStart).padding(horizontal = 12.dp),
                    )
                }
            }
        }
    }

    if (cropping) {
        val current = item
        val name = current?.cover
        if (current != null && name != null) {
            CoverCropDialog(
                vm.attachmentFile(name), current.coverX, current.coverY, current.coverScale,
                onDismiss = { cropping = false },
                onSave = { x, y, zoom -> vm.setCoverPosition(id, x, y, zoom); cropping = false },
            )
        }
    }

    confirmDelete?.let { a ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text(stringResource(R.string.delete_photo_title)) },
            text = { Text(stringResource(R.string.delete_photo_body)) },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    lines.removeAll { it.image == a.file }
                    keepTrailingLine()
                    vm.removeAttachment(a)
                    confirmDelete = null
                }) { Text(stringResource(R.string.action_delete), color = c.warn) }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { confirmDelete = null }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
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
                val isCover = item?.cover == a.file
                androidx.compose.material3.TextButton(onClick = { vm.setCover(id, if (isCover) null else a.file); viewing = null }) {
                    Text(stringResource(if (isCover) R.string.action_remove_cover else R.string.action_set_cover))
                }
                if (isCover) {
                    androidx.compose.material3.TextButton(onClick = { cropping = true; viewing = null }) {
                        Text(stringResource(R.string.action_adjust_cover))
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    androidx.compose.material3.TextButton(onClick = { confirmDelete = a; viewing = null }) {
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
