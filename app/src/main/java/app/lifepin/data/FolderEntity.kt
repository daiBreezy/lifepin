package app.lifepin.data

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "folder")
data class FolderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    @ColumnInfo(name = "created_at") val createdAt: Long,
)

/** โฟลเดอร์พร้อมจำนวนรายการที่ยังไม่ archive */
data class FolderWithCount(
    @Embedded val folder: FolderEntity,
    val count: Int,
)
