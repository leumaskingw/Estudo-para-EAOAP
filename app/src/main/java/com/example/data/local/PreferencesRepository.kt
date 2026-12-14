package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppPreferences
import com.example.data.model.EXAM_ID_2027
import com.example.data.model.EXAM_SCOPE_ALL
import com.example.data.model.StudyMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.mentorDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "mentor_eaoap_prefs"
)

class PreferencesRepository(private val context: Context) {

    private object GlobalKeys {
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val ACTIVE_EXAM_ID = stringPreferencesKey("active_exam_id")

        // Legacy v1 flat keys (2027 fallback for seamless upgrade)
        val LEGACY_STUDY_MODE = stringPreferencesKey("study_mode")
        val LEGACY_EXAM_SUBMITTED = booleanPreferencesKey("exam_submitted")
        val LEGACY_TIMER_SECONDS = intPreferencesKey("timer_seconds")
        val LEGACY_CURRENT_Q_ID = intPreferencesKey("current_q_id")
        val LEGACY_ESSAY_TEXT = stringPreferencesKey("essay_text")
        val LEGACY_SIMULATED_ESSAY_GRADE = doublePreferencesKey("simulated_essay_grade")
    }

    private data class ScopeKeys(
        val studyMode: Preferences.Key<String>,
        val examSubmitted: Preferences.Key<Boolean>,
        val examDurationSeconds: Preferences.Key<Int>,
        val timerSeconds: Preferences.Key<Int>,
        val currentQuestionKey: Preferences.Key<String>,
        val legacyCurrentQId: Preferences.Key<Int>,
        val essayText: Preferences.Key<String>,
        val simulatedEssayGrade: Preferences.Key<Double>
    )

    private fun keysFor(scopeId: String): ScopeKeys {
        val prefix = "exam_$scopeId"
        return ScopeKeys(
            studyMode = stringPreferencesKey("${prefix}_study_mode"),
            examSubmitted = booleanPreferencesKey("${prefix}_exam_submitted"),
            examDurationSeconds = intPreferencesKey("${prefix}_duration_seconds"),
            timerSeconds = intPreferencesKey("${prefix}_timer_seconds"),
            currentQuestionKey = stringPreferencesKey("${prefix}_current_q_key"),
            legacyCurrentQId = intPreferencesKey("${prefix}_current_q_id"),
            essayText = stringPreferencesKey("${prefix}_essay_text"),
            simulatedEssayGrade = doublePreferencesKey("${prefix}_simulated_essay_grade")
        )
    }

