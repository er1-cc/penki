package lt.penki.ui

import android.app.Application
import android.content.Intent
import android.util.Patterns
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import lt.penki.BuildConfig
import lt.penki.data.Analytics
import lt.penki.data.ApiException
import lt.penki.data.ClassTrend
import lt.penki.data.DemoData
import lt.penki.data.Feedback
import lt.penki.data.GoogleSheetsConfig
import lt.penki.data.Invite
import lt.penki.data.Klass
import lt.penki.data.LessonTime
import lt.penki.data.Lessons
import lt.penki.data.PendingQueue
import lt.penki.data.PendingRating
import lt.penki.data.Prefs
import lt.penki.data.Profile
import lt.penki.data.Rating
import lt.penki.data.SheetsAppendResult
import lt.penki.data.Supabase
import lt.penki.data.TeacherClass
import lt.penki.data.TimetableCache
import lt.penki.data.TimetableConfig
import lt.penki.data.TimetableLesson
import lt.penki.data.TimetableParser
import lt.penki.data.TimetableTeacher
import lt.penki.data.UpdateManifest
import lt.penki.data.Updater
import lt.penki.notify.Notifications
import java.io.File
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

enum class Screen { Setup, Login, Register, Activation, Home, Admin, Settings }

/** Automatinė naujinimų patikra atliekama ne dažniau kaip kartą per valandą. */
private const val UPDATE_CHECK_INTERVAL_MS = 60L * 60L * 1000L

/** Naujinimo pranešimas viršuje – dingsta pats po 10 sekundžių, jei nieko nedaroma. */
data class UpdateInfo(
    val version: String,
    val notes: String = "",
    val downloading: Boolean = false,
    val progress: Int = 0,
    val file: File? = null
)

data class UiState(
    val loading: Boolean = true,
    val busy: Boolean = false,
    /** Demo režimas: rodomi pavyzdiniai duomenys, nieko nesiunčiama į serverį. */
    val demoMode: Boolean = false,
    /** Kiek vertinimų laukia siuntimo, nes nebuvo interneto. */
    val pendingCount: Int = 0,
    /** Rodyti supažindinimo ekranus (pirmą kartą prisijungus). */
    val onboarding: Boolean = false,
    /** Klasių tendencijos diagramai. */
    val trends: List<ClassTrend> = emptyList(),
    val screen: Screen = Screen.Login,
    val profile: Profile? = null,
    val update: UpdateInfo? = null,
    val classes: List<Klass> = emptyList(),
    val myRatings: List<Rating> = emptyList(),
    val teachers: List<Profile> = emptyList(),
    val invites: List<Invite> = emptyList(),
    val assignments: List<TeacherClass> = emptyList(),
    val lessonTimes: List<LessonTime> = emptyList(),
    val sheetsConfig: GoogleSheetsConfig? = null,
    val ttTeachers: List<TimetableTeacher> = emptyList(),
    val ttConfig: TimetableConfig? = null,
    val myTimetable: List<TimetableLesson> = emptyList(),
    val allRatings: List<Rating> = emptyList(),
    val feedback: List<Feedback> = emptyList(),
    val debugLog: List<String> = emptyList(),
    val notice: String? = null,
    val noticeIsError: Boolean = true
) {
    val isAdmin: Boolean get() = profile?.isAdmin == true

    /** Klasių ID, priskirtų konkrečiam mokytojui. */
    fun classIdsOf(teacherId: String): Set<String> =
        assignments.filter { it.teacher_id == teacherId }.map { it.class_id }.toSet()
}

class AppViewModel(app: Application) : AndroidViewModel(app) {

    private val prefs = Prefs(app)
    private val api = Supabase(prefs)
    private val updater = Updater()

    /** Versijos aprašas, kurį aptikome; saugomas tol, kol pranešimas rodomas. */
    private var updateManifest: UpdateManifest? = null

    /** Apsauga, kad vienu metu nevyktų dvi patikros. */
    private var updateCheckRunning = false

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    init {
        Lessons.applySaved(prefs)
        bootstrap()
    }

    // ------------------------------------------------------------ startas

    private fun bootstrap() {
        _state.update { it.copy(pendingCount = PendingQueue.load(prefs.pendingRatings).size) }
        when {
            !api.configured -> _state.update { it.copy(loading = false, screen = Screen.Setup) }
            !prefs.loggedIn -> _state.update { it.copy(loading = false, screen = Screen.Login) }
            else -> loadProfile()
        }
    }

    fun saveServer(url: String, key: String) {
        if (url.isBlank() || key.isBlank()) {
            notice("Įrašykite projekto URL ir anon raktą.", true)
            return
        }
        if (!url.startsWith("http")) {
            notice("URL turi prasidėti https://", true)
            return
        }
        api.configure(url, key)
        _state.update { it.copy(screen = Screen.Login) }
    }

    // ------------------------------------------------------------ auth

