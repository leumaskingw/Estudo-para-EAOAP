package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.AnswerRecord
import com.example.data.model.ExamScoreSummary
import com.example.data.model.Question
import com.example.data.model.TopicAnalytics
import com.example.domain.ScoringEngine
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalMentorColors
import kotlin.math.roundToInt

@Composable
fun ExamAnswerSheetDialog(
    scopeTitle: String,
    answerKeyNotice: String,
    isAllExamsScope: Boolean,
    questions: List<Question>,
    records: Map<String, AnswerRecord>,
    simulatedEssayGrade: Double,
    onEssayGradeChange: (Double) -> Unit,
    onJumpToQuestion: (String) -> Unit,
    onRestartExam: () -> Unit,
    onDismiss: () -> Unit
) {
    val ext = LocalMentorColors.current
    val summary = remember(questions, records, simulatedEssayGrade) {
        ScoringEngine.computeExamScore(
            questions = questions,
            records = records,
            simulatedEssayGrade = simulatedEssayGrade,
            awardAllAnnulled = true
        )
    }
    val topicBreakdown = remember(questions, records) {
        ScoringEngine.computeExamTopicBreakdown(questions, records)
    }
    val hasGitAnnulled = remember(questions) { questions.any { it.area == "GIT" && it.isAnnulled } }
    val hasCeAnnulled = remember(questions) { questions.any { it.area == "CE" && it.isAnnulled } }

    var selectedSection by remember { mutableStateOf("ALL") }

    val displayedQuestions = remember(questions, selectedSection) {
        when (selectedSection) {
            "GIT" -> questions.filter { it.area == "GIT" }
            "CE" -> questions.filter { it.area == "CE" }
            else -> questions
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 18.dp),
            contentAlignment = Alignment.Center
        ) {
            val isWideDialog = maxWidth >= 760.dp

            Surface(
                color = MaterialTheme.colorScheme.background,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth()
                    .widthIn(max = 1080.dp)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Header
                    Surface(
                        color = ext.headerNavy,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Relatório & Cartão-Resposta · $scopeTitle",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ext.headerOnNavy
                                )
                                Text(
                                    text = "Gabarito Definitivo ($answerKeyNotice)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.headerOnNavy.copy(alpha = 0.8f)
                                )
                            }
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("close_answer_sheet_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Fechar cartão-resposta",
                                    tint = ext.headerOnNavy
                                )
                            }
                        }
                    }

                    if (isWideDialog) {
                        // Two-pane tablet Cartão-Resposta (Xiaomi Pad 7 landscape)
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(0.44f)
                                    .fillMaxHeight()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ScoreFormulaCard(
                                    hasGitAnnulled = hasGitAnnulled,
                                    hasCeAnnulled = hasCeAnnulled,
                                    summary = summary,
                                    simulatedEssayGrade = simulatedEssayGrade,
                                    onEssayGradeChange = onEssayGradeChange
                                )
                            }

                            Column(
                                modifier = Modifier
                                    .weight(0.56f)
                                    .fillMaxHeight(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SectionFilterRow(
                                    selectedSection = selectedSection,
                                    totalQuestions = questions.size,
                                    gitTotal = summary.gitTotal,
                                    ceTotal = summary.ceTotal,
                                    onSelect = { selectedSection = it }
                                )
                                if (selectedSection == "TOPICS") {
                                    LazyColumn(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        items(topicBreakdown, key = { "${it.area}_${it.topic}" }) { topic ->
                                            SimuladoTopicRow(topic = topic)
                                        }
                                    }
                                } else {
                                    AnswerTableHeader()
                                    LazyColumn(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        items(displayedQuestions, key = { it.globalKey }) { q ->
                                            AnswerComparisonRow(
                                                question = q,
                                                showYear = isAllExamsScope,
                                                record = records[q.globalKey],
                                                onClick = {
                                                    onDismiss()
                                                    onJumpToQuestion(q.globalKey)
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // Single-column compact & portrait tablet layout
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            item { Spacer(modifier = Modifier.height(6.dp)) }
                            item {
                                ScoreFormulaCard(
                                    hasGitAnnulled = hasGitAnnulled,
                                    hasCeAnnulled = hasCeAnnulled,
                                    summary = summary,
                                    simulatedEssayGrade = simulatedEssayGrade,
                                    onEssayGradeChange = onEssayGradeChange
                                )
                            }
                            item {
                                SectionFilterRow(
                                    selectedSection = selectedSection,
                                    totalQuestions = questions.size,
                                    gitTotal = summary.gitTotal,
                                    ceTotal = summary.ceTotal,
                                    onSelect = { selectedSection = it }
                                )
                            }
                            if (selectedSection == "TOPICS") {
                                items(topicBreakdown, key = { "${it.area}_${it.topic}" }) { topic ->
                                    SimuladoTopicRow(topic = topic)
                                }
                            } else {
                                item { AnswerTableHeader() }
                                items(displayedQuestions, key = { it.globalKey }) { q ->
                                    AnswerComparisonRow(
                                        question = q,
                                        showYear = isAllExamsScope,
                                        record = records[q.globalKey],
                                        onClick = {
                                            onDismiss()
                                            onJumpToQuestion(q.globalKey)
                                        }
                                    )
                                }
                            }
                            item { Spacer(modifier = Modifier.height(8.dp)) }
                        }
                    }

                    // Footer actions
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onRestartExam,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("restart_exam_button")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Novo Simulado")
                            }
                            Button(
                                onClick = onDismiss,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Revisar Questões")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScoreFormulaCard(
    hasGitAnnulled: Boolean,
    hasCeAnnulled: Boolean,
    summary: ExamScoreSummary,
    simulatedEssayGrade: Double,
    onEssayGradeChange: (Double) -> Unit
) {
    val ext = LocalMentorColors.current
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            val statusColor = if (summary.isOverallApproved) ext.success else ext.danger
            val statusBg = if (summary.isOverallApproved) ext.successContainer else ext.dangerContainer
            Surface(
                color = statusBg,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (summary.isOverallApproved) Icons.Default.CheckCircle else Icons.Default.Warning,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (summary.isOverallApproved) {
                            "APROVADO NA PROJEÇÃO DO EDITAL (MF ≥ 6,0000 e provas ≥ 5,0000)"
                        } else {
                            "ABAIXO DO CORTE DO EDITAL (mín. 5,0000 em GIT/CE/RED e MF ≥ 6,0000)"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = statusColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ScoreMiniBox(
                    title = "GIT (Peso 2)",
                    value = ScoringEngine.formatGrade4(summary.gitGrade),
                    sub = if (hasGitAnnulled) {
                        "${summary.gitCorrect}/${summary.gitTotal} (incl. #)"
                    } else {
                        "${summary.gitCorrect}/${summary.gitTotal} acertos"
                    },
                    ok = summary.isGitApproved,
                    modifier = Modifier.weight(1f)
                )
                ScoreMiniBox(
                    title = "ANS (Peso 3)",
                    value = ScoringEngine.formatGrade4(summary.ceGrade),
                    sub = if (hasCeAnnulled) {
                        "${summary.ceCorrect}/${summary.ceTotal} (incl. #)"
                    } else {
                        "${summary.ceCorrect}/${summary.ceTotal} acertos"
                    },
                    ok = summary.isCeApproved,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ScoreMiniBox(
                    title = "Média Objetiva",
                    value = ScoringEngine.formatGrade4(summary.objectiveAvg),
                    sub = "(2·GIT + 3·CE) / 5",
                    ok = summary.objectiveAvg >= 6.0,
                    modifier = Modifier.weight(1f)
                )
                ScoreMiniBox(
                    title = "Média Final (MF)",
                    value = ScoringEngine.formatGrade4(summary.finalWeightedGrade),
                    sub = "(2·GIT + RED + 3·CE) / 6",
                    ok = summary.isFinalApproved,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Simular nota da Redação (Peso 1):",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = ScoringEngine.formatGrade4(simulatedEssayGrade),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = if (summary.isEssayApproved) MaterialTheme.colorScheme.primary else ext.danger
                )
            }
            Slider(
                value = simulatedEssayGrade.toFloat(),
                onValueChange = { raw ->
                    val snapped = (raw * 4f).roundToInt() / 4.0
                    onEssayGradeChange(snapped)
                },
                valueRange = 0f..10f,
                modifier = Modifier.testTag("essay_grade_slider")
            )
        }
    }
}

@Composable
private fun SectionFilterRow(
    selectedSection: String,
    totalQuestions: Int,
    gitTotal: Int,
    ceTotal: Int,
    onSelect: (String) -> Unit
) {
    val tabs = listOf(
        "ALL" to "Todas ($totalQuestions)",
        "GIT" to "GIT ($gitTotal)",
        "CE" to "ANS ($ceTotal)",
        "TOPICS" to "Por Tópico"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        tabs.forEach { (key, label) ->
            val selected = selectedSection == key
            Surface(
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSelect(key) }
                    .testTag("answer_sheet_tab_${key.lowercase()}")
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 14.dp)
                )
            }
        }
    }
}

@Composable
private fun SimuladoTopicRow(topic: TopicAnalytics) {
    val ext = LocalMentorColors.current
    val color = when {
        topic.answered == 0 -> MaterialTheme.colorScheme.outline
        topic.accuracyPct >= 75.0 -> ext.success
        topic.accuracyPct >= 50.0 -> ext.warning
        else -> ext.danger
    }
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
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
                    text = "[${topic.area}] ${topic.topic}",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${topic.correct}/${topic.totalQuestions} (${ScoringEngine.formatPercent(topic.accuracyPct)})",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelSmall,
                    color = color
                )
            }
            LinearProgressIndicator(
                progress = { (topic.accuracyPct / 100.0).toFloat().coerceIn(0f, 1f) },
                color = color,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp))
            )
            Text(
                text = "Respondidas: ${topic.answered}/${topic.totalQuestions} · Tempo médio: ${ScoringEngine.formatMmSs(topic.avgTimeSec.toInt())}/q",
                fontFamily = JetBrainsMonoFontFamily,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AnswerTableHeader() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Questão", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1.3f), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("Marcada", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(0.85f), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("Oficial", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(0.85f), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("Tempo", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(0.85f), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("Status", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1.1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun AnswerComparisonRow(
    question: Question,
    showYear: Boolean,
    record: AnswerRecord?,
    onClick: () -> Unit
) {
    val ext = LocalMentorColors.current
    val marked = record?.selected ?: "—"
    val official = if (question.isAnnulled) "#" else question.answer
    val isHit = question.isAnnulled || (record?.selected != null && record.selected == question.answer)
    val statusLabel = when {
        question.isAnnulled -> "Anulada (+)"
        record?.selected == null -> "Em branco"
        isHit -> "Acerto"
        else -> "Erro"
    }
    val statusColor = when {
        question.isAnnulled -> ext.info
        record?.selected == null -> MaterialTheme.colorScheme.onSurfaceVariant
        isHit -> ext.success
        else -> ext.danger
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1.3f)) {
                Text(
                    text = if (showYear) {
                        "${question.examYear} · ${question.formattedNumber}"
                    } else {
                        "${question.formattedNumber} · ${question.area}"
                    },
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelMedium
                )
                if (question.isAdjusted) {
                    Text(
                        text = "Ajustada",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.warning
                    )
                }
            }
            Text(
                text = marked,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(0.85f)
            )
            Text(
                text = official,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(0.85f)
            )
            Text(
                text = ScoringEngine.formatMmSs(record?.timeSpentSec ?: 0),
                fontFamily = JetBrainsMonoFontFamily,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.weight(0.85f)
            )
            Text(
                text = statusLabel,
                style = MaterialTheme.typography.labelMedium,
                color = statusColor,
                modifier = Modifier.weight(1.1f)
            )
        }
    }
}

@Composable
private fun ScoreMiniBox(
    title: String,
    value: String,
    sub: String,
    ok: Boolean,
    modifier: Modifier = Modifier
) {
    val ext = LocalMentorColors.current
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium,
                color = if (ok) ext.success else ext.danger
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
