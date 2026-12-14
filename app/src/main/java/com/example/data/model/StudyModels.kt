package com.example.data.model

const val EXAM_SCOPE_ALL = "ALL"
const val EXAM_ID_2027 = "EAOAP_2027_ANS_A"
const val EXAM_ID_2026 = "EAOAP_2026_ANS_A"

data class JsonEssayPrompt(
    val theme: String,
    val maxLines: Int = 30,
    val genre: String = "Dissertativo-argumentativo"
)

data class ExamMetadata(
    val examId: String,
    val examName: String,
    val year: Int,
    val shortLabel: String,
    val displayTitle: String,
    val subtitle: String,
    val specialty: String,
    val version: String,
    val assetFileName: String,
    val totalQuestions: Int,
    val annulledQuestionIds: Set<Int>,
    val adjustedQuestionNotes: List<String>,
    val hasGitAnnulled: Boolean,
    val hasCeAnnulled: Boolean,
    val essayPromptJson: JsonEssayPrompt? = null
) {
    val answerKeyNotice: String
        get() {
            val parts = mutableListOf<String>()
            parts.addAll(adjustedQuestionNotes)
            if (annulledQuestionIds.isNotEmpty()) {
                val nums = annulledQuestionIds.sorted().joinToString("/") { "Q${it.toString().padStart(2, '0')}" }
                parts.add("$nums=#")
            }
            return if (parts.isEmpty()) "Gabarito Definitivo CIAAR" else parts.joinToString(" · ")
        }

    val mapAnnulledNotice: String
        get() = if (annulledQuestionIds.isEmpty()) {
            "Sem anuladas"
        } else {
            val nums = annulledQuestionIds.sorted().joinToString("/") { "Q${it.toString().padStart(2, '0')}" }
            "$nums Anuladas (#)"
        }
}

enum class StudyMode(val key: String, val label: String) {
    STUDY("study", "Estudo Guiado"),
    EXAM("exam", "Modo Simulado");

    companion object {
        fun fromKey(key: String?): StudyMode =
            entries.firstOrNull { it.key == key } ?: STUDY
    }
}

enum class AppTab(val route: String, val label: String) {
    PRACTICE("practice", "Praticar"),
    ANALYTICS("analytics", "Desempenho"),
    NOTEBOOK("notebook", "Erros"),
    ESSAY("essay", "Redação")
}

enum class AreaFilter(val key: String, val label: String) {
    ALL("ALL", "Todas Áreas"),
    GIT("GIT", "GIT (Gramática)"),
    CE("CE", "CE (Espec. ANS)")
}

enum class StatusFilter(val key: String, val label: String) {
    ALL("ALL", "Todos"),
    UNANSWERED("UNANSWERED", "Não respondidas"),
    WRONG("WRONG", "Erradas"),
    CORRECT("CORRECT", "Acertadas"),
    FLAGGED("FLAGGED", "Favoritas / Revisão")
}

enum class SrsRating(val key: String, val label: String) {
    HARD("hard", "Difícil"),
    GOOD("good", "Bom"),
    EASY("easy", "Fácil")
}

enum class ErrorCause(val key: String, val label: String, val shortLabel: String) {
    CONCEITO("Conceito", "Lacuna Conceitual", "Conceito"),
    PEGADINHA("Pegadinha", "Pegadinha / Leitura", "Pegadinha"),
    CHUTE("Chute", "Chute / Dúvida", "Chute"),
    DESATENCAO("Desatenção", "Desatenção / Tempo", "Desatenção");

    companion object {
        fun fromKey(key: String?): ErrorCause? =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) }
    }
}

enum class NotebookFilter(val label: String) {
    DUE("Vencidas Hoje"),
    PENDING("Pendentes"),
    ALL("Todas"),
    MASTERED("Dominadas")
}

enum class PerformanceQuadrant(val label: String, val description: String) {
    CRITICAL("Crítico: Lento e Impreciso", "Prioridade máxima: revisar base teórica e treinar velocidade."),
    FAST_INACCURATE("Rápido e Impreciso", "Atenção a pegadinhas da banca CIAAR e leitura apressada."),
    SLOW_ACCURATE("Lento e Preciso", "Domínio bom; pratique repetição cronometrada para ganhar ritmo."),
    MASTERED("Rápido e Preciso", "Zona de excelência competitiva para a prova.")
}

data class Question(
    val id: Int,
    val examId: String = EXAM_ID_2027,
    val examYear: Int = 2027,
    val area: String, // "GIT" or "CE"
    val topic: String,
    val format: String,
    val answer: String, // "A".."D" or "#"
    val status: String, // "normal", "adjusted", "annulled"
    val stemHtml: String,
    val options: Map<String, String>,
    val hint: String,
    val explanation: String
) {
    val globalKey: String get() = "${examId}_${id}"
    val isAnnulled: Boolean get() = status == "annulled" || answer == "#"
    val isAdjusted: Boolean get() = status == "adjusted"
    val formattedNumber: String get() = "Q${id.toString().padStart(2, '0')}"
    val formattedYearNumber: String get() = "$examYear · $formattedNumber"
}