    fun signIn(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            notice("Įrašykite el. paštą ir slaptažodį.", true)
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, notice = null) }
            try {
                api.signIn(email, password)
                loadProfile()
            } catch (e: Exception) {
                handle(e)
            }
        }
    }

    fun register(name: String, email: String, password: String, code: String) {
        when {
            name.isBlank() -> return notice("Įrašykite vardą ir pavardę.", true)
            !Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() ->
                return notice("Įrašykite tinkamą el. paštą.", true)
            password.length < 6 -> return notice("Slaptažodis turi būti bent 6 simbolių.", true)
            code.isBlank() -> return notice("Įrašykite kvietimo kodą, kurį gavote iš admino.", true)
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, notice = null) }
            try {
                val loggedIn = api.signUp(email, password, name)
                if (!loggedIn) {
                    _state.update {
                        it.copy(
                            busy = false,
                            screen = Screen.Login,
                            notice = "Paskyra sukurta. Patvirtinkite el. paštą, tada prisijunkite.",
                            noticeIsError = false
                        )
                    }
                    return@launch
                }
                val result = api.redeemInvite(code)
                if (!result.ok) {
                    _state.update {
                        it.copy(
                            busy = false,
                            screen = Screen.Activation,
                            notice = result.error ?: "Kvietimo kodas netinkamas.",
                            noticeIsError = true
                        )
                    }
                    return@launch
                }
                loadProfile()
            } catch (e: Exception) {
                handle(e)
            }
        }
    }

    fun redeem(code: String) {
        if (code.isBlank()) return notice("Įrašykite kvietimo kodą.", true)
        viewModelScope.launch {
            _state.update { it.copy(busy = true, notice = null) }
            try {
                val result = api.redeemInvite(code)
                if (!result.ok) {
                    _state.update {
                        it.copy(busy = false, notice = result.error ?: "Kvietimas netinkamas.", noticeIsError = true)
                    }
                } else {
                    loadProfile()
                }
            } catch (e: Exception) {
                handle(e)
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            Notifications.cancelAll(getApplication())
            prefs.scheduleTeacherId = ""
            try {
                api.signOut()
            } catch (_: Exception) {
                // nepavyko serveryje – vietinę sesiją vis tiek išvalome
            }
            _state.value = UiState(loading = false, screen = Screen.Login)
        }
    }

    // ------------------------------------------------------------ duomenys

    private fun loadProfile() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, notice = null) }
            try {
                val profile = api.profile()
                if (!profile.isTeacher) {
                    _state.update {
                        it.copy(loading = false, busy = false, profile = profile, screen = Screen.Activation)
                    }
                    return@launch
                }
                val classes = api.classes()
                val mine = api.myRatings()
                val timetable = runCatching { api.myTimetable() }.getOrDefault(emptyList())
                val visible = if (profile.isAdmin) classes else {
                    val assigned = runCatching { api.myTeacherClasses() }.getOrDefault(emptyList())
                    if (assigned.isEmpty()) classes else classes.filter { klass -> assigned.any { it.class_id == klass.id } }
                }
                _state.update { it.copy(profile = profile) }
                Lessons.useTeacher(prefs, profile.id)
                loadLessonTimes(profile.id)
                _state.update {
                    it.copy(
                        loading = false,
                        busy = false,
                        profile = profile,
                        classes = visible,
                        myRatings = mine,
                        myTimetable = timetable,
                        screen = Screen.Home
                    )
                }
                TimetableCache.save(prefs, timetable)
                flushPending()
                refreshTrends()
                _state.update { it.copy(onboarding = !prefs.onboardingDone) }
                if (profile.isAdmin) loadAdminData()
                Notifications.scheduleUpcoming(getApplication())
                checkForUpdate()
            } catch (e: Exception) {
                handle(e)
            }
        }
    }

    fun refresh() {
        if (_state.value.demoMode) return applyDemo("Demo duomenys atkurti.")
        viewModelScope.launch {
            _state.update { it.copy(busy = true, notice = null) }
            try {
                val classes = api.classes()
                val mine = api.myRatings()
                val timetable = runCatching { api.myTimetable() }.getOrDefault(_state.value.myTimetable)
                val profile = _state.value.profile
                val visible = if (profile == null || profile.isAdmin) classes else {
                    val assigned = runCatching { api.myTeacherClasses() }.getOrDefault(emptyList())
                    if (assigned.isEmpty()) classes else classes.filter { klass -> assigned.any { it.class_id == klass.id } }
                }
                profile?.id?.let { loadLessonTimes(it) }
                _state.update {
                    it.copy(busy = false, classes = visible, myRatings = mine, myTimetable = timetable)
                }
                TimetableCache.save(prefs, timetable)
                flushPending()
                refreshTrends()
                if (_state.value.isAdmin) loadAdminData()
            } catch (e: Exception) {
                handle(e)
            }
        }
    }

    /** Nuskaito pamokų laikus iš serverio ir išsaugo telefone priminimams. */
    private suspend fun loadLessonTimes(teacherId: String = _state.value.profile?.id ?: prefs.userId) {
        if (teacherId == _state.value.profile?.id) Lessons.useTeacher(prefs, teacherId)
        val times = api.lessonTimes(teacherId)
        if (times.isNotEmpty()) {
            Lessons.setSchedule(prefs, teacherId, times.map { it.lesson_no to it.ends_at })
        }
        if (teacherId == _state.value.profile?.id || _state.value.isAdmin) {
            _state.update {
                it.copy(
                    lessonTimes = if (times.isNotEmpty()) times.sortedBy { time -> time.lesson_no }
                    else Lessons.scheduleFor(teacherId).mapIndexed { index, time ->
                        LessonTime(index + 1, time.format(Lessons.timeFormatter), teacherId)
                    }
                )
            }
        }
    }

    fun loadTeacherLessonTimes(teacherId: String) {
        if (!_state.value.isAdmin) return
        viewModelScope.launch {
            try {
                loadAdminTeacherLessonTimes(teacherId)
            } catch (e: Exception) {
                handle(e)
            }
        }
    }


    /**
     * Išsaugo vertinimą. Jei nėra interneto, įrašas lieka telefone ir bus
     * išsiųstas vėliau (žr. `flushPending`).
     */
    fun saveRating(
        classId: String,
        lessonNo: Int,
        score: Int,
        comment: String,
        onSaved: () -> Unit
    ) {
        if (demoBlocked()) return
        if (classId.isBlank()) return notice("Pasirinkite klasę.", true)
        if (score !in 1..5) return notice("Pasirinkite balą nuo 1 iki 5.", true)

        val pending = PendingRating(
            classId = classId,
            className = _state.value.classes.firstOrNull { it.id == classId }?.name.orEmpty(),
            lessonNo = lessonNo,
            score = score,
            comment = comment.trim(),
            date = LocalDate.now().toString(),
            teacherId = _state.value.profile?.id ?: prefs.userId
        )

        viewModelScope.launch {
            _state.update { it.copy(busy = true, notice = null) }
            try {
                val sheets = sendRating(pending)
                val mine = runCatching { api.myRatings() }.getOrDefault(_state.value.myRatings)
                refreshTrends()
                _state.update {
                    it.copy(
                        busy = false,
                        myRatings = mine,
                        notice = ratingNotice(pending, sheets),
                        noticeIsError = false
                    )
                }
                onSaved()
            } catch (e: ApiException) {
                if (e.status != 0) {
                    handle(e)
                    return@launch
                }
                enqueue(pending)
                _state.update {
                    it.copy(
                        busy = false,
                        myRatings = listOf(pending.asRating()) + it.myRatings,
                        trends = Analytics.trendsByClass(listOf(pending.asRating()) + it.myRatings),
                        notice = "Nėra interneto. ${pending.lessonNo}-a pamoka išsaugota telefone: " +
                            "${pending.score}/5. Bus nusiųsta automatiškai, kai atsiras ryšys.",
                        noticeIsError = false
                    )
                }
                onSaved()
            } catch (e: Exception) {
                handle(e)
            }
        }
    }

    private suspend fun sendRating(item: PendingRating): SheetsAppendResult? {
        val rating = api.insertRating(
            teacherId = item.teacherId.ifBlank { prefs.userId },
            classId = item.classId,
            lessonNo = item.lessonNo,
            score = item.score,
            comment = item.comment,
            date = item.date
        )
        return rating.id?.let { id ->
            runCatching { api.appendRatingToGoogleSheets(id) }.getOrNull()
        }
    }

    private fun ratingNotice(item: PendingRating, sheets: SheetsAppendResult?): String = when {
        sheets?.exported == true -> "${item.lessonNo}-a pamoka įvertinta: ${item.score}/5 ir įrašyta į Google Sheets."
        sheets?.skipped == true -> "${item.lessonNo}-a pamoka įvertinta: ${item.score}/5. Eksportas išjungtas."
        sheets?.ok == true -> "${item.lessonNo}-a pamoka įvertinta: ${item.score}/5."
        else -> "${item.lessonNo}-a pamoka įvertinta: ${item.score}/5. Eksportas į Sheets " +
            "nepatvirtintas – administratorius turėtų patikrinti dokumento prieigą ir vėliau eksportuoti šį vertinimą."
    }

    private fun enqueue(item: PendingRating) {
        val list = PendingQueue.load(prefs.pendingRatings) + item
        prefs.pendingRatings = PendingQueue.encode(list)
        _state.update { it.copy(pendingCount = list.size) }
    }

    /** Bando išsiųsti telefone laukiančius vertinimus. Kviečiama paleidus ir atnaujinus. */
    private suspend fun flushPending() {
        val queued = PendingQueue.load(prefs.pendingRatings)
        if (queued.isEmpty()) {
            _state.update { it.copy(pendingCount = 0) }
            return
        }
        val left = ArrayList<PendingRating>()
        var sent = 0
        for ((index, item) in queued.withIndex()) {
            try {
                sendRating(item)
                sent++
                logDebug("Išsiųstas vertinimas ${item.className} ${item.date}")
            } catch (e: ApiException) {
                if (e.status == 0) {
                    // Ryšio vis dar nėra – paliekame viską, ką liko.
                    left.addAll(queued.drop(index))
                    break
                }
                if (e.status != 409) left.add(item)
                logDebug("Vertinimas neišsiųstas: ${e.message}")
            } catch (e: Exception) {
                left.add(item)
            }
        }
        prefs.pendingRatings = PendingQueue.encode(left)
        _state.update { it.copy(pendingCount = left.size) }
        if (sent > 0) {
            _state.update {
                it.copy(
                    notice = "Išsiųsta vertinimų iš telefono: $sent." +
                        if (left.isEmpty()) "" else " Liko: ${left.size}.",
                    noticeIsError = false
                )
            }
            val mine = runCatching { api.myRatings() }.getOrNull()
            if (mine != null) _state.update { it.copy(myRatings = mine) }
            refreshTrends()
        }
    }

    /**
     * Peržiūri klasių tendencijas. Administratoriui pirmiausia bandoma serverio
     * funkcija `class_trends`, o jei jos nėra – skaičiuojama telefone.
     */
    private suspend fun refreshTrends(preferServer: Boolean = false) {
        val current = _state.value
        val local = if (current.isAdmin && current.allRatings.isNotEmpty()) {
            current.allRatings
        } else {
            current.myRatings
        }
        val trends = if (preferServer && current.isAdmin) {
            runCatching { api.classTrends(Analytics.TREND_WEEKS) }
                .getOrNull()
                ?.takeIf { it.isNotEmpty() }
                ?.let { Analytics.trendsFromRows(it, Analytics.TREND_WEEKS) }
                ?: Analytics.trendsByClass(local)
        } else {
            Analytics.trendsByClass(local)
        }
        _state.update { it.copy(trends = trends) }
    }

    /** Baigia supažindinimą; daugiau jo neberodome. */
    fun finishOnboarding() {
        prefs.onboardingDone = true
        _state.update { it.copy(onboarding = false) }
    }

    fun showOnboarding() {
        _state.update { it.copy(onboarding = true) }
    }

    /** Paruošia vertinimų CSV už pasirinktą laikotarpį ir atverčia dalijimosi langą. */
    fun exportCsv(fromText: String, toText: String) {
        if (!_state.value.isAdmin) return notice("CSV eksportas skirtas administratoriui.", true)
        if (demoBlocked()) return
        val from = runCatching { LocalDate.parse(fromText.trim()) }.getOrNull()
        val to = runCatching { LocalDate.parse(toText.trim()) }.getOrNull()
        if (from == null || to == null) return notice("Įrašykite datas formatu 2026-12-10.", true)
        if (to.isBefore(from)) return notice("Pabaigos data turi būti vėlesnė už pradžios.", true)
        val app = getApplication<Application>()
        viewModelScope.launch {
            _state.update { it.copy(busy = true, notice = null) }
            try {
                val ratings = _state.value.allRatings
                val csv = Analytics.csv(ratings, from, to)
                val dir = File(app.cacheDir, "exports").apply { mkdirs() }
                val file = File(dir, Analytics.csvFileName(from, to))
                withContext(Dispatchers.IO) {
                    // BOM padeda „Excel“ atpažinti UTF-8.
                    file.writeText("\uFEFF" + csv, Charsets.UTF_8)
                }
                shareFile(app, file, "text/csv", "penki – vertinimai")
                val count = Analytics.inRange(ratings, from, to).size
                _state.update {
                    it.copy(
                        busy = false,
                        notice = "CSV paruoštas: $count įrašų.",
                        noticeIsError = false
                    )
                }
            } catch (e: Exception) {
                handle(e)
            }
        }
    }

    private fun shareFile(app: Application, file: File, mime: String, subject: String) {
        val uri = FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        app.startActivity(
            Intent.createChooser(intent, "Siųsti failą").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    // ------------------------------------------------------------ adminas

    fun openAdmin() {
        _state.update { it.copy(screen = Screen.Admin, notice = null) }
        refreshAdmin()
    }

    fun openSettings() {
        _state.update { it.copy(screen = Screen.Settings, notice = null) }
    }

    // ------------------------------------------------------------ demo režimas

    /**
     * Įjungia arba išjungia demo režimą. Įjungtas režimas rodo pavyzdinius
     * mokytojus, klases ir vertinimus, o bet kokie pakeitimai yra užblokuoti.
     */
    fun setDemoMode(enabled: Boolean) {
        if (!_state.value.isAdmin) return notice("Demo režimas skirtas tik administratoriui.", true)
        if (!enabled) {
            _state.update {
                it.copy(
                    demoMode = false,
                    notice = "Demo režimas išjungtas. Įkeliami tikri duomenys…",
                    noticeIsError = false
                )
            }
            refresh()
            return
        }
        applyDemo("Demo režimas įjungtas. Rodomi pavyzdiniai duomenys – jie nesaugomi serveryje.")
    }

    private fun applyDemo(noticeText: String? = null) {
        val demo = DemoData.snapshot()
        _state.update {
            it.copy(
                demoMode = true,
                loading = false,
                busy = false,
                classes = demo.classes,
                teachers = demo.teachers,
                invites = demo.invites,
                assignments = demo.assignments,
                lessonTimes = demo.lessonTimes,
                allRatings = demo.ratings,
                myRatings = demo.ratings,
                feedback = demo.feedback,
                trends = Analytics.trendsByClass(demo.ratings),
                myTimetable = demo.timetable,
                notice = noticeText ?: it.notice,
                noticeIsError = false
            )
        }
    }

    /** Grąžina true, jei demo režimas įjungtas ir veiksmo atlikti negalima. */
    private fun demoBlocked(): Boolean {
        if (!_state.value.demoMode) return false
        notice("Demo režimas įjungtas – duomenys nekeičiami. Išjunkite jį, kad galėtumėte redaguoti.", true)
        return true
    }

    fun showRegister() {
        _state.update { it.copy(screen = Screen.Register, notice = null) }
    }

    fun showLogin() {
        _state.update { it.copy(screen = Screen.Login, notice = null) }
    }

    fun goHome() {
        _state.update { it.copy(screen = Screen.Home, notice = null) }
    }

    fun refreshAdmin() {
        if (!_state.value.isAdmin) return
        if (_state.value.demoMode) return applyDemo("Demo duomenys atkurti.")
        viewModelScope.launch {
            try {
                loadAdminData()
            } catch (e: Exception) {
                handle(e)
            }
        }
    }

    private suspend fun loadAdminData() {
        val teachers = api.profiles()
        val invites = api.invites()
        val ratings = api.allRatings()
        val assignments = api.allTeacherClasses()
        val feedback = runCatching { api.feedback() }.getOrDefault(emptyList())
        val sheetsConfig = runCatching { api.googleSheetsConfig().firstOrNull() }.getOrNull()
        val ttTeachers = runCatching { api.timetableOverview() }.getOrDefault(_state.value.ttTeachers)
        val ttConfig = runCatching { api.timetableConfig() }.getOrNull() ?: _state.value.ttConfig
        _state.update {
            it.copy(
                teachers = teachers,
                invites = invites,
                allRatings = ratings,
                sheetsConfig = sheetsConfig,
                assignments = assignments,
                feedback = feedback,
                ttTeachers = ttTeachers,
                ttConfig = ttConfig
            )
        }
        refreshTrends(preferServer = true)
    }

    private suspend fun loadAdminTeacherLessonTimes(teacherId: String) {
        val times = api.lessonTimes(teacherId)
        if (times.isNotEmpty()) {
            Lessons.setSchedule(prefs, teacherId, times.map { it.lesson_no to it.ends_at })
        }
        _state.update {
            it.copy(
                lessonTimes = if (times.isNotEmpty()) times.sortedBy { time -> time.lesson_no }
                else Lessons.scheduleFor(teacherId).mapIndexed { index, time ->
                    LessonTime(index + 1, time.format(Lessons.timeFormatter), teacherId)
                }
            )
        }
    }

    fun sendFeedback(message: String) {
        if (message.isBlank()) return notice("Įrašykite atsiliepimą.", true)
        if (message.length > 1000) return notice("Atsiliepimas per ilgas (maks. 1000 simbolių).", true)
        viewModelScope.launch {
            _state.update { it.copy(busy = true, notice = null) }
            try {
                api.sendFeedback(message)
                _state.update {
                    it.copy(
                        busy = false,
                        notice = "Atsiliepimas išsiųstas. Ačiū!",
                        noticeIsError = false
                    )
                }
            } catch (e: Exception) {
                handle(e)
            }
        }
    }

    fun markFeedbackRead(id: String) {
        if (!_state.value.isAdmin) return
        viewModelScope.launch {
            try {
                api.markFeedbackRead(id)
                val feedback = runCatching { api.feedback() }.getOrDefault(_state.value.feedback)
                _state.update { it.copy(feedback = feedback) }
            } catch (e: Exception) {
                handle(e)
            }
        }
    }

    fun deleteFeedback(id: String) {
        if (!_state.value.isAdmin) return
        viewModelScope.launch {
            try {
                api.deleteFeedback(id)
                val feedback = runCatching { api.feedback() }.getOrDefault(_state.value.feedback.filter { it.id != id })
                _state.update { it.copy(feedback = feedback) }
            } catch (e: Exception) {
                handle(e)
            }
        }
    }

    fun setTeacherActive(id: String, active: Boolean) {
        if (demoBlocked()) return
        viewModelScope.launch {
            try {
                api.setActive(id, active)
                loadAdminData()
            } catch (e: Exception) {
                handle(e)
            }
        }
    }

    /** Nepatvirtintą vartotoją paverčia aktyviu mokytoju. */
    fun approveTeacher(id: String) {
        if (demoBlocked()) return
        viewModelScope.launch {
            try {
                api.setRole(id, "teacher")
                api.setActive(id, true)
                loadAdminData()
                _state.update { it.copy(notice = "Mokytojas patvirtintas.", noticeIsError = false) }
            } catch (e: Exception) {
                handle(e)
            }
        }
    }

    fun setAdminRole(id: String, admin: Boolean) {
        if (demoBlocked()) return
        viewModelScope.launch {
            try {
                api.setRole(id, if (admin) "admin" else "teacher")
                loadAdminData()
            } catch (e: Exception) {
                handle(e)
            }
        }
    }

    fun createInvite(email: String, onCreated: (String) -> Unit) {
        if (demoBlocked()) return
        if (!Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) {
            return notice("Įrašykite tinkamą mokytojo el. paštą.", true)
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, notice = null) }
            try {
                val code = newCode()
                api.createInvite(email.trim().lowercase(), code)
                loadAdminData()
                _state.update {
                    it.copy(
                        busy = false,
                        notice = "Kvietimas sukurtas. Nusiųskite kodą mokytojui.",
                        noticeIsError = false
                    )
                }
                onCreated(code)
            } catch (e: Exception) {
                handle(e)
            }
        }
    }

    fun deleteInvite(id: String) {
        if (demoBlocked()) return
        viewModelScope.launch {
            try {
                api.deleteInvite(id)
                loadAdminData()
            } catch (e: Exception) {
                handle(e)
            }
        }
    }

    /** Prideda klasę; laukelis valomas tik sėkmingai įrašius ( ClassesTab ). */
    fun addClass(name: String, onAdded: () -> Unit) {
        if (demoBlocked()) return
        if (name.isBlank()) return notice("Įrašykite klasės pavadinimą.", true)
        viewModelScope.launch {
            try {
                api.addClass(name)
                val classes = api.classes()
                _state.update { it.copy(classes = classes, notice = "Klasė pridėta.", noticeIsError = false) }
                onAdded()
            } catch (e: Exception) {
                handle(e)
            }
        }
    }

    fun deleteClass(id: String) {
        if (demoBlocked()) return
        viewModelScope.launch {
            try {
                api.deleteClass(id)
                val classes = api.classes()
                _state.update { it.copy(classes = classes) }
                if (_state.value.isAdmin) loadAdminData()
            } catch (e: Exception) {
                handle(e)
            }
        }
    }

    // ------------------------------------------------------------ mokytojo klasės

    fun toggleTeacherClass(teacherId: String, classId: String, assigned: Boolean) {
        if (demoBlocked()) return
        viewModelScope.launch {
            try {
                if (assigned) api.assignClass(teacherId, classId) else api.unassignClass(teacherId, classId)
                val assignments = api.allTeacherClasses()
                _state.update { it.copy(assignments = assignments) }
            } catch (e: Exception) {
                handle(e)
            }
        }
    }

    // ------------------------------------------------------------ pamokų laikai

    fun saveLessonTime(teacherId: String, lessonNo: Int, text: String) {
        if (!_state.value.isAdmin) return notice("Šį veiksmą gali atlikti tik administratorius.", true)
        if (demoBlocked()) return
        if (teacherId.isBlank() || lessonNo !in 1..Lessons.MAX_LESSONS) {
            return notice("Pasirinkite mokytoją ir galiojantį pamokos numerį.", true)
        }
        val time = Lessons.parseOne(text)
            ?: return notice("Laikas turi būti HH:mm formatu (pvz. 09:40).", true)
        val formatted = time.format(Lessons.timeFormatter)
        viewModelScope.launch {
            _state.update { it.copy(busy = true, notice = null) }
            try {
                api.saveLessonTime(teacherId, lessonNo, formatted)
                loadLessonTimes(teacherId)
                if (teacherId == _state.value.profile?.id) {
                    Notifications.scheduleUpcoming(getApplication())
                }
                logDebug("$teacherId: $lessonNo-a pamoka baigiasi $formatted")
                _state.update {
                    it.copy(
                        busy = false,
                        notice = "Mokytojo pamokos laikas pakeistas į $formatted.",
                        noticeIsError = false
                    )
                }
            } catch (e: Exception) {
                handle(e)
            }
        }
    }

    fun addLesson(teacherId: String) {
        if (!_state.value.isAdmin) return
        if (demoBlocked()) return
        val schedule = _state.value.lessonTimes
            .filter { it.teacher_id == teacherId }
            .sortedBy { it.lesson_no }
            .mapNotNull { Lessons.parseOne(it.ends_at) }
            .ifEmpty { Lessons.scheduleFor(teacherId) }
        if (schedule.size >= Lessons.MAX_LESSONS) {
            return notice("Daugiausia ${Lessons.MAX_LESSONS} pamokų.", true)
        }
        val last = schedule.lastOrNull() ?: LocalTime.of(8, 45)
        saveLessonTime(teacherId, schedule.size + 1, last.plusMinutes(55).format(Lessons.timeFormatter))
    }

    fun removeLesson(teacherId: String, lessonNo: Int) {
        if (!_state.value.isAdmin) return
        if (demoBlocked()) return
        if (teacherId.isBlank()) return
        val teacherLessons = _state.value.lessonTimes.filter { it.teacher_id == teacherId }
        val lessonCount = teacherLessons.maxOfOrNull { it.lesson_no } ?: Lessons.scheduleFor(teacherId).size
        if (lessonCount <= 1) return notice("Turi likti bent viena pamoka.", true)
        if (lessonNo != lessonCount) return notice("Šalinti galima tik paskutinę pamoką.", true)
        viewModelScope.launch {
            try {
                api.deleteLessonTime(teacherId, lessonNo)
                loadLessonTimes(teacherId)
                if (teacherId == _state.value.profile?.id) Notifications.scheduleUpcoming(getApplication())
                logDebug("$teacherId: $lessonNo-a pamoka pašalinta")
                _state.update { it.copy(notice = "Mokytojo pamoka pašalinta.", noticeIsError = false) }
            } catch (e: Exception) {
                handle(e)
            }
        }
    }

    fun resetLessonTimes(teacherId: String) {
        if (!_state.value.isAdmin || teacherId.isBlank()) return
        if (demoBlocked()) return
        viewModelScope.launch {
            _state.update { it.copy(busy = true, notice = null) }
            try {
                api.lessonTimes(teacherId).forEach { api.deleteLessonTime(teacherId, it.lesson_no) }
                Lessons.defaults.forEachIndexed { index, time ->
                    api.saveLessonTime(teacherId, index + 1, time.format(Lessons.timeFormatter))
                }
                loadLessonTimes(teacherId)
                if (teacherId == _state.value.profile?.id) Notifications.scheduleUpcoming(getApplication())
                logDebug("$teacherId: pamokų laikai atstatyti")
                _state.update {
                    it.copy(
                        busy = false,
                        notice = "Šio mokytojo pamokų laikai atstatyti į numatytuosius.",
                        noticeIsError = false
                    )
                }
            } catch (e: Exception) {
                handle(e)
            }
        }
    }

    fun saveSheetsConfig(enabled: Boolean, spreadsheetId: String, sheetName: String, sheetPerTeacher: Boolean) {
        if (!_state.value.isAdmin) return notice("Šį veiksmą gali atlikti tik administratorius.", true)
        if (demoBlocked()) return
        val documentId = spreadsheetId.trim().let { value ->
            Regex("/spreadsheets/d/([^/?#]+)").find(value)?.groupValues?.getOrNull(1) ?: value
        }
        if (enabled && documentId.isBlank()) return notice("Įrašykite Google dokumento ID.", true)
        if (enabled && !Regex("^[a-zA-Z0-9_-]{10,}$").matches(documentId)) {
            return notice("Netinkamas Google Sheets dokumento ID arba URL.", true)
        }
        if (sheetName.isBlank()) return notice("Įrašykite lapo pavadinimą.", true)
        viewModelScope.launch {
            _state.update { it.copy(busy = true, notice = null) }
            try {
                api.saveGoogleSheetsConfig(enabled, documentId, sheetName, sheetPerTeacher)
                val config = api.googleSheetsConfig().firstOrNull()
                _state.update {
                    it.copy(
                        busy = false,
                        sheetsConfig = config,
                        notice = "Google Sheets nustatymai išsaugoti.",
                        noticeIsError = false
                    )
                }
            } catch (e: Exception) {
                handle(e)
            }
        }
    }

    // ------------------------------------------------------------ tvarkaraštis

    /**
     * Atsisiunčia paskelbtą Google Sheets tvarkaraštį ir juo pakeičia mokytojus,
     * pamokas bei klases serveryje. Paskyrų priskyrimai išlieka pagal mokytojo vardą.
     */
    fun refetchTimetable(url: String) {
        if (!_state.value.isAdmin) return notice("Šį veiksmą gali atlikti tik administratorius.", true)
        if (demoBlocked()) return
        val target = TimetableParser.normalizeUrl(url)
        viewModelScope.launch {
            _state.update { it.copy(busy = true, notice = null) }
            try {
                val csv = TimetableParser.download(target)
                val parsed = TimetableParser.parse(csv)
                val result = api.syncTimetable(target, parsed.teachers, parsed.lessons)
                val teachers = runCatching { api.timetableOverview() }.getOrDefault(_state.value.ttTeachers)
                val config = runCatching { api.timetableConfig() }.getOrNull()
                val classes = runCatching { api.classes() }.getOrDefault(_state.value.classes)
                val mine = runCatching { api.myTimetable() }.getOrDefault(_state.value.myTimetable)
                logDebug("Tvarkaraštis: ${result.teachers} mokytojų, ${result.lessons} pamokų")
                _state.update {
                    it.copy(
                        busy = false,
                        ttTeachers = teachers,
                        ttConfig = config,
                        classes = classes,
                        myTimetable = mine,
                        notice = "Tvarkaraštis atsiųstas: ${result.teachers} mokytojų, " +
                            "${result.lessons} pamokų, ${result.classes} klasių.",
                        noticeIsError = false
                    )
                }
            } catch (e: Exception) {
                handle(e)
            }
        }
    }

    /** Priskiria tvarkaraščio mokytoją konkrečiai paskyrai (arba atšaukia priskyrimą). */
    fun assignTimetableAccount(teacherRowId: String, profileId: String?) {
        if (!_state.value.isAdmin) return
        if (demoBlocked()) return
        viewModelScope.launch {
            try {
                api.assignTimetableProfile(teacherRowId, profileId?.takeIf { it.isNotBlank() })
                val teachers = api.timetableOverview()
                _state.update { it.copy(ttTeachers = teachers) }
            } catch (e: Exception) {
                handle(e)
            }
        }
    }

    /** Susieja tvarkaraščio mokytojus su paskyromis pagal vardo ir pavardės sutapimą. */
    fun matchTimetableAccounts() {
        if (!_state.value.isAdmin) return
        if (demoBlocked()) return
        viewModelScope.launch {
            _state.update { it.copy(busy = true, notice = null) }
            try {
                val profiles = _state.value.teachers.filter { it.isTeacher }
                val teachers = _state.value.ttTeachers
                var matched = 0
                teachers.forEach { teacher ->
                    if (teacher.hasAccount) return@forEach
                    val profile = profiles.firstOrNull { samePerson(it.full_name, teacher.name) } ?: return@forEach
                    runCatching { api.assignTimetableProfile(teacher.id, profile.id) }
                        .onSuccess { if (it) matched++ }
                }
                val updated = runCatching { api.timetableOverview() }.getOrDefault(teachers)
                _state.update {
                    it.copy(
                        busy = false,
                        ttTeachers = updated,
                        notice = if (matched == 0) {
                            "Pagal vardą naujų atitikmenų nerasta – priskirkite paskyras rankiniu būdu."
                        } else {
                            "Pagal vardą priskirta paskyrų: $matched."
                        },
                        noticeIsError = matched == 0
                    )
                }
            } catch (e: Exception) {
                handle(e)
            }
        }
    }

    /** Priskiria mokytojams klases pagal jų tvarkaraštį. */
    fun applyTimetableClasses() {
        if (!_state.value.isAdmin) return
        if (demoBlocked()) return
        viewModelScope.launch {
            _state.update { it.copy(busy = true, notice = null) }
            try {
                val added = api.applyTimetableClasses()
                val assignments = api.allTeacherClasses()
                val classes = api.classes()
                _state.update {
                    it.copy(
                        busy = false,
                        assignments = assignments,
                        classes = classes,
                        notice = if (added == 0) "Visos klasės jau priskirtos." else "Priskirta klasių: $added.",
                        noticeIsError = false
                    )
                }
            } catch (e: Exception) {
                handle(e)
            }
        }
    }

    private fun samePerson(profileName: String, sheetName: String): Boolean {
        fun parts(value: String) = value.trim().lowercase()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .sorted()
        val left = parts(profileName)
        return left.isNotEmpty() && left == parts(sheetName)
    }

    // ------------------------------------------------------------ debug (adminui)

    fun debugCreateAccount(
        name: String,
        email: String,
        password: String,
        asAdmin: Boolean,
        ratingCount: Int
    ) {
        if (!_state.value.isAdmin) return notice("Debug meniu skirtas tik administratoriui.", true)
        if (demoBlocked()) return
        if (password.length < 6) return notice("Slaptažodis turi būti bent 6 simbolių.", true)
        val cleanEmail = email.trim().ifBlank { "test${System.currentTimeMillis() % 100000}@example.com" }
        if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            return notice("Įrašykite tinkamą el. paštą.", true)
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, notice = null) }
            try {
                val teacherId = api.createTestAccount(
                    name.ifBlank { "Testinis Mokytojas" },
                    cleanEmail,
                    password
                )
                api.setRole(teacherId, if (asAdmin) "admin" else "teacher")
                api.setActive(teacherId, true)
                val created = if (ratingCount > 0) seedRatings(teacherId, ratingCount) else 0
                logDebug("Sukurta paskyra $cleanEmail (${if (asAdmin) "admin" else "mokytojas"}), vertinimų: $created")
                loadAdminData()
                _state.update {
                    it.copy(
                        busy = false,
                        notice = "Sukurta: $cleanEmail / $password" +
                            if (created > 0) " (+$created vertinimų)" else "",
                        noticeIsError = false
                    )
                }
            } catch (e: Exception) {
                handle(e)
            }
        }
    }

    fun debugSeedRatings(teacherId: String, count: Int) {
        if (!_state.value.isAdmin) return notice("Debug meniu skirtas tik administratoriui.", true)
        if (demoBlocked()) return
        if (teacherId.isBlank()) return notice("Pasirinkite mokytoją.", true)
        if (count !in 1..200) return notice("Įrašykite skaičių nuo 1 iki 200.", true)
        viewModelScope.launch {
            _state.update { it.copy(busy = true, notice = null) }
            try {
                val created = seedRatings(teacherId, count)
                logDebug("Sugeneruota $created vertinimų")
                loadAdminData()
                _state.update {
                    it.copy(busy = false, notice = "Sugeneruota $created vertinimų.", noticeIsError = false)
                }
            } catch (e: Exception) {
                handle(e)
            }
        }
    }

    private suspend fun seedRatings(teacherId: String, count: Int): Int {
        val classes = _state.value.classes
        if (classes.isEmpty()) throw ApiException("Nėra klasių – pirmiausia pridėkite klasių.")
        val lessonsCount = Lessons.count.coerceAtLeast(1)
        val comments = listOf(
            "Tyli klasė, geras darbas.",
            "Truputį triukšmo pamokos pabaigoje.",
            "Aktyviai dirbo, puiku.",
            "Vėlavo keli mokiniai.",
            ""
        )
        val today = LocalDate.now()
        var created = 0
        var attempts = 0
        while (created < count && attempts < count * 3) {
            attempts++
            val klass = classes.random()
            val date = today.minusDays((0..13).random().toLong())
            val lesson = (1..lessonsCount).random()
            val score = (1..5).random()
            runCatching {
                api.insertRating(
                    teacherId = teacherId,
                    classId = klass.id,
                    lessonNo = lesson,
                    score = score,
                    comment = comments.random(),
                    date = date.toString()
                )
            }.onSuccess { created++ }
        }
        return created
    }

    fun debugDeleteAllRatings() {
        if (!_state.value.isAdmin) return
        if (demoBlocked()) return
        viewModelScope.launch {
            _state.update { it.copy(busy = true, notice = null) }
            try {
                api.deleteAllRatings()
                loadAdminData()
                logDebug("Ištrinti visi vertinimai")
                _state.update { it.copy(busy = false, notice = "Visi vertinimai ištrinti.", noticeIsError = false) }
            } catch (e: Exception) {
                handle(e)
            }
        }
    }

    fun debugDeleteTeacherRatings(teacherId: String) {
        if (!_state.value.isAdmin) return
        if (demoBlocked()) return
        if (teacherId.isBlank()) return notice("Pasirinkite mokytoją.", true)
        viewModelScope.launch {
            _state.update { it.copy(busy = true, notice = null) }
            try {
                api.deleteRatingsOf(teacherId)
                loadAdminData()
                logDebug("Ištrinti pasirinkto mokytojo vertinimai")
                _state.update {
                    it.copy(busy = false, notice = "Mokytojo vertinimai ištrinti.", noticeIsError = false)
                }
            } catch (e: Exception) {
                handle(e)
            }
        }
    }

    fun debugDeleteInvites() {
        if (!_state.value.isAdmin) return
        if (demoBlocked()) return
        viewModelScope.launch {
            _state.update { it.copy(busy = true, notice = null) }
            try {
                api.deleteAllInvites()
                loadAdminData()
                logDebug("Ištrinti visi kvietimai")
                _state.update { it.copy(busy = false, notice = "Visi kvietimai ištrinti.", noticeIsError = false) }
            } catch (e: Exception) {
                handle(e)
            }
        }
    }

    fun debugTestNotification(seconds: Int) {
        val app = getApplication<Application>()
        if (!Notifications.canPost(app)) {
            return notice("Pranešimų leidimas nesuteiktas – įjunkite jį telefone.", true)
        }
        viewModelScope.launch {
            if (seconds > 0) {
                notice("Bandomasis pranešimas po $seconds s…", false)
                delay(seconds * 1000L)
            }
            Notifications.ensureChannel(app)
            Notifications.show(app, Lessons.count.coerceAtLeast(1))
            logDebug("Bandomasis pranešimas parodytas")
        }
    }

    fun debugRescheduleNotifications() {
        Notifications.scheduleUpcoming(getApplication())
        logDebug("Priminimai perplanuoti")
        notice("Priminimai perplanuoti.", false)
    }

    fun debugCancelNotifications() {
        Notifications.cancelAll(getApplication())
        logDebug("Visi priminimai atšaukti")
        notice("Visi priminimai atšaukti.", false)
    }

    /** Diagnostikos eilutės debug skirtukui (jokių slaptų raktų). */
    fun diagnostics(): List<Pair<String, String>> {
        val current = _state.value
        val minutesLeft = (prefs.expiresAt - System.currentTimeMillis()) / 60000L
        val ends = Lessons.ends.joinToString(", ") { it.format(Lessons.timeFormatter) }
        return listOf(
            "Serveris" to prefs.baseUrl,
            "Vartotojas" to (current.profile?.email ?: prefs.email),
            "Vaidmuo" to (current.profile?.role ?: "–"),
            "Vartotojo ID" to prefs.userId.ifBlank { "–" },
            "Sesija galioja" to if (prefs.expiresAt == 0L) "nežinoma" else "$minutesLeft min.",
            "Pamokų laikai" to ends.ifBlank { "–" },
            "Mokytojų" to current.teachers.size.toString(),
            "Klasių" to current.classes.size.toString(),
            "Kvietimų" to current.invites.size.toString(),
            "Vertinimų" to current.allRatings.size.toString(),
            "Nesiųsti vertinimai" to current.pendingCount.toString(),
            "Pranešimų leidimas" to if (Notifications.canPost(getApplication())) "taip" else "ne",
            "Programos versija" to "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
            "Naujinimų patikra" to if (prefs.updateCheckedAt == 0L) "dar netikrinta" else
                java.time.Instant.ofEpochMilli(prefs.updateCheckedAt)
                    .atZone(java.time.ZoneId.systemDefault())
                    .format(DateTimeFormatter.ofPattern("MM-dd HH:mm")),
            "Debug kodas" to if (BuildConfig.DEBUG) "taip" else "ne"
        )
    }

    private fun logDebug(line: String) {
        val stamp = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"))
        _state.update { it.copy(debugLog = (listOf("$stamp $line") + it.debugLog).take(30)) }
    }

    // ------------------------------------------------------------ naujinimai

    /**
     * Patikrina repozitoriją dėl naujesnės versijos. Automatinė patikra tyli,
     * atliekama ne dažniau kaip kartą per valandą ir niekada nerodo klaidos.
     * `force` apeina valandos ribą ir rezultatą parodo pranešimu (admin debug).
     */
    private fun checkForUpdate(force: Boolean = false) {
        if (updateCheckRunning) return
        if (!force && _state.value.update != null) return
        val now = System.currentTimeMillis()
        if (!force && now - prefs.updateCheckedAt < UPDATE_CHECK_INTERVAL_MS) return
        updateCheckRunning = true
        viewModelScope.launch {
            try {
                val manifest = updater.check(BuildConfig.VERSION_NAME)
                prefs.updateCheckedAt = System.currentTimeMillis()
                if (manifest != null) {
                    updateManifest = manifest
                    _state.update {
                        it.copy(update = UpdateInfo(version = manifest.version, notes = manifest.notes))
                    }
                    if (force) notice("Yra naujesnė versija ${manifest.version}.", false)
                } else if (force) {
                    val error = updater.lastError
                    if (error == null) {
                        notice(
                            "Naujinimų nėra – naudojate naujausią versiją (${BuildConfig.VERSION_NAME}).",
                            false
                        )
                    } else {
                        notice("Nepavyko patikrinti naujinimų: $error", true)
                    }
                }
                logDebug("Naujinimų patikra: " + (manifest?.version ?: updater.lastError ?: "naujinimų nėra"))
            } finally {
                updateCheckRunning = false
            }
        }
    }

    /** Admin debug: priverstinė naujinimų patikra, apeinanti valandos ribą. */
    fun checkUpdateNow() {
        _state.update { it.copy(notice = "Tikrinama naujinimų…", noticeIsError = false) }
        checkForUpdate(force = true)
    }

    /** Atsisiunčia naujinį ir iš karto atidaro diegimo ekraną. */
    fun downloadUpdate() {
        val manifest = updateManifest ?: return
        val current = _state.value.update ?: return
        if (current.downloading) return
        if (current.file != null) {
            installUpdate(current.file)
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(update = it.update?.copy(downloading = true, progress = 0)) }
            try {
                val file = updater.download(getApplication(), manifest) { percent ->
                    _state.update { it.copy(update = it.update?.copy(progress = percent)) }
                }
                _state.update { it.copy(update = it.update?.copy(downloading = false, file = file)) }
                installUpdate(file)
            } catch (e: Exception) {
                _state.update { it.copy(update = it.update?.copy(downloading = false)) }
                handle(e)
            }
        }
    }

    /** Pašalina naujinio pranešimą (ir po jo paspaudimo, ir savaime po 10 s). */
    fun dismissUpdate() {
        updateManifest = null
        _state.update { it.copy(update = null) }
    }

    private fun installUpdate(file: File) {
        val app = getApplication<Application>()
        if (!updater.canInstall(app)) {
            updater.openInstallPermission(app)
            notice(
                "Leiskite šiai programai diegti programas ir bakstelėkite „Įdiegti“ dar kartą.",
                true
            )
            return
        }
        try {
            updater.install(app, file)
        } catch (e: Exception) {
            handle(e)
        }
    }

    // ------------------------------------------------------------ nustatymai

    fun updateName(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return notice("Vardas negali būti tuščias.", true)
        viewModelScope.launch {
            _state.update { it.copy(busy = true, notice = null) }
            try {
                api.updateMyName(clean)
                _state.update {
                    it.copy(
                        busy = false,
                        profile = it.profile?.copy(full_name = clean),
                        notice = "Vardas atnaujintas.",
                        noticeIsError = false
                    )
                }
            } catch (e: Exception) {
                handle(e)
            }
        }
    }

    fun setNotifications(enabled: Boolean) {
        prefs.notificationsEnabled = enabled
        if (enabled) {
            Notifications.scheduleUpcoming(getApplication())
        } else {
            Notifications.cancelAll(getApplication())
        }
        _state.update {
            it.copy(
                notice = if (enabled) "Priminimai įjungti." else "Priminimai išjungti.",
                noticeIsError = false
            )
        }
    }

    fun notificationsEnabled(): Boolean = prefs.notificationsEnabled

    fun dismissNotice() {
        _state.update { it.copy(notice = null) }
    }

    // ------------------------------------------------------------ pagalbinės

    private fun notice(text: String, isError: Boolean) {
        _state.update { it.copy(notice = text, noticeIsError = isError, busy = false) }
    }

    private fun handle(e: Exception) {
        val apiError = e as? ApiException
        val expired = apiError?.status == 401
        if (expired) prefs.clearSession()
        _state.update {
            it.copy(
                loading = false,
                busy = false,
                notice = apiError?.message ?: "Įvyko klaida. Bandykite dar kartą.",
                noticeIsError = true,
                screen = if (expired) Screen.Login else it.screen
            )
        }
    }

    private fun newCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return (1..6).map { alphabet[(0 until alphabet.length).random()] }.joinToString("")
    }
}
