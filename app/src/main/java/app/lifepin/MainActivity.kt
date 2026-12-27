package app.lifepin

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import app.lifepin.scan.SignReader
import app.lifepin.settings.AppSettings
import androidx.compose.foundation.isSystemInDarkTheme
import app.lifepin.settings.ThemeMode
import app.lifepin.ui.LifePinApp
import app.lifepin.ui.MainViewModel
import app.lifepin.ui.Route
import app.lifepin.ui.hasMicPermission
import app.lifepin.ui.theme.LifePinTheme
import app.lifepin.voice.SpeechController
import app.lifepin.voice.VoiceRequest
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels {
        MainViewModel.Factory(
            AppGraph.repository(applicationContext),
            AppSettings(applicationContext),
            AppGraph.attachments(applicationContext),
            SignReader(applicationContext),
        )
    }

    private lateinit var speech: SpeechController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        speech = SpeechController(this) { request, text ->
            viewModel.addQuick(text, request.language.code)
        }
        setContent {
            val theme by viewModel.theme.collectAsStateWithLifecycle()
            val dark = theme == ThemeMode.DARK || (theme == ThemeMode.SYSTEM && isSystemInDarkTheme())
            LifePinTheme(dark = dark) {
                LifePinApp(viewModel, speech)
            }
        }
        if (savedInstanceState == null) handleRecordIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        viewModel.runMaintenance()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleRecordIntent(intent)
    }

    override fun onDestroy() {
        speech.destroy()
        super.onDestroy()
    }

    /**
     * โหมดแตะ (Widget / Quick Settings Tile): เปิดแอปที่หน้า Quick Note แล้วอัดทันที
     * จบเองเมื่อเงียบสักพัก ถ้ายังไม่มีสิทธิ์ไมค์จะเปิดมาที่ onboarding ตามปกติ
     */
    private fun handleRecordIntent(intent: Intent?) {
        if (intent?.action == ACTION_QUICK) {
            // แตะส่วนอื่นของ Widget: เปิดหน้า Quick Note เฉยๆ ไม่อัด
            intent.action = null
            viewModel.go(Route.Quick)
            return
        }
        if (intent?.action != ACTION_RECORD) return
        intent.action = null // กันเริ่มซ้ำเมื่อ activity ถูกสร้างใหม่
        viewModel.go(Route.Quick)
        if (!hasMicPermission(this)) return
        lifecycleScope.launch {
            speech.start(VoiceRequest(viewModel.currentVoiceLanguage(), holdToTalk = false))
        }
    }

    companion object {
        const val ACTION_RECORD = "app.lifepin.action.RECORD"
        const val ACTION_QUICK = "app.lifepin.action.QUICK"
    }
}
