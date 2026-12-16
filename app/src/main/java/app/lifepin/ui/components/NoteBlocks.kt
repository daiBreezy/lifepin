package app.lifepin.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextGeometricTransform
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.lifepin.R
import app.lifepin.domain.FileRef
import app.lifepin.domain.Span
import app.lifepin.ui.theme.LifePinTheme

/** สีตัวอักษร c1..c5 ชุดเดียวกับ Prototype */
val TextColors = listOf(Color(0xFFFF6B6B), Color(0xFFFFB454), Color(0xFF3DD5A0), Color(0xFF4EA8FF), Color(0xFFB48CFF))

/** วาดรูปแบบตัวอักษรทับข้อความในช่องพิมพ์ (ตำแหน่งตัวอักษรไม่เปลี่ยน) */
class SpanTransformation(private val spans: List<Span>, private val bold: FontFamily) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val out = AnnotatedString.Builder(text)
        fun clamp(i: Int) = i.coerceIn(0, text.length)
        spans.forEach { s ->
            val style = when (s.style) {
                "b" -> SpanStyle(fontFamily = bold, fontWeight = FontWeight.Bold)
                "i" -> SpanStyle(textGeometricTransform = TextGeometricTransform(skewX = -0.22f))
                "u", "s" -> null
                else -> TextColors.getOrNull(s.style.drop(1).toIntOrNull()?.minus(1) ?: -1)?.let { SpanStyle(color = it) }
            }
            if (style != null) out.addStyle(style, clamp(s.start), clamp(s.end))
        }
        // ขีดเส้นใต้และขีดฆ่าที่ซ้อนกันต้องรวมเป็น decoration เดียว
        val marks = spans.filter { it.style == "u" || it.style == "s" }
        val cuts = marks.flatMap { listOf(clamp(it.start), clamp(it.end)) }.distinct().sorted()
        cuts.zipWithNext().forEach { (a, b) ->
            val on = marks.filter { it.start <= a && it.end >= b }.map { if (it.style == "u") TextDecoration.Underline else TextDecoration.LineThrough }
            if (on.isNotEmpty()) out.addStyle(SpanStyle(textDecoration = TextDecoration.combine(on)), a, b)
        }
        return TransformedText(out.toAnnotatedString(), OffsetMapping.Identity)
    }
}

enum class TableAction { ADD_ROW, ADD_COLUMN, DROP_ROW, DROP_COLUMN, DELETE }

@Composable
fun NoteTable(
    cells: List<List<String>>,
    readOnly: Boolean,
    onCell: (Int, Int, String) -> Unit,
    onAction: (TableAction) -> Unit,
) {
    val c = LifePinTheme.colors
    var menu by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.Top) {
        Column(
            Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
        ) {
            cells.forEachIndexed { y, row ->
                Row(Modifier.height(IntrinsicSize.Min)) {
                    row.forEachIndexed { x, value ->
                        Box(
                            Modifier
                                .width(if (row.size <= 2) 140.dp else 104.dp)
                                .fillMaxHeight()
                                .border(BorderStroke(0.5.dp, c.muted.copy(alpha = 0.4f)))
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                        ) {
                            BasicTextField(
                                value = value,
                                onValueChange = { onCell(y, x, it.replace("\n", "")) },
                                readOnly = readOnly,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onBackground),
                                cursorBrush = SolidColor(c.accent),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
        if (!readOnly) {
            Box {
                IconAction(LpIcons.More, stringResource(R.string.table_menu), { menu = true }, tint = c.muted)
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    listOf(
                        TableAction.ADD_ROW to R.string.table_add_row,
                        TableAction.ADD_COLUMN to R.string.table_add_column,
                        TableAction.DROP_ROW to R.string.table_drop_row,
                        TableAction.DROP_COLUMN to R.string.table_drop_column,
                        TableAction.DELETE to R.string.table_delete,
                    ).forEach { (action, label) ->
                        DropdownMenuItem(
                            text = { Text(stringResource(label), color = if (action == TableAction.DELETE) c.warn else Color.Unspecified) },
                            onClick = { menu = false; onAction(action) },
                        )
                    }
                }
            }
        }
    }
}

fun fileSize(bytes: Long): String = when {
    bytes >= 1024 * 1024 -> "%.1f MB".format(bytes / 1048576.0)
    bytes >= 1024 -> "${bytes / 1024} KB"
    else -> "$bytes B"
}

@Composable
fun FileRow(file: FileRef, readOnly: Boolean, modifier: Modifier, onRemove: () -> Unit) {
    val c = LifePinTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(c.card)
            .padding(start = 14.dp, end = 4.dp)
            .height(60.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(LpIcons.Clip, null, tint = c.muted, modifier = Modifier.size(22.dp))
        Column(Modifier.weight(1f).padding(start = 12.dp).widthIn(min = 0.dp)) {
            Text(file.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(fileSize(file.size), style = MaterialTheme.typography.bodySmall, color = c.muted)
        }
        if (!readOnly) IconAction(LpIcons.Close, stringResource(R.string.action_delete), onRemove, tint = c.muted)
    }
}

/** ปุ่มตัวอักษรบนแถบเครื่องมือ (Aa B I U S A) */
@Composable
fun ToolText(
    label: String,
    description: String,
    on: Boolean,
    enabled: Boolean = true,
    decoration: TextDecoration? = null,
    weight: FontWeight? = null,
    style: FontStyle? = null,
    color: Color = Color.Unspecified,
    onClick: () -> Unit,
) {
    val c = LifePinTheme.colors
    Box(
        Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (on) c.cardAlt else Color.Transparent)
            .clickable(role = Role.Button, onClickLabel = description, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.titleMedium,
            textDecoration = decoration,
            fontWeight = weight,
            fontStyle = style,
            color = if (enabled) color else c.muted.copy(alpha = 0.4f),
        )
    }
}
