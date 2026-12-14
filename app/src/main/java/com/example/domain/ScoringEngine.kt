package com.example.domain

import com.example.data.model.AnalyticsOverview
import com.example.data.model.AnswerRecord
import com.example.data.model.AppPreferences
import com.example.data.model.ErrorCause
import com.example.data.model.ExamScoreSummary
import com.example.data.model.FormatAnalytics
import com.example.data.model.PerformanceQuadrant
import com.example.data.model.Question
import com.example.data.model.StudyMode
import com.example.data.model.TopicAnalytics
import com.example.data.model.YearAnalytics
import java.util.Locale

object ScoringEngine {

    private val ptBrLocale = Locale("pt", "BR")

    fun formatGrade4(value: Double): String = String.format(ptBrLocale, "%.4f", value)

    fun formatPercent(value: Double): String = String.format(ptBrLocale, "%.0f%%", value)

    fun formatMmSs(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val mins = safe / 60
        val secs = safe % 60
        return String.format(Locale.US, "%02d:%02d", mins, secs)
    }

    fun formatHhMmSs(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val hours = safe / 3600
        val mins = (safe % 3600) / 60
        val secs = safe % 60
        return String.format(Locale.US, "%02d:%02d:%02d", hours, mins, secs)
    }

    fun formatDurationLabel(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(60)
        val hours = safe / 3600
        val mins = (safe % 3600) / 60
        return when {
            hours > 0 && mins > 0 -> "${hours}h${mins.toString().padStart(2, '0')}"
            hours > 0 -> "${hours}h00"
            else -> "${mins} min"
        }
    }

    /**
     * Official EAOAP (DIRENS / CIAAR) weighted score calculation:
     * - GIT: weight 2, min 5.0000
     * - CE (ANS): weight 3, min 5.0000
     * - RED: Essay (weight 1, min 5.0000)
     * - Annulled (#) questions award full points to all candidates when exam is submitted
     * - Objective Partial Avg = (2*GIT + 3*CE) / 5
     * - Final Weighted Avg MF = (2*GIT + RED + 3*CE) / 6 (min 6.0000)
     */
    fun computeExamScore(
        questions: List<Question>,
        records: Map<String, AnswerRecord>,
        simulatedEssayGrade: Double,
        awardAllAnnulled: Boolean
    ): ExamScoreSummary {
        var gitCorrect = 0
        var ceCorrect = 0
        var gitAnswered = 0
        var ceAnswered = 0
        var gitTotal = 0
        var ceTotal = 0
        var totalTimeSec = 0

        for (q in questions) {
            val rec = records[q.globalKey]
            totalTimeSec += rec?.timeSpentSec ?: 0
            val hasSelection = rec?.selected != null
            val countedCorrect = when {
                q.isAnnulled && (awardAllAnnulled || hasSelection || rec?.checked == true) -> true
                !q.isAnnulled && rec?.selected == q.answer -> true
                else -> false
            }

            if (q.area == "GIT") {
                gitTotal++
                if (hasSelection || (q.isAnnulled && awardAllAnnulled)) gitAnswered++
                if (countedCorrect) gitCorrect++
            } else {
                ceTotal++
                if (hasSelection || (q.isAnnulled && awardAllAnnulled)) ceAnswered++
                if (countedCorrect) ceCorrect++
            }
        }

        val safeGitTotal = gitTotal.coerceAtLeast(1)
        val safeCeTotal = ceTotal.coerceAtLeast(1)
        val gitGrade = (gitCorrect.toDouble() / safeGitTotal) * 10.0
        val ceGrade = (ceCorrect.toDouble() / safeCeTotal) * 10.0
        val objectiveAvg = (2.0 * gitGrade + 3.0 * ceGrade) / 5.0
        val clampedEssay = simulatedEssayGrade.coerceIn(0.0, 10.0)
        val finalWeightedGrade = (2.0 * gitGrade + clampedEssay + 3.0 * ceGrade) / 6.0

        return ExamScoreSummary(
            gitCorrect = gitCorrect,
            ceCorrect = ceCorrect,
            gitTotal = gitTotal,
            ceTotal = ceTotal,
            gitAnswered = gitAnswered,
            ceAnswered = ceAnswered,
            gitGrade = gitGrade,
            ceGrade = ceGrade,
            objectiveAvg = objectiveAvg,
            simulatedEssayGrade = clampedEssay,
            finalWeightedGrade = finalWeightedGrade,
            isGitApproved = gitGrade >= 5.0,
            isCeApproved = ceGrade >= 5.0,
            isEssayApproved = clampedEssay >= 5.0,
            isFinalApproved = finalWeightedGrade >= 6.0,
            totalTimeSec = totalTimeSec
        )
    }

