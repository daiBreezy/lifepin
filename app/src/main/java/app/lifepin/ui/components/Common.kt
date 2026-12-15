package app.lifepin.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.lifepin.ui.theme.LifePinTheme
import java.io.File

/** ขนาดมาตรฐานของการ์ดทุกใบในลิสต์ (โฟลเดอร์ โน้ต Archive) และระยะห่างระหว่างใบ */
val CardHeight = 76.dp
val CardGap = 10.dp
val CardShape = RoundedCornerShape(22.dp)

/** หัวหน้าจอ: ปุ่มย้อนกลับ (ถ้ามี) + ชื่อ + ปุ่มด้านขวา */
@Composable
fun TitleBar(
    title: String,
    onBack: (() -> Unit)? = null,
    backDescription: String = "",
    actions: @Composable () -> Unit = {},
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = if (onBack == null) 20.dp else 8.dp, end = 8.dp, top = 14.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconAction(LpIcons.Back, backDescription, onBack)
        }
        Text(
            title,
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(start = if (onBack == null) 0.dp else 4.dp),
        )
        actions()
    }
}

@Composable
fun IconAction(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    tint: Color = MaterialTheme.colorScheme.onBackground,
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) { Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp)) }
}

@Composable
fun SectionLabel(text: String) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 10.dp),
    )
}

/** การ์ดโฟลเดอร์ (และ Archive) */
@Composable
fun FolderCard(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    val c = LifePinTheme.colors
    Row(
        modifier = Modifier
            .padding(horizontal = 20.dp)
            .fillMaxWidth()
            .height(CardHeight)
            .clip(CardShape)
            .background(c.card)
            .border(BorderStroke(1.dp, c.line), CardShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(c.cardAlt),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, tint = c.accent, modifier = Modifier.size(26.dp)) }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = c.muted)
        }
        Icon(LpIcons.Chevron, null, tint = c.muted, modifier = Modifier.size(20.dp))
    }
}

/** การ์ดเส้นประสำหรับปุ่มสร้างโฟลเดอร์ ขนาดเท่าการ์ดอื่น */
@Composable
fun DashedCardButton(text: String, onClick: () -> Unit) {
    val c = LifePinTheme.colors
    Box(
        modifier = Modifier
            .padding(horizontal = 20.dp)
            .fillMaxWidth()
            .height(CardHeight)
            .clip(CardShape)
            .border(BorderStroke(1.dp, c.line), CardShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = MaterialTheme.typography.bodyMedium, color = c.muted) }
}

/** อ่านรูปจากไฟล์เป็น bitmap (ไฟล์ถูกย่อไว้แล้วตอนแนบ) */
@Composable
fun rememberImage(file: File): ImageBitmap? =
    remember(file.path) { runCatching { BitmapFactory.decodeFile(file.path)?.asImageBitmap() }.getOrNull() }

@Composable
fun PhotoThumb(file: File, size: Dp, description: String, modifier: Modifier = Modifier) {
    val bmp = rememberImage(file)
    Box(
        modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(LifePinTheme.colors.cardAlt),
    ) {
        if (bmp != null) {
            Image(bmp, description, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
    }
}

@Composable
fun VerticalGap(height: Dp = CardGap) = Spacer(Modifier.height(height))

@Composable
fun SpacedColumn(content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(CardGap)) { content() }
}
