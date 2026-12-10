package lt.penki.data

import java.time.LocalDate

/** Vienas pavyzdinis duomenų rinkinys demo režimui. */
data class DemoSnapshot(
    val classes: List<Klass>,
    val teachers: List<Profile>,
    val invites: List<Invite>,
    val assignments: List<TeacherClass>,
    val lessonTimes: List<LessonTime>,
    val ratings: List<Rating>,
    val feedback: List<Feedback>,
    val timetable: List<TimetableLesson>
)

/**
 * Pavyzdiniai duomenys administravimo panelės demo režimui.
 * Jie egzistuoja tik telefone – į serverį nieko nesiunčiama ir nieko nekeičiama.
 */
object DemoData {

    fun snapshot(today: LocalDate = LocalDate.now()): DemoSnapshot {
        val classes = listOf("5a", "6b", "7c", "8a").mapIndexed { index, name ->
            Klass(id = "demo-class-${index + 1}", name = name)
        }

        val admin = Profile(
            id = "demo-admin",
            email = "rasa.vaitkiene@mokykla.lt",
            full_name = "Rasa Vaitkienė",
            role = "admin",
            active = true
        )
        val tomas = Profile(
            id = "demo-teacher-1",
            email = "tomas.jankauskas@mokykla.lt",
            full_name = "Tomas Jankauskas",
            role = "teacher",
            active = true
        )
        val ieva = Profile(
            id = "demo-teacher-2",
            email = "ieva.petraityte@mokykla.lt",
            full_name = "Ieva Petraitytė",
            role = "teacher",
            active = true
        )
        val marius = Profile(
            id = "demo-teacher-3",
            email = "marius.balciunas@mokykla.lt",
            full_name = "Marius Balčiūnas",
            role = "teacher",
            active = false
        )
        val laukia = Profile(
            id = "demo-teacher-4",
            email = "naujas.mokytojas@mokykla.lt",
            full_name = "Gabija Norvaišaitė",
            role = "pending",
            active = false
        )

        val teachers = listOf(admin, tomas, ieva, marius, laukia)

        val assignments = listOf(
            TeacherClass(tomas.id, classes[0].id),
            TeacherClass(tomas.id, classes[1].id),
            TeacherClass(ieva.id, classes[2].id),
            TeacherClass(ieva.id, classes[3].id),
            TeacherClass(marius.id, classes[0].id)
        )

        val invites = listOf(
            Invite(
                id = "demo-invite-1",
                email = "naujas.mokytojas@mokykla.lt",
                code = "K7M4PQ",
                created_at = today.minusDays(2).toString(),
                expires_at = today.plusDays(12).toString(),
                redeemed_at = null
            ),
            Invite(
                id = "demo-invite-2",
                email = "ieva.petraityte@mokykla.lt",
                code = "T3XB9R",
                created_at = today.minusDays(20).toString(),
                expires_at = today.minusDays(6).toString(),
                redeemed_at = today.minusDays(18).toString()
            )
        )

        val lessonTimes = Lessons.defaults.mapIndexed { index, time ->
            LessonTime(
                lesson_no = index + 1,
                ends_at = time.format(Lessons.timeFormatter),
                teacher_id = tomas.id
            )
        }

        val comments = listOf(
            "Klasė dirbo tyliai, puikus darbas.",
            "Pamokos pabaigoje buvo triukšmo.",
            "Aktyviai atsakinėjo į klausimus.",
            "Keli mokiniai vėlavo.",
            "",
            "Gerai dirbo grupėse.",
            "Susikaupę, be pastabų."
        )

        val plan = listOf(
            Triple(tomas, classes[0], 2),
            Triple(tomas, classes[1], 3),
            Triple(tomas, classes[0], 1),
            Triple(ieva, classes[2], 4),
            Triple(ieva, classes[3], 5),
            Triple(tomas, classes[1], 4),
            Triple(ieva, classes[2], 3),
            Triple(marius, classes[0], 2),
            Triple(tomas, classes[0], 5),
            Triple(ieva, classes[3], 4),
            Triple(marius, classes[0], 1),
            Triple(tomas, classes[1], 3)
        )

        val ratings = plan.mapIndexed { index, (teacher, klass, score) ->
            val daysAgo = (index % 7).toLong()
            Rating(
                id = "demo-rating-${index + 1}",
                teacher_id = teacher.id,
                class_id = klass.id,
                lesson_no = (index % 5) + 1,
                score = score,
                comment = comments[index % comments.size],
                rated_on = today.minusDays(daysAgo).toString(),
                classes = klass,
                profiles = teacher
            )
        }

        val feedback = listOf(
            Feedback(
                id = "demo-feedback-1",
                teacher_id = ieva.id,
                message = "Būtų patogu, jei komentarą būtų galima rašyti ir po balo pasirinkimo.",
                read = false,
                created_at = today.minusDays(1).toString(),
                profiles = ieva
            ),
            Feedback(
                id = "demo-feedback-2",
                teacher_id = tomas.id,
                message = "Priminimai ateina laiku. Ačiū!",
                read = true,
                created_at = today.minusDays(4).toString(),
                profiles = tomas
            )
        )

        // Savaitės tvarkaraštis: 5 dienos po 3 pamokas, klasės keičiasi.
        val timetable = (1..5).flatMap { day ->
            (1..3).map { lesson ->
                val klass = classes[(day + lesson) % classes.size]
                TimetableLesson(
                    weekday = day,
                    lesson_no = lesson,
                    class_name = klass.name,
                    room = "${200 + lesson}",
                    teacher_name = tomas.full_name
                )
            }
        }

        return DemoSnapshot(
            classes = classes,
            teachers = teachers,
            invites = invites,
            assignments = assignments,
            lessonTimes = lessonTimes,
            ratings = ratings,
            feedback = feedback,
            timetable = timetable
        )
    }
}
