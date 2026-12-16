package app.lifepin.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.lifepin.R
import app.lifepin.ui.theme.LifePinTheme

private val Hues = listOf(0f, 60f, 120f, 180f, 240f, 300f, 360f).map { Color.hsv(it % 360f, 1f, 1f) }

/** แผ่นสร้าง/แก้ไขโฟลเดอร์: ชื่อ ไอคอน (ค้นหาได้) และสี (ชุดสำเร็จหรือเลือกเอง) */
@Composable
fun FolderSheet(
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
    var open by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    val names = stringArrayResource(R.array.folder_icon_names)
    val iconLabel = stringResource(R.string.folder_icon)
    val colorLabel = stringResource(R.string.folder_color)
    val tint = FolderIcons.color(color, c.accent)

    BottomSheet(title, onDismiss) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it.take(30) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            placeholder = { Text(stringResource(R.string.folder_name_hint)) },
            modifier = Modifier.fillMaxWidth(),
        )
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Field(iconLabel, open == "icon", Modifier.weight(1f), { open = if (open == "icon") null else "icon" }) {
                Icon(FolderIcons.vector(icon), null, tint = tint, modifier = Modifier.size(24.dp))
            }
            Field(colorLabel, open == "color", Modifier.weight(1f), { open = if (open == "color") null else "color" }) {
                Box(Modifier.size(22.dp).background(tint, CircleShape))
            }
        }
        if (open == "icon") {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                placeholder = { Text(stringResource(R.string.search_icon)) },
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
            )
            val shown = FolderIcons.keys.withIndex().filter { (i, key) ->
                val q = query.trim()
                q.isEmpty() || key.contains(q, ignoreCase = true) || names.getOrNull(i)?.contains(q, ignoreCase = true) == true
            }
            if (shown.isEmpty()) Text(stringResource(R.string.no_icon), color = c.muted, modifier = Modifier.padding(12.dp))
            LazyVerticalGrid(GridCells.Fixed(6), Modifier.padding(top = 8.dp).height(232.dp)) {
                items(shown, key = { it.value }) { (i, key) ->
                    Box(
                        Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (key == icon) c.cardAlt else Color.Transparent)
                            .clickable(role = Role.RadioButton) { icon = key }
                            .semantics { contentDescription = names.getOrNull(i) ?: key },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(FolderIcons.vector(key), null, tint = if (key == icon) tint else c.muted, modifier = Modifier.size(26.dp))
                    }
                }
            }
        }
        if (open == "color") ColorPicker(color, colorLabel) { color = it }
        Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
            PillButton(stringResource(R.string.action_cancel), onClick = onDismiss)
            PillButton(confirm, filled = c.accent, textColor = c.onAccent) { if (name.isNotBlank()) onConfirm(name, icon, color) }
        }
    }
}

@Composable
private fun Field(label: String, open: Boolean, modifier: Modifier, onClick: () -> Unit, value: @Composable () -> Unit) {
    val c = LifePinTheme.colors
    Row(
        modifier
            .height(56.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (open) c.cardAlt else c.card)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = c.muted, modifier = Modifier.weight(1f))
        value()
        Icon(LpIcons.UpDown, null, tint = c.muted, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun ColorPicker(color: Int?, label: String, onPick: (Int?) -> Unit) {
    val c = LifePinTheme.colors
    var custom by remember { mutableStateOf(color != null && color !in FolderIcons.colors) }
    val start = remember { FloatArray(3).also { android.graphics.Color.colorToHSV(color ?: c.accent.toArgb(), it) } }
    var h by remember { mutableFloatStateOf(start[0]) }
    var s by remember { mutableFloatStateOf(start[1]) }
    var v by remember { mutableFloatStateOf(start[2]) }
    var hex by remember { mutableStateOf("#%06X".format((color ?: c.accent.toArgb()) and 0xFFFFFF)) }
    fun update() {
        val argb = Color.hsv(h, s, v).toArgb()
        hex = "#%06X".format(argb and 0xFFFFFF)
        onPick(argb)
    }
    Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        FolderIcons.colors.forEachIndexed { i, value ->
            Swatch(Brush.linearGradient(List(2) { FolderIcons.color(value, c.accent) }), !custom && color == value, "$label ${i + 1}") {
                custom = false
                onPick(value)
            }
        }
        Swatch(Brush.sweepGradient(Hues), custom, stringResource(R.string.custom_color)) { custom = true }
    }
    if (!custom) return
    Box(
        Modifier
            .fillMaxWidth()
            .height(140.dp)
            .padding(top = 10.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.horizontalGradient(listOf(Color.White, Color.hsv(h, 1f, 1f))))
            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
            .pointerInput(Unit) {
                fun at(p: Offset) {
                    s = (p.x / size.width).coerceIn(0f, 1f)
                    v = 1f - (p.y / size.height).coerceIn(0f, 1f)
                    update()
                }
                detectTapGestures { at(it) }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    s = (change.position.x / size.width).coerceIn(0f, 1f)
                    v = 1f - (change.position.y / size.height).coerceIn(0f, 1f)
                    update()
                }
            },
    )
    Box(
        Modifier
            .fillMaxWidth()
            .height(40.dp)
            .padding(top = 10.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(Brush.horizontalGradient(Hues))
            .pointerInput(Unit) {
                detectTapGestures { h = (it.x / size.width).coerceIn(0f, 0.999f) * 360f; update() }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    h = (change.position.x / size.width).coerceIn(0f, 0.999f) * 360f
                    update()
                }
            },
    )
    OutlinedTextField(
        value = hex,
        onValueChange = { typed ->
            hex = typed.take(7)
            val argb = typed.takeIf { it.matches(Regex("#[0-9a-fA-F]{6}")) }?.let { android.graphics.Color.parseColor(it) }
            if (argb != null) {
                val out = FloatArray(3)
                android.graphics.Color.colorToHSV(argb, out)
                h = out[0]; s = out[1]; v = out[2]
                onPick(argb)
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        label = { Text(stringResource(R.string.color_code)) },
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
    )
}

@Composable
private fun Swatch(brush: Brush, selected: Boolean, description: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(46.dp)
            .clip(CircleShape)
            .border(2.dp, if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent, CircleShape)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) { Box(Modifier.size(32.dp).background(brush, CircleShape)) }
}