    /**
     * Computes topic breakdown for a submitted Simulado (or any question slice).
     * Excludes annulled items from accuracy penalty so candidates see real mastery per topic.
     */
    fun computeExamTopicBreakdown(
        questions: List<Question>,
        records: Map<String, AnswerRecord>
    ): List<TopicAnalytics> {
        return questions.groupBy { it.topic }.map { (topic, qs) ->
            val area = qs.first().area
            val validQs = qs.filterNot { it.isAnnulled }
            val answered = validQs.count { q -> records[q.globalKey]?.selected != null }
            val correct = validQs.count { q ->
                val rec = records[q.globalKey]
                rec?.selected != null && rec.selected == q.answer
            }
            val acc = if (answered > 0) (correct * 100.0) / answered else 0.0
            val avgT = if (answered > 0) {
                validQs.filter { records[it.globalKey]?.selected != null }
                    .sumOf { records[it.globalKey]?.timeSpentSec ?: 0 }
                    .toDouble() / answered
            } else 0.0

            val quadrant = classifyQuadrant(acc, avgT)
            TopicAnalytics(
                topic = topic,
                area = area,
                totalQuestions = validQs.size,
                answered = answered,
                correct = correct,
                accuracyPct = acc,
                avgTimeSec = avgT,
                quadrant = quadrant
            )
        }.sortedWith(
            compareBy<TopicAnalytics> { it.area != "CE" }
                .thenBy { it.accuracyPct }
                .thenBy { it.topic }
        )
    }

