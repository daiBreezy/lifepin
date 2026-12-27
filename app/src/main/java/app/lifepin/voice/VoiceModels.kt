package app.lifepin.voice

import android.speech.SpeechRecognizer
import androidx.annotation.StringRes
import app.lifepin.R

/** ภาษาเสียงที่รองรับ: [code] เก็บลง DB และ DataStore, [tag] ส่งให้ตัวรู้จำเสียง */
enum class VoiceLanguage(val code: String, val tag: String) {
    TH("th", "th-TH"),
    EN("en", "en-US");

    companion object {
        fun fromCode(code: String?): VoiceLanguage = entries.firstOrNull { it.code == code } ?: TH
    }
}

/** โหมดแตะ: เงียบนานเท่านี้หลังพูดแล้วถือว่าพูดจบ หยุดอัดและบันทึกเอง (ปรับตรงนี้ที่เดียว) */
const val TAP_SILENCE_MS = 2_000L

/** [holdToTalk] true = กดค้าง (ผู้ใช้ปล่อยเพื่อจบ), false = แตะครั้งเดียว (จบเองเมื่อเงียบ [TAP_SILENCE_MS]) */
data class VoiceRequest(
    val language: VoiceLanguage,
    val holdToTalk: Boolean,
)

sealed interface VoiceState {
    data object Idle : VoiceState
    data class Starting(val request: VoiceRequest) : VoiceState
    data class Listening(val request: VoiceRequest) : VoiceState
    data object Processing : VoiceState
}

enum class VoiceMessage(@StringRes val textRes: Int) {
    NO_SPEECH(R.string.voice_no_speech),
    NEEDS_MODEL(R.string.voice_needs_model),
    NO_PERMISSION(R.string.voice_no_permission),
    UNAVAILABLE(R.string.voice_unavailable),
    GENERIC(R.string.voice_generic_error),
}

/** แปลงรหัสผิดพลาดของ [SpeechRecognizer] เป็นข้อความที่ผู้ใช้เข้าใจ */
fun voiceMessageForError(code: Int): VoiceMessage = when (code) {
    SpeechRecognizer.ERROR_NO_MATCH,
    SpeechRecognizer.ERROR_SPEECH_TIMEOUT,
    -> VoiceMessage.NO_SPEECH

    SpeechRecognizer.ERROR_NETWORK,
    SpeechRecognizer.ERROR_NETWORK_TIMEOUT,
    SpeechRecognizer.ERROR_SERVER,
    SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED,
    SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE,
    -> VoiceMessage.NEEDS_MODEL

    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> VoiceMessage.NO_PERMISSION

    else -> VoiceMessage.GENERIC
}
