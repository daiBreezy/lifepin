package app.lifepin.domain

import app.lifepin.data.ItemType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ItemRepositoryTest {
    private var clock = 1_000_000L
    private val dao = FakeItemDao()
    private val repo = ItemRepository(dao, now = { clock })

    @Test
    fun add_setsTemporaryDefaults() = runTest {
        val id = repo.add(ItemType.NOTE, "  hello  ", lang = "en")!!
        val item = dao.getById(id)!!
        assertEquals("hello", item.text)
        assertEquals("en", item.lang)
        assertFalse(item.pinned)
        assertEquals(clock, item.createdAt)
        assertEquals(clock + ItemRepository.TEMP_LIFETIME_MS, item.expiresAt)
        assertNull(item.doneAt)
        assertNull(item.archivedAt)
    }

    @Test
    fun add_blankTextIsIgnored() = runTest {
        assertNull(repo.add(ItemType.NOTE, "   "))
        assertTrue(repo.observeLatest(ItemType.NOTE, 3).first().isEmpty())
    }

    @Test
    fun edit_changesTextAndUpdatedAt() = runTest {
        val id = repo.add(ItemType.NOTE, "old")!!
        clock += 500
        repo.edit(id, "new")
        val item = dao.getById(id)!!
        assertEquals("new", item.text)
        assertEquals(clock, item.updatedAt)
        assertEquals(1_000_000L, item.createdAt)
    }

    @Test
    fun edit_blankKeepsOldText() = runTest {
        val id = repo.add(ItemType.NOTE, "keep")!!
        repo.edit(id, "  ")
        assertEquals("keep", dao.getById(id)!!.text)
    }

    @Test
    fun toggleDone_setsAndClears() = runTest {
        val id = repo.add(ItemType.TODO, "buy milk")!!
        clock += 10
        repo.toggleDone(id)
        assertEquals(clock, dao.getById(id)!!.doneAt)
        repo.toggleDone(id)
        assertNull(dao.getById(id)!!.doneAt)
    }

    @Test
    fun toggleDone_ignoresNotes() = runTest {
        val id = repo.add(ItemType.NOTE, "just a note")!!
        repo.toggleDone(id)
        assertNull(dao.getById(id)!!.doneAt)
    }

    @Test
    fun archive_removesFromLatestAndShowsInArchive() = runTest {
        val id = repo.add(ItemType.NOTE, "a")!!
        repo.archive(id)
        assertTrue(repo.observeLatest(ItemType.NOTE, 3).first().isEmpty())
        assertEquals(listOf(id), repo.observeArchived().first().map { it.id })
    }

    @Test
    fun restore_bringsBackAndRestartsThirtyDays() = runTest {
        val id = repo.add(ItemType.NOTE, "a")!!
        repo.archive(id)
        clock += 5_000
        repo.restore(id)
        val item = dao.getById(id)!!
        assertNull(item.archivedAt)
        assertEquals(clock + ItemRepository.TEMP_LIFETIME_MS, item.expiresAt)
        assertEquals(listOf(id), repo.observeLatest(ItemType.NOTE, 3).first().map { it.id })
        assertTrue(repo.observeArchived().first().isEmpty())
    }

    @Test
    fun writes_notifyChangeListener_blankAddDoesNot() = runTest {
        var changes = 0
        val r = ItemRepository(dao, now = { clock }, onChanged = { changes++ })
        val id = r.add(ItemType.TODO, "x")!!
        r.edit(id, "y")
        r.toggleDone(id)
        r.archive(id)
        r.restore(id)
        assertEquals(5, changes)
        r.add(ItemType.NOTE, "  ")
        assertEquals(5, changes)
    }

    @Test
    fun latest_mixesTypesNewestFirstAndSkipsArchived() = runTest {
        clock += 1
        val a = repo.add(ItemType.NOTE, "a")!!
        clock += 1
        val b = repo.add(ItemType.TODO, "b")!!
        clock += 1
        val c = repo.add(ItemType.NOTE, "c")!!
        repo.archive(c)
        assertEquals(listOf(b, a), repo.latest(3).map { it.id })
        assertEquals(listOf(b), repo.latest(1).map { it.id })
    }

    @Test
    fun observeLatest_newestFirstLimitedAndSeparatedByType() = runTest {
        val ids = (1..5).map { i ->
            clock += 1
            repo.add(ItemType.NOTE, "note $i")!!
        }
        clock += 1
        repo.add(ItemType.TODO, "todo")
        val latest = repo.observeLatest(ItemType.NOTE, 3).first()
        assertEquals(ids.reversed().take(3), latest.map { it.id })
        assertTrue(latest.all { it.type == ItemType.NOTE })
        assertNotNull(repo.observeLatest(ItemType.TODO, 3).first().singleOrNull())
    }
}
