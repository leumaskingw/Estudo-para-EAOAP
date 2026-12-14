package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.NotebookFilter
import com.example.data.model.SrsRating
import com.example.domain.ScoringEngine
import com.example.domain.SrsEngine
import com.example.ui.AdaptiveLayoutSpec
import com.example.ui.NotebookItem
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalMentorColors

@Composable
fun NotebookScreen(
    items: List<NotebookItem>,
    layoutSpec: AdaptiveLayoutSpec,
    dueTodayCount: Int,
    scheduledCount: Int,
    masteredCount: Int,
    activeFilter: NotebookFilter,
    onSetFilter: (NotebookFilter) -> Unit,
    onRateSrs: (String, SrsRating) -> Unit,
    onToggleMastered: (String) -> Unit,
    onRetryAndJump: (String) -> Unit,
    onOpenQuestion: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalMentorColors.current
    val today = remember { SrsEngine.todayEpochDay() }
    val pairedRows = remember(items, layoutSpec.isTabletOrLarge) {
        if (layoutSpec.isTabletOrLarge) items.chunked(2) else emptyList()
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1280.dp)
                .padding(horizontal = layoutSpec.contentHorizontalPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { Spacer(modifier = Modifier.height(4.dp)) }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Caderno de Erros · Revisão Espaçada SM-2",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "Intervalos inteligentes (1d → 3d → 7d → 15d) para consolidar erros e questões marcadas.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // SRS Summary Counters
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SrsStatTile(
                        label = "Revisar Hoje",
                        count = dueTodayCount,
                        color = ext.danger,
                        bg = ext.dangerContainer,
                        modifier = Modifier.weight(1f)
                    )
                    SrsStatTile(
                        label = "Agendadas",
                        count = scheduledCount,
                        color = ext.info,
                        bg = ext.infoContainer,
                        modifier = Modifier.weight(1f)
                    )
                    SrsStatTile(
                        label = "Dominadas",
                        count = masteredCount,
                        color = ext.success,
                        bg = ext.successContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Filter Chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    NotebookFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = activeFilter == filter,
                            onClick = { onSetFilter(filter) },
                            label = { Text(filter.label, style = MaterialTheme.typography.labelMedium) },
                            modifier = Modifier.testTag("notebook_filter_${filter.name.lowercase()}")
                        )
                    }
                }
            }

            if (items.isEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.TaskAlt,
                                contentDescription = null,
                                tint = ext.success,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = when (activeFilter) {
                                    NotebookFilter.DUE -> "Nenhuma revisão vencida para hoje!"
                                    NotebookFilter.MASTERED -> "Nenhuma questão marcada como dominada ainda."
                                    else -> "Seu Caderno de Erros está limpo."
                                },
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Questões erradas ou sinalizadas com bandeira aparecem automaticamente aqui com agendamento SM-2.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else if (layoutSpec.isTabletOrLarge) {
                // 2-column tablet grid on Xiaomi Pad 7 (portrait & landscape)
                items(pairedRows, key = { row -> row.joinToString("__") { it.question.globalKey } }) { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        val first = pair[0]
                        NotebookCard(
                            item = first,
                            todayEpochDay = today,
                            onRateSrs = { rating -> onRateSrs(first.question.globalKey, rating) },
                            onToggleMastered = { onToggleMastered(first.question.globalKey) },
                            onRetryAndJump = { onRetryAndJump(first.question.globalKey) },
                            onOpenQuestion = { onOpenQuestion(first.question.globalKey) },
                            modifier = Modifier.weight(1f)
                        )
                        if (pair.size > 1) {
                            val second = pair[1]
                            NotebookCard(
                                item = second,
                                todayEpochDay = today,
                                onRateSrs = { rating -> onRateSrs(second.question.globalKey, rating) },
                                onToggleMastered = { onToggleMastered(second.question.globalKey) },
                                onRetryAndJump = { onRetryAndJump(second.question.globalKey) },
                                onOpenQuestion = { onOpenQuestion(second.question.globalKey) },
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            } else {
                items(items, key = { it.question.globalKey }) { item ->
                    NotebookCard(
                        item = item,
                        todayEpochDay = today,
                        onRateSrs = { rating -> onRateSrs(item.question.globalKey, rating) },
                        onToggleMastered = { onToggleMastered(item.question.globalKey) },
                        onRetryAndJump = { onRetryAndJump(item.question.globalKey) },
                        onOpenQuestion = { onOpenQuestion(item.question.globalKey) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun NotebookCard(
    item: NotebookItem,
    todayEpochDay: Long,
    onRateSrs: (SrsRating) -> Unit,
    onToggleMastered: () -> Unit,
    onRetryAndJump: () -> Unit,
    onOpenQuestion: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalMentorColors.current
    val q = item.question
    val rec = item.record
    var showExplanation by remember { mutableStateOf(false) }

    val reviewLabel = if (rec.mastered) {
        "Dominada"
    } else {
        SrsEngine.formatReviewLabel(rec.srsNextReviewEpochDay, todayEpochDay)
    }

    val badgeColor = when {
        rec.mastered -> ext.success
        item.isDueToday -> ext.danger
        else -> ext.info
    }
    val badgeBg = when {
        rec.mastered -> ext.successContainer
        item.isDueToday -> ext.dangerContainer
        else -> ext.infoContainer
    }

    val hardDays = SrsEngine.previewNextIntervalDays(rec, SrsRating.HARD)
    val goodDays = SrsEngine.previewNextIntervalDays(rec, SrsRating.GOOD)
    val easyDays = SrsEngine.previewNextIntervalDays(rec, SrsRating.EASY)

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("notebook_card_${q.globalKey}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = q.formattedYearNumber,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = "${q.area} · ${q.topic}",
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                Surface(color = badgeBg, shape = RoundedCornerShape(8.dp)) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (rec.mastered) Icons.Default.CheckCircle else Icons.Default.Schedule,
                            contentDescription = null,
                            tint = badgeColor,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = reviewLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeColor
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Sua resposta: ${rec.selected ?: "—"} | Gabarito: ${q.answer}",
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Tempo: ${ScoringEngine.formatMmSs(rec.timeSpentSec)}",
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!rec.errorTag.isNullOrBlank()) {
                    Text(
                        text = "Causa: ${rec.errorTag}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.warning
                    )
                }
            }

            TextButton(
                onClick = { showExplanation = !showExplanation },
                modifier = Modifier.align(Alignment.Start)
            ) {
                Text(if (showExplanation) "Ocultar Comentário do Mentor" else "Ver Comentário do Mentor")
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = if (showExplanation) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }

            if (showExplanation) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = q.explanation,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Text(
                text = "Avaliar retenção (agendamento SM-2):",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SrsActionButton(
                    label = "Difícil",
                    intervalText = "${hardDays}d",
                    bg = ext.dangerContainer,
                    fg = ext.danger,
                    onClick = { onRateSrs(SrsRating.HARD) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("srs_hard_${q.globalKey}")
                )
                SrsActionButton(
                    label = "Bom",
                    intervalText = "${goodDays}d",
                    bg = ext.infoContainer,
                    fg = ext.info,
                    onClick = { onRateSrs(SrsRating.GOOD) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("srs_good_${q.globalKey}")
                )
                SrsActionButton(
                    label = "Fácil",
                    intervalText = "${easyDays}d",
                    bg = ext.successContainer,
                    fg = ext.success,
                    onClick = { onRateSrs(SrsRating.EASY) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("srs_easy_${q.globalKey}")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onRetryAndJump,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Refazer", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onOpenQuestion,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                ) {
                    Text("Abrir", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onToggleMastered,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                ) {
                    Text(
                        text = if (rec.mastered) "Reabrir" else "Dominar",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun SrsActionButton(
    label: String,
    intervalText: String,
    bg: Color,
    fg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = bg, contentColor = fg),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            Text(text = intervalText, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun SrsStatTile(
    label: String,
    count: Int,
    color: Color,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = bg,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "$count",
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge,
                color = color
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = color
            )
        }
    }
}
