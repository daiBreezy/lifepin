package app.lifepin.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.lifepin.ui.components.Notice
import app.lifepin.ui.components.NoticeBar
import androidx.compose.runtime.CompositionLocalProvider
import app.lifepin.ui.components.FloodAnchor
import app.lifepin.ui.components.LocalFloodAnchor
import app.lifepin.ui.components.LocalThemeReveal
import app.lifepin.ui.components.RecordingBackground
import app.lifepin.ui.components.SignCamera
import app.lifepin.ui.components.SignScanSheet
import app.lifepin.ui.components.ThemeRevealHost
import app.lifepin.voice.VoiceState
import app.lifepin.R
import androidx.compose.foundation.isSystemInDarkTheme
import app.lifepin.settings.ThemeMode
import app.lifepin.ui.components.LpIcons
import app.lifepin.ui.onboarding.OnboardingScreen
import app.lifepin.ui.screens.ArchiveScreen
import app.lifepin.ui.screens.FolderScreen
import app.lifepin.ui.screens.HomeScreen
import app.lifepin.ui.screens.NoteScreen
import app.lifepin.ui.screens.PhotoActions
import app.lifepin.ui.screens.QuickScreen
import app.lifepin.ui.screens.SettingsScreen
import app.lifepin.ui.theme.LifePinTheme
import app.lifepin.voice.SpeechController
import app.lifepin.voice.VoiceRequest

fun hasMicPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
        PackageManager.PERMISSION_GRANTED

private enum class Tab(val label: Int, val icon: ImageVector) {
    HOME(R.string.nav_home, LpIcons.Home),
    QUICK(R.string.nav_quick, LpIcons.Mic),
    SETTINGS(R.string.nav_settings, LpIcons.Gear),
}

private fun tabOf(route: Route): Tab = when (route) {
    Route.Home, is Route.Folder, Route.Archive -> Tab.HOME
    Route.Quick -> Tab.QUICK
    Route.Settings -> Tab.SETTINGS
    is Route.Note -> if (route.from == Route.Quick) Tab.QUICK else Tab.HOME
}

