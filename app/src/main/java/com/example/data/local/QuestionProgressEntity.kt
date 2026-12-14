package com.example.data.local

import androidx.room.Entity
import com.example.data.model.AnswerRecord
import com.example.data.model.EXAM_ID_2027

@Entity(
    tableName = "question_progress",
    primaryKeys = ["examId", "questionId"]
)
data class QuestionProgressEntity(
    val examId: String = EXAM_ID_2027,
    val questionId: Int,
    val selected: String? = null,
    val checked: Boolean = false,
    val errorTag: String? = null,
    val mastered: Boolean = false,
    val timeSpentSec: Int = 0,
    val eliminatedOptionsCsv: String = "",
    val flagged: Boolean = false,
    val srsIntervalDays: Int = 0,
    val srsEaseFactor: Double = 2.5,
    val srsRepetitions: Int = 0,
    val srsNextReviewEpochDay: Long? = null,
    val srsLastRatedAt: Long? = null
) {
    fun toDomain(): AnswerRecord = AnswerRecord(
        questionId = questionId,
        examId = examId,
        selected = selected,
        checked = checked,
        errorTag = errorTag,
        mastered = mastered,
        timeSpentSec = timeSpentSec,
        eliminatedOptions = eliminatedOptionsCsv
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet(),
        flagged = flagged,
        srsIntervalDays = srsIntervalDays,
        srsEaseFactor = srsEaseFactor,
        srsRepetitions = srsRepetitions,
        srsNextReviewEpochDay = srsNextReviewEpochDay,
        srsLastRatedAt = srsLastRatedAt
    )

    companion object {
        fun fromDomain(record: AnswerRecord): QuestionProgressEntity = QuestionProgressEntity(
            examId = record.examId,
            questionId = record.questionId,
            selected = record.selected,
            checked = record.checked,
            errorTag = record.errorTag,
            mastered = record.mastered,
            timeSpentSec = record.timeSpentSec,
            eliminatedOptionsCsv = record.eliminatedOptions.sorted().joinToString(","),
            flagged = record.flagged,
            srsIntervalDays = record.srsIntervalDays,
            srsEaseFactor = record.srsEaseFactor,
            srsRepetitions = record.srsRepetitions,
            srsNextReviewEpochDay = record.srsNextReviewEpochDay,
            srsLastRatedAt = record.srsLastRatedAt
        )
    }
}
