package app.lifepin.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ItemDao {
    // ---- รายการ ----
    @Insert
    suspend fun insert(item: ItemEntity): Long

    @Update
    suspend fun update(item: ItemEntity)

    @Query("SELECT * FROM item WHERE id = :id")
    suspend fun getById(id: Long): ItemEntity?

    @Query("SELECT * FROM item WHERE id = :id")
    fun observeById(id: Long): Flow<ItemEntity?>

    @Query("DELETE FROM item WHERE id = :id")
    suspend fun delete(id: Long)

    /** รายการในโฟลเดอร์ ([folderId] = null คือ Quick Note) ที่ยังไม่ archive ปักหมุดก่อน แล้วใหม่ไปเก่า */
    @Query(
        "SELECT * FROM item WHERE archived_at IS NULL AND folder_id IS :folderId " +
            "ORDER BY pinned DESC, created_at DESC, id DESC",
    )
    fun observeInFolder(folderId: Long?): Flow<List<ItemEntity>>

    /** Quick Note ที่ Widget แสดง เรียงเหมือนหน้า Quick Note เสมอ (ปักหมุดก่อน แล้วใหม่ไปเก่า) รายการบนสุดคือที่ Widget 2×1 โชว์ */
    @Query(
        "SELECT * FROM item WHERE archived_at IS NULL AND folder_id IS NULL " +
            "ORDER BY pinned DESC, created_at DESC, id DESC LIMIT :limit",
    )
    suspend fun latest(limit: Int): List<ItemEntity>

    /** เหมือน [latest] แต่ส่งค่าใหม่ทุกครั้งที่ข้อมูลเปลี่ยน ให้ Widget ที่กำลังทำงานอยู่ได้ข้อมูลล่าสุด */
    @Query(
        "SELECT * FROM item WHERE archived_at IS NULL AND folder_id IS NULL " +
            "ORDER BY pinned DESC, created_at DESC, id DESC LIMIT :limit",
    )
    fun observeLatest(limit: Int): Flow<List<ItemEntity>>

    @Query("SELECT * FROM item WHERE archived_at IS NOT NULL ORDER BY archived_at DESC, id DESC")
    fun observeArchived(): Flow<List<ItemEntity>>

    @Query("SELECT COUNT(*) FROM item WHERE archived_at IS NOT NULL")
    fun observeArchivedCount(): Flow<Int>

    @Query("SELECT * FROM item WHERE archived_at IS NOT NULL")
    suspend fun archivedNow(): List<ItemEntity>

    /** รายการชั่วคราวที่ครบอายุแล้ว */
    @Query("SELECT * FROM item WHERE archived_at IS NULL AND pinned = 0 AND expires_at IS NOT NULL AND expires_at <= :now")
    suspend fun expired(now: Long): List<ItemEntity>

    // ---- โฟลเดอร์ ----
    @Query("SELECT * FROM folder WHERE id = :id")
    suspend fun getFolder(id: Long): FolderEntity?

    @Query("SELECT id FROM item WHERE folder_id = :folderId AND archived_at IS NULL")
    suspend fun activeIn(folderId: Long): List<Long>

    @Query("SELECT COUNT(*) FROM folder WHERE id = :id")
    suspend fun folderExists(id: Long): Int

    @Insert
    suspend fun insertFolder(folder: FolderEntity): Long

    @Query("SELECT * FROM folder WHERE id = :id")
    fun observeFolder(id: Long): Flow<FolderEntity?>

    @Query(
        "SELECT f.*, (SELECT COUNT(*) FROM item i WHERE i.folder_id = f.id AND i.archived_at IS NULL) AS count " +
            "FROM folder f ORDER BY f.created_at, f.id",
    )
    fun observeFolders(): Flow<List<FolderWithCount>>

    @Query("UPDATE folder SET name = :name, icon = :icon, color = :color WHERE id = :id")
    suspend fun updateFolder(id: Long, name: String, icon: String?, color: Int?)

    @Query("DELETE FROM folder WHERE id = :id")
    suspend fun deleteFolder(id: Long)

    /** ลบโฟลเดอร์: โน้ตย้ายไป Archive (ยังจำโฟลเดอร์เดิมไว้ กู้คืนแล้วจึงไปอยู่ Quick Note) */
    @Query("UPDATE item SET archived_at = COALESCE(archived_at, :now), updated_at = :now WHERE folder_id = :folderId")
    suspend fun archiveFolderItems(folderId: Long, now: Long)

    // ---- รูปแนบ ----
    @Insert
    suspend fun insertAttachment(attachment: AttachmentEntity): Long

    @Query("SELECT * FROM attachment WHERE item_id = :itemId ORDER BY id")
    fun observeAttachments(itemId: Long): Flow<List<AttachmentEntity>>

    @Query("SELECT * FROM attachment WHERE item_id = :itemId ORDER BY id")
    suspend fun attachmentsOf(itemId: Long): List<AttachmentEntity>

    @Query("DELETE FROM attachment WHERE id = :id")
    suspend fun deleteAttachment(id: Long)

    @Query("DELETE FROM attachment WHERE item_id = :itemId")
    suspend fun deleteAttachmentsOf(itemId: Long)

    @Query(
        "SELECT a.item_id AS itemId, a.file AS file FROM attachment a " +
            "WHERE a.id IN (SELECT MIN(id) FROM attachment WHERE file NOT LIKE 'file-%' GROUP BY item_id)",
    )
    fun observeThumbs(): Flow<List<Thumb>>

    @Query("SELECT * FROM attachment WHERE file NOT LIKE 'file-%' ORDER BY id")
    fun observeAllAttachments(): Flow<List<AttachmentEntity>>
}