    fun computeAnalytics(
        questions: List<Question>,
        allExams: List<LoadedExam>,
        records: Map<String, AnswerRecord>,
        mode: StudyMode,
        examSubmitted: Boolean,
        simulatedEssayGrade: Double
    ): AnalyticsOverview {
        fun isEvaluatedValid(q: Question): Boolean {
            if (q.isAnnulled) return false
            val rec = records[q.globalKey] ?: return false
            return if (mode == StudyMode.EXAM && !examSubmitted) {
                false
            } else {
                rec.checked || (mode == StudyMode.EXAM && examSubmitted && rec.selected != null)
            }
        }

        val evaluatedQuestions = questions.filter(::isEvaluatedValid)
        val totalAnswered = evaluatedQuestions.size
        val totalCorrect = evaluatedQuestions.count { q ->
            records[q.globalKey]?.isCorrectFor(q) == true
        }
        val overallAccuracyPct = if (totalAnswered > 0) (totalCorrect * 100.0) / totalAnswered else 0.0
        val evaluatedTimeSum = evaluatedQuestions.sumOf { records[it.globalKey]?.timeSpentSec ?: 0 }
        val avgTimePerQuestionSec = if (totalAnswered > 0) evaluatedTimeSum.toDouble() / totalAnswered else 0.0

        val scoreSummary = computeExamScore(
            questions = questions,
            records = records,
            simulatedEssayGrade = simulatedEssayGrade,
            awardAllAnnulled = mode == StudyMode.EXAM && examSubmitted
        )

        // Accuracy by Year across ALL loaded exams (never penalizes annulled)
        val yearAnalytics = allExams.map { exam ->
            val validQs = exam.questions.filterNot { it.isAnnulled }
            val eval = validQs.filter { q ->
                val rec = records[q.globalKey]
                rec != null && rec.checked && rec.selected != null
            }
            val answered = eval.size
            val correct = eval.count { q -> records[q.globalKey]?.isCorrectFor(q) == true }
            val acc = if (answered > 0) (correct * 100.0) / answered else 0.0
            val gitEval = eval.filter { it.area == "GIT" }
            val ceEval = eval.filter { it.area == "CE" }
            val avgT = if (answered > 0) {
                eval.sumOf { records[it.globalKey]?.timeSpentSec ?: 0 }.toDouble() / answered
            } else 0.0

            YearAnalytics(
                examId = exam.metadata.examId,
                year = exam.metadata.year,
                displayTitle = exam.metadata.displayTitle,
                totalQuestions = validQs.size,
                answered = answered,
                correct = correct,
                accuracyPct = acc,
                gitAnswered = gitEval.size,
                gitCorrect = gitEval.count { q -> records[q.globalKey]?.isCorrectFor(q) == true },
                ceAnswered = ceEval.size,
                ceCorrect = ceEval.count { q -> records[q.globalKey]?.isCorrectFor(q) == true },
                avgTimeSec = avgT
            )
        }.sortedByDescending { it.year }

        // Topic analytics + Tempo x Acerto Matrix (annulled excluded from accuracy denominator)
        val topicGroups = questions.groupBy { it.topic }
        val topicAnalytics = topicGroups.map { (topic, qs) ->
            val area = qs.first().area
            val validInTopic = qs.filterNot { it.isAnnulled }
            val evalInTopic = validInTopic.filter(::isEvaluatedValid)
            val answered = evalInTopic.size
            val correct = evalInTopic.count { q -> records[q.globalKey]?.isCorrectFor(q) == true }
            val acc = if (answered > 0) (correct * 100.0) / answered else 0.0
            val avgT = if (answered > 0) {
                evalInTopic.sumOf { records[it.globalKey]?.timeSpentSec ?: 0 }.toDouble() / answered
            } else 0.0

            TopicAnalytics(
                topic = topic,
                area = area,
                totalQuestions = validInTopic.size,
                answered = answered,
                correct = correct,
                accuracyPct = acc,
                avgTimeSec = avgT,
                quadrant = classifyQuadrant(acc, avgT)
            )
        }.sortedWith(
            compareByDescending<TopicAnalytics> { it.answered > 0 }
                .thenBy { it.accuracyPct }
                .thenByDescending { it.avgTimeSec }
        )

        // Ranking of topics with highest error rate (at least 1 evaluated question)
        val weakestTopicsRanking = topicAnalytics
            .filter { it.answered > 0 && it.wrongCount > 0 }
            .sortedWith(
                compareByDescending<TopicAnalytics> { it.errorRatePct }
                    .thenByDescending { it.wrongCount }
                    .thenByDescending { it.avgTimeSec }
            )

        // Format analytics
        val formatAnalytics = questions.groupBy { it.format }.map { (format, qs) ->
            val eval = qs.filter(::isEvaluatedValid)
            val answered = eval.size
            val correct = eval.count { q -> records[q.globalKey]?.isCorrectFor(q) == true }
            val acc = if (answered > 0) (correct * 100.0) / answered else 0.0
            val avgT = if (answered > 0) {
                eval.sumOf { records[it.globalKey]?.timeSpentSec ?: 0 }.toDouble() / answered
            } else 0.0
            FormatAnalytics(format, answered, correct, acc, avgT)
        }.sortedByDescending { it.answered }

        // Root cause counts
        val causeCounts = linkedMapOf<ErrorCause, Int>()
        ErrorCause.entries.forEach { causeCounts[it] = 0 }
        evaluatedQuestions.forEach { q ->
            val rec = records[q.globalKey]
            if (rec != null && rec.isWrongFor(q)) {
                val cause = ErrorCause.fromKey(rec.errorTag)
                if (cause != null) {
                    causeCounts[cause] = (causeCounts[cause] ?: 0) + 1
                }
            }
        }

        val answeredTopics = topicAnalytics.filter { it.answered > 0 }
        val topBottleneck = answeredTopics
            .sortedWith(
                compareByDescending<TopicAnalytics> { it.quadrant == PerformanceQuadrant.CRITICAL }
                    .thenByDescending { it.errorRatePct }
                    .thenByDescending { it.avgTimeSec }
            )
            .firstOrNull { it.accuracyPct < 80.0 || it.avgTimeSec > AppPreferences.PACE_OVER_SECONDS }

        val actionPlan = buildActionPlan(
            answeredTopics = answeredTopics,
            causeCounts = causeCounts,
            avgTimeSec = avgTimePerQuestionSec,
            scoreSummary = scoreSummary,
            totalAnswered = totalAnswered
        )

        return AnalyticsOverview(
            totalQuestionsInScope = questions.count { !it.isAnnulled },
            totalAnswered = totalAnswered,
            totalCorrect = totalCorrect,
            overallAccuracyPct = overallAccuracyPct,
            avgTimePerQuestionSec = avgTimePerQuestionSec,
            scoreSummary = scoreSummary,
            yearAnalytics = yearAnalytics,
            topicAnalytics = topicAnalytics,
            weakestTopicsRanking = weakestTopicsRanking,
            formatAnalytics = formatAnalytics,
            errorCauseCounts = causeCounts,
            topBottleneckTopic = topBottleneck,
            actionPlan = actionPlan
        )
    }

