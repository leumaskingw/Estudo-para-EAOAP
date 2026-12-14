package com.example.data

import com.example.data.local.PreferencesRepository
import com.example.data.local.QuestionAssetLoader
import com.example.data.local.QuestionProgressDao
import com.example.data.local.QuestionProgressEntity
import com.example.data.model.AnswerRecord
import com.example.data.model.AppPreferences
import com.example.data.model.EXAM_SCOPE_ALL
import com.example.data.model.Question
import com.example.data.model.SrsRating
import com.example.data.model.StudyMode
import com.example.domain.BackupRestoreResult
import com.example.domain.BackupSerializer
import com.example.domain.LoadedExam
import com.example.domain.SrsEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class StudyRepository(
    private val assetLoader: QuestionAssetLoader,
    private val progressDao: QuestionProgressDao,
    private val prefsRepo: PreferencesRepository
) {
    val preferencesFlow: Flow<AppPreferences> = prefsRepo.preferencesFlow

    /**
     * Observes all persisted progress across every exam keyed by global unique key `${examId}_${questionId}`.
     */
    fun observeAllProgress(): Flow<Map<String, AnswerRecord>> =
        progressDao.observeAll().map { entities ->
            entities.associate { entity ->
                val domain = entity.toDomain()
                domain.globalKey to domain
            }
        }

    suspend fun loadAllExams(): List<LoadedExam> = assetLoader.loadAllExams()

    private suspend fun updateRecord(
        examId: String,
        questionId: Int,
        transform: (AnswerRecord) -> AnswerRecord
    ) {
        val current = progressDao.getById(examId, questionId)?.toDomain()
            ?: AnswerRecord(questionId = questionId, examId = examId)
        val updated = transform(current).copy(examId = examId, questionId = questionId)
        progressDao.upsert(QuestionProgressEntity.fromDomain(updated))
    }

    suspend fun selectOption(examId: String, questionId: Int, optionKey: String) {
        updateRecord(examId, questionId) { rec ->
            rec.copy(
                selected = optionKey,
                eliminatedOptions = rec.eliminatedOptions - optionKey
            )
        }
    }

    suspend fun toggleEliminateOption(examId: String, questionId: Int, optionKey: String) {
        updateRecord(examId, questionId) { rec ->
            val nextElim = if (optionKey in rec.eliminatedOptions) {
                rec.eliminatedOptions - optionKey
            } else {
                rec.eliminatedOptions + optionKey
            }
            val nextSelected = if (rec.selected == optionKey && optionKey in nextElim) null else rec.selected
            rec.copy(
                selected = nextSelected,
                eliminatedOptions = nextElim
            )
        }
    }

    suspend fun confirmStudyAnswer(question: Question) {
        updateRecord(question.examId, question.id) { rec ->
            val isWrong = !question.isAnnulled && rec.selected != null && rec.selected != question.answer
            rec.copy(
                checked = true,
                mastered = if (isWrong) false else rec.mastered,
                srsNextReviewEpochDay = if (isWrong && rec.srsNextReviewEpochDay == null) {
                    SrsEngine.todayEpochDay()
                } else {
                    rec.srsNextReviewEpochDay
                }
            )
        }
    }

    suspend fun retryQuestion(examId: String, questionId: Int) {
        updateRecord(examId, questionId) { rec ->
            rec.copy(
                selected = null,
                checked = false,
                errorTag = null
            )
        }
    }

    suspend fun setErrorTag(examId: String, questionId: Int, causeKey: String) {
        updateRecord(examId, questionId) { rec ->
            rec.copy(errorTag = causeKey)
        }
    }

    suspend fun toggleFlag(examId: String, questionId: Int) {
        updateRecord(examId, questionId) { rec ->
            val nextFlag = !rec.flagged
            rec.copy(
                flagged = nextFlag,
                srsNextReviewEpochDay = if (nextFlag && rec.srsNextReviewEpochDay == null) {
                    SrsEngine.todayEpochDay()
                } else {
                    rec.srsNextReviewEpochDay
                }
            )
        }
    }

    suspend fun toggleMastered(examId: String, questionId: Int) {
        updateRecord(examId, questionId) { rec ->
            rec.copy(mastered = !rec.mastered)
        }
    }

    suspend fun rateSrs(examId: String, questionId: Int, rating: SrsRating) {
        updateRecord(examId, questionId) { rec ->
            SrsEngine.applyRating(rec, rating)
        }
    }

    suspend fun incrementQuestionTime(examId: String, questionId: Int, deltaSec: Int = 1) {
        if (deltaSec <= 0) return
        updateRecord(examId, questionId) { rec ->
            rec.copy(timeSpentSec = rec.timeSpentSec + deltaSec)
        }
    }

    suspend fun markAllAnsweredExamQuestionsChecked(scopeId: String, questions: List<Question>) {
        val allRecords = progressDao.getAllSnapshot().associate { entity ->
            val d = entity.toDomain()
            d.globalKey to d
        }
        val today = SrsEngine.todayEpochDay()
        val updatedEntities = questions.mapNotNull { q ->
            val rec = allRecords[q.globalKey]
            if (rec != null && rec.selected != null) {
                val isWrong = !q.isAnnulled && rec.selected != q.answer
                QuestionProgressEntity.fromDomain(
                    rec.copy(
                        examId = q.examId,
                        questionId = q.id,
                        checked = true,
                        mastered = if (isWrong) false else rec.mastered,
                        srsNextReviewEpochDay = if (isWrong && rec.srsNextReviewEpochDay == null) today else rec.srsNextReviewEpochDay
                    )
                )
            } else {
                null
            }
        }
        if (updatedEntities.isNotEmpty()) {
            progressDao.upsertAll(updatedEntities)
        }
        prefsRepo.setExamSubmitted(scopeId, true)
    }

    suspend fun setActiveExamScope(scopeId: String) = prefsRepo.setActiveExamScope(scopeId)
    suspend fun setDarkMode(enabled: Boolean) = prefsRepo.setDarkMode(enabled)
    suspend fun setStudyMode(scopeId: String, mode: StudyMode) = prefsRepo.setStudyMode(scopeId, mode)
    suspend fun setExamSubmitted(scopeId: String, submitted: Boolean) = prefsRepo.setExamSubmitted(scopeId, submitted)
    suspend fun setExamDurationSeconds(scopeId: String, durationSeconds: Int, resetRemaining: Boolean) =
        prefsRepo.setExamDurationSeconds(scopeId, durationSeconds, resetRemaining)
    suspend fun setTimerSeconds(scopeId: String, seconds: Int) = prefsRepo.setTimerSeconds(scopeId, seconds)
    suspend fun setCurrentQuestionKey(scopeId: String, questionKey: String) =
        prefsRepo.setCurrentQuestionKey(scopeId, questionKey)
    suspend fun setEssayText(examId: String, text: String) = prefsRepo.setEssayText(examId, text)
    suspend fun setSimulatedEssayGrade(scopeId: String, grade: Double) =
        prefsRepo.setSimulatedEssayGrade(scopeId, grade)

    suspend fun exportBackupJson(knownExamIds: List<String>): String {
        val activePrefs = prefsRepo.getSnapshot(knownExamIds)
        val allScopePrefs = prefsRepo.getAllExamPreferencesSnapshot(knownExamIds)
        val allEntities = progressDao.getAllSnapshot()
        val recordsByExam = knownExamIds.associateWith { examId ->
            allEntities
                .filter { it.examId == examId }
                .associate { it.questionId to it.toDomain() }
        }
        return BackupSerializer.exportToJson(
            activeScope = activePrefs.activeExamScope,
            darkMode = activePrefs.darkMode,
            knownExamIds = knownExamIds,
            scopePreferences = allScopePrefs,
            essayTextsByExam = activePrefs.essayTextsByExam,
            recordsByExam = recordsByExam
        )
    }

    suspend fun importBackupJson(rawJson: String, knownExamIds: List<String>): Result<BackupRestoreResult> {
        val currentPrefs = prefsRepo.getSnapshot(knownExamIds)
        val parsed = BackupSerializer.parseBackupJson(rawJson, currentPrefs)
        parsed.onSuccess { res ->
            res.recordsByExam.forEach { (examId, records) ->
                progressDao.clearByExam(examId)
                if (records.isNotEmpty()) {
                    progressDao.upsertAll(records.map { QuestionProgressEntity.fromDomain(it) })
                }
            }
            prefsRepo.restoreMultiExam(
                activeScope = res.activeScope,
                darkMode = res.darkMode,
                scopePreferences = res.scopePreferences,
                essayTextsByExam = res.essayTextsByExam
            )
        }
        return parsed
    }

    suspend fun resetScopeProgress(scopeId: String, allExamIds: List<String>) {
        if (scopeId == EXAM_SCOPE_ALL) {
            progressDao.clearAll()
            prefsRepo.resetScopeStatePreserveTheme(scopeId, allExamIds)
        } else {
            progressDao.clearByExam(scopeId)
            prefsRepo.resetScopeStatePreserveTheme(scopeId, listOf(scopeId))
        }
    }
}
