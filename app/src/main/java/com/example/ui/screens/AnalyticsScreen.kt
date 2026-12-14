package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.AnalyticsOverview
import com.example.data.model.AppPreferences
import com.example.data.model.ErrorCause
import com.example.data.model.PerformanceQuadrant
import com.example.data.model.TopicAnalytics
import com.example.data.model.YearAnalytics
import com.example.domain.ScoringEngine
import com.example.ui.AdaptiveLayoutSpec
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalMentorColors
import kotlin.math.hypot

@Composable
fun AnalyticsScreen(
    scopeTitle: String,
    scopeSubtitle: String,
    activeScope: String,
    overview: AnalyticsOverview,
    layoutSpec: AdaptiveLayoutSpec,
    onSelectExamScope: (String) -> Unit,
    onTrainWeakPoints: () -> Unit,
    onPracticeTopic: (String) -> Unit,
    onCopyDiagnostic: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalMentorColors.current
    val answeredTopics = remember(overview) { overview.topicAnalytics.filter { it.answered > 0 } }
    var selectedTopic by remember(answeredTopics) { mutableStateOf(answeredTopics.firstOrNull()) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 1280.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = layoutSpec.contentHorizontalPadding, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header + Prominent "Treinar meus pontos fracos" CTA
            if (layoutSpec.isTabletOrLarge) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Painel de Desempenho & Padrões CIAAR",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Text(
                            text = "${overview.totalAnswered}/${overview.totalQuestionsInScope} questões válidas avaliadas · $scopeSubtitle",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onTrainWeakPoints,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("train_weak_points_button")
                        ) {
                            Icon(Icons.Default.FitnessCenter, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Treinar meus pontos fracos")
                        }
                        OutlinedButton(
                            onClick = {
                                val report = ScoringEngine.buildDiagnosticClipboardReport(overview, scopeTitle)
                                onCopyDiagnostic(report)
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("copy_diagnostic_button")
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copiar Relatório")
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column {
                        Text(
                            text = "Painel de Desempenho",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Text(
                            text = "${overview.totalAnswered}/${overview.totalQuestionsInScope} válidas avaliadas · $scopeSubtitle",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = onTrainWeakPoints,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("train_weak_points_button")
                    ) {
                        Icon(Icons.Default.FitnessCenter, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Treinar meus pontos fracos")
                    }
                    OutlinedButton(
                        onClick = {
                            val report = ScoringEngine.buildDiagnosticClipboardReport(overview, scopeTitle)
                            onCopyDiagnostic(report)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp)
                            .testTag("copy_diagnostic_button")
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Copiar Relatório de Desempenho")
                    }
                }
            }

            // Accuracy by Year (EAOAP 2027 vs EAOAP 2026 + any future exam in EXAMS)
            if (overview.yearAnalytics.isNotEmpty()) {
                AccuracyByYearCard(
                    yearAnalytics = overview.yearAnalytics,
                    activeScope = activeScope,
                    onSelectExamScope = onSelectExamScope
                )
            }

            // KPI Strip: 4-column row on Xiaomi Pad 7, 2x2 on phones
            val ceSub = "${overview.scoreSummary.ceCorrect}/${overview.scoreSummary.ceTotal} · mín. 5,0000"
            val gitSub = "${overview.scoreSummary.gitCorrect}/${overview.scoreSummary.gitTotal} · mín. 5,0000"
            if (layoutSpec.isTabletOrLarge) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        label = "ANS (Peso 3)",
                        value = ScoringEngine.formatGrade4(overview.scoreSummary.ceGrade),
                        sub = ceSub,
                        accent = if (overview.scoreSummary.isCeApproved) ext.success else ext.danger,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        label = "GIT (Peso 2)",
                        value = ScoringEngine.formatGrade4(overview.scoreSummary.gitGrade),
                        sub = gitSub,
                        accent = if (overview.scoreSummary.isGitApproved) ext.success else ext.danger,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        label = "Precisão & Ritmo",
                        value = ScoringEngine.formatPercent(overview.overallAccuracyPct),
                        sub = "Média ${ScoringEngine.formatMmSs(overview.avgTimePerQuestionSec.toInt())}/q (≤ 4:00)",
                        accent = if (overview.avgTimePerQuestionSec <= AppPreferences.PACE_OVER_SECONDS) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            ext.warning
                        },
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        label = "Maior Gargalo",
                        value = overview.topBottleneckTopic?.topic ?: "Sem gargalos",
                        sub = overview.topBottleneckTopic?.let {
                            "${ScoringEngine.formatPercent(it.errorRatePct)} erro · ${ScoringEngine.formatMmSs(it.avgTimeSec.toInt())}/q"
                        } ?: "Continue resolvendo",
                        accent = if (overview.topBottleneckTopic?.quadrant == PerformanceQuadrant.CRITICAL) {
                            ext.danger
                        } else {
                            ext.info
                        },
                        smallValue = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        label = "ANS (Peso 3)",
                        value = ScoringEngine.formatGrade4(overview.scoreSummary.ceGrade),
                        sub = ceSub,
                        accent = if (overview.scoreSummary.isCeApproved) ext.success else ext.danger,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        label = "GIT (Peso 2)",
                        value = ScoringEngine.formatGrade4(overview.scoreSummary.gitGrade),
                        sub = gitSub,
                        accent = if (overview.scoreSummary.isGitApproved) ext.success else ext.danger,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        label = "Precisão & Ritmo",
                        value = ScoringEngine.formatPercent(overview.overallAccuracyPct),
                        sub = "Média ${ScoringEngine.formatMmSs(overview.avgTimePerQuestionSec.toInt())}/q (≤ 4:00)",
                        accent = if (overview.avgTimePerQuestionSec <= AppPreferences.PACE_OVER_SECONDS) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            ext.warning
                        },
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        label = "Maior Gargalo",
                        value = overview.topBottleneckTopic?.topic ?: "Sem gargalos",
                        sub = overview.topBottleneckTopic?.let {
                            "${ScoringEngine.formatPercent(it.errorRatePct)} erro · ${ScoringEngine.formatMmSs(it.avgTimeSec.toInt())}/q"
                        } ?: "Continue resolvendo",
                        accent = if (overview.topBottleneckTopic?.quadrant == PerformanceQuadrant.CRITICAL) {
                            ext.danger
                        } else {
                            ext.info
                        },
                        smallValue = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Main Dashboard Body: Two-pane side-by-side on Xiaomi Pad 7 landscape, stacked on portrait/phone
            if (layoutSpec.useTwoPaneLayout) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1.15f),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        WeakestTopicsRankingCard(
                            weakestTopics = overview.weakestTopicsRanking,
                            onPracticeTopic = onPracticeTopic,
                            onTrainWeakPoints = onTrainWeakPoints
                        )
                        TimeAccuracyMatrixCard(
                            answeredTopics = answeredTopics,
                            selectedTopic = selectedTopic,
                            chartHeight = 280.dp,
                            onSelectTopic = { selectedTopic = it },
                            onPracticeTopic = onPracticeTopic
                        )
                        TopicPerformanceCard(
                            answeredTopics = answeredTopics,
                            onPracticeTopic = onPracticeTopic
                        )
                    }
                    Column(
                        modifier = Modifier.weight(0.85f),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ActionPlanCard(actionPlan = overview.actionPlan)
                        ErrorCauseChartCard(errorCauseCounts = overview.errorCauseCounts)
                        FormatBreakdownCard(overview = overview)
                    }
                }
            } else {
                WeakestTopicsRankingCard(
                    weakestTopics = overview.weakestTopicsRanking,
                    onPracticeTopic = onPracticeTopic,
                    onTrainWeakPoints = onTrainWeakPoints
                )
                TimeAccuracyMatrixCard(
                    answeredTopics = answeredTopics,
                    selectedTopic = selectedTopic,
                    chartHeight = 230.dp,
                    onSelectTopic = { selectedTopic = it },
                    onPracticeTopic = onPracticeTopic
                )
                ActionPlanCard(actionPlan = overview.actionPlan)
                ErrorCauseChartCard(errorCauseCounts = overview.errorCauseCounts)
                TopicPerformanceCard(
                    answeredTopics = answeredTopics,
                    onPracticeTopic = onPracticeTopic
                )
                FormatBreakdownCard(overview = overview)
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun AccuracyByYearCard(
    yearAnalytics: List<YearAnalytics>,
    activeScope: String,
    onSelectExamScope: (String) -> Unit
) {
    val ext = LocalMentorColors.current
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("accuracy_by_year_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Taxa de Acerto por Ano (Comparativo Multi-Prova)",
                style = MaterialTheme.typography.titleMedium
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                yearAnalytics.forEach { y ->
                    val isSelected = activeScope == y.examId
                    val barColor = when {
                        y.answered == 0 -> MaterialTheme.colorScheme.outline
                        y.accuracyPct >= 75.0 -> ext.success
                        y.accuracyPct >= 50.0 -> ext.warning
                        else -> ext.danger
                    }
                    Surface(
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectExamScope(y.examId) }
                            .testTag("year_analytics_${y.year}")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = y.displayTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (y.answered == 0) "—" else ScoringEngine.formatPercent(y.accuracyPct),
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = barColor
                                )
                            }
                            LinearProgressIndicator(
                                progress = { (y.accuracyPct / 100.0).toFloat().coerceIn(0f, 1f) },
                                color = barColor,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                            Text(
                                text = "Avaliadas: ${y.answered}/${y.totalQuestions} · Acertos: ${y.correct}",
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "GIT ${y.gitCorrect}/${y.gitAnswered} · ANS ${y.ceCorrect}/${y.ceAnswered}",
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeakestTopicsRankingCard(
    weakestTopics: List<TopicAnalytics>,
    onPracticeTopic: (String) -> Unit,
    onTrainWeakPoints: () -> Unit
) {
    val ext = LocalMentorColors.current
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("weakest_topics_ranking_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.TrendingDown,
                        contentDescription = null,
                        tint = ext.danger,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Ranking: Tópicos com Maior Taxa de Erro",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                if (weakestTopics.isNotEmpty()) {
                    TextButton(onClick = onTrainWeakPoints) {
                        Text("Treinar")
                    }
                }
            }

            if (weakestTopics.isEmpty()) {
                Text(
                    text = "Nenhum tópico com erros registrados ainda. Resolva e confirme questões para gerar o ranking de pontos fracos.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                weakestTopics.take(8).forEachIndexed { idx, t ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onPracticeTopic(t.topic) }
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            color = ext.dangerContainer,
                            shape = CircleShape,
                            modifier = Modifier.size(26.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${idx + 1}",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.danger
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "[${t.area}] ${t.topic}",
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1
                            )
                            Text(
                                text = "${t.wrongCount} erro(s) em ${t.answered} avaliadas · Acerto ${ScoringEngine.formatPercent(t.accuracyPct)} · ${ScoringEngine.formatMmSs(t.avgTimeSec.toInt())}/q",
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            color = ext.dangerContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "${ScoringEngine.formatPercent(t.errorRatePct)} erro",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.danger,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    if (idx < minOf(weakestTopics.size, 8) - 1) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionPlanCard(actionPlan: List<String>) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Insights,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Plano de Ação Prioritário do Mentor",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            actionPlan.forEachIndexed { idx, step ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = CircleShape,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "${idx + 1}",
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = step,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun TopicPerformanceCard(
    answeredTopics: List<TopicAnalytics>,
    onPracticeTopic: (String) -> Unit
) {
    val ext = LocalMentorColors.current
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Desempenho Geral por Tópico",
                style = MaterialTheme.typography.titleMedium
            )
            if (answeredTopics.isEmpty()) {
                Text(
                    text = "Confirme questões no modo Estudo ou entregue um Simulado para ver o ranking por tópico.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                answeredTopics.forEach { t ->
                    val barColor = when (t.quadrant) {
                        PerformanceQuadrant.CRITICAL -> ext.danger
                        PerformanceQuadrant.FAST_INACCURATE -> ext.warning
                        PerformanceQuadrant.SLOW_ACCURATE -> ext.info
                        PerformanceQuadrant.MASTERED -> ext.success
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onPracticeTopic(t.topic) }
                            .padding(vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "[${t.area}] ${t.topic}",
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${t.correct}/${t.answered} (${ScoringEngine.formatPercent(t.accuracyPct)}) · ${ScoringEngine.formatMmSs(t.avgTimeSec.toInt())}",
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = barColor
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { (t.accuracyPct / 100.0).toFloat().coerceIn(0f, 1f) },
                            color = barColor,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FormatBreakdownCard(overview: AnalyticsOverview) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Desempenho por Formato da Banca CIAAR",
                style = MaterialTheme.typography.titleMedium
            )
            overview.formatAnalytics.forEach { fmt ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = fmt.format,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = if (fmt.answered == 0) {
                            "0 avaliadas"
                        } else {
                            "${fmt.correct}/${fmt.answered} (${ScoringEngine.formatPercent(fmt.accuracyPct)}) · ${ScoringEngine.formatMmSs(fmt.avgTimeSec.toInt())}/q"
                        },
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TimeAccuracyMatrixCard(
    answeredTopics: List<TopicAnalytics>,
    selectedTopic: TopicAnalytics?,
    chartHeight: Dp,
    onSelectTopic: (TopicAnalytics) -> Unit,
    onPracticeTopic: (String) -> Unit
) {
    val ext = LocalMentorColors.current
    val outlineColor = MaterialTheme.colorScheme.outline
    val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("time_accuracy_matrix_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Matriz Tempo Médio × Taxa de Acerto",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "Referência CIAAR: 04:00/questão e 70% de acerto. Toque nos pontos para inspecionar gargalos críticos.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                QuadrantBadge(color = ext.danger, text = "Crítico (>4m & <70%)")
                QuadrantBadge(color = ext.warning, text = "Rápido & Impreciso")
                QuadrantBadge(color = ext.info, text = "Lento & Preciso")
                QuadrantBadge(color = ext.success, text = "Excelência (≤4m & ≥70%)")
            }

            if (answeredTopics.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Responda e confirme questões para plotar seus tópicos nos 4 quadrantes.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            } else {
                val maxTime = remember(answeredTopics) {
                    maxOf(360.0, (answeredTopics.maxOfOrNull { it.avgTimeSec } ?: 300.0) * 1.15)
                }
                val criticalCount = answeredTopics.count { it.quadrant == PerformanceQuadrant.CRITICAL }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(chartHeight)
                        .clip(RoundedCornerShape(12.dp))
                        .background(surfaceVariant.copy(alpha = 0.25f))
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp)
                            .pointerInput(answeredTopics, maxTime) {
                                detectTapGestures { tapOffset ->
                                    val w = size.width.toFloat()
                                    val h = size.height.toFloat()
                                    val nearest = answeredTopics.minByOrNull { t ->
                                        val px = ((t.avgTimeSec / maxTime).toFloat().coerceIn(0.03f, 0.97f)) * w
                                        val py = (1f - (t.accuracyPct / 100.0).toFloat().coerceIn(0.03f, 0.97f)) * h
                                        hypot(px - tapOffset.x, py - tapOffset.y)
                                    }
                                    if (nearest != null) onSelectTopic(nearest)
                                }
                            }
                    ) {
                        val w = size.width
                        val h = size.height
                        val xRef = ((240.0 / maxTime).toFloat()).coerceIn(0.15f, 0.85f) * w
                        val yRef = (1f - 0.70f) * h

                        drawRect(color = ext.success.copy(alpha = 0.09f), topLeft = Offset(0f, 0f), size = Size(xRef, yRef))
                        drawRect(color = ext.info.copy(alpha = 0.08f), topLeft = Offset(xRef, 0f), size = Size(w - xRef, yRef))
                        drawRect(color = ext.warning.copy(alpha = 0.09f), topLeft = Offset(0f, yRef), size = Size(xRef, h - yRef))
                        drawRect(color = ext.danger.copy(alpha = 0.14f), topLeft = Offset(xRef, yRef), size = Size(w - xRef, h - yRef))

                        val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                        drawLine(color = outlineColor, start = Offset(xRef, 0f), end = Offset(xRef, h), strokeWidth = 2f, pathEffect = dash)
                        drawLine(color = outlineColor, start = Offset(0f, yRef), end = Offset(w, yRef), strokeWidth = 2f, pathEffect = dash)

                        answeredTopics.forEach { t ->
                            val px = ((t.avgTimeSec / maxTime).toFloat().coerceIn(0.04f, 0.96f)) * w
                            val py = (1f - (t.accuracyPct / 100.0).toFloat().coerceIn(0.04f, 0.96f)) * h
                            val color = when (t.quadrant) {
                                PerformanceQuadrant.CRITICAL -> ext.danger
                                PerformanceQuadrant.FAST_INACCURATE -> ext.warning
                                PerformanceQuadrant.SLOW_ACCURATE -> ext.info
                                PerformanceQuadrant.MASTERED -> ext.success
                            }
                            val isSelected = selectedTopic?.topic == t.topic
                            if (isSelected) {
                                drawCircle(color = color.copy(alpha = 0.25f), radius = 22f, center = Offset(px, py))
                            }
                            drawCircle(color = color, radius = if (isSelected) 12f else 9f, center = Offset(px, py))
                            drawCircle(color = Color.White, radius = if (isSelected) 4.5f else 3f, center = Offset(px, py))
                        }
                    }

                    Text(
                        text = "100% ↑ Excelência",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.success,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                    )
                    Text(
                        text = "CRÍTICO (>4:00 · <70%)",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = ext.danger,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                    )
                }

                if (criticalCount > 0) {
                    Surface(
                        color = ext.dangerContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = ext.danger, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "$criticalCount tópico(s) no quadrante CRÍTICO (lento e impreciso). Priorize-os na revisão espaçada.",
                                style = MaterialTheme.typography.labelMedium,
                                color = ext.danger
                            )
                        }
                    }
                }

                selectedTopic?.let { t ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "[${t.area}] ${t.topic}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "${t.quadrant.label} · ${t.correct}/${t.answered} (${ScoringEngine.formatPercent(t.accuracyPct)}) · ${ScoringEngine.formatMmSs(t.avgTimeSec.toInt())}/q",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(onClick = { onPracticeTopic(t.topic) }) {
                                Text("Praticar")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ErrorCauseChartCard(errorCauseCounts: Map<ErrorCause, Int>) {
    val ext = LocalMentorColors.current
    val total = errorCauseCounts.values.sum()
    val colors = mapOf(
        ErrorCause.CONCEITO to ext.danger,
        ErrorCause.PEGADINHA to ext.warning,
        ErrorCause.CHUTE to ext.info,
        ErrorCause.DESATENCAO to MaterialTheme.colorScheme.secondary
    )

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Causa Raiz dos Erros",
                style = MaterialTheme.typography.titleMedium
            )
            if (total == 0) {
                Text(
                    text = "Ao errar uma questão, classifique a causa (Conceito, Pegadinha, Chute ou Desatenção) para mapear seu padrão.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier.size(110.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            var startAngle = -90f
                            ErrorCause.entries.forEach { cause ->
                                val count = errorCauseCounts[cause] ?: 0
                                if (count > 0) {
                                    val sweep = (count.toFloat() / total.toFloat()) * 360f
                                    drawArc(
                                        color = colors[cause] ?: Color.Gray,
                                        startAngle = startAngle,
                                        sweepAngle = sweep,
                                        useCenter = false,
                                        style = Stroke(width = 22f, cap = StrokeCap.Butt)
                                    )
                                    startAngle += sweep
                                }
                            }
                        }
                        Text(
                            text = "$total",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleLarge
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ErrorCause.entries.forEach { cause ->
                            val count = errorCauseCounts[cause] ?: 0
                            val pct = if (total > 0) (count * 100.0) / total else 0.0
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(colors[cause] ?: Color.Gray)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = cause.label,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                Text(
                                    text = "$count (${ScoringEngine.formatPercent(pct)})",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiCard(
    label: String,
    value: String,
    sub: String,
    accent: Color,
    smallValue: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                fontFamily = if (smallValue) null else JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                style = if (smallValue) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleLarge,
                color = accent,
                maxLines = 2
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun QuadrantBadge(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
