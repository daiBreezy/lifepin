package app.lifepin.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import app.lifepin.R
import app.lifepin.ui.theme.LifePinTheme
import kotlinx.coroutines.delay

private val Danger = Color(0xFFFF7B74)

/** ปุ่มทรงแคปซูลในกล่องและแผ่นล่าง */
@Composable
fun PillButton(text: String, filled: Color? = null, textColor: Color = Color.Unspecified, onClick: () -> Unit) {
    val c = LifePinTheme.colors
    Box(
        Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(filled ?: Color.Transparent)
            .border(BorderStroke(1.dp, if (filled == null) c.line else Color.Transparent), RoundedCornerShape(24.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 22.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = MaterialTheme.typography.labelLarge, color = textColor) }
}

/** กล่องยืนยันกลางจอ ปุ่มยืนยันสีแดง */
@Composable
fun ConfirmDialog(title: String, body: String, confirm: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val c = LifePinTheme.colors
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .widthIn(max = 320.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(start = 22.dp, end = 22.dp, top = 22.dp, bottom = 14.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge.copy(fontSize = MaterialTheme.typography.titleMedium.fontSize * 1.12f), color = MaterialTheme.colorScheme.onSurface)
            Text(body, style = MaterialTheme.typography.bodyMedium, color = c.muted, modifier = Modifier.padding(top = 8.dp, bottom = 14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                PillButton(stringResource(R.string.action_cancel), textColor = MaterialTheme.colorScheme.onSurface, onClick = onDismiss)
                PillButton(confirm, filled = Danger, textColor = Color(0xFF14151A), onClick = onConfirm)
            }
        }
    }
}

/** แผ่นเลื่อนขึ้นจากด้านล่าง */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BottomSheet(title: String, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 20.dp).navigationBarsPadding()) {
            Text(title, style = MaterialTheme.typography.titleLarge.copy(fontSize = MaterialTheme.typography.titleMedium.fontSize * 1.3f), modifier = Modifier.padding(bottom = 14.dp))
            content()
        }
    }
}

/** แผ่นแชร์: ตัวอย่างข้อความ คัดลอก หรือส่งต่อ */
@Composable
fun ShareSheet(text: String, photos: Int, files: Int, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val c = LifePinTheme.colors
    val title = stringResource(R.string.share_title)
    BottomSheet(title, onDismiss) {
        Box(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 220.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(c.card)
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
        ) { Text(text, style = MaterialTheme.typography.bodyMedium) }
        val extra = listOfNotNull(
            if (photos > 0) stringResource(R.string.share_photos, photos) else null,
            if (files > 0) stringResource(R.string.share_files, files) else null,
        )
        if (extra.isNotEmpty()) {
            Text(
                stringResource(R.string.share_not_included, extra.joinToString(" · ")),
                style = MaterialTheme.typography.bodySmall,
                color = c.muted,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        val copied = stringResource(R.string.copied)
        Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
            PillButton(stringResource(R.string.copy_text)) {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText(title, text))
                android.widget.Toast.makeText(context, copied, android.widget.Toast.LENGTH_SHORT).show()
                onDismiss()
            }
            PillButton(stringResource(R.string.action_share), filled = c.accent, textColor = c.onAccent) {
                val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
                context.startActivity(Intent.createChooser(send, title))
                onDismiss()
            }
        }
    }
}

/** แจ้งเตือนสั้นๆ ด้านล่าง มีปุ่มเลิกทำได้ */
data class Notice(val id: Long, val text: String, val undo: (() -> Unit)? = null)

@Composable
fun NoticeBar(notice: Notice?, modifier: Modifier, onGone: () -> Unit) {
    if (notice == null) return
    LaunchedEffect(notice.id) {
        delay(if (notice.undo != null) 5_000 else 2_000)
        onGone()
    }
    val c = LifePinTheme.colors
    Row(
        modifier
            .clip(RoundedCornerShape(24.dp))
            .background(c.cardAlt)
            .border(BorderStroke(1.dp, c.line), RoundedCornerShape(24.dp))
            .heightIn(min = 44.dp)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(notice.text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
        notice.undo?.let { undo ->
            Box(
                Modifier.height(44.dp).clickable(role = Role.Button) { undo(); onGone() },
                contentAlignment = Alignment.Center,
            ) { Text(stringResource(R.string.action_undo), style = MaterialTheme.typography.labelLarge, color = c.accent) }
        }
    }
}
