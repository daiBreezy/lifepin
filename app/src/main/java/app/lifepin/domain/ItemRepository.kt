package app.lifepin.domain

import app.lifepin.data.ItemDao
import app.lifepin.data.ItemEntity
import app.lifepin.data.ItemType
import kotlinx.coroutines.flow.Flow

/**
 * [onChanged] ถูกเรียกหลังทุกการเขียนที่เปลี่ยนข้อมูลจริง (ใช้รีเฟรช Widget)
 */
class ItemRepository(
    private val dao: ItemDao,
    private val now: () -> Long = System::currentTimeMillis,
    private val onChanged: suspend () -> Unit = {},
) {
    companion object {
        const val TEMP_LIFETIME_MS = 30L * 24 * 60 * 60 * 1000
    }

    fun observeLatest(type: ItemType, limit: Int): Flow<List<ItemEntity>> =
        dao.observeLatest(type, limit)

    fun observeArchived(): Flow<List<ItemEntity>> = dao.observeArchived()

    /** รายการล่าสุดทุกประเภท สำหรับ Widget */
    suspend fun latest(limit: Int): List<ItemEntity> = dao.latest(limit)

    /** รายการใหม่เป็นแบบชั่วคราว (ครบ 30 วันค่อย archive) คืนค่า id ที่เพิ่ม หรือ null ถ้าข้อความว่าง */
    suspend fun add(type: ItemType, text: String, lang: String? = null): Long? {
        val clean = text.trim()
        if (clean.isEmpty()) return null
        val t = now()
        val id = dao.insert(
            ItemEntity(
                type = type,
                text = clean,
                lang = lang,
                createdAt = t,
                updatedAt = t,
                expiresAt = t + TEMP_LIFETIME_MS,
            ),
        )
        onChanged()
        return id
    }

    /** แก้ข้อความ ข้อความว่างจะไม่ถูกบันทึก */
    suspend fun edit(id: Long, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val item = dao.getById(id) ?: return
        dao.update(item.copy(text = clean, updatedAt = now()))
        onChanged()
    }

    /** ติ๊กเสร็จ / ยกเลิกติ๊ก เฉพาะ TODO */
    suspend fun toggleDone(id: Long) {
        val item = dao.getById(id) ?: return
        if (item.type != ItemType.TODO) return
        val t = now()
        dao.update(item.copy(doneAt = if (item.doneAt == null) t else null, updatedAt = t))
        onChanged()
    }

    suspend fun archive(id: Long) {
        val item = dao.getById(id) ?: return
        if (item.archivedAt != null) return
        val t = now()
        dao.update(item.copy(archivedAt = t, updatedAt = t))
        onChanged()
    }

    /** กู้คืนจาก Archive รายการชั่วคราวเริ่มนับ 30 วันใหม่ */
    suspend fun restore(id: Long) {
        val item = dao.getById(id) ?: return
        if (item.archivedAt == null) return
        val t = now()
        dao.update(
            item.copy(
                archivedAt = null,
                updatedAt = t,
                expiresAt = if (item.pinned) null else t + TEMP_LIFETIME_MS,
            ),
        )
        onChanged()
    }
}