@Composable
fun LifePinApp(viewModel: MainViewModel, speech: SpeechController) {
    val context = LocalContext.current
    val activity = context as ComponentActivity
    val onboardingDone by viewModel.onboardingDone.collectAsStateWithLifecycle()
    val voiceLanguage by viewModel.voiceLanguage.collectAsStateWithLifecycle()
    val theme by viewModel.theme.collectAsStateWithLifecycle()
    val route by viewModel.route.collectAsStateWithLifecycle()
    val voiceState by speech.state.collectAsStateWithLifecycle()
    val voiceMessage by speech.message.collectAsStateWithLifecycle()
    val dark = theme == ThemeMode.DARK || (theme == ThemeMode.SYSTEM && isSystemInDarkTheme())

    LaunchedEffect(dark) {
        val bars = if (dark) {
            SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        }
        activity.enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
    }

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

    // รูปแนบ: จำว่ากำลังแนบให้โน้ตไหน
    var photoTarget by remember { mutableStateOf(-1L) }
    var cameraUri by remember { mutableStateOf<Uri?>(null) }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val uri = cameraUri
        if (ok && uri != null && photoTarget >= 0) viewModel.attachPhoto(photoTarget, uri)
    }
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null && photoTarget >= 0) viewModel.attachPhoto(photoTarget, uri)
    }
    val fileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && photoTarget >= 0) viewModel.attachFile(photoTarget, uri)
    }
    // ถ่ายรูปป้ายที่จอดรถ: หน้ากล้องในแอป มีปุ่มเลือกรูปจากเครื่องอยู่ในหน้าเดียวกัน
    var signCameraOpen by remember { mutableStateOf(false) }
    val signGalleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            signCameraOpen = false
            viewModel.scanSign(uri, fromCamera = false)
        }
    }
    val openSignCamera = {
        speech.cancel()
        signCameraOpen = true
    }
    val signScan by viewModel.signScan.collectAsStateWithLifecycle()

    val photos = remember {
        PhotoActions(
            camera = { id ->
                photoTarget = id
                val uri = viewModel.newCameraUri()
                cameraUri = uri
                cameraLauncher.launch(uri)
            },
            gallery = { id ->
                photoTarget = id
                galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
        )
    }

    BackHandler(enabled = route != Route.Home) { viewModel.back() }

    val floodAnchor = remember { FloodAnchor() }
    ThemeRevealHost { themeReveal ->
    CompositionLocalProvider(LocalFloodAnchor provides floodAnchor, LocalThemeReveal provides themeReveal) {
    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val message by viewModel.message.collectAsStateWithLifecycle()
        val partial by speech.partial.collectAsStateWithLifecycle()
        if (onboardingDone == true) {
            RecordingBackground(
                active = route == Route.Quick && (voiceState is VoiceState.Listening || voiceState is VoiceState.Starting || floodAnchor.simulating),
                modifier = Modifier.fillMaxSize(),
            )
        }
        when (onboardingDone) {
            null -> Unit
            false -> OnboardingScreen(
                onAllow = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                onSkip = { viewModel.finishOnboarding() },
            )
            true -> Column(
                Modifier
                    .fillMaxSize()
                    // หน้าโน้ตจัดเองเพื่อให้รูปปกชนขอบบนได้
                    .then(if (route is Route.Note) Modifier else Modifier.windowInsetsPadding(WindowInsets.statusBars)),
            ) {
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    when (val r = route) {
                        Route.Home -> HomeScreen(viewModel)
                        is Route.Folder -> FolderScreen(viewModel, r.id, photos)
                        Route.Archive -> ArchiveScreen(viewModel)
                        Route.Quick -> QuickScreen(
                            vm = viewModel,
                            photos = photos,
                            voiceState = voiceState,
                            voiceMessage = voiceMessage,
                            micDenied = !hasMic && denied,
                            partial = partial,
                            // แตะครั้งเดียวเริ่มอัด เงียบสักพักแล้วหยุดและบันทึกเอง แตะอีกครั้งเพื่อจบทันที
                            onMicTap = {
                                when {
                                    !hasMic -> permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    voiceState is VoiceState.Starting || voiceState is VoiceState.Listening -> speech.stop()
                                    else -> speech.start(VoiceRequest(voiceLanguage, holdToTalk = false))
                                }
                            },
                            onOpenSettings = {
                                context.startActivity(
                                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                                        .setData(Uri.fromParts("package", context.packageName, null)),
                                )
                            },
                            onScanSign = openSignCamera,
                        )
                        Route.Settings -> SettingsScreen(viewModel)
                        is Route.Note -> NoteScreen(viewModel, r.id, photos.camera, photos.gallery) { id ->
                            photoTarget = id
                            fileLauncher.launch(arrayOf("*/*"))
                        }
                    }
                }
                if (route !is Route.Note) {
                    BottomNav(selected = tabOf(route)) { tab ->
                        viewModel.go(
                            when (tab) {
                                Tab.HOME -> Route.Home
                                Tab.QUICK -> Route.Quick
                                Tab.SETTINGS -> Route.Settings
                            },
                        )
                    }
                }
            }
        }
        if (signCameraOpen) {
            SignCamera(
                newTarget = { viewModel.newCameraTarget() },
                onCaptured = { uri ->
                    signCameraOpen = false
                    viewModel.scanSign(uri, fromCamera = true)
                },
                onPickPhoto = {
                    signGalleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                onClose = { signCameraOpen = false },
            )
        }
        val scanning = signScan
        if (scanning != null && !signCameraOpen) {
            SignScanSheet(
                scan = scanning,
                onPickPhoto = { signCameraOpen = true },
                onDismiss = { viewModel.cancelSignScan() },
                onSave = { viewModel.saveSignScan(it) },
            )
        }
        message?.let { m ->
            NoticeBar(
                Notice(m.id, stringResource(m.text), m.undo),
                Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.navigationBars).padding(bottom = 150.dp),
            ) { viewModel.message.value = null }
        }
    }
    }
    }
}

@Composable
private fun BottomNav(selected: Tab, onSelect: (Tab) -> Unit) {
    val c = LifePinTheme.colors
    val text = MaterialTheme.colorScheme.onBackground
    Row(
        Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .height(64.dp),
    ) {
        Tab.entries.forEach { tab ->
            val on = tab == selected
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .clickable(role = Role.Tab) { onSelect(tab) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
            ) {
                val tint = if (on) text else c.muted.copy(alpha = 0.55f)
                Icon(tab.icon, null, tint = tint, modifier = Modifier.size(24.dp))
                Text(
                    stringResource(tab.label),
                    style = MaterialTheme.typography.labelSmall,
                    color = tint,
                    modifier = Modifier.padding(top = 2.dp),
                )
                Box(
                    Modifier
                        .padding(top = 3.dp)
                        .size(4.dp)
                        .background(if (on) text else Color.Transparent, CircleShape),
                )
            }
        }
    }
}
