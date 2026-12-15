package app.lifepin.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import app.lifepin.data.ItemEntity
import app.lifepin.data.ItemType
import app.lifepin.domain.ItemRepository
import app.lifepin.settings.AppSettings
import app.lifepin.voice.VoiceLanguage
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

const val HOME_LIST_SIZE = 3

class HomeViewModel(
    private val repo: ItemRepository,
    private val settings: AppSettings,
) : ViewModel() {
    val notes: StateFlow<List<ItemEntity>> =
        repo.observeLatest(ItemType.NOTE, HOME_LIST_SIZE)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val todos: StateFlow<List<ItemEntity>> =
        repo.observeLatest(ItemType.TODO, HOME_LIST_SIZE)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val voiceLanguage: StateFlow<VoiceLanguage> =
        settings.voiceLanguage.stateIn(viewModelScope, SharingStarted.Eagerly, VoiceLanguage.TH)

    /** null = ยังโหลดไม่เสร็จ (กันหน้า onboarding วาบขึ้นมา) */
    val onboardingDone: StateFlow<Boolean?> =
        settings.onboardingDone.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun add(type: ItemType, text: String, lang: String? = null) {
        viewModelScope.launch { repo.add(type, text, lang) }
    }

    fun edit(id: Long, text: String) {
        viewModelScope.launch { repo.edit(id, text) }
    }

    fun toggleDone(id: Long) {
        viewModelScope.launch { repo.toggleDone(id) }
    }

    fun archive(id: Long) {
        viewModelScope.launch { repo.archive(id) }
    }

    fun setVoiceLanguage(language: VoiceLanguage) {
        viewModelScope.launch { settings.setVoiceLanguage(language) }
    }

    fun finishOnboarding() {
        viewModelScope.launch { settings.setOnboardingDone() }
    }

    /** อ่านค่าที่ใช้เริ่มอัดจาก Widget/Tile (ประเภท + ภาษา) */
    suspend fun tapRecordDefaults(): Pair<ItemType, VoiceLanguage> =
        settings.recordType.first() to settings.voiceLanguage.first()

    class Factory(
        private val repo: ItemRepository,
        private val settings: AppSettings,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            HomeViewModel(repo, settings) as T
    }
}
