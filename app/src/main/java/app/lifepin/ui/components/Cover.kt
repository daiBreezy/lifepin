package app.lifepin.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import app.lifepin.R
import app.lifepin.ui.theme.LifePinTheme
import java.io.File

/** รูปปกแบบครอบเต็มพื้นที่ โฟกัสที่ ([x]%, [y]%) แล้วขยาย [scale] เท่ารอบจุดนั้น */
@Composable
fun CoverImage(file: File, x: Float, y: Float, scale: Float, modifier: Modifier = Modifier) {
    val bmp = rememberImage(file)
    Box(modifier.clipToBounds()) {
        if (bmp != null) {
            Image(
                bmp,
                null,
                contentScale = ContentScale.Crop,
                alignment = BiasAlignment(x / 50f - 1f, y / 50f - 1f),
                modifier = Modifier.fillMaxSize().graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    transformOrigin = TransformOrigin(x / 100f, y / 100f)
                },
            )
        }
    }
}

@Composable
fun CoverCropDialog(
    file: File,
    startX: Float,
    startY: Float,
    startScale: Float,
    onDismiss: () -> Unit,
    onSave: (Float, Float, Float) -> Unit,
) {
    val c = LifePinTheme.colors
    var x by remember { mutableFloatStateOf(startX) }
    var y by remember { mutableFloatStateOf(startY) }
    var scale by remember { mutableFloatStateOf(startScale) }
    Dialog(onDismissRequest = onDismiss) {
        Column(Modifier.clip(RoundedCornerShape(22.dp)).background(c.card).padding(12.dp)) {
            CoverImage(
                file, x, y, scale,
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.35f)
                    .clip(RoundedCornerShape(14.dp))
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            scale = (scale * zoom).coerceIn(1f, 3f)
                            x = (x - pan.x / size.width * 100f / scale).coerceIn(0f, 100f)
                            y = (y - pan.y / size.height * 100f / scale).coerceIn(0f, 100f)
                        }
                    },
            )
            Text(
                stringResource(R.string.cover_hint),
                style = MaterialTheme.typography.bodySmall,
                color = c.muted,
                modifier = Modifier.padding(top = 8.dp),
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = { x = 50f; y = 50f; scale = 1f }) { Text(stringResource(R.string.action_reset)) }
                Row {
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
                    TextButton(onClick = { onSave(x, y, scale) }) { Text(stringResource(R.string.action_done)) }
                }
            }
        }
    }
}
