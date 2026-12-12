package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.CefrLevel
import com.example.data.model.EnglishSkill
import com.example.data.model.Flashcard
import com.example.data.model.ResearchMethod
import com.example.data.model.ResearchStrand
import com.example.data.model.ResourceMediaType
import com.example.data.model.ResourceStatus
import com.example.data.model.SkillGoal
import com.example.data.model.StudyResource
import com.example.data.model.StudySession
import com.example.data.model.UserProfile
import com.example.data.repository.StudyRepository
import com.example.ui.components.ChartBucket
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class SkillProgressSummary(
    val skill: EnglishSkill,
    val loggedMinutes: Long,
    val weeklyTargetMinutes: Long,
    val sessionsCount: Long,
    val totalResources: Int,
    val inProgressResources: Int,
    val completedResources: Int
) {
    val minuteProgressRatio: Float
        get() = if (weeklyTargetMinutes <= 0L) 0f else (loggedMinutes.toFloat() / weeklyTargetMinutes.toFloat()).coerceIn(0f, 1f)
}

data class StrandBalanceItem(
    val strand: ResearchStrand,
    val minutes: Long,
    val actualPercent: Int
)

data class TimerState(
    val isVisible: Boolean = false,
    val isFluency432: Boolean = false,
    val isRunning: Boolean = false,
    val skill: EnglishSkill = EnglishSkill.SPEAKING,
    val strand: ResearchStrand = ResearchStrand.FLUENCY,
    val resourceId: String? = null,
    val resourceTitle: String = "",
    val elapsedSeconds: Int = 0,
    val fluencyPhaseIndex: Int = 0, // 0 -> 4 min, 1 -> 3 min, 2 -> 2 min
    val fluencyPhaseRemainingSeconds: Int = 240
)

