package app.lifepin.ui.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.ui.text.style.TextAlign
import app.lifepin.ui.components.LpIcons
import app.lifepin.ui.theme.LifePinTheme
import app.lifepin.R

/** ขอสิทธิ์ไมค์ครั้งแรก (การอัดจาก Widget ไม่มีโอกาสถามกลางทาง) */
@Composable
fun OnboardingScreen(onAllow: () -> Unit, onSkip: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val c = LifePinTheme.colors
        Box(
            Modifier.padding(bottom = 10.dp).size(148.dp).background(c.accent.copy(alpha = 0.3f), CircleShape).padding(14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.fillMaxSize().background(c.card, CircleShape), contentAlignment = Alignment.Center) {
                Icon(LpIcons.Mic, null, tint = c.accent, modifier = Modifier.size(52.dp))
            }
        }
        Text(
            stringResource(R.string.onboarding_title),
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            stringResource(R.string.onboarding_body),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
        )
        Button(
            onClick = onAllow,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp),
        ) { Text(stringResource(R.string.onboarding_allow)) }
        TextButton(onClick = onSkip, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(R.string.onboarding_skip))
        }
    }
}
