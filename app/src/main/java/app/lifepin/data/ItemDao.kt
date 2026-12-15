package app.lifepin.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ItemDao {
    @Insert
    suspend fun insert(item: ItemEntity): Long

    @Update
    suspend fun update(item: ItemEntity)

    @Query("SELECT * FROM item WHERE id = :id")
    suspend fun getById(id: Long): ItemEntity?

    @Query(
        "SELECT * FROM item WHERE type = :type AND archived_at IS NULL " +
            "ORDER BY created_at DESC, id DESC LIMIT :limit",
    )
    fun observeLatest(type: ItemType, limit: Int): Flow<List<ItemEntity>>

    /** ล่าสุดทุกประเภท (ไม่รวมที่ archive) ใช้กับ Widget */
    @Query(
        "SELECT * FROM item WHERE archived_at IS NULL " +
            "ORDER BY created_at DESC, id DESC LIMIT :limit",
    )
    suspend fun latest(limit: Int): List<ItemEntity>

    @Query("SELECT * FROM item WHERE archived_at IS NOT NULL ORDER BY archived_at DESC, id DESC")
    fun observeArchived(): Flow<List<ItemEntity>>
}
