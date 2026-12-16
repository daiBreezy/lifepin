package app.lifepin.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** NOTE / TODO สืบจากบรรทัดแรกของข้อความ (ถ้าเป็นช่องติ๊ก = TODO) เก็บไว้ให้ query และ Widget ใช้ง่าย */
enum class ItemType { NOTE, TODO }

@Entity(tableName = "item")
data class ItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: ItemType,
    /** เนื้อหาทั้งหมด เก็บเป็นบรรทัด ดู [app.lifepin.domain.NoteText] */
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
    /** null = Quick Note, ไม่ใช่ null = โฟลเดอร์ที่ผู้ใช้สร้าง */
    @ColumnInfo(name = "folder_id") val folderId: Long? = null,
    /** ชื่อไฟล์รูปที่ตั้งเป็นปก ว่าง = ไม่มีปก */
    val cover: String? = null,
    /** จุดโฟกัสของปก (0–100%) และอัตราขยาย (1–3) */
    @ColumnInfo(name = "cover_x", defaultValue = "50") val coverX: Float = 50f,
    @ColumnInfo(name = "cover_y", defaultValue = "50") val coverY: Float = 50f,
    @ColumnInfo(name = "cover_scale", defaultValue = "1") val coverScale: Float = 1f,
)