    private fun classifyQuadrant(accuracyPct: Double, avgTimeSec: Double): PerformanceQuadrant {
        val isSlow = avgTimeSec > AppPreferences.PACE_OVER_SECONDS.toDouble()
        val isInaccurate = accuracyPct < 70.0
        return when {
            isSlow && isInaccurate -> PerformanceQuadrant.CRITICAL
            !isSlow && isInaccurate -> PerformanceQuadrant.FAST_INACCURATE
            isSlow && !isInaccurate -> PerformanceQuadrant.SLOW_ACCURATE
            else -> PerformanceQuadrant.MASTERED
        }
    }

    private fun buildActionPlan(
        answeredTopics: List<TopicAnalytics>,
        causeCounts: Map<ErrorCause, Int>,
        avgTimeSec: Double,
        scoreSummary: ExamScoreSummary,
        totalAnswered: Int
    ): List<String> {
        if (totalAnswered == 0) {
            return listOf(
                "Resolva ao menos 10 questões (preferencialmente misturando GIT e Especialidade ANS) para destravar a matriz Tempo × Acerto.",
                "Classifique a causa de cada erro no feedback imediato para identificar se o gargalo é base teórica ou pegadinha da banca CIAAR."
            )
        }

        val steps = mutableListOf<String>()

        val criticals = answeredTopics.filter { it.quadrant == PerformanceQuadrant.CRITICAL }
        if (criticals.isNotEmpty()) {
            val names = criticals.take(3).joinToString(", ") { it.topic }
            steps.add("Prioridade Crítica (Lento e Impreciso): ataque primeiro $names — revisão ativa no Caderno de Erros SM-2 com limite de 3 min por questão.")
        }

        val ceTopicsLow = answeredTopics.filter { it.area == "CE" && it.accuracyPct < 70.0 }
        if (ceTopicsLow.isNotEmpty()) {
            val names = ceTopicsLow.take(2).joinToString(", ") { it.topic }
            steps.add("Alavanca Peso 3 (ANS): recuperar acertos em $names gera o maior impacto na Média Final do edital EAOAP.")
        }

        val topCause = causeCounts.entries.filter { it.value > 0 }.maxByOrNull { it.value }
        if (topCause != null) {
            val guidance = when (topCause.key) {
                ErrorCause.CONCEITO -> "Lacuna Conceitual (${topCause.value}x): faça sínteses curtas dos conceitos de cada questão errada e revise nos intervalos SM-2."
                ErrorCause.PEGADINHA -> "Pegadinha / Leitura (${topCause.value}x): use o risco de eliminação nas alternativas e sublinhe mentalmente termos como 'INCORRETA', 'EXCETO' e 'PORQUE'."
                ErrorCause.CHUTE -> "Chute / Dúvida (${topCause.value}x): elimine 2 distratores antes de escolher e marque a questão para revisão espaçada."
                ErrorCause.DESATENCAO -> "Desatenção / Tempo (${topCause.value}x): monitore o cronômetro por questão (meta ≤ 4:00) e evite apressar a conferência final."
            }
            steps.add("Padrão Dominante de Erro — $guidance")
        }

        if (avgTimeSec > AppPreferences.PACE_OVER_SECONDS) {
            steps.add("Ritmo Acima da Meta (${formatMmSs(avgTimeSec.toInt())}/questão): treine pular itens longos de Assertivas (I–V) e voltar na segunda passagem do simulado.")
        } else if (scoreSummary.ceGrade < 5.0 || scoreSummary.gitGrade < 5.0) {
            steps.add("Meta Mínima do Edital: garanta nota ≥ 5,0000 em GIT (50%+) e em ANS (50%+) para evitar eliminação direta.")
        } else {
            steps.add("Consolidação Competitiva: mantenha as revisões vencidas hoje em dia no Caderno SM-2 e pratique 1 redação dissertativa cronometrada por semana.")
        }

        return steps
    }

