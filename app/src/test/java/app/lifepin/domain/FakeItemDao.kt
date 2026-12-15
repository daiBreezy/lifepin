package app.lifepin.domain

import app.lifepin.data.ItemDao
import app.lifepin.data.ItemEntity
import app.lifepin.data.ItemType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** DAO จำลองในหน่วยความจำ เรียงลำดับและกรองให้เหมือน query จริงใน [ItemDao] */
class FakeItemDao : ItemDao {
    private val items = MutableStateFlow<List<ItemEntity>>(emptyList())
    private var nextId = 1L

    override suspend fun insert(item: ItemEntity): Long {
        val id = nextId++
        items.value = items.value + item.copy(id = id)
        return id
    }

    override suspend fun update(item: ItemEntity) {
        items.value = items.value.map { if (it.id == item.id) item else it }
    }

    override suspend fun getById(id: Long): ItemEntity? = items.value.firstOrNull { it.id == id }

    override fun observeLatest(type: ItemType, limit: Int): Flow<List<ItemEntity>> =
        items.map { list ->
            list.filter { it.type == type && it.archivedAt == null }
                .sortedWith(compareByDescending<ItemEntity> { it.createdAt }.thenByDescending { it.id })
                .take(limit)
        }

    override suspend fun latest(limit: Int): List<ItemEntity> =
        items.value.filter { it.archivedAt == null }
            .sortedWith(compareByDescending<ItemEntity> { it.createdAt }.thenByDescending { it.id })
            .take(limit)

    override fun observeArchived(): Flow<List<ItemEntity>> =
        items.map { list ->
            list.filter { it.archivedAt != null }
                .sortedWith(compareByDescending<ItemEntity> { it.archivedAt }.thenByDescending { it.id })
        }
}
