package app.lifepin.settings

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import app.lifepin.voice.VoiceLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsStore by preferencesDataStore(name = "settings")

enum class ThemeMode { DARK, LIGHT, SYSTEM }

class AppSettings(context: Context) {
    private val store = context.applicationContext.settingsStore

    val voiceLanguage: Flow<VoiceLanguage> =
        store.data.map { VoiceLanguage.fromCode(it[KEY_VOICE_LANG]) }

    val theme: Flow<ThemeMode> = store.data.map { prefs ->
        prefs[KEY_THEME]?.let { name -> ThemeMode.entries.firstOrNull { it.name == name } } ?: ThemeMode.DARK
    }

    val onboardingDone: Flow<Boolean> = store.data.map { it[KEY_ONBOARDING_DONE] ?: false }

    val cardView: Flow<Boolean> = store.data.map { it[KEY_CARD_VIEW] ?: false }

    suspend fun setCardView(on: Boolean) {
        store.edit { it[KEY_CARD_VIEW] = on }
    }

    /** จำนวนวันที่ Quick Note อยู่ใน Archive ก่อนถูกลบถาวร */
    val quickDays: Flow<Int> = store.data.map { it[KEY_QUICK_DAYS] ?: 30 }

    suspend fun setQuickDays(days: Int) {
        store.edit { it[KEY_QUICK_DAYS] = days }
    }

    /** เวลาที่การลบอัตโนมัติเริ่มทำงานครั้งแรก ของที่อยู่ใน Archive มาก่อนเริ่มนับจากตอนนี้ */
    suspend fun purgeSince(now: Long): Long =
        store.edit { if (it[KEY_PURGE_SINCE] == null) it[KEY_PURGE_SINCE] = now }[KEY_PURGE_SINCE] ?: now

    suspend fun setVoiceLanguage(language: VoiceLanguage) {
        store.edit { it[KEY_VOICE_LANG] = language.code }
    }

    suspend fun setTheme(mode: ThemeMode) {
        store.edit { it[KEY_THEME] = mode.name }
    }

    suspend fun setOnboardingDone() {
        store.edit { it[KEY_ONBOARDING_DONE] = true }
    }

    private companion object {
        val KEY_VOICE_LANG = stringPreferencesKey("voice_language")
        val KEY_THEME = stringPreferencesKey("theme")
        val KEY_ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val KEY_CARD_VIEW = booleanPreferencesKey("card_view")
        val KEY_QUICK_DAYS = intPreferencesKey("quick_days")
        val KEY_PURGE_SINCE = longPreferencesKey("purge_since")
    }
}