    fun buildDiagnosticClipboardReport(
        overview: AnalyticsOverview,
        scopeTitle: String
    ): String = buildString {
        appendLine("=== DIAGNÓSTICO MENTOR ${scopeTitle.uppercase()} ===")
        appendLine("Questões válidas avaliadas: ${overview.totalAnswered}/${overview.totalQuestionsInScope} | Precisão geral: ${formatPercent(overview.overallAccuracyPct)}")
        appendLine("Tempo médio por questão: ${formatMmSs(overview.avgTimePerQuestionSec.toInt())} (meta CIAAR: ≤ 04:00)")
        appendLine()
        if (overview.yearAnalytics.isNotEmpty()) {
            appendLine("TAXA DE ACERTO POR ANO:")
            overview.yearAnalytics.forEach { y ->
                appendLine("• ${y.displayTitle}: ${y.correct}/${y.answered} (${formatPercent(y.accuracyPct)}) · GIT ${y.gitCorrect}/${y.gitAnswered} | ANS ${y.ceCorrect}/${y.ceAnswered}")
            }
            appendLine()
        }
        appendLine("PROJEÇÃO EDITAL EAOAP:")
        appendLine("• GIT (Peso 2): ${overview.scoreSummary.gitCorrect}/${overview.scoreSummary.gitTotal} → ${formatGrade4(overview.scoreSummary.gitGrade)}")
        appendLine("• ANS (Peso 3): ${overview.scoreSummary.ceCorrect}/${overview.scoreSummary.ceTotal} → ${formatGrade4(overview.scoreSummary.ceGrade)}")
        appendLine("• Média Objetiva (2·GIT + 3·CE)/5: ${formatGrade4(overview.scoreSummary.objectiveAvg)}")
        appendLine("• Média Final c/ Redação ${formatGrade4(overview.scoreSummary.simulatedEssayGrade)}: ${formatGrade4(overview.scoreSummary.finalWeightedGrade)}")
        appendLine()
        if (overview.weakestTopicsRanking.isNotEmpty()) {
            appendLine("TOP TÓPICOS COM MAIOR TAXA DE ERRO:")
            overview.weakestTopicsRanking.take(8).forEachIndexed { idx, t ->
                appendLine("${idx + 1}. [${t.area}] ${t.topic}: ${formatPercent(t.errorRatePct)} erro (${t.wrongCount}/${t.answered}) · ${formatMmSs(t.avgTimeSec.toInt())}/q")
            }
            appendLine()
        }
        appendLine("PLANO DE AÇÃO PRIORITÁRIO:")
        overview.actionPlan.forEachIndexed { idx, item ->
            appendLine("${idx + 1}. $item")
        }
    }
}
