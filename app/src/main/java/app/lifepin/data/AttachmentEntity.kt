package app.lifepin.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** รูปแนบของรายการ [file] คือชื่อไฟล์ในโฟลเดอร์ภายในแอป (ไม่เก็บไฟล์เสียง เก็บเฉพาะรูปที่ผู้ใช้แนบ) */
@Entity(tableName = "attachment", indices = [Index("item_id")])
data class AttachmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "item_id") val itemId: Long,
    val file: String,
    @ColumnInfo(name = "created_at") val createdAt: Long,
)

/** รูปแรกของแต่ละรายการ ใช้เป็นภาพย่อในลิสต์ */
data class Thumb(val itemId: Long, val file: String)
