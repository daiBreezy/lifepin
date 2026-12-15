package app.lifepin.voice

import android.speech.SpeechRecognizer
import org.junit.Assert.assertEquals
import org.junit.Test

class VoiceModelsTest {
    @Test
    fun silenceErrors_mapToNoSpeech() {
        assertEquals(VoiceMessage.NO_SPEECH, voiceMessageForError(SpeechRecognizer.ERROR_NO_MATCH))
        assertEquals(VoiceMessage.NO_SPEECH, voiceMessageForError(SpeechRecognizer.ERROR_SPEECH_TIMEOUT))
    }

    @Test
    fun offlineAndNetworkErrors_mapToNeedsModel() {
        listOf(
            SpeechRecognizer.ERROR_NETWORK,
            SpeechRecognizer.ERROR_NETWORK_TIMEOUT,
            SpeechRecognizer.ERROR_SERVER,
            SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED,
            SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE,
        ).forEach { assertEquals(VoiceMessage.NEEDS_MODEL, voiceMessageForError(it)) }
    }

    @Test
    fun permissionError_mapsToNoPermission() {
        assertEquals(
            VoiceMessage.NO_PERMISSION,
            voiceMessageForError(SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS),
        )
    }

    @Test
    fun otherErrors_mapToGeneric() {
        assertEquals(VoiceMessage.GENERIC, voiceMessageForError(SpeechRecognizer.ERROR_AUDIO))
        assertEquals(VoiceMessage.GENERIC, voiceMessageForError(SpeechRecognizer.ERROR_RECOGNIZER_BUSY))
        assertEquals(VoiceMessage.GENERIC, voiceMessageForError(999))
    }

    @Test
    fun language_defaultsToThaiAndRoundTrips() {
        assertEquals(VoiceLanguage.TH, VoiceLanguage.fromCode(null))
        assertEquals(VoiceLanguage.TH, VoiceLanguage.fromCode("xx"))
        VoiceLanguage.entries.forEach { assertEquals(it, VoiceLanguage.fromCode(it.code)) }
    }
}