class StudyViewModel(
    private val repository: StudyRepository,
    private val currentUserId: String,
    private val initialDisplayName: String
) : ViewModel() {

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _isMutating = MutableStateFlow(false)
    val isMutating: StateFlow<Boolean> = _isMutating.asStateFlow()

    private val _timerState = MutableStateFlow(TimerState())
    val timerState: StateFlow<TimerState> = _timerState.asStateFlow()

    private var timerJob: Job? = null

    init {
        viewModelScope.launch {
            val result = repository.ensureUserWorkspaceInitialized(currentUserId, initialDisplayName)
            result.onFailure { error ->
                _feedbackMessage.value = error.localizedMessage ?: "تعذّر تهيئة مساحة الدراسة"
            }
        }
    }

    private fun <T> Flow<T>.toUiStateFlow(tag: String, fallbackError: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "$tag stream error", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: fallbackError))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId)
            .toUiStateFlow("Profile", "تعذّر تحميل الملف الشخصي")

    val skillGoalsState: StateFlow<UiState<List<SkillGoal>>> =
        repository.observeSkillGoals(currentUserId)
            .toUiStateFlow("SkillGoals", "تعذّر تحميل أهداف المهارات")

    val resourcesState: StateFlow<UiState<List<StudyResource>>> =
        repository.observeResources(currentUserId)
            .toUiStateFlow("Resources", "تعذّر تحميل المصادر")

    val sessionsState: StateFlow<UiState<List<StudySession>>> =
        repository.observeStudySessions(currentUserId)
            .toUiStateFlow("Sessions", "تعذّر تحميل سجل الجلسات")

    val flashcardsState: StateFlow<UiState<List<Flashcard>>> =
        repository.observeFlashcards(currentUserId)
            .toUiStateFlow("Flashcards", "تعذّر تحميل بطاقات المراجعة")

    val skillSummaries: StateFlow<List<SkillProgressSummary>> =
        combine(skillGoalsState, resourcesState) { goalsUi, resourcesUi ->
            val goals = (goalsUi as? UiState.Success)?.data.orEmpty()
            val resources = (resourcesUi as? UiState.Success)?.data.orEmpty()

            EnglishSkill.entries.map { skill ->
                val goal = goals.firstOrNull {
                    EnglishSkill.fromRaw(it.skillType) == skill || it.id == skill.docId
                }
                val skillResources = resources.filter {
                    EnglishSkill.fromRaw(it.skillType) == skill
                }
                val completedFromResources = skillResources.count {
                    ResourceStatus.fromRaw(it.status) == ResourceStatus.COMPLETED
                }
                val inProgressCount = skillResources.count {
                    ResourceStatus.fromRaw(it.status) == ResourceStatus.IN_PROGRESS
                }
                SkillProgressSummary(
                    skill = skill,
                    loggedMinutes = goal?.loggedMinutes ?: 0L,
                    weeklyTargetMinutes = goal?.weeklyTargetMinutes ?: skill.defaultWeeklyMinutes,
                    sessionsCount = goal?.sessionsCount ?: 0L,
                    totalResources = skillResources.size,
                    inProgressResources = inProgressCount,
                    completedResources = maxOf(
                        completedFromResources,
                        (goal?.completedResourcesCount ?: 0L).toInt()
                    )
                )
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = EnglishSkill.entries.map {
                SkillProgressSummary(it, 0L, it.defaultWeeklyMinutes, 0L, 0, 0, 0)
            }
        )

    val strandBalance: StateFlow<List<StrandBalanceItem>> =
        sessionsState.map { state ->
            val sessions = (state as? UiState.Success)?.data.orEmpty()
            val totalMinutes = sessions.sumOf { it.durationMinutes }.coerceAtLeast(0L)
            ResearchStrand.entries.map { strand ->
                val mins = sessions
                    .filter { ResearchStrand.fromRaw(it.strandType) == strand }
                    .sumOf { it.durationMinutes }
                val pct = if (totalMinutes == 0L) 0 else ((mins * 100.0) / totalMinutes).toInt()
                StrandBalanceItem(strand = strand, minutes = mins, actualPercent = pct)
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = ResearchStrand.entries.map { StrandBalanceItem(it, 0L, 0) }
        )

    val todayMinutes: StateFlow<Long> =
        sessionsState.map { state ->
            val sessions = (state as? UiState.Success)?.data.orEmpty()
            val startOfTodayMs = startOfTodayEpochMs()
            sessions
                .filter { session ->
                    val ts = session.createdAt ?: Timestamp.now()
                    ts.toDate().time >= startOfTodayMs
                }
                .sumOf { it.durationMinutes }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = 0L
        )

    val weeklyChartBuckets: StateFlow<List<ChartBucket>> =
        sessionsState.map { state ->
            val sessions = (state as? UiState.Success)?.data.orEmpty()
            buildWeeklyBuckets(sessions)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = buildWeeklyBuckets(emptyList())
        )

    val monthlyChartBuckets: StateFlow<List<ChartBucket>> =
        sessionsState.map { state ->
            val sessions = (state as? UiState.Success)?.data.orEmpty()
            buildMonthlyBuckets(sessions)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = buildMonthlyBuckets(emptyList())
        )

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun showMessage(message: String) {
        _feedbackMessage.value = message
    }

    fun updateProfile(displayName: String, cefrLevel: CefrLevel, dailyGoalMinutes: Long) {
        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.updateProfile(currentUserId, displayName, cefrLevel, dailyGoalMinutes)
            _isMutating.value = false
            res.onSuccess { _feedbackMessage.value = "تم تحديث خطتك الشخصية" }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "تعذّر تحديث الخطة" }
        }
    }

    fun updateSkillWeeklyTarget(skill: EnglishSkill, weeklyTargetMinutes: Long) {
        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.updateSkillWeeklyTarget(currentUserId, skill, weeklyTargetMinutes)
            _isMutating.value = false
            res.onSuccess { _feedbackMessage.value = "تم تحديث هدف ${skill.arabicLabel}" }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "تعذّر تحديث الهدف" }
        }
    }

    fun addCustomResource(
        title: String,
        url: String,
        skill: EnglishSkill,
        method: ResearchMethod,
        cefrLevel: CefrLevel,
        notes: String,
        mediaType: ResourceMediaType = ResourceMediaType.WEB_LINK,
        localUri: String = "",
        totalUnits: Long = 0L
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.addCustomResource(
                userId = currentUserId,
                title = title,
                url = url,
                skill = skill,
                method = method,
                cefrLevel = cefrLevel,
                notes = notes,
                mediaType = mediaType,
                localUri = localUri,
                totalUnits = totalUnits
            )
            _isMutating.value = false
            res.onSuccess { _feedbackMessage.value = "تمت إضافة ${mediaType.arabicLabel} إلى ${skill.arabicLabel}" }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "تعذّر حفظ المصدر" }
        }
    }

    fun updateResourceProgress(
        resourceId: String,
        currentUnit: Long,
        totalUnits: Long? = null,
        showToast: Boolean = false
    ) {
        viewModelScope.launch {
            val res = repository.updateResourceProgress(currentUserId, resourceId, currentUnit, totalUnits)
            if (showToast) {
                res.onSuccess { _feedbackMessage.value = "تم حفظ تقدمك" }
            }
            res.onFailure { _feedbackMessage.value = it.localizedMessage ?: "تعذّر حفظ التقدم" }
        }
    }

    fun updateResourceStatus(resource: StudyResource, newStatus: ResourceStatus) {
        viewModelScope.launch {
            val res = repository.updateResourceStatus(currentUserId, resource, newStatus)
            res.onFailure { _feedbackMessage.value = it.localizedMessage ?: "تعذّر تحديث حالة المصدر" }
        }
    }

    fun deleteResource(resource: StudyResource) {
        viewModelScope.launch {
            val res = repository.deleteResource(currentUserId, resource)
            res.onSuccess { _feedbackMessage.value = "تم حذف المصدر" }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "تعذّر حذف المصدر" }
        }
    }

    fun logStudySession(
        skill: EnglishSkill,
        strand: ResearchStrand,
        durationMinutes: Long,
        resourceId: String? = null,
        resourceTitle: String = "",
        takeaway: String = ""
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.logStudySession(
                userId = currentUserId,
                skill = skill,
                strand = strand,
                durationMinutes = durationMinutes,
                resourceId = resourceId,
                resourceTitle = resourceTitle,
                takeaway = takeaway
            )
            _isMutating.value = false
            res.onSuccess {
                _feedbackMessage.value = "تم تسجيل $durationMinutes دقيقة في مهارة ${skill.arabicLabel}"
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "تعذّر تسجيل الجلسة"
            }
        }
    }

    fun addFlashcard(
        frontEnglish: String,
        backArabic: String,
        exampleSentence: String,
        skill: EnglishSkill
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.addFlashcard(currentUserId, frontEnglish, backArabic, exampleSentence, skill)
            _isMutating.value = false
            res.onSuccess { _feedbackMessage.value = "أُضيفت البطاقة لنظام التكرار المتباعد" }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "تعذّر إضافة البطاقة" }
        }
    }

    fun reviewFlashcard(card: Flashcard, quality: Int) {
        viewModelScope.launch {
            val res = repository.reviewFlashcard(currentUserId, card, quality)
            res.onFailure { _feedbackMessage.value = it.localizedMessage ?: "تعذّر حفظ المراجعة" }
        }
    }

    fun deleteFlashcard(cardId: String) {
        viewModelScope.launch {
            val res = repository.deleteFlashcard(currentUserId, cardId)
            res.onSuccess { _feedbackMessage.value = "تم حذف البطاقة" }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "تعذّر حذف البطاقة" }
        }
    }

    // Focus Study Timer & Nation's 4/3/2 Speaking Fluency Drill
    fun openFocusTimer(
        skill: EnglishSkill,
        strand: ResearchStrand,
        fluency432: Boolean = false,
        resourceId: String? = null,
        resourceTitle: String = ""
    ) {
        timerJob?.cancel()
        _timerState.value = TimerState(
            isVisible = true,
            isFluency432 = fluency432,
            isRunning = false,
            skill = if (fluency432) EnglishSkill.SPEAKING else skill,
            strand = if (fluency432) ResearchStrand.FLUENCY else strand,
            resourceId = resourceId,
            resourceTitle = if (fluency432 && resourceTitle.isBlank()) "تمرين الطلاقة 4/3/2 (Paul Nation)" else resourceTitle,
            elapsedSeconds = 0,
            fluencyPhaseIndex = 0,
            fluencyPhaseRemainingSeconds = 240
        )
    }

    fun toggleTimerRunning() {
        val current = _timerState.value
        if (current.isRunning) {
            timerJob?.cancel()
            _timerState.update { it.copy(isRunning = false) }
        } else {
            _timerState.update { it.copy(isRunning = true) }
            timerJob?.cancel()
            timerJob = viewModelScope.launch {
                while (true) {
                    delay(1000L)
                    _timerState.update { state ->
                        if (!state.isFluency432) {
                            state.copy(elapsedSeconds = state.elapsedSeconds + 1)
                        } else {
                            val nextRemaining = state.fluencyPhaseRemainingSeconds - 1
                            if (nextRemaining > 0) {
                                state.copy(
                                    elapsedSeconds = state.elapsedSeconds + 1,
                                    fluencyPhaseRemainingSeconds = nextRemaining
                                )
                            } else {
                                when (state.fluencyPhaseIndex) {
                                    0 -> state.copy(
                                        elapsedSeconds = state.elapsedSeconds + 1,
                                        fluencyPhaseIndex = 1,
                                        fluencyPhaseRemainingSeconds = 180
                                    )
                                    1 -> state.copy(
                                        elapsedSeconds = state.elapsedSeconds + 1,
                                        fluencyPhaseIndex = 2,
                                        fluencyPhaseRemainingSeconds = 120
                                    )
                                    else -> {
                                        timerJob?.cancel()
                                        state.copy(
                                            isRunning = false,
                                            elapsedSeconds = state.elapsedSeconds + 1,
                                            fluencyPhaseRemainingSeconds = 0
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    fun advanceFluencyPhase() {
        _timerState.update { state ->
            when (state.fluencyPhaseIndex) {
                0 -> state.copy(fluencyPhaseIndex = 1, fluencyPhaseRemainingSeconds = 180)
                1 -> state.copy(fluencyPhaseIndex = 2, fluencyPhaseRemainingSeconds = 120)
                else -> state
            }
        }
    }

    fun finishAndSaveTimer(takeaway: String) {
        val state = _timerState.value
        timerJob?.cancel()
        val minutes = maxOf(1L, (state.elapsedSeconds + 30) / 60L)
        _timerState.value = TimerState(isVisible = false)
        logStudySession(
            skill = state.skill,
            strand = state.strand,
            durationMinutes = minutes,
            resourceId = state.resourceId,
            resourceTitle = state.resourceTitle,
            takeaway = takeaway
        )
    }

    fun dismissTimer() {
        timerJob?.cancel()
        _timerState.value = TimerState(isVisible = false)
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
    }

    private fun startOfTodayEpochMs(): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    private fun buildWeeklyBuckets(sessions: List<StudySession>): List<ChartBucket> {
        val dayFmt = SimpleDateFormat("dd/MM", Locale.US)
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val dayNames = mapOf(
            Calendar.SATURDAY to "السبت",
            Calendar.SUNDAY to "الأحد",
            Calendar.MONDAY to "الإثنين",
            Calendar.TUESDAY to "الثلاثاء",
            Calendar.WEDNESDAY to "الأربعاء",
            Calendar.THURSDAY to "الخميس",
            Calendar.FRIDAY to "الجمعة"
        )

        val dayStarts = (6 downTo 0).map { offset ->
            val dayCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -offset) }
            val startMs = dayCal.timeInMillis
            val endMs = startMs + 86_400_000L
            val label = if (offset == 0) "اليوم" else (dayNames[dayCal.get(Calendar.DAY_OF_WEEK)] ?: "")
            val sub = dayFmt.format(dayCal.time)
            Triple(startMs, endMs, label to sub)
        }

        return dayStarts.map { (startMs, endMs, labels) ->
            aggregateSessionsIntoBucket(
                label = labels.first,
                subtitle = labels.second,
                sessions = sessions.filter { s ->
                    val t = (s.createdAt ?: Timestamp.now()).toDate().time
                    t in startMs until endMs
                }
            )
        }
    }

    private fun buildMonthlyBuckets(sessions: List<StudySession>): List<ChartBucket> {
        val dayFmt = SimpleDateFormat("dd/MM", Locale.US)
        val todayCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val todayEndMs = todayCal.timeInMillis + 86_400_000L

        return (3 downTo 0).map { weekOffset ->
            val endMs = todayEndMs - weekOffset * 7L * 86_400_000L
            val startMs = endMs - 7L * 86_400_000L
            val startCal = Calendar.getInstance().apply { timeInMillis = startMs }
            val endCal = Calendar.getInstance().apply { timeInMillis = endMs - 86_400_000L }
            val label = when (weekOffset) {
                0 -> "هذا الأسبوع"
                1 -> "الأسبوع 3"
                2 -> "الأسبوع 2"
                else -> "الأسبوع 1"
            }
            val sub = "${dayFmt.format(startCal.time)} - ${dayFmt.format(endCal.time)}"
            aggregateSessionsIntoBucket(
                label = label,
                subtitle = sub,
                sessions = sessions.filter { s ->
                    val t = (s.createdAt ?: Timestamp.now()).toDate().time
                    t in startMs until endMs
                }
            )
        }
    }

    private fun aggregateSessionsIntoBucket(
        label: String,
        subtitle: String,
        sessions: List<StudySession>
    ): ChartBucket {
        var reading = 0L
        var listening = 0L
        var speaking = 0L
        var writing = 0L
        sessions.forEach { s ->
            when (EnglishSkill.fromRaw(s.skillType)) {
                EnglishSkill.READING -> reading += s.durationMinutes
                EnglishSkill.LISTENING -> listening += s.durationMinutes
                EnglishSkill.SPEAKING -> speaking += s.durationMinutes
                EnglishSkill.WRITING -> writing += s.durationMinutes
            }
        }
        return ChartBucket(
            label = label,
            subtitle = subtitle,
            readingMinutes = reading,
            listeningMinutes = listening,
            speakingMinutes = speaking,
            writingMinutes = writing
        )
    }

    private companion object {
        const val TAG = "StudyVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
