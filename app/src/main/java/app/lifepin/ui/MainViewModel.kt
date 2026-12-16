package app.lifepin.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import app.lifepin.data.AttachmentEntity
import app.lifepin.data.AttachmentStore
import app.lifepin.data.FolderEntity
import app.lifepin.data.FolderWithCount
import app.lifepin.data.ItemEntity
import app.lifepin.domain.ItemRepository
import app.lifepin.settings.AppSettings
import app.lifepin.settings.ThemeMode
import app.lifepin.voice.VoiceLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** หน้าต่างๆ ของแอป [Note.from] คือหน้าที่เปิดโน้ตมา ใช้ย้อนกลับ */
sealed interface Route {
    data object Home : Route
    data class Folder(val id: Long) : Route
    data object Archive : Route
    data object Quick : Route
    data object Widget : Route
    data object Settings : Route
    data class Note(val id: Long, val from: Route) : Route
}

class MainViewModel(
    private val repo: ItemRepository,
    private val settings: AppSettings,
    private val store: AttachmentStore,
) : ViewModel() {

    // ---- การนำทาง ----
    private val _route = MutableStateFlow<Route>(Route.Home)
    val route: StateFlow<Route> = _route

    fun go(route: Route) {
        _route.value = route
    }

    /** ย้อนกลับ 1 ขั้น คืน false ถ้าอยู่หน้าหลักอยู่แล้ว (ให้ระบบจัดการปุ่มย้อนกลับ) */
    fun back(): Boolean {
        val r = _route.value
        val target = when (r) {
            is Route.Note -> r.from
            is Route.Folder, Route.Archive -> Route.Home
            Route.Quick, Route.Widget, Route.Settings -> Route.Home
            Route.Home -> return false
        }
        if (r is Route.Note) closeNote(r.id)
        _route.value = target
        return true
    }

    /** ข้อความล่าสุดในหน้าแก้ไข (ยังไม่ผ่าน debounce) เพื่อเซฟก่อนปิด ไม่ให้โน้ตที่เพิ่งพิมพ์ถูกลบเป็นโน้ตเปล่า */
    @Volatile var editorRaw: String? = null

    private fun closeNote(id: Long) {
        val raw = editorRaw
        editorRaw = null
        viewModelScope.launch {
            if (raw != null) repo.saveText(id, raw)
            repo.discardIfEmpty(id)
        }
    }

    /** เปิดโน้ตที่มีอยู่ */
    fun openNote(id: Long) {
        _route.value = Route.Note(id, _route.value)
    }

    /** สร้างโน้ตเปล่าในโฟลเดอร์ ([folderId] = null คือ Quick Note) แล้วเปิดหน้าแก้ไข */
    fun newNote(folderId: Long?) {
        viewModelScope.launch {
            val id = repo.createEmpty(folderId)
            _route.value = Route.Note(id, _route.value)
        }
    }

    // ---- ข้อมูล ----
    val folders: StateFlow<List<FolderWithCount>> =
        repo.observeFolders().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val archivedCount: StateFlow<Int> =
        repo.observeArchivedCount().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val archived: StateFlow<List<ItemEntity>> =
        repo.observeArchived().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val quickNotes: StateFlow<List<ItemEntity>> =
        repo.observeInFolder(null).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val thumbs: StateFlow<Map<Long, String>> =
        repo.observeThumbs().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val photos: StateFlow<Map<Long, List<String>>> =
        repo.observePhotos().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val cardView: StateFlow<Boolean> =
        settings.cardView.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    fun setCardView(on: Boolean) {
        viewModelScope.launch { settings.setCardView(on) }
    }

    fun updateFolder(id: Long, name: String, icon: String?, color: Int?) {
        viewModelScope.launch { repo.updateFolder(id, name, icon, color) }
    }

    fun setCover(id: Long, file: String?) {
        viewModelScope.launch { repo.setCover(id, file) }
    }

    fun setCoverPosition(id: Long, x: Float, y: Float, scale: Float) {
        viewModelScope.launch { repo.setCoverPosition(id, x, y, scale) }
    }

    fun deleteFolder(id: Long) {
        viewModelScope.launch { repo.deleteFolder(id) }
    }

    fun itemsIn(folderId: Long): Flow<List<ItemEntity>> = repo.observeInFolder(folderId)

    fun folder(id: Long): Flow<FolderEntity?> = repo.observeFolder(id)

    fun item(id: Long): Flow<ItemEntity?> = repo.observeItem(id)

    fun attachments(itemId: Long): Flow<List<AttachmentEntity>> = repo.observeAttachments(itemId)

    fun attachmentFile(name: String) = store.file(name)

    // ---- ตั้งค่า ----
    val voiceLanguage: StateFlow<VoiceLanguage> =
        settings.voiceLanguage.stateIn(viewModelScope, SharingStarted.Eagerly, VoiceLanguage.TH)

    val theme: StateFlow<ThemeMode> =
        settings.theme.stateIn(viewModelScope, SharingStarted.Eagerly, ThemeMode.DARK)

    /** null = ยังโหลดไม่เสร็จ (กันหน้า onboarding วาบขึ้นมา) */
    val onboardingDone: StateFlow<Boolean?> =
        settings.onboardingDone.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun setVoiceLanguage(language: VoiceLanguage) {
        viewModelScope.launch { settings.setVoiceLanguage(language) }
    }

    fun setTheme(mode: ThemeMode) {
        viewModelScope.launch { settings.setTheme(mode) }
    }

    fun finishOnboarding() {
        viewModelScope.launch { settings.setOnboardingDone() }
    }

    suspend fun currentVoiceLanguage(): VoiceLanguage = settings.voiceLanguage.first()

    // ---- การแก้ไข ----
    /** โน้ตใหม่จากเสียงเข้า Quick Note */
    fun addQuick(text: String, lang: String?) {
        viewModelScope.launch { repo.add(text, folderId = null, lang = lang) }
    }

    fun saveText(id: Long, raw: String) {
        viewModelScope.launch { repo.saveText(id, raw) }
    }

    suspend fun saveTextNow(id: Long, raw: String) = repo.saveText(id, raw)

    fun toggleDone(id: Long) {
        viewModelScope.launch { repo.toggleDone(id) }
    }

    fun togglePin(id: Long) {
        viewModelScope.launch { repo.togglePin(id) }
    }

    fun archive(id: Long) {
        viewModelScope.launch { repo.archive(id) }
    }

    /** เก็บเข้า Archive จากหน้าแก้ไข แล้วย้อนกลับ */
    fun archiveAndClose(id: Long) {
        val raw = editorRaw
        viewModelScope.launch {
            if (raw != null) repo.saveText(id, raw)
            repo.archive(id)
        }
        editorRaw = null
        val r = _route.value
        if (r is Route.Note) _route.value = r.from
    }

    fun restore(id: Long) {
        viewModelScope.launch { repo.restore(id) }
    }

    fun createFolder(name: String, icon: String?, color: Int?) {
        viewModelScope.launch { repo.createFolder(name, icon, color) }
    }

    fun attachPhoto(itemId: Long, source: Uri) {
        viewModelScope.launch {
            val name = store.import(source) ?: return@launch
            repo.addAttachment(itemId, name)
        }
    }

    fun removeAttachment(attachment: AttachmentEntity) {
        viewModelScope.launch { repo.removeAttachment(attachment) }
    }

    fun newCameraUri(): Uri = store.newCameraUri()

    class Factory(
        private val repo: ItemRepository,
        private val settings: AppSettings,
        private val store: AttachmentStore,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            MainViewModel(repo, settings, store) as T
    }
}