data class AnswerRecord(
    val questionId: Int,
    val examId: String = EXAM_ID_2027,
    val selected: String? = null,
    val checked: Boolean = false,
    val errorTag: String? = null,
    val mastered: Boolean = false,
    val timeSpentSec: Int = 0,
    val eliminatedOptions: Set<String> = emptySet(),
    val flagged: Boolean = false,
    val srsIntervalDays: Int = 0,
    val srsEaseFactor: Double = 2.5,
    val srsRepetitions: Int = 0,
    val srsNextReviewEpochDay: Long? = null,
    val srsLastRatedAt: Long? = null
) {
    val globalKey: String get() = "${examId}_${questionId}"

    fun isCorrectFor(question: Question): Boolean {
        if (question.isAnnulled) return true
        return selected != null && selected == question.answer
    }

    fun isWrongFor(question: Question): Boolean {
        if (question.isAnnulled) return false
        return checked && selected != null && selected != question.answer
    }
}

data class AppPreferences(
    val activeExamScope: String = EXAM_SCOPE_ALL,
    val darkMode: Boolean = false,
    val mode: StudyMode = StudyMode.STUDY,
    val examSubmitted: Boolean = false,
    val examDurationSeconds: Int = DEFAULT_EXAM_SECONDS,
    val timerSeconds: Int = DEFAULT_EXAM_SECONDS,
    val currentQuestionKey: String = "",
    val simulatedEssayGrade: Double = 7.5,
    val essayTextsByExam: Map<String, String> = emptyMap()
) {
    val isAllExamsScope: Boolean get() = activeExamScope == EXAM_SCOPE_ALL

    fun essayTextFor(examId: String): String = essayTextsByExam[examId].orEmpty()

    companion object {
        const val DEFAULT_EXAM_SECONDS = 4 * 3600 + 20 * 60 // 4h20 = 15,600s
        const val MIN_EXAM_SECONDS = 5 * 60 // 5 min
        const val MAX_EXAM_SECONDS = 8 * 3600 // 8h
        const val PACE_WARN_SECONDS = 180 // 3 min
        const val PACE_OVER_SECONDS = 240 // 4 min (~260 min / 60 q)
    }
}

data class ExamScoreSummary(
    val gitCorrect: Int,
    val ceCorrect: Int,
    val gitTotal: Int,
    val ceTotal: Int,
    val gitAnswered: Int,
    val ceAnswered: Int,
    val gitGrade: Double,
    val ceGrade: Double,
    val objectiveAvg: Double,
    val simulatedEssayGrade: Double,
    val finalWeightedGrade: Double,
    val isGitApproved: Boolean,
    val isCeApproved: Boolean,
    val isEssayApproved: Boolean,
    val isFinalApproved: Boolean,
    val totalTimeSec: Int
) {
    val isOverallApproved: Boolean
        get() = isGitApproved && isCeApproved && isEssayApproved && isFinalApproved
}

data class TopicAnalytics(
    val topic: String,
    val area: String,
    val totalQuestions: Int,
    val answered: Int,
    val correct: Int,
    val accuracyPct: Double,
    val avgTimeSec: Double,
    val quadrant: PerformanceQuadrant
) {
    val wrongCount: Int get() = (answered - correct).coerceAtLeast(0)
    val errorRatePct: Double get() = if (answered > 0) (wrongCount * 100.0) / answered else 0.0
}

data class FormatAnalytics(
    val format: String,
    val answered: Int,
    val correct: Int,
    val accuracyPct: Double,
    val avgTimeSec: Double
)

data class YearAnalytics(
    val examId: String,
    val year: Int,
    val displayTitle: String,
    val totalQuestions: Int,
    val answered: Int,
    val correct: Int,
    val accuracyPct: Double,
    val gitAnswered: Int,
    val gitCorrect: Int,
    val ceAnswered: Int,
    val ceCorrect: Int,
    val avgTimeSec: Double
)

data class AnalyticsOverview(
    val totalQuestionsInScope: Int,
    val totalAnswered: Int,
    val totalCorrect: Int,
    val overallAccuracyPct: Double,
    val avgTimePerQuestionSec: Double,
    val scoreSummary: ExamScoreSummary,
    val yearAnalytics: List<YearAnalytics>,
    val topicAnalytics: List<TopicAnalytics>,
    val weakestTopicsRanking: List<TopicAnalytics>,
    val formatAnalytics: List<FormatAnalytics>,
    val errorCauseCounts: Map<ErrorCause, Int>,
    val topBottleneckTopic: TopicAnalytics?,
    val actionPlan: List<String>
)
