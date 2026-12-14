package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AnswerRecord
import com.example.data.model.Question
import com.example.data.model.StudyMode
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalMentorColors

@Composable
fun QuestionMapContent(
    scopeTitle: String,
    scopeSubtitle: String,
    isAllExamsScope: Boolean,
    questions: List<Question>,
    records: Map<String, AnswerRecord>,
    currentQuestionKey: String?,
    mode: StudyMode,
    examSubmitted: Boolean,
    onSelectQuestion: (String) -> Unit,
    fillAvailableHeight: Boolean = false,
    showKeyboardFooter: Boolean = false,
    modifier: Modifier = Modifier
) {
    val ext = LocalMentorColors.current
    val groupedByExam = remember(questions, isAllExamsScope) {
        if (isAllExamsScope) {
            questions.groupBy { it.examYear }.entries.sortedByDescending { it.key }
        } else {
            emptyList()
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(
            text = "Mapa · $scopeTitle",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = scopeSubtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(10.dp))

        // Legend row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendDot(color = ext.success, label = "Acertou")
            LegendDot(color = ext.danger, label = "Errou")
            LegendDot(color = MaterialTheme.colorScheme.secondary, label = "Marcada")
            LegendDot(color = ext.warning, label = "Revisar")
        }

        Spacer(modifier = Modifier.height(12.dp))

        val gridModifier = if (fillAvailableHeight) {
            Modifier
                .fillMaxWidth()
                .weight(1f)
        } else {
            Modifier
                .fillMaxWidth()
                .heightIn(max = 420.dp)
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 48.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(bottom = 12.dp),
            modifier = gridModifier
        ) {
            if (isAllExamsScope) {
                groupedByExam.forEach { (year, yearQuestions) ->
                    item(span = { GridItemSpan(maxLineSpan) }, key = "header_$year") {
                        Text(
                            text = "EAOAP $year (${yearQuestions.size} questões)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                        )
                    }
                    items(yearQuestions, key = { it.globalKey }) { q ->
                        QuestionMapTile(
                            question = q,
                            record = records[q.globalKey],
                            isCurrent = q.globalKey == currentQuestionKey,
                            mode = mode,
                            examSubmitted = examSubmitted,
                            onSelect = { onSelectQuestion(q.globalKey) }
                        )
                    }
                }
            } else {
                items(questions, key = { it.globalKey }) { q ->
                    QuestionMapTile(
                        question = q,
                        record = records[q.globalKey],
                        isCurrent = q.globalKey == currentQuestionKey,
                        mode = mode,
                        examSubmitted = examSubmitted,
                        onSelect = { onSelectQuestion(q.globalKey) }
                    )
                }
            }
        }

        if (showKeyboardFooter) {
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Teclado/Caneta: A–D marca · Shift+A–D ou botão direito risca · ←/→ navega · Enter confirma · M oculta mapa",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun QuestionMapTile(
    question: Question,
    record: AnswerRecord?,
    isCurrent: Boolean,
    mode: StudyMode,
    examSubmitted: Boolean,
    onSelect: () -> Unit
) {
    val ext = LocalMentorColors.current
    val hideFeedback = mode == StudyMode.EXAM && !examSubmitted
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()

    val (bg, fg) = when {
        question.isAnnulled && !hideFeedback && (record?.checked == true || examSubmitted) ->
            ext.infoContainer to ext.info
        !hideFeedback && record?.checked == true && record.isCorrectFor(question) ->
            ext.successContainer to ext.success
        !hideFeedback && record?.checked == true && record.isWrongFor(question) ->
            ext.dangerContainer to ext.danger
        record?.selected != null ->
            MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        else ->
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f) to MaterialTheme.colorScheme.onSurfaceVariant
    }

    val border = when {
        isCurrent -> BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        isHovered -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary)
        else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }

    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .hoverable(interactionSource)
            .clickable(interactionSource = interactionSource, indication = null) {
                onSelect()
            }
            .testTag("map_q_${question.globalKey}")
    ) {
        Surface(
            color = if (isHovered && !isCurrent) bg.copy(alpha = 0.85f) else bg,
            shape = RoundedCornerShape(10.dp),
            border = border,
            modifier = Modifier.matchParentSize()
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = if (question.isAnnulled) "${question.id}#" else question.id.toString().padStart(2, '0'),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                    style = MaterialTheme.typography.labelMedium,
                    color = fg
                )
            }
        }
        if (record?.flagged == true) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(ext.warning)
            )
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
