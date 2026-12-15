package app.lifepin.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

enum class ItemType { NOTE, TODO }

@Entity(tableName = "item")
data class ItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: ItemType,
    val text: String,
    /** ภาษาที่พูด (th/en) เก็บไว้เฉยๆ */
    val lang: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    /** เฉพาะ TODO */
    @ColumnInfo(name = "done_at") val doneAt: Long? = null,
    @ColumnInfo(name = "archived_at") val archivedAt: Long? = null,
    /** true = ถาวร ไม่ auto-archive */
    val pinned: Boolean = false,
    /** created_at + 30 วัน ว่างถ้า pinned */
    @ColumnInfo(name = "expires_at") val expiresAt: Long? = null,
    /** เผื่ออนาคต ยังไม่ใช้ */
    @ColumnInfo(name = "folder_id") val folderId: Long? = null,
)
