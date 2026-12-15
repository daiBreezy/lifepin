package app.lifepin

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.lifecycle.lifecycleScope
import app.lifepin.data.AppDatabase
import app.lifepin.data.ItemType
import app.lifepin.domain.ItemRepository
import app.lifepin.settings.AppSettings
import app.lifepin.ui.LifePinApp
import app.lifepin.ui.hasMicPermission
import app.lifepin.ui.home.HomeViewModel
import app.lifepin.ui.theme.LifePinTheme
import app.lifepin.voice.SpeechController
import app.lifepin.voice.VoiceRequest
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val viewModel: HomeViewModel by viewModels {
        HomeViewModel.Factory(
            ItemRepository(AppDatabase.get(applicationContext).itemDao()),
            AppSettings(applicationContext),
        )
    }

    private lateinit var speech: SpeechController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        speech = SpeechController(this) { request, text ->
            viewModel.add(request.type, text, request.language.code)
        }
        setContent {
            LifePinTheme {
                LifePinApp(viewModel, speech)
            }
        }
        if (savedInstanceState == null) handleRecordIntent(intent)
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
     * โหมดแตะ (Widget / Quick Settings Tile): เปิดแอปแล้วอัดทันทีโดยไม่มีหน้าเมนูคั่น
     * จบเองเมื่อเงียบสักพัก ถ้ายังไม่มีสิทธิ์ไมค์จะเปิดมาที่ onboarding ตามปกติ
     */
    private fun handleRecordIntent(intent: Intent?) {
        if (intent?.action != ACTION_RECORD) return
        intent.action = null // กันเริ่มซ้ำเมื่อ activity ถูกสร้างใหม่
        if (!hasMicPermission(this)) return
        val requestedType = intent.getStringExtra(EXTRA_TYPE)
            ?.let { name -> ItemType.entries.firstOrNull { it.name == name } }
        lifecycleScope.launch {
            val (defaultType, language) = viewModel.tapRecordDefaults()
            speech.start(VoiceRequest(requestedType ?: defaultType, language, holdToTalk = false))
        }
    }

    companion object {
        const val ACTION_RECORD = "app.lifepin.action.RECORD"
        const val EXTRA_TYPE = "app.lifepin.extra.TYPE"
    }
}
