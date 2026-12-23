package app.lifepin.domain

import app.lifepin.data.AttachmentEntity
import app.lifepin.data.FolderEntity
import app.lifepin.data.FolderWithCount
import app.lifepin.data.ItemDao
import app.lifepin.data.ItemEntity
import app.lifepin.data.ItemType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * [onChanged] ถูกเรียกหลังทุกการเขียนที่เปลี่ยนข้อมูลจริง (ใช้รีเฟรช Widget)
 * [deleteFile] ลบไฟล์รูปในเครื่องเมื่อรูปหรือรายการถูกลบ
 */
class ItemRepository(
    private val dao: ItemDao,
    private val now: () -> Long = System::currentTimeMillis,
    private val onChanged: suspend () -> Unit = {},
    private val deleteFile: (String) -> Unit = {},
) {
    companion object {
        const val DAY_MS = 24L * 60 * 60 * 1000
        const val TEMP_LIFETIME_MS = 30 * DAY_MS
        const val FOLDER_KEEP_DAYS = 30

        /** เหลืออีกกี่วันก่อนถูกลบถาวร */
        fun daysUntilPurge(item: ItemEntity, quickDays: Int, since: Long, now: Long): Int {
            val keep = if (item.folderId == null) quickDays else FOLDER_KEEP_DAYS
            val end = maxOf(item.archivedAt ?: now, since) + keep * DAY_MS
            return ((end - now + DAY_MS - 1) / DAY_MS).toInt().coerceAtLeast(0)
        }
    }

    // ---- อ่าน ----
    /** [folderId] = null คือ Quick Note */
    fun observeInFolder(folderId: Long?): Flow<List<ItemEntity>> = dao.observeInFolder(folderId)

    fun observeItem(id: Long): Flow<ItemEntity?> = dao.observeById(id)

    fun observeFolders(): Flow<List<FolderWithCount>> = dao.observeFolders()

    fun observeFolder(id: Long): Flow<FolderEntity?> = dao.observeFolder(id)

    fun observeArchived(): Flow<List<ItemEntity>> = dao.observeArchived()

    fun observeArchivedCount(): Flow<Int> = dao.observeArchivedCount()

    fun observeAttachments(itemId: Long): Flow<List<AttachmentEntity>> = dao.observeAttachments(itemId)

    fun observeThumbs(): Flow<Map<Long, String>> =
        dao.observeThumbs().map { list -> list.associate { it.itemId to it.file } }

    /** ชื่อไฟล์รูปทั้งหมดของแต่ละรายการ ใช้แสดงรูปย่อบนการ์ด */
    fun observePhotos(): Flow<Map<Long, List<String>>> =
        dao.observeAllAttachments().map { list -> list.groupBy({ it.itemId }, { it.file }) }

    /** Quick Note ล่าสุด สำหรับ Widget */
    suspend fun latest(limit: Int): List<ItemEntity> = dao.latest(limit)

    /** Quick Note ล่าสุดแบบติดตามการเปลี่ยนแปลง สำหรับ Widget */
    fun observeLatest(limit: Int): Flow<List<ItemEntity>> = dao.observeLatest(limit)

    // ---- เขียน ----
    /** เพิ่มโน้ตจากข้อความ (เช่นจากเสียง) คืน id หรือ null ถ้าข้อความว่าง */
    suspend fun add(text: String, folderId: Long? = null, lang: String? = null): Long? {
        val clean = text.trim()
        if (clean.isEmpty()) return null
        return insertItem(clean, folderId, lang)
    }

    /** สร้างโน้ตเปล่าไว้รอพิมพ์ ถ้าออกจากหน้าแก้ไขโดยไม่พิมพ์อะไรให้เรียก [discardIfEmpty] */
    suspend fun createEmpty(folderId: Long?): Long = insertItem("", folderId, null)

    private suspend fun insertItem(text: String, folderId: Long?, lang: String?): Long {
        val t = now()
        val id = dao.insert(
            ItemEntity(
                type = if (NoteText.isTodo(text)) ItemType.TODO else ItemType.NOTE,
                text = text,
                lang = lang,
                createdAt = t,
                updatedAt = t,
                expiresAt = t + TEMP_LIFETIME_MS,
                folderId = folderId,
            ),
        )
        onChanged()
        return id
    }

    /** บันทึกเนื้อหาจากหน้าแก้ไข ปรับประเภทและสถานะเสร็จให้ตรงกับบรรทัดแรก */
    suspend fun saveText(id: Long, raw: String) {
        val item = dao.getById(id) ?: return
        val text = NoteText.normalize(raw)
        if (text == item.text) return
        val t = now()
        val todo = NoteText.isTodo(text)
        dao.update(
            item.copy(
                text = text,
                type = if (todo) ItemType.TODO else ItemType.NOTE,
                doneAt = if (todo && NoteText.isDone(text)) item.doneAt ?: t else null,
                updatedAt = t,
            ),
        )
        onChanged()
    }

    /** ติ๊กเสร็จ / ยกเลิกติ๊ก เฉพาะรายการที่บรรทัดแรกเป็นช่องติ๊ก */
    suspend fun toggleDone(id: Long) {
        val item = dao.getById(id) ?: return
        if (!NoteText.isTodo(item.text)) return
        saveText(id, NoteText.toggleFirst(item.text))
    }

    /** ปักหมุด = ถาวร, เลิกปักหมุดจะเริ่มนับ 30 วันใหม่ */
    suspend fun togglePin(id: Long) {
        val item = dao.getById(id) ?: return
        val t = now()
        val pinned = !item.pinned
        dao.update(
            item.copy(
                pinned = pinned,
                expiresAt = if (pinned) null else t + TEMP_LIFETIME_MS,
                updatedAt = t,
            ),
        )
        onChanged()
    }

    suspend fun archive(id: Long) {
        val item = dao.getById(id) ?: return
        if (item.archivedAt != null) return
        val t = now()
        dao.update(item.copy(archivedAt = t, updatedAt = t))
        onChanged()
    }

    suspend fun snapshot(id: Long): ItemEntity? = dao.getById(id)

    /** เลิกทำการลบ: คืนรายการให้เหมือนก่อนลบทุกอย่าง (ไม่เริ่มนับ 30 วันใหม่) */
    suspend fun putBack(item: ItemEntity) {
        dao.update(item)
        onChanged()
    }

    /** กู้คืนจาก Archive รายการชั่วคราวเริ่มนับ 30 วันใหม่ */
    suspend fun restore(id: Long) {
        val item = dao.getById(id) ?: return
        if (item.archivedAt == null) return
        val t = now()
        val folder = item.folderId?.takeIf { dao.folderExists(it) > 0 }
        dao.update(
            item.copy(
                folderId = folder,
                archivedAt = null,
                updatedAt = t,
                expiresAt = if (item.pinned) null else t + TEMP_LIFETIME_MS,
            ),
        )
        onChanged()
    }

    /** ลบโน้ตเปล่าที่ไม่มีรูป คืน true ถ้าลบ */
    suspend fun discardIfEmpty(id: Long): Boolean {
        val item = dao.getById(id) ?: return false
        if (!NoteText.isBlank(item.text) || dao.attachmentsOf(id).isNotEmpty()) return false
        dao.delete(id)
        onChanged()
        return true
    }

    suspend fun createFolder(name: String, icon: String? = null, color: Int? = null): Long? {
        val clean = name.trim()
        if (clean.isEmpty()) return null
        return dao.insertFolder(FolderEntity(name = clean, createdAt = now(), icon = icon, color = color))
    }

    suspend fun updateFolder(id: Long, name: String, icon: String?, color: Int?) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        dao.updateFolder(id, clean, icon, color)
        onChanged()
    }

    /** ลบโฟลเดอร์ โน้ตข้างในย้ายไป Archive ไม่หาย */
    suspend fun deleteFolder(id: Long) {
        dao.archiveFolderItems(id, now())
        dao.deleteFolder(id)
        onChanged()
    }

    /** ลบโฟลเดอร์แล้วคืนฟังก์ชันเลิกทำ */
    suspend fun deleteFolderWithUndo(id: Long): suspend () -> Unit {
        val folder = dao.getFolder(id)
        val moved = dao.activeIn(id).mapNotNull { dao.getById(it) }
        deleteFolder(id)
        return {
            if (folder != null) {
                dao.insertFolder(folder)
                moved.forEach { dao.update(it) }
                onChanged()
            }
        }
    }

    /** ลบถาวร พร้อมไฟล์รูป */
    suspend fun deleteForever(ids: Collection<Long>) {
        ids.forEach { id ->
            dao.attachmentsOf(id).forEach { deleteFile(it.file) }
            dao.deleteAttachmentsOf(id)
            dao.delete(id)
        }
        if (ids.isNotEmpty()) onChanged()
    }

    /**
     * งานดูแลข้อมูล: รายการชั่วคราวครบอายุย้ายไป Archive (to-do ที่ยังไม่เสร็จไม่ถูกย้าย)
     * และของใน Archive ที่ครบกำหนดถูกลบถาวร
     */
    suspend fun maintain(quickDays: Int, since: Long) {
        val t = now()
        dao.expired(t)
            .filterNot { NoteText.isTodo(it.text) && !NoteText.isDone(it.text) }
            .forEach { archive(it.id) }
        deleteForever(dao.archivedNow().filter { daysUntilPurge(it, quickDays, since, now()) == 0 }.map { it.id })
    }

    suspend fun addAttachment(itemId: Long, file: String) {
        dao.insertAttachment(AttachmentEntity(itemId = itemId, file = file, createdAt = now()))
        onChanged() // Widget ใช้รูปของรายการเป็นพื้นหลัง ต้องรีเฟรชด้วย
    }

    suspend fun removeAttachment(attachment: AttachmentEntity) {
        dao.deleteAttachment(attachment.id)
        deleteFile(attachment.file)
        onChanged()
        val item = dao.getById(attachment.itemId) ?: return
        if (item.cover == attachment.file) setCover(item.id, null)
    }

    /** ตั้งหรือเอาปกออก ตำแหน่งกลับไปกึ่งกลางเสมอ */
    suspend fun setCover(id: Long, file: String?) {
        val item = dao.getById(id) ?: return
        dao.update(item.copy(cover = file, coverX = 50f, coverY = 50f, coverScale = 1f, updatedAt = now()))
        onChanged()
    }

    suspend fun setCoverPosition(id: Long, x: Float, y: Float, scale: Float) {
        val item = dao.getById(id) ?: return
        dao.update(
            item.copy(
                coverX = x.coerceIn(0f, 100f),
                coverY = y.coerceIn(0f, 100f),
                coverScale = scale.coerceIn(1f, 3f),
                updatedAt = now(),
            ),
        )
        onChanged()
    }
}