    private fun readScopePreferences(
        prefs: Preferences,
        scopeId: String,
        knownExamIds: List<String>
    ): AppPreferences {
        val k = keysFor(scopeId)
        val isLegacy2027 = scopeId == EXAM_ID_2027

        val modeRaw = prefs[k.studyMode] ?: if (isLegacy2027) prefs[GlobalKeys.LEGACY_STUDY_MODE] else null
        val submitted = prefs[k.examSubmitted] ?: if (isLegacy2027) prefs[GlobalKeys.LEGACY_EXAM_SUBMITTED] else null
        val duration = (prefs[k.examDurationSeconds] ?: AppPreferences.DEFAULT_EXAM_SECONDS)
            .coerceIn(AppPreferences.MIN_EXAM_SECONDS, AppPreferences.MAX_EXAM_SECONDS)
        val timer = prefs[k.timerSeconds] ?: if (isLegacy2027) prefs[GlobalKeys.LEGACY_TIMER_SECONDS] else null
        val simGrade = prefs[k.simulatedEssayGrade]
            ?: if (isLegacy2027) prefs[GlobalKeys.LEGACY_SIMULATED_ESSAY_GRADE] else null

        val savedKey = prefs[k.currentQuestionKey]
        val resolvedKey = when {
            !savedKey.isNullOrBlank() -> savedKey
            scopeId != EXAM_SCOPE_ALL -> {
                val legacyId = prefs[k.legacyCurrentQId]
                    ?: if (isLegacy2027) prefs[GlobalKeys.LEGACY_CURRENT_Q_ID] else null
                if (legacyId != null && legacyId > 0) "${scopeId}_${legacyId}" else ""
            }
            else -> ""
        }

        val essays = linkedMapOf<String, String>()
        knownExamIds.forEach { examId ->
            val ek = keysFor(examId)
            val txt = prefs[ek.essayText] ?: if (examId == EXAM_ID_2027) prefs[GlobalKeys.LEGACY_ESSAY_TEXT] else null
            if (!txt.isNullOrEmpty()) {
                essays[examId] = txt
            }
        }
        // Also collect any extra exam essay keys stored dynamically
        prefs.asMap().forEach { (prefKey, value) ->
            val name = prefKey.name
            if (name.startsWith("exam_") && name.endsWith("_essay_text") && value is String && value.isNotEmpty()) {
                val extractedExamId = name.removePrefix("exam_").removeSuffix("_essay_text")
                if (extractedExamId != EXAM_SCOPE_ALL && extractedExamId !in essays) {
                    essays[extractedExamId] = value
                }
            }
        }

        return AppPreferences(
            activeExamScope = scopeId,
            darkMode = prefs[GlobalKeys.DARK_MODE] ?: false,
            mode = StudyMode.fromKey(modeRaw),
            examSubmitted = submitted ?: false,
            examDurationSeconds = duration,
            timerSeconds = (timer ?: duration).coerceAtLeast(0),
            currentQuestionKey = resolvedKey,
            simulatedEssayGrade = (simGrade ?: 7.5).coerceIn(0.0, 10.0),
            essayTextsByExam = essays
        )
    }

    private fun MutablePreferences.writeScopePreferences(scopeId: String, prefs: AppPreferences) {
        val k = keysFor(scopeId)
        this[k.studyMode] = prefs.mode.key
        this[k.examSubmitted] = prefs.examSubmitted
        this[k.examDurationSeconds] = prefs.examDurationSeconds
            .coerceIn(AppPreferences.MIN_EXAM_SECONDS, AppPreferences.MAX_EXAM_SECONDS)
        this[k.timerSeconds] = prefs.timerSeconds.coerceAtLeast(0)
        if (prefs.currentQuestionKey.isNotBlank()) {
            this[k.currentQuestionKey] = prefs.currentQuestionKey
        }
        this[k.simulatedEssayGrade] = prefs.simulatedEssayGrade.coerceIn(0.0, 10.0)
        prefs.essayTextsByExam[scopeId]?.let { essay ->
            this[k.essayText] = essay
        }
    }

    val preferencesFlow: Flow<AppPreferences> = context.mentorDataStore.data.map { prefs ->
        val activeScope = prefs[GlobalKeys.ACTIVE_EXAM_ID]?.ifBlank { null } ?: EXAM_SCOPE_ALL
        readScopePreferences(prefs, activeScope, emptyList())
    }

    suspend fun getSnapshot(knownExamIds: List<String> = emptyList()): AppPreferences {
        val prefs = context.mentorDataStore.data.first()
        val activeScope = prefs[GlobalKeys.ACTIVE_EXAM_ID]?.ifBlank { null } ?: EXAM_SCOPE_ALL
        return readScopePreferences(prefs, activeScope, knownExamIds)
    }

    suspend fun getAllExamPreferencesSnapshot(examIds: List<String>): Map<String, AppPreferences> {
        val prefs = context.mentorDataStore.data.first()
        val allScopes = (listOf(EXAM_SCOPE_ALL) + examIds).distinct()
        return allScopes.associateWith { scope -> readScopePreferences(prefs, scope, examIds) }
    }

    suspend fun setActiveExamScope(scopeId: String) {
        context.mentorDataStore.edit { it[GlobalKeys.ACTIVE_EXAM_ID] = scopeId }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.mentorDataStore.edit { it[GlobalKeys.DARK_MODE] = enabled }
    }

