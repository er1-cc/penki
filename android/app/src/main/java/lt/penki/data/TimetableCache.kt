package lt.penki.data

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Vietinė mokytojo tvarkaraščio kopija. Jos reikia priminimams: pranešime
 * parodoma klasė, o pamokos, kurių tvarkaraštyje nėra, praleidžiamos.
 */
object TimetableCache {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun save(prefs: Prefs, lessons: List<TimetableLesson>) {
        prefs.myTimetableJson = if (lessons.isEmpty()) {
            ""
        } else {
            runCatching { json.encodeToString(lessons) }.getOrDefault("")
        }
    }

    fun load(prefs: Prefs): List<TimetableLesson> {
        if (prefs.myTimetableJson.isBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<TimetableLesson>>(prefs.myTimetableJson) }
            .getOrDefault(emptyList())
    }

    /** Ar tvarkaraštyje yra įrašų tai savaitės dienai. */
    fun hasDay(lessons: List<TimetableLesson>, weekday: Int): Boolean =
        lessons.any { it.weekday == weekday }

    /** Klasė, kuri tą dieną turi tą pamoką (null – nėra). */
    fun classAt(lessons: List<TimetableLesson>, weekday: Int, lessonNo: Int): String? =
        lessons.firstOrNull { it.weekday == weekday && it.lesson_no == lessonNo }
            ?.class_name
            ?.takeIf { it.isNotBlank() }
}
