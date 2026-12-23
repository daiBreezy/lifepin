package app.lifepin.domain

import app.lifepin.data.AttachmentEntity
import app.lifepin.data.FolderEntity
import app.lifepin.data.FolderWithCount
import app.lifepin.data.ItemDao
import app.lifepin.data.ItemEntity
import app.lifepin.data.Thumb
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** DAO จำลองในหน่วยความจำ เรียงลำดับและกรองให้เหมือน query จริงใน [ItemDao] */
class FakeItemDao : ItemDao {
    private val items = MutableStateFlow<List<ItemEntity>>(emptyList())
    private val folders = MutableStateFlow<List<FolderEntity>>(emptyList())
    private val attachments = MutableStateFlow<List<AttachmentEntity>>(emptyList())
    private var nextId = 1L
    private var nextFolderId = 1L
    private var nextAttachmentId = 1L

    override suspend fun insert(item: ItemEntity): Long {
        val id = nextId++
        items.value = items.value + item.copy(id = id)
        return id
    }

    override suspend fun update(item: ItemEntity) {
        items.value = items.value.map { if (it.id == item.id) item else it }
    }

    override suspend fun getById(id: Long): ItemEntity? = items.value.firstOrNull { it.id == id }

    override fun observeById(id: Long): Flow<ItemEntity?> = items.map { l -> l.firstOrNull { it.id == id } }

    override suspend fun delete(id: Long) {
        items.value = items.value.filter { it.id != id }
    }

    override fun observeInFolder(folderId: Long?): Flow<List<ItemEntity>> =
        items.map { list ->
            list.filter { it.archivedAt == null && it.folderId == folderId }
                .sortedWith(
                    compareByDescending<ItemEntity> { it.pinned }
                        .thenByDescending { it.createdAt }.thenByDescending { it.id },
                )
        }

    override suspend fun latest(limit: Int): List<ItemEntity> =
        items.value.filter { it.archivedAt == null && it.folderId == null }
            .sortedWith(compareByDescending<ItemEntity> { it.createdAt }.thenByDescending { it.id })
            .take(limit)

    override fun observeLatest(limit: Int): Flow<List<ItemEntity>> =
        items.map { list ->
            list.filter { it.archivedAt == null && it.folderId == null }
                .sortedWith(compareByDescending<ItemEntity> { it.createdAt }.thenByDescending { it.id })
                .take(limit)
        }

    override fun observeArchived(): Flow<List<ItemEntity>> =
        items.map { list ->
            list.filter { it.archivedAt != null }
                .sortedWith(compareByDescending<ItemEntity> { it.archivedAt }.thenByDescending { it.id })
        }

    override fun observeArchivedCount(): Flow<Int> = items.map { l -> l.count { it.archivedAt != null } }

    override suspend fun getFolder(id: Long): FolderEntity? = folders.value.firstOrNull { it.id == id }

    override suspend fun activeIn(folderId: Long): List<Long> =
        items.value.filter { it.folderId == folderId && it.archivedAt == null }.map { it.id }

    override suspend fun insertFolder(folder: FolderEntity): Long {
        val id = if (folder.id > 0) folder.id else nextFolderId++
        folders.value = folders.value + folder.copy(id = id)
        return id
    }

    override fun observeFolder(id: Long): Flow<FolderEntity?> = folders.map { l -> l.firstOrNull { it.id == id } }

    override fun observeFolders(): Flow<List<FolderWithCount>> =
        combineCounts()

    private fun combineCounts(): Flow<List<FolderWithCount>> =
        folders.map { fl ->
            fl.map { f -> FolderWithCount(f, items.value.count { it.folderId == f.id && it.archivedAt == null }) }
        }

    override suspend fun insertAttachment(attachment: AttachmentEntity): Long {
        val id = nextAttachmentId++
        attachments.value = attachments.value + attachment.copy(id = id)
        return id
    }

    override fun observeAttachments(itemId: Long): Flow<List<AttachmentEntity>> =
        attachments.map { l -> l.filter { it.itemId == itemId } }

    override suspend fun attachmentsOf(itemId: Long): List<AttachmentEntity> =
        attachments.value.filter { it.itemId == itemId }

    override suspend fun deleteAttachment(id: Long) {
        attachments.value = attachments.value.filter { it.id != id }
    }

    override suspend fun deleteAttachmentsOf(itemId: Long) {
        attachments.value = attachments.value.filter { it.itemId != itemId }
    }

    override suspend fun updateFolder(id: Long, name: String, icon: String?, color: Int?) {
        folders.value = folders.value.map { if (it.id == id) it.copy(name = name, icon = icon, color = color) else it }
    }

    override suspend fun deleteFolder(id: Long) {
        folders.value = folders.value.filter { it.id != id }
    }

    override suspend fun archiveFolderItems(folderId: Long, now: Long) {
        items.value = items.value.map {
            if (it.folderId == folderId) it.copy(archivedAt = it.archivedAt ?: now, updatedAt = now) else it
        }
    }

    override suspend fun archivedNow(): List<ItemEntity> = items.value.filter { it.archivedAt != null }

    override suspend fun expired(now: Long): List<ItemEntity> =
        items.value.filter { it.archivedAt == null && !it.pinned && it.expiresAt != null && it.expiresAt <= now }

    override suspend fun folderExists(id: Long): Int = folders.value.count { it.id == id }

    override fun observeAllAttachments(): Flow<List<AttachmentEntity>> = attachments

    override fun observeThumbs(): Flow<List<Thumb>> =
        attachments.map { l -> l.groupBy { it.itemId }.map { (id, a) -> Thumb(id, a.minBy { it.id }.file) } }
}