    suspend fun setStudyMode(scopeId: String, mode: StudyMode) {
        val k = keysFor(scopeId)
        context.mentorDataStore.edit { it[k.studyMode] = mode.key }
    }

    suspend fun setExamSubmitted(scopeId: String, submitted: Boolean) {
        val k = keysFor(scopeId)
        context.mentorDataStore.edit { it[k.examSubmitted] = submitted }
    }

    suspend fun setExamDurationSeconds(scopeId: String, durationSeconds: Int, resetRemaining: Boolean) {
        val clamped = durationSeconds.coerceIn(AppPreferences.MIN_EXAM_SECONDS, AppPreferences.MAX_EXAM_SECONDS)
        val k = keysFor(scopeId)
        context.mentorDataStore.edit {
            it[k.examDurationSeconds] = clamped
            if (resetRemaining) {
                it[k.timerSeconds] = clamped
            }
        }
    }

    suspend fun setTimerSeconds(scopeId: String, seconds: Int) {
        val k = keysFor(scopeId)
        context.mentorDataStore.edit { it[k.timerSeconds] = seconds.coerceAtLeast(0) }
    }

    suspend fun setCurrentQuestionKey(scopeId: String, questionKey: String) {
        val k = keysFor(scopeId)
        context.mentorDataStore.edit { it[k.currentQuestionKey] = questionKey }
    }

    suspend fun setEssayText(examId: String, text: String) {
        val k = keysFor(examId)
        context.mentorDataStore.edit { it[k.essayText] = text }
    }

    suspend fun setSimulatedEssayGrade(scopeId: String, grade: Double) {
        val k = keysFor(scopeId)
        context.mentorDataStore.edit { it[k.simulatedEssayGrade] = grade.coerceIn(0.0, 10.0) }
    }

    suspend fun restoreMultiExam(
        activeScope: String,
        darkMode: Boolean,
        scopePreferences: Map<String, AppPreferences>,
        essayTextsByExam: Map<String, String>
    ) {
        context.mentorDataStore.edit { mutable ->
            mutable[GlobalKeys.DARK_MODE] = darkMode
            mutable[GlobalKeys.ACTIVE_EXAM_ID] = activeScope
            scopePreferences.forEach { (scopeId, prefs) ->
                mutable.writeScopePreferences(scopeId, prefs)
            }
            essayTextsByExam.forEach { (examId, text) ->
                val ek = keysFor(examId)
                mutable[ek.essayText] = text
            }
        }
    }

    suspend fun resetScopeStatePreserveTheme(scopeId: String, examIdsToReset: List<String>) {
        context.mentorDataStore.edit { mutable ->
            val targets = (listOf(scopeId) + examIdsToReset).distinct()
            targets.forEach { target ->
                val k = keysFor(target)
                mutable[k.studyMode] = StudyMode.STUDY.key
                mutable[k.examSubmitted] = false
                mutable[k.examDurationSeconds] = AppPreferences.DEFAULT_EXAM_SECONDS
                mutable[k.timerSeconds] = AppPreferences.DEFAULT_EXAM_SECONDS
                mutable.remove(k.currentQuestionKey)
                mutable.remove(k.legacyCurrentQId)
                mutable[k.essayText] = ""
                mutable[k.simulatedEssayGrade] = 7.5
                if (target == EXAM_ID_2027) {
                    mutable.remove(GlobalKeys.LEGACY_STUDY_MODE)
                    mutable.remove(GlobalKeys.LEGACY_EXAM_SUBMITTED)
                    mutable.remove(GlobalKeys.LEGACY_TIMER_SECONDS)
                    mutable.remove(GlobalKeys.LEGACY_CURRENT_Q_ID)
                    mutable.remove(GlobalKeys.LEGACY_ESSAY_TEXT)
                    mutable.remove(GlobalKeys.LEGACY_SIMULATED_ESSAY_GRADE)
                }
            }
        }
    }
}
