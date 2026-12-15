package app.lifepin.settings

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import app.lifepin.data.ItemType
import app.lifepin.voice.VoiceLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsStore by preferencesDataStore(name = "settings")

class AppSettings(context: Context) {
    private val store = context.applicationContext.settingsStore

    val voiceLanguage: Flow<VoiceLanguage> =
        store.data.map { VoiceLanguage.fromCode(it[KEY_VOICE_LANG]) }

    /** ประเภทที่อัดจากปุ่มไมค์ปุ่มเดียว (Widget/Tile) ค่าเริ่มต้น: โน้ต */
    val recordType: Flow<ItemType> = store.data.map { prefs ->
        prefs[KEY_RECORD_TYPE]?.let { name -> ItemType.entries.firstOrNull { it.name == name } }
            ?: ItemType.NOTE
    }

    val onboardingDone: Flow<Boolean> = store.data.map { it[KEY_ONBOARDING_DONE] ?: false }

    suspend fun setVoiceLanguage(language: VoiceLanguage) {
        store.edit { it[KEY_VOICE_LANG] = language.code }
    }

    suspend fun setOnboardingDone() {
        store.edit { it[KEY_ONBOARDING_DONE] = true }
    }

    private companion object {
        val KEY_VOICE_LANG = stringPreferencesKey("voice_language")
        val KEY_RECORD_TYPE = stringPreferencesKey("record_type")
        val KEY_ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
    }
}
