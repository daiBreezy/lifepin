package app.lifepin.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * ห่อ [SpeechRecognizer] ต้องเรียกจาก main thread เท่านั้น
 * ส่งข้อความระหว่างพูดออกทาง [partial] ได้ผลสุดท้ายแล้วส่งให้ [onResult] ทันที (ไม่มีหน้ายืนยัน)
 */
class SpeechController(
    private val context: Context,
    private val onResult: (VoiceRequest, String) -> Unit,
) {
    private val _state = MutableStateFlow<VoiceState>(VoiceState.Idle)
    val state: StateFlow<VoiceState> = _state

    private val _message = MutableStateFlow<VoiceMessage?>(null)
    val message: StateFlow<VoiceMessage?> = _message

    /** ข้อความที่ได้ยินระหว่างพูด */
    private val _partial = MutableStateFlow("")
    val partial: StateFlow<String> = _partial

    private var recognizer: SpeechRecognizer? = null
    private var current: VoiceRequest? = null

    fun clearMessage() {
        _message.value = null
    }

    /** เริ่มฟัง คืน false ถ้าเริ่มไม่ได้ (กำลังทำงานอยู่ หรือเครื่องไม่มีตัวรู้จำเสียง) */
    fun start(request: VoiceRequest): Boolean {
        if (_state.value != VoiceState.Idle) return false
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            _message.value = VoiceMessage.UNAVAILABLE
            return false
        }
        _message.value = null
        _partial.value = ""
        current = request
        val r = recognizer ?: SpeechRecognizer.createSpeechRecognizer(context).also {
            it.setRecognitionListener(listener)
            recognizer = it
        }
        _state.value = VoiceState.Starting(request)
        r.startListening(buildIntent(request))
        return true
    }

    /** ผู้ใช้ปล่อยปุ่ม (โหมดกดค้าง) */
    fun stop() {
        when (_state.value) {
            is VoiceState.Starting -> {
                // ปล่อยก่อนเริ่มฟังจริง ถือว่ายกเลิก
                recognizer?.cancel()
                _state.value = VoiceState.Idle
            }
            is VoiceState.Listening -> {
                _state.value = VoiceState.Processing
                recognizer?.stopListening()
            }
            else -> Unit
        }
    }

    /** เลิกอัดโดยไม่บันทึก (เช่น ผู้ใช้กดถ่ายรูปป้ายแทนการพูด) */
    fun cancel() {
        if (_state.value == VoiceState.Idle) return
        current = null
        recognizer?.cancel()
        _partial.value = ""
        _state.value = VoiceState.Idle
    }

    fun destroy() {
        recognizer?.destroy()
        recognizer = null
        _state.value = VoiceState.Idle
    }

    private fun buildIntent(request: VoiceRequest) =
        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, request.language.tag)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
            // โหมดแตะ: จบเองเมื่อเงียบสักพัก / โหมดกดค้าง: รอผู้ใช้ปล่อย จึงให้เงียบนานได้
            val silence = if (request.holdToTalk) 5_000L else 1_500L
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, silence)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, silence)
        }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            val s = _state.value
            if (s is VoiceState.Starting) _state.value = VoiceState.Listening(s.request)
        }

        override fun onResults(results: Bundle?) {
            val req = current
            val text = results
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                ?.trim()
            _state.value = VoiceState.Idle
            if (req == null) return
            if (text.isNullOrEmpty()) {
                _message.value = VoiceMessage.NO_SPEECH
            } else {
                onResult(req, text)
            }
        }

        override fun onError(error: Int) {
            _partial.value = ""
            _state.value = VoiceState.Idle
            _message.value = voiceMessageForError(error)
        }

        override fun onBeginningOfSpeech() = Unit
        override fun onRmsChanged(rmsdB: Float) = Unit
        override fun onBufferReceived(buffer: ByteArray?) = Unit
        override fun onEndOfSpeech() = Unit
        override fun onPartialResults(partialResults: Bundle?) {
            val text = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
            if (!text.isNullOrBlank()) _partial.value = text
        }
        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }
}
