package app.lifepin.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.lifepin.ui.home.HomeScreen
import app.lifepin.ui.home.HomeViewModel
import app.lifepin.ui.onboarding.OnboardingScreen
import app.lifepin.voice.SpeechController
import app.lifepin.voice.VoiceRequest

fun hasMicPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
        PackageManager.PERMISSION_GRANTED

@Composable
fun LifePinApp(viewModel: HomeViewModel, speech: SpeechController) {
    val context = LocalContext.current
    val onboardingDone by viewModel.onboardingDone.collectAsStateWithLifecycle()
    val voiceLanguage by viewModel.voiceLanguage.collectAsStateWithLifecycle()
    val voiceState by speech.state.collectAsStateWithLifecycle()
    val voiceMessage by speech.message.collectAsStateWithLifecycle()

    var hasMic by remember { mutableStateOf(hasMicPermission(context)) }
    var denied by remember { mutableStateOf(false) }

    // ผู้ใช้อาจไปเปิดสิทธิ์ในตั้งค่าระบบแล้วกลับมา
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        hasMic = hasMicPermission(context)
        if (hasMic) denied = false
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasMic = granted
        denied = !granted
        viewModel.finishOnboarding()
    }

    when (onboardingDone) {
        null -> Box(Modifier.fillMaxSize())
        false -> OnboardingScreen(
            onAllow = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
            onSkip = { viewModel.finishOnboarding() },
        )
        true -> HomeScreen(
            viewModel = viewModel,
            voiceState = voiceState,
            voiceMessage = voiceMessage,
            micDenied = !hasMic && denied,
            onMicPress = { type ->
                if (hasMic) {
                    speech.start(VoiceRequest(type, voiceLanguage, holdToTalk = true))
                } else {
                    permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            },
            onMicRelease = { speech.stop() },
            onOpenSettings = {
                context.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                        .setData(Uri.fromParts("package", context.packageName, null)),
                )
            },
        )
    }
}
