package app.lifepin.domain

import app.lifepin.data.ItemType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ItemRepositoryTest {
    private var clock = 1_000_000L
    private val dao = FakeItemDao()
    private val deleted = mutableListOf<String>()
    private val repo = ItemRepository(dao, now = { clock }, deleteFile = { deleted += it })

    @Test
    fun add_setsTemporaryDefaults() = runTest {
        val id = repo.add("  hello  ", lang = "en")!!
        val item = dao.getById(id)!!
        assertEquals("hello", item.text)
        assertEquals(ItemType.NOTE, item.type)
        assertEquals("en", item.lang)
        assertFalse(item.pinned)
        assertEquals(clock + ItemRepository.TEMP_LIFETIME_MS, item.expiresAt)
        assertNull(item.folderId)
        assertNull(item.archivedAt)
    }

    @Test
    fun add_blankIsIgnored() = runTest {
        assertNull(repo.add("   "))
        assertTrue(repo.observeInFolder(null).first().isEmpty())
    }

    @Test
    fun saveText_checkboxFirstLineMakesTodo() = runTest {
        val id = repo.createEmpty(null)
        repo.saveText(id, "- [ ] buy milk\nsecond")
        assertEquals(ItemType.TODO, dao.getById(id)!!.type)
        repo.saveText(id, "plain")
        assertEquals(ItemType.NOTE, dao.getById(id)!!.type)
    }

    @Test
    fun saveText_trimsTrailingBlankLinesAndTouchesUpdatedAt() = runTest {
        val id = repo.add("old")!!
        clock += 500
        repo.saveText(id, "new\n\n")
        val item = dao.getById(id)!!
        assertEquals("new", item.text)
        assertEquals(clock, item.updatedAt)
        assertEquals(1_000_000L, item.createdAt)
    }

    @Test
    fun toggleDone_setsAndClearsOnFirstCheckbox() = runTest {
        val id = repo.add("- [ ] buy milk")!!
        clock += 10
        repo.toggleDone(id)
        assertEquals("- [x] buy milk", dao.getById(id)!!.text)
        assertEquals(clock, dao.getById(id)!!.doneAt)
        repo.toggleDone(id)
        assertEquals("- [ ] buy milk", dao.getById(id)!!.text)
        assertNull(dao.getById(id)!!.doneAt)
    }

    @Test
    fun toggleDone_ignoresPlainNote() = runTest {
        val id = repo.add("just a note")!!
        repo.toggleDone(id)
        assertEquals("just a note", dao.getById(id)!!.text)
    }

    @Test
    fun togglePin_isPermanentAndUnpinRestartsClock() = runTest {
        val id = repo.add("x")!!
        repo.togglePin(id)
        assertTrue(dao.getById(id)!!.pinned)
        assertNull(dao.getById(id)!!.expiresAt)
        clock += 1000
        repo.togglePin(id)
        assertEquals(clock + ItemRepository.TEMP_LIFETIME_MS, dao.getById(id)!!.expiresAt)
    }

    @Test
    fun archive_hidesFromFolderAndRestoreBrings() = runTest {
        val id = repo.add("x")!!
        repo.archive(id)
        assertTrue(repo.observeInFolder(null).first().isEmpty())
        assertEquals(1, repo.observeArchived().first().size)
        repo.restore(id)
        assertEquals(1, repo.observeInFolder(null).first().size)
        assertTrue(repo.observeArchived().first().isEmpty())
    }

    @Test
    fun folders_keepNotesApartAndCount() = runTest {
        val f = repo.createFolder("งาน")!!
        repo.add("a", folderId = f)
        repo.add("b", folderId = null)
        assertEquals(1, repo.observeInFolder(f).first().size)
        assertEquals(1, repo.observeInFolder(null).first().size)
        assertEquals(1, repo.observeFolders().first().single().count)
        assertNull(repo.createFolder("  "))
    }

    @Test
    fun pinnedSortsFirst() = runTest {
        val a = repo.add("a")!!
        clock += 10
        repo.add("b")
        repo.togglePin(a)
        assertEquals("a", repo.observeInFolder(null).first().first().text)
    }

    @Test
    fun discardIfEmpty_removesOnlyEmptyWithoutPhotos() = runTest {
        val empty = repo.createEmpty(null)
        assertTrue(repo.discardIfEmpty(empty))
        val withPhoto = repo.createEmpty(null)
        repo.addAttachment(withPhoto, "p.jpg")
        assertFalse(repo.discardIfEmpty(withPhoto))
        val filled = repo.add("x")!!
        assertFalse(repo.discardIfEmpty(filled))
    }

    @Test
    fun removeAttachment_deletesFile() = runTest {
        val id = repo.add("x")!!
        repo.addAttachment(id, "p.jpg")
        val a = repo.observeAttachments(id).first().single()
        repo.removeAttachment(a)
        assertEquals(listOf("p.jpg"), deleted)
        assertTrue(repo.observeAttachments(id).first().isEmpty())
    }

    @Test
    fun noteText_roundTripAndProgress() {
        val raw = "title\n- [x] a\n- [ ] b"
        assertEquals(raw, NoteText.serialize(NoteText.parse(raw)))
        assertEquals(1 to 2, NoteText.progress(raw))
        assertEquals("title", NoteText.title(raw))
        assertFalse(NoteText.isTodo(raw))
    }

    @Test
    fun noteText_bulletAndImageLines() {
        val raw = "![](a.jpg)\ntitle\n• point\n![](b.jpg)"
        assertEquals(raw, NoteText.serialize(NoteText.parse(raw)))
        assertEquals(raw, NoteText.normalize("$raw\n"))
        assertEquals("title", NoteText.title(raw))
        assertEquals("title\n• point", NoteText.share(raw))
    }

    @Test
    fun noteText_stylesTablesAndFiles() {
        val lines = listOf(
            NoteLine("hello", spans = listOf(Span(0, 2, "b")), size = 'l'),
            NoteLine("", table = listOf(listOf("a", "b"), listOf("", "d"))),
            NoteLine("", file = FileRef("file_x.pdf", 12, "report|v2.pdf")),
        )
        val raw = NoteText.serialize(lines)
        assertEquals(lines, NoteText.parse(raw))
        assertEquals("hello", NoteText.title(raw))
        assertEquals("hello\na | b\n | d", NoteText.share(raw))
        assertFalse(NoteText.isBlank(NoteText.serialize(lines.drop(1))))
    }

    @Test
    fun removingCoverPhotoClearsCover() = runTest {
        val id = repo.add("hello")!!
        repo.addAttachment(id, "a.jpg")
        repo.setCover(id, "a.jpg")
        repo.removeAttachment(repo.observeAttachments(id).first().single())
        assertEquals(null, dao.getById(id)!!.cover)
    }

    @Test
    fun maintain_archivesExpiredThenDeletesForever() = runTest {
        val since = clock
        val id = repo.add("old")!!
        val todo = repo.add("- [ ] keep")!!
        repo.addAttachment(id, "a.jpg")
        clock += ItemRepository.TEMP_LIFETIME_MS
        repo.maintain(7, since)
        assertEquals(clock, dao.getById(id)!!.archivedAt)
        assertEquals(null, dao.getById(todo)!!.archivedAt)
        clock += 7 * ItemRepository.DAY_MS
        repo.maintain(7, since)
        assertEquals(null, dao.getById(id))
        assertEquals(listOf("a.jpg"), deleted)
    }

    @Test
    fun maintain_givesOldArchiveAFullPeriod() = runTest {
        val id = repo.add("old")!!
        repo.archive(id)
        clock += 100 * ItemRepository.DAY_MS
        repo.maintain(7, since = clock)
        assertTrue(dao.getById(id) != null)
    }

    @Test
    fun deleteFolder_movesNotesToArchive() = runTest {
        val folder = repo.createFolder("work")!!
        val id = repo.add("hello", folderId = folder)!!
        repo.deleteFolder(folder)
        val item = dao.getById(id)!!
        assertEquals(clock, item.archivedAt)
        assertTrue(repo.observeFolders().first().isEmpty())
        repo.restore(id)
        assertEquals(null, dao.getById(id)!!.folderId)
    }
}
