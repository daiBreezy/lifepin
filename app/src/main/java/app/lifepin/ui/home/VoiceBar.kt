package app.lifepin.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.lifepin.R
import app.lifepin.data.ItemType
import app.lifepin.voice.VoiceMessage
import app.lifepin.voice.VoiceState

/** ปุ่มไมค์ 2 ปุ่ม (โน้ต / to-do) กดค้างพูด ปล่อยแล้วบันทึกอัตโนมัติ */
@Composable
fun VoiceBar(
    state: VoiceState,
    message: VoiceMessage?,
    micDenied: Boolean,
    onPress: (ItemType) -> Unit,
    onRelease: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val activeType = when (state) {
        is VoiceState.Starting -> state.request.type
        is VoiceState.Listening -> state.request.type
        else -> null
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val status = when {
            state is VoiceState.Listening -> stringResource(R.string.voice_listening)
            state is VoiceState.Processing -> stringResource(R.string.voice_processing)
            micDenied -> stringResource(R.string.voice_no_permission)
            message != null -> stringResource(message.textRes)
            else -> stringResource(R.string.voice_hint)
        }
        Text(
            status,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
            textAlign = TextAlign.Center,
        )
        if (micDenied) {
            TextButton(onClick = onOpenSettings) { Text(stringResource(R.string.open_settings)) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) {
            MicButton(
                label = stringResource(R.string.type_note),
                description = stringResource(R.string.mic_note_description),
                active = activeType == ItemType.NOTE,
                onPress = { onPress(ItemType.NOTE) },
                onRelease = onRelease,
            )
            MicButton(
                label = stringResource(R.string.type_todo),
                description = stringResource(R.string.mic_todo_description),
                active = activeType == ItemType.TODO,
                onPress = { onPress(ItemType.TODO) },
                onRelease = onRelease,
            )
        }
    }
}

@Composable
private fun MicButton(
    label: String,
    description: String,
    active: Boolean,
    onPress: () -> Unit,
    onRelease: () -> Unit,
) {
    val press by rememberUpdatedState(onPress)
    val release by rememberUpdatedState(onRelease)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(88.dp)
                .clip(CircleShape)
                .background(
                    if (active) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surface,
                )
                .semantics {
                    contentDescription = description
                    role = Role.Button
                }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            press()
                            tryAwaitRelease()
                            release()
                        },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_mic),
                contentDescription = null,
                modifier = Modifier.size(36.dp),
                tint = if (active) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.onSurface,
            )
        }
        Text(
            label,
            modifier = Modifier.padding(top = 4.dp),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}
