package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.StudyRepository
import com.example.data.local.AppDatabase
import com.example.data.local.PreferencesRepository
import com.example.data.local.QuestionAssetLoader
import com.example.data.model.AnalyticsOverview
import com.example.data.model.AnswerRecord
import com.example.data.model.AppPreferences
import com.example.data.model.AppTab
import com.example.data.model.AreaFilter
import com.example.data.model.EXAM_SCOPE_ALL
import com.example.data.model.ExamMetadata
import com.example.data.model.NotebookFilter
import com.example.data.model.Question
import com.example.data.model.SrsRating
import com.example.data.model.StatusFilter
import com.example.data.model.StudyMode
import com.example.domain.EssayProposalSpec
import com.example.domain.LoadedExam
import com.example.domain.ScoringEngine
import com.example.domain.SrsEngine
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class NotebookItem(
    val question: Question,
    val record: AnswerRecord,
    val isDueToday: Boolean
)

data class MentorUiState(
    val isLoading: Boolean = true,
    val allExams: List<LoadedExam> = emptyList(),
    val questions: List<Question> = emptyList(),
    val records: Map<String, AnswerRecord> = emptyMap(),
    val preferences: AppPreferences = AppPreferences(),
    val activeTab: AppTab = AppTab.PRACTICE,
    val areaFilter: AreaFilter = AreaFilter.ALL,
    val statusFilter: StatusFilter = StatusFilter.ALL,
    val hideAnnulled: Boolean = false,
    val topicFilter: String = "ALL",
    val formatFilter: String = "ALL",
    val notebookFilter: NotebookFilter = NotebookFilter.DUE,
    val hintVisibleForKey: String? = null,
    val examTimerRunning: Boolean = false,
    val showAnswerSheetModal: Boolean = false,
    val showBackupModal: Boolean = false,
    val showResetDialog: Boolean = false,
    val showSubmitExamDialog: Boolean = false,
    val liveQuestionSecOverride: Pair<String, Int>? = null
) {
    val activeScope: String get() = preferences.activeExamScope

    val activeExamMeta: ExamMetadata?
        get() = allExams.firstOrNull { it.metadata.examId == activeScope }?.metadata

    val scopeShortLabel: String
        get() = activeExamMeta?.shortLabel ?: "Todas"

    val scopeDisplayTitle: String
        get() = activeExamMeta?.displayTitle ?: "Todas as Provas"

    val scopeSubtitle: String
        get() = activeExamMeta?.subtitle ?: run {
            val years = allExams.map { it.metadata.year }.sortedDescending().joinToString(" + ")
            if (years.isBlank()) "Todas as Provas · ANS" else "Todas as Provas ($years) · ANS"
        }

    val scopeAnswerKeyNotice: String
        get() = activeExamMeta?.answerKeyNotice ?: allExams.joinToString(" | ") {
            "${it.metadata.shortLabel}: ${it.metadata.answerKeyNotice}"
        }

    val scopeMapSubtitle: String
        get() = activeExamMeta?.let { meta ->
            "Q01–Q30 Gramática (Peso 2) · Q31–Q60 ANS (Peso 3) · ${meta.mapAnnulledNotice}"
        } ?: "${questions.size} questões agrupadas por edição · GIT (Peso 2) + ANS (Peso 3)"

    val availableEssayProposals: List<EssayProposalSpec> by lazy {
        val targetExams = activeExamMeta?.let { meta ->
            allExams.filter { it.metadata.examId == meta.examId }
        } ?: allExams
        targetExams.mapNotNull { it.essayProposal }
    }

    val allTopics: List<String> by lazy {
        questions.map { it.topic }.distinct().sorted()
    }

    val allFormats: List<String> by lazy {
        questions.map { it.format }.distinct().sorted()
    }

    val filteredQuestions: List<Question> by lazy {
        questions.filter { q ->
            if (hideAnnulled && q.isAnnulled) return@filter false
            val rec = records[q.globalKey]
            val areaOk = when (areaFilter) {
                AreaFilter.ALL -> true
                AreaFilter.GIT -> q.area == "GIT"
                AreaFilter.CE -> q.area == "CE"
            }
            val statusOk = when (statusFilter) {
                StatusFilter.ALL -> true
                StatusFilter.UNANSWERED -> {
                    if (preferences.mode == StudyMode.EXAM && !preferences.examSubmitted) {
                        rec?.selected == null
                    } else {
                        rec == null || !rec.checked
                    }
                }
                StatusFilter.WRONG -> rec != null && rec.isWrongFor(q)
                StatusFilter.CORRECT -> !q.isAnnulled && rec != null && rec.checked && rec.isCorrectFor(q)
                StatusFilter.FLAGGED -> rec?.flagged == true
            }
            val topicOk = topicFilter == "ALL" || q.topic == topicFilter
            val formatOk = formatFilter == "ALL" || q.format == formatFilter
            areaOk && statusOk && topicOk && formatOk
        }
    }

    val currentQuestion: Question? by lazy {
        filteredQuestions.firstOrNull { it.globalKey == preferences.currentQuestionKey }
            ?: filteredQuestions.firstOrNull()
    }

    val currentRecord: AnswerRecord by lazy {
        val q = currentQuestion
        val key = q?.globalKey ?: preferences.currentQuestionKey
        val base = records[key] ?: AnswerRecord(
            questionId = q?.id ?: 1,
            examId = q?.examId ?: (activeExamMeta?.examId ?: allExams.firstOrNull()?.metadata?.examId.orEmpty())
        )
        val live = liveQuestionSecOverride
        if (live != null && live.first == key && live.second > base.timeSpentSec) {
            base.copy(timeSpentSec = live.second)
        } else {
            base
        }
    }

    val answeredCount: Int by lazy {
        questions.count { q ->
            val r = records[q.globalKey]
            if (preferences.mode == StudyMode.EXAM && !preferences.examSubmitted) {
                r?.selected != null
            } else {
                r?.checked == true || (preferences.mode == StudyMode.EXAM && preferences.examSubmitted && r?.selected != null)
            }
        }
    }

    val notebookItemsAll: List<NotebookItem> by lazy {
        val today = SrsEngine.todayEpochDay()
        questions.mapNotNull { q ->
            val r = records[q.globalKey] ?: return@mapNotNull null
            val include = r.isWrongFor(q) || r.flagged
            if (!include) null else NotebookItem(
                question = q,
                record = r,
                isDueToday = SrsEngine.isDueToday(r, today)
            )
        }
    }

    val dueTodayCount: Int by lazy {
        notebookItemsAll.count { it.isDueToday }
    }

    val scheduledFutureCount: Int by lazy {
        notebookItemsAll.count { !it.record.mastered && !it.isDueToday }
    }

    val masteredCount: Int by lazy {
        notebookItemsAll.count { it.record.mastered }
    }

    val filteredNotebookItems: List<NotebookItem> by lazy {
        val list = when (notebookFilter) {
            NotebookFilter.DUE -> notebookItemsAll.filter { it.isDueToday }
            NotebookFilter.PENDING -> notebookItemsAll.filter { !it.record.mastered }
            NotebookFilter.ALL -> notebookItemsAll
            NotebookFilter.MASTERED -> notebookItemsAll.filter { it.record.mastered }
        }
        list.sortedWith(
            compareByDescending<NotebookItem> { it.isDueToday }
                .thenBy { it.record.srsNextReviewEpochDay ?: Long.MIN_VALUE }
                .thenByDescending { it.question.examYear }
                .thenBy { it.question.id }
        )
    }

    val analytics: AnalyticsOverview by lazy {
        ScoringEngine.computeAnalytics(
            questions = questions,
            allExams = allExams,
            records = records,
            mode = preferences.mode,
            examSubmitted = preferences.examSubmitted,
            simulatedEssayGrade = preferences.simulatedEssayGrade
        )
    }
}

class MentorViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = StudyRepository(
        assetLoader = QuestionAssetLoader(application),
        progressDao = AppDatabase.getInstance(application).questionProgressDao(),
        prefsRepo = PreferencesRepository(application)
    )

    private val _allExams = MutableStateFlow<List<LoadedExam>>(emptyList())
    private val _isLoading = MutableStateFlow(true)
    private val _activeTab = MutableStateFlow(AppTab.PRACTICE)
    private val _areaFilter = MutableStateFlow(AreaFilter.ALL)
    private val _statusFilter = MutableStateFlow(StatusFilter.ALL)
    private val _hideAnnulled = MutableStateFlow(false)
    private val _topicFilter = MutableStateFlow("ALL")
    private val _formatFilter = MutableStateFlow("ALL")
    private val _notebookFilter = MutableStateFlow(NotebookFilter.DUE)
    private val _hintVisibleForKey = MutableStateFlow<String?>(null)
    private val _examTimerRunning = MutableStateFlow(false)
    private val _showAnswerSheetModal = MutableStateFlow(false)
    private val _showBackupModal = MutableStateFlow(false)
    private val _showResetDialog = MutableStateFlow(false)
    private val _showSubmitExamDialog = MutableStateFlow(false)
    private val _liveQuestionSecOverride = MutableStateFlow<Pair<String, Int>?>(null)

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private var isAppInForeground = true
    private var questionStopwatchJob: Job? = null
    private var examTimerJob: Job? = null
    private var pendingUnsavedDeltaSec = 0
    private var activeStopwatchExamId: String? = null
    private var activeStopwatchQId: Int? = null

    private data class FilterFlags(
        val activeTab: AppTab,
        val areaFilter: AreaFilter,
        val statusFilter: StatusFilter,
        val hideAnnulled: Boolean,
        val topicFilter: String,
        val formatFilter: String,
        val notebookFilter: NotebookFilter
    )

    private data class ModalFlags(
        val hintVisibleForKey: String?,
        val examTimerRunning: Boolean,
        val showAnswerSheetModal: Boolean,
        val showBackupModal: Boolean,
        val showResetDialog: Boolean,
        val showSubmitExamDialog: Boolean,
        val liveQuestionSecOverride: Pair<String, Int>?
    )

    private val filtersPart1 = combine(
        _activeTab,
        _areaFilter,
        _statusFilter,
        _hideAnnulled
    ) { tab, area, status, hideAnn ->
        listOf(tab, area, status, hideAnn)
    }

    private val filterFlagsFlow = combine(
        filtersPart1,
        _topicFilter,
        _formatFilter,
        _notebookFilter
    ) { p1, topic, format, nb ->
        FilterFlags(
            activeTab = p1[0] as AppTab,
            areaFilter = p1[1] as AreaFilter,
            statusFilter = p1[2] as StatusFilter,
            hideAnnulled = p1[3] as Boolean,
            topicFilter = topic,
            formatFilter = format,
            notebookFilter = nb
        )
    }

    private val modalsPart1 = combine(
        _hintVisibleForKey,
        _examTimerRunning,
        _showAnswerSheetModal,
        _showBackupModal
    ) { hint, running, sheet, backup ->
        listOf(hint, running, sheet, backup)
    }

    private val modalFlagsFlow = combine(
        modalsPart1,
        _showResetDialog,
        _showSubmitExamDialog,
        _liveQuestionSecOverride
    ) { p1, reset, submit, liveSec ->
        ModalFlags(
            hintVisibleForKey = p1[0] as String?,
            examTimerRunning = p1[1] as Boolean,
            showAnswerSheetModal = p1[2] as Boolean,
            showBackupModal = p1[3] as Boolean,
            showResetDialog = reset,
            showSubmitExamDialog = submit,
            liveQuestionSecOverride = liveSec
        )
    }

    private val localUiFlow = combine(filterFlagsFlow, modalFlagsFlow) { f, m -> f to m }

    val uiState: StateFlow<MentorUiState> = combine(
        _isLoading,
        _allExams,
        repository.observeAllProgress(),
        repository.preferencesFlow,
        localUiFlow
    ) { loading, exams, allRecords, prefs, (f, m) ->
        val scopedQuestions = if (prefs.isAllExamsScope) {
            exams.flatMap { it.questions }
        } else {
            exams.firstOrNull { it.metadata.examId == prefs.activeExamScope }?.questions
                ?: exams.flatMap { it.questions }
        }

        MentorUiState(
            isLoading = loading,
            allExams = exams,
            questions = scopedQuestions,
            records = allRecords,
            preferences = prefs,
            activeTab = f.activeTab,
            areaFilter = f.areaFilter,
            statusFilter = f.statusFilter,
            hideAnnulled = f.hideAnnulled,
            topicFilter = f.topicFilter,
            formatFilter = f.formatFilter,
            notebookFilter = f.notebookFilter,
            hintVisibleForKey = m.hintVisibleForKey,
            examTimerRunning = m.examTimerRunning,
            showAnswerSheetModal = m.showAnswerSheetModal,
            showBackupModal = m.showBackupModal,
            showResetDialog = m.showResetDialog,
            showSubmitExamDialog = m.showSubmitExamDialog,
            liveQuestionSecOverride = m.liveQuestionSecOverride
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MentorUiState()
    )

    init {
        viewModelScope.launch {
            val loaded = repository.loadAllExams()
            _allExams.value = loaded
            _isLoading.value = false
            startQuestionStopwatchLoop()
        }
    }

    private fun parseExamAndId(globalKey: String): Pair<String, Int>? {
        val question = uiState.value.allExams.asSequence()
            .flatMap { it.questions.asSequence() }
            .firstOrNull { it.globalKey == globalKey }
        if (question != null) return question.examId to question.id
        val idx = globalKey.lastIndexOf('_')
        if (idx <= 0) return null
        val qId = globalKey.substring(idx + 1).toIntOrNull() ?: return null
        return globalKey.substring(0, idx) to qId
    }

    fun onAppForegroundChanged(inForeground: Boolean) {
        isAppInForeground = inForeground
        if (!inForeground) {
            flushActiveQuestionTime()
        }
    }

    private fun startQuestionStopwatchLoop() {
        questionStopwatchJob?.cancel()
        questionStopwatchJob = viewModelScope.launch {
            while (isActive) {
                delay(1_000L)
                val state = uiState.value
                val q = state.currentQuestion
                if (!isAppInForeground || state.isLoading || q == null) continue
                if (state.activeTab != AppTab.PRACTICE) continue
                if (state.showAnswerSheetModal || state.showBackupModal || state.showResetDialog || state.showSubmitExamDialog) continue

                val rec = state.records[q.globalKey]
                val isEvaluated = when (state.preferences.mode) {
                    StudyMode.STUDY -> rec?.checked == true
                    StudyMode.EXAM -> state.preferences.examSubmitted
                }
                if (isEvaluated) continue

                if ((activeStopwatchQId != null && activeStopwatchQId != q.id) ||
                    (activeStopwatchExamId != null && activeStopwatchExamId != q.examId)
                ) {
                    flushActiveQuestionTime()
                }
                activeStopwatchExamId = q.examId
                activeStopwatchQId = q.id
                pendingUnsavedDeltaSec += 1

                val baseSec = rec?.timeSpentSec ?: 0
                val currentLive = _liveQuestionSecOverride.value
                val nextSec = if (currentLive != null && currentLive.first == q.globalKey) {
                    maxOf(baseSec, currentLive.second) + 1
                } else {
                    baseSec + 1
                }
                _liveQuestionSecOverride.value = q.globalKey to nextSec

                if (pendingUnsavedDeltaSec >= 5) {
                    val delta = pendingUnsavedDeltaSec
                    pendingUnsavedDeltaSec = 0
                    repository.incrementQuestionTime(q.examId, q.id, delta)
                }
            }
        }
    }

    private fun flushActiveQuestionTime() {
        val examId = activeStopwatchExamId ?: return
        val qId = activeStopwatchQId ?: return
        val delta = pendingUnsavedDeltaSec
        if (delta > 0) {
            pendingUnsavedDeltaSec = 0
            viewModelScope.launch {
                repository.incrementQuestionTime(examId, qId, delta)
            }
        }
    }

    // --- Exam Scope Switcher ("ALL" or any examId in EXAMS) ---

    fun selectExamScope(scopeId: String) {
        if (uiState.value.activeScope == scopeId) return
        flushActiveQuestionTime()
        pauseExamTimer()
        activeStopwatchExamId = null
        activeStopwatchQId = null
        _liveQuestionSecOverride.value = null
        _hintVisibleForKey.value = null
        _showAnswerSheetModal.value = false
        clearAllFilters()
        val label = if (scopeId == EXAM_SCOPE_ALL) {
            "Todas as Provas (${uiState.value.allExams.sumOf { it.questions.size }} questões)"
        } else {
            uiState.value.allExams.firstOrNull { it.metadata.examId == scopeId }?.metadata?.subtitle ?: scopeId
        }
        viewModelScope.launch {
            repository.setActiveExamScope(scopeId)
            emitMessage("Exibindo: $label")
        }
    }

    // --- Navigation & Combinable Filters ---

    fun selectTab(tab: AppTab) {
        if (tab != AppTab.PRACTICE) flushActiveQuestionTime()
        _activeTab.value = tab
    }

    fun setAreaFilter(filter: AreaFilter) {
        flushActiveQuestionTime()
        _areaFilter.value = filter
        ensureCurrentQuestionInFiltered(uiState.value.copy(areaFilter = filter).filteredQuestions)
    }

    fun setStatusFilter(filter: StatusFilter) {
        flushActiveQuestionTime()
        _statusFilter.value = filter
        ensureCurrentQuestionInFiltered(uiState.value.copy(statusFilter = filter).filteredQuestions)
    }

    fun toggleHideAnnulled() {
        flushActiveQuestionTime()
        val next = !_hideAnnulled.value
        _hideAnnulled.value = next
        ensureCurrentQuestionInFiltered(uiState.value.copy(hideAnnulled = next).filteredQuestions)
    }

    fun setTopicFilter(topic: String) {
        flushActiveQuestionTime()
        _topicFilter.value = topic
        ensureCurrentQuestionInFiltered(uiState.value.copy(topicFilter = topic).filteredQuestions)
    }

    fun setFormatFilter(format: String) {
        flushActiveQuestionTime()
        _formatFilter.value = format
        ensureCurrentQuestionInFiltered(uiState.value.copy(formatFilter = format).filteredQuestions)
    }

    private fun ensureCurrentQuestionInFiltered(nextList: List<Question>) {
        if (nextList.isNotEmpty() && nextList.none { it.globalKey == uiState.value.preferences.currentQuestionKey }) {
            jumpToQuestion(nextList.first().globalKey)
        }
    }

    fun clearAllFilters() {
        _areaFilter.value = AreaFilter.ALL
        _statusFilter.value = StatusFilter.ALL
        _hideAnnulled.value = false
        _topicFilter.value = "ALL"
        _formatFilter.value = "ALL"
    }

    fun setNotebookFilter(filter: NotebookFilter) {
        _notebookFilter.value = filter
    }

    fun jumpToQuestion(globalKey: String, clearFiltersIfHidden: Boolean = false) {
        flushActiveQuestionTime()
        _hintVisibleForKey.value = null
        _liveQuestionSecOverride.value = null
        val scope = uiState.value.activeScope
        if (clearFiltersIfHidden && uiState.value.filteredQuestions.none { it.globalKey == globalKey }) {
            clearAllFilters()
        }
        viewModelScope.launch {
            repository.setCurrentQuestionKey(scope, globalKey)
        }
        _activeTab.value = AppTab.PRACTICE
    }

    fun navigateRelative(step: Int) {
        val list = uiState.value.filteredQuestions
        if (list.isEmpty()) return
        val currentKey = uiState.value.currentQuestion?.globalKey ?: list.first().globalKey
        val idx = list.indexOfFirst { it.globalKey == currentKey }.coerceAtLeast(0)
        val target = (idx + step).coerceIn(0, list.lastIndex)
        jumpToQuestion(list[target].globalKey)
    }

    /**
     * "Treinar meus pontos fracos" button from AnalyticsScreen:
     * Prioritizes wrong questions if any exist; if a weakest topic exists, highlights it clearly.
     */
    fun trainWeakPoints() {
        val state = uiState.value
        val wrongQuestions = state.questions.filter { q ->
            state.records[q.globalKey]?.isWrongFor(q) == true
        }
        if (wrongQuestions.isNotEmpty()) {
            _areaFilter.value = AreaFilter.ALL
            _formatFilter.value = "ALL"
            _hideAnnulled.value = true
            val weakestTopic = state.analytics.weakestTopicsRanking.firstOrNull()?.topic
            val targetTopic = if (weakestTopic != null && wrongQuestions.any { it.topic == weakestTopic }) {
                weakestTopic
            } else {
                "ALL"
            }
            _topicFilter.value = targetTopic
            _statusFilter.value = StatusFilter.WRONG
            val firstTarget = wrongQuestions.firstOrNull { targetTopic == "ALL" || it.topic == targetTopic }
                ?: wrongQuestions.first()
            jumpToQuestion(firstTarget.globalKey)
            val msg = if (targetTopic != "ALL") {
                "Treino focado nos seus erros em: $targetTopic"
            } else {
                "Treino focado nas suas ${wrongQuestions.size} questões erradas"
            }
            emitMessage(msg)
        } else {
            emitMessage("Você ainda não possui questões erradas para treinar neste filtro.")
        }
    }

    // --- Question Actions ---

    fun selectOption(optionKey: String) {
        val state = uiState.value
        val q = state.currentQuestion ?: return
        val rec = state.currentRecord
        if (state.preferences.mode == StudyMode.STUDY && rec.checked) return
        if (state.preferences.mode == StudyMode.EXAM && state.preferences.examSubmitted) return

        viewModelScope.launch {
            repository.selectOption(q.examId, q.id, optionKey)
        }
    }

    fun toggleEliminateOption(optionKey: String) {
        val state = uiState.value
        val q = state.currentQuestion ?: return
        val rec = state.currentRecord
        if (state.preferences.mode == StudyMode.STUDY && rec.checked) return
        if (state.preferences.mode == StudyMode.EXAM && state.preferences.examSubmitted) return

        viewModelScope.launch {
            repository.toggleEliminateOption(q.examId, q.id, optionKey)
        }
    }

    fun confirmAnswer() {
        val state = uiState.value
        val q = state.currentQuestion ?: return
        if (state.preferences.mode != StudyMode.STUDY) return
        if (state.currentRecord.selected == null && !q.isAnnulled) {
            emitMessage("Selecione uma alternativa antes de confirmar.")
            return
        }
        flushActiveQuestionTime()
        viewModelScope.launch {
            repository.confirmStudyAnswer(q)
        }
    }

    fun retryCurrentQuestion() {
        val q = uiState.value.currentQuestion ?: return
        _hintVisibleForKey.value = null
        viewModelScope.launch {
            repository.retryQuestion(q.examId, q.id)
        }
    }

    fun retryAndJump(globalKey: String) {
        val (examId, qId) = parseExamAndId(globalKey) ?: return
        viewModelScope.launch {
            repository.retryQuestion(examId, qId)
        }
        jumpToQuestion(globalKey, clearFiltersIfHidden = true)
    }

    fun toggleHint() {
        val q = uiState.value.currentQuestion ?: return
        if (uiState.value.preferences.mode == StudyMode.EXAM && !uiState.value.preferences.examSubmitted) {
            emitMessage("Dicas ficam ocultas durante o Modo Simulado ativo.")
            return
        }
        _hintVisibleForKey.value = if (_hintVisibleForKey.value == q.globalKey) null else q.globalKey
    }

    fun toggleFlag(globalKey: String? = null) {
        val targetKey = globalKey ?: uiState.value.currentQuestion?.globalKey ?: return
        val (examId, qId) = parseExamAndId(targetKey) ?: return
        viewModelScope.launch {
            repository.toggleFlag(examId, qId)
        }
    }

    fun setErrorCause(causeKey: String) {
        val q = uiState.value.currentQuestion ?: return
        viewModelScope.launch {
            repository.setErrorTag(q.examId, q.id, causeKey)
            emitMessage("Causa registrada: $causeKey")
        }
    }

    // --- SM-2 Error Notebook ---

    fun rateSrs(globalKey: String, rating: SrsRating) {
        val (examId, qId) = parseExamAndId(globalKey) ?: return
        val rec = uiState.value.records[globalKey] ?: AnswerRecord(questionId = qId, examId = examId)
        val nextDays = SrsEngine.previewNextIntervalDays(rec, rating)
        viewModelScope.launch {
            repository.rateSrs(examId, qId, rating)
            val unit = if (nextDays == 1) "dia" else "dias"
            emitMessage("Q${qId.toString().padStart(2, '0')}: revisão agendada para daqui a $nextDays $unit (${rating.label}).")
        }
    }

    fun toggleMastered(globalKey: String) {
        val (examId, qId) = parseExamAndId(globalKey) ?: return
        viewModelScope.launch {
            repository.toggleMastered(examId, qId)
        }
    }

    // --- Mode & Configurable Timed Exam ---

    fun setStudyMode(mode: StudyMode) {
        val state = uiState.value
        if (state.preferences.mode == mode) return
        flushActiveQuestionTime()
        _hintVisibleForKey.value = null
        val scope = state.activeScope
        viewModelScope.launch {
            repository.setStudyMode(scope, mode)
            if (mode == StudyMode.EXAM && !state.preferences.examSubmitted) {
                startExamTimer()
                val durLabel = ScoringEngine.formatDurationLabel(state.preferences.examDurationSeconds)
                emitMessage("Simulado ($durLabel · ${state.scopeDisplayTitle}) ativado. Gabarito oculto até finalizar.")
            } else {
                pauseExamTimer()
            }
        }
    }

    fun configureExamDurationMinutes(minutes: Int) {
        val scope = uiState.value.activeScope
        val durationSec = (minutes.coerceIn(5, 480)) * 60
        pauseExamTimer()
        viewModelScope.launch {
            repository.setExamDurationSeconds(scope, durationSec, resetRemaining = true)
            if (uiState.value.preferences.mode == StudyMode.EXAM && !uiState.value.preferences.examSubmitted) {
                startExamTimer()
            }
            emitMessage("Cronômetro do Simulado ajustado para ${ScoringEngine.formatDurationLabel(durationSec)}.")
        }
    }

    fun toggleExamTimer() {
        if (_examTimerRunning.value) {
            pauseExamTimer()
        } else {
            startExamTimer()
        }
    }

    private fun startExamTimer() {
        if (uiState.value.preferences.examSubmitted) return
        val startedScope = uiState.value.activeScope
        _examTimerRunning.value = true
        examTimerJob?.cancel()
        examTimerJob = viewModelScope.launch {
            while (isActive && _examTimerRunning.value) {
                delay(1_000L)
                val state = uiState.value
                if (state.activeScope != startedScope) {
                    _examTimerRunning.value = false
                    break
                }
                val current = state.preferences.timerSeconds
                if (current <= 1) {
                    repository.setTimerSeconds(startedScope, 0)
                    _examTimerRunning.value = false
                    submitExamConfirmed()
                    emitMessage("Tempo esgotado! Simulado finalizado automaticamente.")
                    break
                } else {
                    repository.setTimerSeconds(startedScope, current - 1)
                }
            }
        }
    }

    private fun pauseExamTimer() {
        _examTimerRunning.value = false
        examTimerJob?.cancel()
    }

    fun openSubmitExamDialog() {
        _showSubmitExamDialog.value = true
    }

    fun dismissSubmitExamDialog() {
        _showSubmitExamDialog.value = false
    }

    fun submitExamConfirmed() {
        _showSubmitExamDialog.value = false
        pauseExamTimer()
        flushActiveQuestionTime()
        val state = uiState.value
        val scope = state.activeScope
        val questions = state.questions
        viewModelScope.launch {
            repository.markAllAnsweredExamQuestionsChecked(scope, questions)
            _showAnswerSheetModal.value = true
            emitMessage("Simulado (${state.scopeDisplayTitle}) finalizado! Confira o relatório por área e tópico.")
        }
    }

    fun restartNewExam() {
        pauseExamTimer()
        val state = uiState.value
        val scope = state.activeScope
        val duration = state.preferences.examDurationSeconds
        viewModelScope.launch {
            repository.setExamSubmitted(scope, false)
            repository.setTimerSeconds(scope, duration)
            _showAnswerSheetModal.value = false
            startExamTimer()
            emitMessage("Cronômetro (${ScoringEngine.formatDurationLabel(duration)}) reiniciado para ${state.scopeDisplayTitle}.")
        }
    }

    fun openAnswerSheet() {
        _showAnswerSheetModal.value = true
    }

    fun closeAnswerSheet() {
        _showAnswerSheetModal.value = false
    }

    fun updateSimulatedEssayGrade(grade: Double) {
        val scope = uiState.value.activeScope
        viewModelScope.launch {
            repository.setSimulatedEssayGrade(scope, grade)
        }
    }

    // --- Essay (per examId) ---

    fun updateEssayText(examId: String, text: String) {
        viewModelScope.launch {
            repository.setEssayText(examId, text)
        }
    }

    // --- Theme, Backup/Restore & Reset ---

    fun toggleDarkMode() {
        val next = !uiState.value.preferences.darkMode
        viewModelScope.launch {
            repository.setDarkMode(next)
        }
    }

    fun openBackupModal() {
        _showBackupModal.value = true
    }

    fun closeBackupModal() {
        _showBackupModal.value = false
    }

    suspend fun buildBackupJsonString(): String {
        flushActiveQuestionTime()
        val examIds = uiState.value.allExams.map { it.metadata.examId }
        return repository.exportBackupJson(examIds)
    }

    fun importBackupJsonString(rawJson: String) {
        viewModelScope.launch {
            val examIds = uiState.value.allExams.map { it.metadata.examId }
            val result = repository.importBackupJson(rawJson, examIds)
            result.onSuccess { res ->
                _showBackupModal.value = false
                emitMessage("Backup restaurado com sucesso (${res.restoredCount} registros).")
            }.onFailure { err ->
                emitMessage("Falha ao importar JSON: ${err.message ?: "arquivo inválido"}")
            }
        }
    }

    fun openResetDialog() {
        _showResetDialog.value = true
    }

    fun dismissResetDialog() {
        _showResetDialog.value = false
    }

    fun confirmResetAllProgress() {
        val state = uiState.value
        val scope = state.activeScope
        val allExamIds = state.allExams.map { it.metadata.examId }
        val scopeLabel = state.scopeDisplayTitle
        _showResetDialog.value = false
        pauseExamTimer()
        pendingUnsavedDeltaSec = 0
        activeStopwatchExamId = null
        activeStopwatchQId = null
        _liveQuestionSecOverride.value = null
        _hintVisibleForKey.value = null
        clearAllFilters()
        viewModelScope.launch {
            repository.resetScopeProgress(scope, allExamIds)
            emitMessage("Progresso de $scopeLabel zerado. Bons estudos!")
        }
    }

    fun emitMessage(message: String) {
        _snackbarEvents.tryEmit(message)
    }

    override fun onCleared() {
        flushActiveQuestionTime()
        super.onCleared()
    }
}
