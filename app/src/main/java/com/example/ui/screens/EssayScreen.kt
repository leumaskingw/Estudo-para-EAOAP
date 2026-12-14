package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.EssayProposalSpec
import com.example.ui.AdaptiveLayoutSpec
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalMentorColors
import kotlin.math.ceil

@Composable
fun EssayScreen(
    availableProposals: List<EssayProposalSpec>,
    essayTextsByExam: Map<String, String>,
    layoutSpec: AdaptiveLayoutSpec,
    onEssayTextChange: (examId: String, text: String) -> Unit,
    onCopyEssay: (displayTitle: String, payload: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalMentorColors.current
    if (availableProposals.isEmpty()) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = "Nenhuma proposta de redação cadastrada para esta prova.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    var selectedExamId by remember(availableProposals) {
        mutableStateOf(availableProposals.first().examId)
    }
    val proposal = availableProposals.firstOrNull { it.examId == selectedExamId } ?: availableProposals.first()
    val essayText = essayTextsByExam[proposal.examId].orEmpty()
    var showMotivatingText by remember(proposal.examId) { mutableStateOf(false) }

    val maxLines = proposal.maxLines.coerceAtLeast(15)
    val wordsCount = remember(essayText) {
        essayText.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.size
    }
    val estimatedLines = remember(essayText) {
        if (essayText.isBlank()) {
            0
        } else {
            essayText.split("\n").sumOf { paragraph ->
                val len = paragraph.trim().length
                if (len == 0) 0 else maxOf(1, ceil(len / 72.0).toInt())
            }
        }
    }

    val (lineStatusLabel, lineStatusColor, lineStatusBg) = when {
        estimatedLines == 0 -> Triple("Meta: 15 a $maxLines linhas", MaterialTheme.colorScheme.onSurfaceVariant, MaterialTheme.colorScheme.surfaceVariant)
        estimatedLines < 15 -> Triple("Abaixo do mínimo (15 linhas)", ext.warning, ext.warningContainer)
        estimatedLines <= maxLines -> Triple("Dentro da faixa oficial (15–$maxLines)", ext.success, ext.successContainer)
        else -> Triple("Acima do limite máximo ($maxLines linhas)", ext.danger, ext.dangerContainer)
    }

    val copyPayload = remember(proposal, essayText, wordsCount, estimatedLines) {
        buildString {
            appendLine("TEMA OFICIAL ${proposal.displayTitle.uppercase()}:")
            appendLine(proposal.officialTheme)
            appendLine("Gênero: ${proposal.genre} | Palavras: $wordsCount | Linhas estimadas: $estimatedLines/$maxLines")
            appendLine()
            append(essayText.trim())
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        if (availableProposals.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = layoutSpec.contentHorizontalPadding, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Proposta:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                availableProposals.forEach { spec ->
                    FilterChip(
                        selected = spec.examId == proposal.examId,
                        onClick = { selectedExamId = spec.examId },
                        label = { Text("Redação ${spec.year}", style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier.testTag("essay_year_chip_${spec.year}")
                    )
                }
            }
        }

        if (layoutSpec.useTwoPaneLayout) {
            // Side-by-Side Split Writing Studio on Xiaomi Pad 7 Landscape (3:2 ~960dp)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = layoutSpec.contentHorizontalPadding, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Left Reference Pane: Proposal Banner + Always-Open Motivating Texts + Mentor Rubric
                Column(
                    modifier = Modifier
                        .weight(0.45f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    EssayHeroBanner(proposal = proposal)
                    if (proposal.motivatingTexts.isNotEmpty() || proposal.attentionBullets.isNotEmpty()) {
                        MotivatingTextCard(
                            proposal = proposal,
                            expanded = true,
                            collapsible = false,
                            onToggle = {}
                        )
                    }
                    MentorEssayTipCard(tipText = proposal.mentorTip)
                    Spacer(modifier = Modifier.height(8.dp))
                }

                // Right Writing Pane: Live Telemetry + Full-Height Auto-Saved Editor + Copy
                Column(
                    modifier = Modifier
                        .weight(0.55f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    EssayTelemetryStrip(
                        wordsCount = wordsCount,
                        estimatedLines = estimatedLines,
                        maxLines = maxLines,
                        lineStatusLabel = lineStatusLabel,
                        lineStatusColor = lineStatusColor,
                        lineStatusBg = lineStatusBg
                    )

                    OutlinedTextField(
                        value = essayText,
                        onValueChange = { onEssayTextChange(proposal.examId, it) },
                        label = { Text("Rascunho ${proposal.displayTitle} (salvo automaticamente)") },
                        placeholder = { Text(proposal.editorPlaceholder) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .testTag("essay_editor_input"),
                        shape = RoundedCornerShape(14.dp)
                    )

                    Button(
                        onClick = { onCopyEssay(proposal.displayTitle, copyPayload) },
                        enabled = essayText.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("copy_essay_button")
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Copiar Redação (${proposal.displayTitle})")
                    }
                }
            }
        } else {
            // Vertical layout for Compact phones & Medium portrait tablets (centered max width)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = layoutSpec.contentHorizontalPadding, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    EssayHeroBanner(proposal = proposal)
                    if (proposal.motivatingTexts.isNotEmpty() || proposal.attentionBullets.isNotEmpty()) {
                        MotivatingTextCard(
                            proposal = proposal,
                            expanded = showMotivatingText,
                            collapsible = true,
                            onToggle = { showMotivatingText = !showMotivatingText }
                        )
                    }
                    EssayTelemetryStrip(
                        wordsCount = wordsCount,
                        estimatedLines = estimatedLines,
                        maxLines = maxLines,
                        lineStatusLabel = lineStatusLabel,
                        lineStatusColor = lineStatusColor,
                        lineStatusBg = lineStatusBg
                    )

                    OutlinedTextField(
                        value = essayText,
                        onValueChange = { onEssayTextChange(proposal.examId, it) },
                        label = { Text("Rascunho ${proposal.displayTitle} (salvo automaticamente)") },
                        placeholder = { Text(proposal.editorPlaceholder) },
                        minLines = if (layoutSpec.isTabletOrLarge) 16 else 12,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("essay_editor_input"),
                        shape = RoundedCornerShape(14.dp)
                    )

                    MentorEssayTipCard(tipText = proposal.mentorTip)

                    Button(
                        onClick = { onCopyEssay(proposal.displayTitle, copyPayload) },
                        enabled = essayText.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("copy_essay_button")
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Copiar Redação (${proposal.displayTitle})")
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun EssayHeroBanner(proposal: EssayProposalSpec) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_essay_banner_1797035562816),
                contentDescription = stringResource(id = R.string.essay_banner_desc),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(185.dp)
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF0A1D36).copy(alpha = 0.40f),
                                Color(0xFF0A1D36).copy(alpha = 0.90f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    color = Color(0xFF38BDF8).copy(alpha = 0.25f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = proposal.badgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFBAE6FD),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = proposal.officialTheme,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = proposal.formatRequirements,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
        }
    }
}

@Composable
private fun MotivatingTextCard(
    proposal: EssayProposalSpec,
    expanded: Boolean,
    collapsible: Boolean,
    onToggle: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .then(if (collapsible) Modifier.clickable(onClick = onToggle) else Modifier)
            .testTag("toggle_motivating_text_card")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = proposal.cardTitle,
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = proposal.cardSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (collapsible) {
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "Recolher textos motivadores" else "Expandir textos motivadores"
                    )
                }
            }

            if (expanded) {
                Spacer(modifier = Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    proposal.motivatingTexts.forEach { mot ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "${mot.label} — ${mot.title}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = mot.subtitleOrLead,
                                    style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                mot.paragraphs.forEach { para ->
                                    if (!para.heading.isNullOrBlank()) {
                                        Text(
                                            text = para.heading,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Text(
                                        text = para.body,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontStyle = if (para.isItalic) FontStyle.Italic else FontStyle.Normal
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    if (proposal.attentionBullets.isNotEmpty()) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "ATENÇÃO (Orientações da Banca CIAAR)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                proposal.attentionBullets.forEach { bullet ->
                                    Text(
                                        text = "• $bullet",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EssayTelemetryStrip(
    wordsCount: Int,
    estimatedLines: Int,
    maxLines: Int,
    lineStatusLabel: String,
    lineStatusColor: Color,
    lineStatusBg: Color
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Column {
                    Text("Palavras", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = "$wordsCount",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Column {
                    Text("Linhas est.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = "$estimatedLines / $maxLines",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = lineStatusColor
                    )
                }
            }

            Surface(color = lineStatusBg, shape = RoundedCornerShape(8.dp)) {
                Text(
                    text = lineStatusLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = lineStatusColor,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun MentorEssayTipCard(tipText: String) {
    val ext = LocalMentorColors.current
    Surface(
        color = ext.warningContainer,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, ext.warning.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(12.dp)) {
            Icon(Icons.Default.Lightbulb, contentDescription = null, tint = ext.warning, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = tipText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
