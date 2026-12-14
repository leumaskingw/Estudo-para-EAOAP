package com.example.domain

import com.example.data.model.AnswerRecord
import com.example.data.model.SrsRating
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object SrsEngine {

    private const val MILLIS_PER_DAY = 86_400_000L

    fun todayEpochDay(): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val utcOffset = cal.timeZone.getOffset(cal.timeInMillis)
        return (cal.timeInMillis + utcOffset) / MILLIS_PER_DAY
    }

    fun previewNextIntervalDays(record: AnswerRecord, rating: SrsRating): Int {
        val current = record.srsIntervalDays
        return when (rating) {
            SrsRating.HARD -> 1
            SrsRating.GOOD -> when {
                current < 1 || record.srsRepetitions == 0 -> 1
                current < 3 -> 3
                current < 7 -> 7
                else -> 15
            }
            SrsRating.EASY -> when {
                current < 3 -> 3
                current < 7 -> 7
                else -> 15
            }
        }
    }

    fun applyRating(record: AnswerRecord, rating: SrsRating, nowMillis: Long = System.currentTimeMillis()): AnswerRecord {
        val today = todayEpochDay()
        val nextInterval = previewNextIntervalDays(record, rating)
        val (newReps, newEase) = when (rating) {
            SrsRating.HARD -> 0 to (record.srsEaseFactor - 0.20).coerceAtLeast(1.30)
            SrsRating.GOOD -> (record.srsRepetitions + 1) to (record.srsEaseFactor + 0.05).coerceAtMost(2.80)
            SrsRating.EASY -> (record.srsRepetitions + 2) to (record.srsEaseFactor + 0.15).coerceAtMost(3.00)
        }
        return record.copy(
            srsIntervalDays = nextInterval,
            srsEaseFactor = newEase,
            srsRepetitions = newReps,
            srsNextReviewEpochDay = today + nextInterval,
            srsLastRatedAt = nowMillis,
            mastered = if (rating == SrsRating.HARD) false else record.mastered
        )
    }

    fun isDueToday(record: AnswerRecord, today: Long = todayEpochDay()): Boolean {
        if (record.mastered) return false
        val next = record.srsNextReviewEpochDay ?: return true
        return next <= today
    }

    fun formatReviewLabel(nextReviewEpochDay: Long?, today: Long = todayEpochDay()): String {
        if (nextReviewEpochDay == null) return "Revisar hoje (novo)"
        val diff = nextReviewEpochDay - today
        return when {
            diff < 0 -> "Atrasada há ${-diff}d"
            diff == 0L -> "Revisar hoje"
            diff == 1L -> "Amanhã (${formatEpochDayShort(nextReviewEpochDay)})"
            else -> "Em ${diff}d (${formatEpochDayShort(nextReviewEpochDay)})"
        }
    }

    private fun formatEpochDayShort(epochDay: Long): String {
        val cal = Calendar.getInstance()
        val utcOffset = cal.timeZone.getOffset(System.currentTimeMillis())
        cal.timeInMillis = epochDay * MILLIS_PER_DAY - utcOffset + (12 * 3600_000L)
        val fmt = SimpleDateFormat("dd/MM", Locale("pt", "BR"))
        return fmt.format(cal.time)
    }
}
