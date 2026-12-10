package lt.penki.data

import java.time.LocalDate
import java.time.temporal.WeekFields
import java.util.Locale

/** Vienos savaitės vidurkis. `count == 0` reiškia, kad tą savaitę įrašų nebuvo. */
data class WeekAverage(
    val weekStart: LocalDate,
    val average: Double,
    val count: Int
)

/** Klasės vidurkis ir savaičių eilutė diagramai. */
data class ClassTrend(
    val className: String,
    val average: Double,
    val count: Int,
    val weeks: List<WeekAverage>
) {
    /** Skirtumas tarp paskutinės ir ankstesnės savaitės, kai abi turi įrašų. */
    val delta: Double?
        get() {
            val withData = weeks.filter { it.count > 0 }
            if (withData.size < 2) return null
            return withData.last().average - withData[withData.size - 2].average
        }
}

/**
 * Statistikos skaičiavimai. Visos funkcijos grynos (be Android), todėl
 * tikrinamos paprastais JVM testais.
 */
object Analytics {

    private val weekFields: WeekFields = WeekFields.of(Locale("lt", "LT"))

    fun parseDate(iso: String?): LocalDate? =
        if (iso.isNullOrBlank()) null
        else runCatching { LocalDate.parse(iso.take(10)) }.getOrNull()

    /** Pirmadienis tos savaitės, kuriai priklauso data. */
    fun weekStart(date: LocalDate): LocalDate =
        date.minusDays((date.dayOfWeek.value - 1).toLong())

    /** Kiek savaičių atgal imama diagramai. */
    const val TREND_WEEKS = 4

    /** Savaičių vidurkiai nuo seniausios iki šios savaitės (imtinai). */
    fun weeklyAverages(
        ratings: List<Rating>,
        weeks: Int = TREND_WEEKS,
        today: LocalDate = LocalDate.now()
    ): List<WeekAverage> {
        if (weeks <= 0) return emptyList()
        val thisWeek = weekStart(today)
        val buckets = (weeks - 1 downTo 0).map { thisWeek.minusWeeks(it.toLong()) }
        val allowed = buckets.toSet()
        val scores = HashMap<LocalDate, MutableList<Int>>()
        ratings.forEach { rating ->
            val date = parseDate(rating.rated_on) ?: return@forEach
            if (date.isAfter(today)) return@forEach
            val start = weekStart(date)
            if (start in allowed) scores.getOrPut(start) { mutableListOf() }.add(rating.score)
        }
        return buckets.map { start ->
            val list = scores[start].orEmpty()
            WeekAverage(start, if (list.isEmpty()) 0.0 else list.average(), list.size)
        }
    }

    /** Klasių tendencijos, didžiausios imties pirma. */
    fun trendsByClass(
        ratings: List<Rating>,
        weeks: Int = TREND_WEEKS,
        today: LocalDate = LocalDate.now()
    ): List<ClassTrend> = ratings
        .groupBy { it.className }
        .map { (name, list) ->
            ClassTrend(
                className = name,
                average = list.map { it.score }.average(),
                count = list.size,
                weeks = weeklyAverages(list, weeks, today)
            )
        }
        .sortedByDescending { it.count }

    /** Įrašai, kurių data patenka į intervalą (imtinai). */
    fun inRange(ratings: List<Rating>, from: LocalDate, to: LocalDate): List<Rating> =
        ratings.filter { rating ->
            val date = parseDate(rating.rated_on) ?: return@filter false
            !date.isBefore(from) && !date.isAfter(to)
        }.sortedBy { it.rated_on }

    /**
     * Serverio funkcijos `class_trends` eilutės paverčiamos tomis pačiomis
     * tendencijomis, kokias skaičiuoja telefonas.
     */
    fun trendsFromRows(
        rows: List<ClassTrendRow>,
        weeks: Int = TREND_WEEKS,
        today: LocalDate = LocalDate.now()
    ): List<ClassTrend> {
        if (rows.isEmpty()) return emptyList()
        val buckets = (weeks - 1 downTo 0)
            .map { weekStart(today).minusWeeks(it.toLong()) }
        return rows.groupBy { it.class_name }
            .map { (name, list) ->
                val byWeek = list.mapNotNull { row ->
                    val start = parseDate(row.week_start)?.let { weekStart(it) } ?: return@mapNotNull null
                    start to row
                }.toMap()
                val points = buckets.map { start ->
                    val row = byWeek[start]
                    WeekAverage(start, row?.average ?: 0.0, (row?.rating_count ?: 0L).toInt())
                }
                ClassTrend(
                    className = name,
                    average = list.sumOf { it.average * it.rating_count } /
                        list.sumOf { it.rating_count }.coerceAtLeast(1),
                    count = list.sumOf { it.rating_count }.toInt(),
                    weeks = points
                )
            }
            .sortedByDescending { it.count }
    }

    /** Savaitės numeris pagal Lietuvos taisykles (pirmadienis – pirmoji diena). */
    fun weekNumber(date: LocalDate): Int = date.get(weekFields.weekOfWeekBasedYear())

    /**
     * CSV failo turinys. Skirtukas `;` ir BOM ženklas, kad „Excel“ lietuviškoje
     * sistemoje atidarytų stulpelius teisingai.
     */
    fun csv(ratings: List<Rating>, from: LocalDate, to: LocalDate): String {
        val rows = ArrayList<String>(ratings.size + 1)
        rows.add("Data;Pamoka;Klase;Mokytojas;Balas;Komentaras")
        inRange(ratings, from, to).forEach { rating ->
            rows.add(
                listOf(
                    rating.rated_on?.take(10).orEmpty(),
                    rating.lesson_no.toString(),
                    rating.className,
                    rating.teacherName,
                    rating.score.toString(),
                    rating.comment
                ).joinToString(";") { escape(it) }
            )
        }
        return rows.joinToString("\r\n")
    }

    /** Failo vardas, pvz. `penki-vertinimai-2026-11-10_2026-12-10.csv`. */
    fun csvFileName(from: LocalDate, to: LocalDate): String =
        "penki-vertinimai-$from" + "_" + "$to.csv"

    private fun escape(value: String): String {
        val clean = value
            .replace("\r\n", " ")
            .replace('\n', ' ')
            .replace('\r', ' ')
        return if (clean.contains(';') || clean.contains('"')) {
            "\"" + clean.replace("\"", "\"\"") + "\""
        } else {
            clean
        }
    }
}
