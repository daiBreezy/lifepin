package app.lifepin.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class StylesTest {
    private val bold = listOf(Span(0, 2, "b"))

    @Test
    fun typingAtEndFollowsActiveStyles() {
        assertEquals(listOf(Span(0, 3, "b")), Styles.edit("ab", "abc", bold, setOf("b")))
        assertEquals(bold, Styles.edit("ab", "abc", bold, emptySet()))
    }

    @Test
    fun insertBeforeShiftsAndDeleteShrinks() {
        assertEquals(listOf(Span(1, 3, "b")), Styles.edit("ab", "xab", bold, emptySet()))
        assertEquals(listOf(Span(0, 1, "b")), Styles.edit("ab", "a", bold, emptySet()))
    }

    @Test
    fun removeSplitsAndSliceRebases() {
        assertEquals(listOf(Span(0, 1, "b"), Span(2, 4, "b")), Styles.remove(listOf(Span(0, 4, "b")), 1, 2, "b"))
        assertEquals(listOf(Span(0, 1, "b")), Styles.slice(bold, 1, 5))
    }
}
