package app.lifepin.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import app.lifepin.R
import app.lifepin.data.AttachmentEntity
import app.lifepin.data.AttachmentStore
import app.lifepin.data.FolderEntity
import app.lifepin.data.FolderWithCount
import app.lifepin.data.ItemEntity
import app.lifepin.domain.FileRef
import app.lifepin.domain.ItemRepository
import app.lifepin.domain.ParkingSign
import app.lifepin.domain.ParkingSpot
import app.lifepin.scan.SignReader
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
    data object Settings : Route
    data class Note(val id: Long, val from: Route) : Route
}

/**
 * รูปป้ายที่จอดรถที่กำลังอ่าน [reading] = ยังอ่านไม่เสร็จ [spot] = ชั้น/โซนที่แยกได้ [raw] = ข้อความทั้งหมดที่อ่านได้
 * [fromCamera] = รูปอยู่ในไฟล์ชั่วคราวของกล้อง ต้องลบเมื่อยกเลิก
 */
data class SignScan(
    val photo: Uri,
    val fromCamera: Boolean,
    val reading: Boolean = true,
    val spot: ParkingSpot? = null,
    val raw: String = "",
)

/** ข้อความแจ้งสั้นๆ [undo] ถ้ามีจะแสดงปุ่มเลิกทำ */
data class Message(val id: Long, val text: Int, val undo: (() -> Unit)? = null)

class MainViewModel(
    private val repo: ItemRepository,
    private val settings: AppSettings,
    private val store: AttachmentStore,
    private val signReader: SignReader,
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
            Route.Quick, Route.Settings -> Route.Home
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

    val message = MutableStateFlow<Message?>(null)
    private var messageId = 0L

    fun notify(text: Int, undo: (() -> Unit)? = null) {
        message.value = Message(++messageId, text, undo)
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

    val quickDays: StateFlow<Int> =
        settings.quickDays.stateIn(viewModelScope, SharingStarted.Eagerly, 30)

    private val _purgeSince = MutableStateFlow(System.currentTimeMillis())
    val purgeSince: StateFlow<Long> = _purgeSince

    fun setQuickDays(days: Int) {
        viewModelScope.launch {
            settings.setQuickDays(days)
            runMaintenance()
        }
    }

    fun runMaintenance() {
        viewModelScope.launch {
            val since = settings.purgeSince(System.currentTimeMillis())
            _purgeSince.value = since
            repo.maintain(settings.quickDays.first(), since)
        }
    }

    fun deleteForever(ids: Set<Long>) {
        viewModelScope.launch { repo.deleteForever(ids) }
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
        viewModelScope.launch {
            val undo = repo.deleteFolderWithUndo(id)
            notify(R.string.toast_folder_deleted) { viewModelScope.launch { undo() } }
        }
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
    /** โน้ตเสียงที่เพิ่งบันทึก รอเล่นภาพข้อความบินเข้ารายการ (รหัส, ข้อความ) */
    val flight = MutableStateFlow<Pair<Long, String>?>(null)

    fun addQuick(text: String, lang: String?) {
        viewModelScope.launch {
            val id = repo.add(text, folderId = null, lang = lang)
            if (id != null && route.value == Route.Quick && !cardView.value) flight.value = id to text else notify(R.string.toast_saved)
        }
    }

    fun saveText(id: Long, raw: String) {
        viewModelScope.launch { repo.saveText(id, raw) }
    }

    suspend fun saveTextNow(id: Long, raw: String) = repo.saveText(id, raw)

    fun toggleDone(id: Long) {
        viewModelScope.launch { repo.toggleDone(id) }
    }

    fun togglePin(id: Long) {
        viewModelScope.launch {
            repo.togglePin(id)
            val pinned = repo.observeItem(id).first()?.pinned == true
            notify(if (pinned) R.string.toast_pinned else R.string.toast_unpinned)
        }
    }

    fun archive(id: Long) {
        viewModelScope.launch {
            archiveWithUndo(id)
        }
    }

    private suspend fun archiveWithUndo(id: Long) {
        val before = repo.snapshot(id) ?: return
        repo.archive(id)
        notify(R.string.toast_deleted) { viewModelScope.launch { repo.putBack(before) } }
    }

    /** เก็บเข้า Archive จากหน้าแก้ไข แล้วย้อนกลับ */
    fun archiveAndClose(id: Long) {
        val raw = editorRaw
        viewModelScope.launch {
            if (raw != null) repo.saveText(id, raw)
            archiveWithUndo(id)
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

    fun discardCamera(uri: Uri) = store.discardCamera(uri)

    fun newCameraTarget(): Pair<java.io.File, Uri> = store.newCameraTarget()

    /** ไฟล์ที่เพิ่งแนบ รอให้หน้าแก้ไขใส่เป็นบรรทัดในโน้ต (ต้องจำชื่อเดิมไว้) */
    val pendingFiles = MutableStateFlow<Map<String, FileRef>>(emptyMap())

    fun attachFile(itemId: Long, source: Uri) {
        viewModelScope.launch {
            val (stored, size, name) = store.importFile(source) ?: return@launch
            pendingFiles.value = pendingFiles.value + (stored to FileRef(stored, size, name))
            repo.addAttachment(itemId, stored)
        }
    }

    // ---- ถ่ายรูปป้ายที่จอดรถ ----
    val signScan = MutableStateFlow<SignScan?>(null)

    /** อ่านป้ายจากรูป [photo] แล้วเปิดแผ่นให้ตรวจ/แก้ก่อนบันทึก */
    fun scanSign(photo: Uri, fromCamera: Boolean) {
        signScan.value?.let { if (it.fromCamera && it.photo != photo) store.discardCamera(it.photo) }
        signScan.value = SignScan(photo, fromCamera)
        viewModelScope.launch {
            val text = signReader.read(photo)
            val current = signScan.value
            if (current == null || current.photo != photo) return@launch
            signScan.value = current.copy(
                reading = false,
                spot = text?.let { ParkingSign.parse(it.lines) },
                raw = text?.raw.orEmpty(),
            )
        }
    }

    /** บันทึกเป็นโน้ตใหม่ใน Quick Note พร้อมแนบรูปป้าย */
    fun saveSignScan(text: String) {
        val scan = signScan.value ?: return
        signScan.value = null
        viewModelScope.launch {
            val id = repo.add(text, folderId = null, lang = null)
            if (id == null) {
                if (scan.fromCamera) store.discardCamera(scan.photo)
                return@launch
            }
            store.import(scan.photo)?.let { repo.addAttachment(id, it) }
            notify(R.string.toast_saved)
        }
    }

    fun cancelSignScan() {
        val scan = signScan.value ?: return
        signScan.value = null
        if (scan.fromCamera) store.discardCamera(scan.photo)
    }

    fun shareUri(stored: String): Uri = store.shareUri(stored)

    fun photoFile(name: String): java.io.File = store.file(name)

    class Factory(
        private val repo: ItemRepository,
        private val settings: AppSettings,
        private val store: AttachmentStore,
        private val signReader: SignReader,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            MainViewModel(repo, settings, store, signReader) as T
    }
}
