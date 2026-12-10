package lt.penki

import lt.penki.data.PendingQueue
import lt.penki.data.PendingRating
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PendingQueueTest {

    @Test
    fun `empty text gives empty list`() {
        assertTrue(PendingQueue.load("").isEmpty())
    }

    @Test
    fun `broken text does not crash`() {
        assertTrue(PendingQueue.load("{not json").isEmpty())
    }

    @Test
    fun `rating survives a round trip`() {
        val item = PendingRating(
            classId = "c1",
            className = "7b",
            lessonNo = 3,
            score = 4,
            comment = "Gera pamoka",
            date = "2026-12-10",
            teacherId = "t1"
        )
        val restored = PendingQueue.load(PendingQueue.encode(listOf(item)))
        assertEquals(1, restored.size)
        assertEquals(item, restored.first())
        assertEquals("7b", restored.first().asRating().className)
    }

    @Test
    fun `empty list encodes to empty text`() {
        assertEquals("", PendingQueue.encode(emptyList()))
    }
}
