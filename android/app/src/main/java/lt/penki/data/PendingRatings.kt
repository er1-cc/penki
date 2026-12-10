package lt.penki.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Vertinimas, kuris dar neišsiųstas į serverį (nebuvo interneto).
 * Laikomas telefone tol, kol pavyks išsiųsti.
 */
@Serializable
data class PendingRating(
    val classId: String = "",
    val className: String = "",
    val lessonNo: Int = 1,
    val score: Int = 0,
    val comment: String = "",
    val date: String = "",
    val teacherId: String = ""
) {
    /** Vertinimas, kurį galima parodyti sąraše dar neišsiuntus. */
    fun asRating(): Rating = Rating(
        teacher_id = teacherId,
        class_id = classId,
        lesson_no = lessonNo,
        score = score,
        comment = comment,
        rated_on = date,
        classes = Klass(id = classId, name = className)
    )
}

/** Eilės (queue) skaitymas ir rašymas į tekstą, saugomą `Prefs`. */
object PendingQueue {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun load(raw: String): List<PendingRating> {
        if (raw.isBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<PendingRating>>(raw) }
            .getOrDefault(emptyList())
    }

    fun encode(list: List<PendingRating>): String =
        if (list.isEmpty()) "" else runCatching { json.encodeToString(list) }.getOrDefault("")
}
