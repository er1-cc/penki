package lt.penki

import lt.penki.data.Analytics
import lt.penki.data.Klass
import lt.penki.data.Rating
import lt.penki.data.ClassTrend
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class AnalyticsTest {

    private val today = LocalDate.of(2026, 12, 10) // ketvirtadienis

    private fun rating(day: String, score: Int, className: String = "7b") = Rating(
        class_id = "c-$className",
        lesson_no = 1,
        score = score,
        rated_on = day,
        classes = Klass(id = "c-$className", name = className)
    )

    @Test
    fun `week start is monday`() {
        assertEquals(LocalDate.of(2026, 12, 7), Analytics.weekStart(today))
        assertEquals(LocalDate.of(2026, 12, 7), Analytics.weekStart(LocalDate.of(2026, 12, 7)))
        assertEquals(LocalDate.of(2026, 12, 7), Analytics.weekStart(LocalDate.of(2026, 12, 13)))
    }

    @Test
    fun `weekly averages bucket the last four weeks`() {
        val ratings = listOf(
            rating("2026-12-08", 4),
            rating("2026-12-09", 2),
            rating("2026-11-30", 5)
        )
        val weeks = Analytics.weeklyAverages(ratings, today = today)
        // Savaitės nuo seniausios: 11-16, 11-23, 11-30, 12-07.
        assertEquals(4, weeks.size)
        assertEquals(3.0, weeks[3].average, 0.0001)
        assertEquals(2, weeks[3].count)
        assertEquals(5.0, weeks[2].average, 0.0001)
        assertEquals(0, weeks[0].count)
        assertEquals(0, weeks[1].count)
    }

    @Test
    fun `future ratings are ignored`() {
        val weeks = Analytics.weeklyAverages(listOf(rating("2026-12-20", 5)), today = today)
        assertTrue(weeks.all { it.count == 0 })
    }

    @Test
    fun `trend delta compares last two weeks with data`() {
        val ratings = listOf(
            rating("2026-12-08", 5),
            rating("2026-12-01", 3),
            rating("2026-11-24", 1)
        )
        val trend = Analytics.trendsByClass(ratings, today = today).first()
        assertEquals(2.0, trend.delta ?: 0.0, 0.0001)
    }

    @Test
    fun `trend delta is null without two weeks`() {
        val trend: ClassTrend = Analytics.trendsByClass(listOf(rating("2026-12-08", 5)), today = today).first()
        assertNull(trend.delta)
    }

    @Test
    fun `range is inclusive`() {
        val ratings = listOf(
            rating("2026-12-01", 3),
            rating("2026-12-05", 4),
            rating("2026-12-08", 5)
        )
        val result = Analytics.inRange(ratings, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 5))
        assertEquals(2, result.size)
    }

    @Test
    fun `csv has header and escapes semicolons`() {
        val ratings = listOf(
            rating("2026-12-08", 4).copy(comment = "Tyli; gera pamoka")
        )
        val csv = Analytics.csv(ratings, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 10))
        val lines = csv.split("\r\n")
        assertEquals("Data;Pamoka;Klase;Mokytojas;Balas;Komentaras", lines[0])
        assertTrue(lines[1].contains("\"Tyli; gera pamoka\""))
        assertTrue(lines[1].contains("7b"))
    }

    @Test
    fun `csv file name uses dates`() {
        assertEquals(
            "penki-vertinimai-2026-11-10_2026-12-10.csv",
            Analytics.csvFileName(LocalDate.of(2026, 11, 10), LocalDate.of(2026, 12, 10))
        )
    }

    @Test
    fun `week number follows lithuanian rules`() {
        assertEquals(50, Analytics.weekNumber(today))
    }
}
