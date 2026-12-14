package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.model.AnswerRecord
import com.example.data.model.AppPreferences
import com.example.data.model.AreaFilter
import com.example.data.model.ErrorCause
import com.example.data.model.Question
import com.example.data.model.StatusFilter
import com.example.data.model.StudyMode
import com.example.domain.ScoringEngine
import com.example.ui.AdaptiveLayoutSpec
import com.example.ui.MentorUiState
import com.example.ui.components.QuestionMapContent
import com.example.ui.components.RichStemView
import com.example.ui.components.parseInlineHtmlToAnnotatedString
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalMentorColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PracticeScreen(
    state: MentorUiState,
    layoutSpec: AdaptiveLayoutSpec,
    dockedMapVisible: Boolean,
    showMobileMapSheet: Boolean,
    onToggleMapSurface: () -> Unit,
    onDismissMobileMapSheet: () -> Unit,
    onSetMode: (StudyMode) -> Unit,
    onToggleExamTimer: () -> Unit,
    onConfigureExamDurationMinutes: (Int) -> Unit,
    onOpenSubmitExam: () -> Unit,
    onOpenAnswerSheet: () -> Unit,
    onSetAreaFilter: (AreaFilter) -> Unit,
    onSetStatusFilter: (StatusFilter) -> Unit,
    onToggleHideAnnulled: () -> Unit,
    onSetTopicFilter: (String) -> Unit,
    onSetFormatFilter: (String) -> Unit,
    onClearFilters: () -> Unit,
    onSelectOption: (String) -> Unit,
    onToggleEliminateOption: (String) -> Unit,
    onConfirmAnswer: () -> Unit,
    onRetryQuestion: () -> Unit,
    onToggleHint: () -> Unit,
    onToggleFlag: () -> Unit,
    onSetErrorCause: (String) -> Unit,
    onJumpToQuestion: (String) -> Unit,
    onNavigateRelative: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var showTimerConfigDialog by remember { mutableStateOf(false) }

    Row(modifier = modifier.fillMaxSize()) {
        // Main question column (centered with optimal reading measure on Xiaomi Pad 7 3:2)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = if (layoutSpec.useTwoPaneLayout) 860.dp else 760.dp)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = layoutSpec.contentHorizontalPadding, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Mode Switcher + Map toggle (works both on mobile sheet & Xiaomi Pad 7 docked panel)
                ModeAndMapBar(
                    mode = state.preferences.mode,
                    examSubmitted = state.preferences.examSubmitted,
                    mapActive = if (layoutSpec.useTwoPaneLayout) dockedMapVisible else showMobileMapSheet,
                    onSetMode = onSetMode,
                    onToggleMap = onToggleMapSurface,
                    onOpenAnswerSheet = onOpenAnswerSheet
                )

                // Configurable Timed Exam Banner (only in Exam mode)
                if (state.preferences.mode == StudyMode.EXAM) {
                    ExamTimerBanner(
                        timerSeconds = state.preferences.timerSeconds,
                        configuredDurationSeconds = state.preferences.examDurationSeconds,
                        isRunning = state.examTimerRunning,
                        examSubmitted = state.preferences.examSubmitted,
                        answeredCount = state.answeredCount,
                        totalQuestions = state.questions.size,
                        onToggleTimer = onToggleExamTimer,
                        onOpenTimerConfig = { showTimerConfigDialog = true },
                        onOpenSubmit = onOpenSubmitExam,
                        onOpenAnswerSheet = onOpenAnswerSheet
                    )
                }

                // Combinable Area / Status / Hide-Annulled / Topic / Format Filter Strip
                FilterStrip(
                    areaFilter = state.areaFilter,
                    statusFilter = state.statusFilter,
                    hideAnnulled = state.hideAnnulled,
                    topicFilter = state.topicFilter,
                    formatFilter = state.formatFilter,
                    allTopics = state.allTopics,
                    allFormats = state.allFormats,
                    filteredCount = state.filteredQuestions.size,
                    onSetAreaFilter = onSetAreaFilter,
                    onSetStatusFilter = onSetStatusFilter,
                    onToggleHideAnnulled = onToggleHideAnnulled,
                    onSetTopicFilter = onSetTopicFilter,
                    onSetFormatFilter = onSetFormatFilter,
                    onClearFilters = onClearFilters
                )

                // Active Question Card or Empty Filter State
                val question = state.currentQuestion
                if (question == null) {
                    EmptyFilteredState(onClearFilters = onClearFilters)
                } else {
                    val filteredIndex = state.filteredQuestions
                        .indexOfFirst { it.globalKey == question.globalKey }
                        .coerceAtLeast(0)
                    QuestionWorkspaceCard(
                        question = question,
                        record = state.currentRecord,
                        mode = state.preferences.mode,
                        examSubmitted = state.preferences.examSubmitted,
                        hintVisible = state.hintVisibleForKey == question.globalKey,
                        isTablet = layoutSpec.isTabletOrLarge,
                        showExamYearBadge = true,
                        positionLabel = "${filteredIndex + 1} / ${state.filteredQuestions.size}",
                        hasPrev = filteredIndex > 0,
                        hasNext = filteredIndex < state.filteredQuestions.lastIndex,
                        onSelectOption = onSelectOption,
                        onToggleEliminateOption = onToggleEliminateOption,
                        onConfirmAnswer = onConfirmAnswer,
                        onRetryQuestion = onRetryQuestion,
                        onToggleHint = onToggleHint,
                        onToggleFlag = onToggleFlag,
                        onSetErrorCause = onSetErrorCause,
                        onPrev = { onNavigateRelative(-1) },
                        onNext = { onNavigateRelative(1) }
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        // Docked Question Map Side Pane on Expanded/Landscape Tablet Screens (Xiaomi Pad 7 landscape)
        if (layoutSpec.useTwoPaneLayout && dockedMapVisible) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .widthIn(min = 300.dp, max = 340.dp)
                    .fillMaxHeight()
            ) {
                QuestionMapContent(
                    scopeTitle = state.scopeDisplayTitle,
                    scopeSubtitle = state.scopeMapSubtitle,
                    isAllExamsScope = state.preferences.isAllExamsScope,
                    questions = state.questions,
                    records = state.records,
                    currentQuestionKey = state.currentQuestion?.globalKey,
                    mode = state.preferences.mode,
                    examSubmitted = state.preferences.examSubmitted,
                    onSelectQuestion = onJumpToQuestion,
                    fillAvailableHeight = true,
                    showKeyboardFooter = true,
                    modifier = Modifier.fillMaxHeight()
                )
            }
        }
    }

    // Collapsible Question Map Bottom Sheet on Compact & Medium Portrait Screens
    if (!layoutSpec.useTwoPaneLayout && showMobileMapSheet) {
        ModalBottomSheet(
            onDismissRequest = onDismissMobileMapSheet,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            QuestionMapContent(
                scopeTitle = state.scopeDisplayTitle,
                scopeSubtitle = state.scopeMapSubtitle,
                isAllExamsScope = state.preferences.isAllExamsScope,
                questions = state.questions,
                records = state.records,
                currentQuestionKey = state.currentQuestion?.globalKey,
                mode = state.preferences.mode,
                examSubmitted = state.preferences.examSubmitted,
                onSelectQuestion = { key ->
                    onDismissMobileMapSheet()
                    onJumpToQuestion(key)
                }
            )
        }
    }

    // Configurable Simulado Timer Dialog
    if (showTimerConfigDialog) {
        ExamTimerConfigDialog(
            currentDurationMinutes = (state.preferences.examDurationSeconds / 60).coerceAtLeast(5),
            onApplyMinutes = { mins ->
                showTimerConfigDialog = false
                onConfigureExamDurationMinutes(mins)
            },
            onDismiss = { showTimerConfigDialog = false }
        )
    }
}

@Composable
private fun ModeAndMapBar(
    mode: StudyMode,
    examSubmitted: Boolean,
    mapActive: Boolean,
    onSetMode: (StudyMode) -> Unit,
    onToggleMap: () -> Unit,
    onOpenAnswerSheet: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            Row(modifier = Modifier.padding(3.dp)) {
                StudyMode.entries.forEach { item ->
                    val active = mode == item
                    Surface(
                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(9.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 42.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .testTag("mode_${item.key}")
                    ) {
                        TextButton(
                            onClick = { onSetMode(item) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        if (mode == StudyMode.EXAM && examSubmitted) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(12.dp)
            ) {
                IconButton(
                    onClick = onOpenAnswerSheet,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("open_answer_sheet_icon")
                ) {
                    Icon(
                        imageVector = Icons.Default.AssignmentTurnedIn,
                        contentDescription = "Abrir Relatório e Cartão-Resposta Final",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        Surface(
            color = if (mapActive) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(
                1.dp,
                if (mapActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
            )
        ) {
            IconButton(
                onClick = onToggleMap,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("open_question_map_button")
            ) {
                Icon(
                    imageVector = Icons.Default.GridView,
                    contentDescription = "Alternar mapa de questões",
                    tint = if (mapActive) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun ExamTimerBanner(
    timerSeconds: Int,
    configuredDurationSeconds: Int,
    isRunning: Boolean,
    examSubmitted: Boolean,
    answeredCount: Int,
    totalQuestions: Int,
    onToggleTimer: () -> Unit,
    onOpenTimerConfig: () -> Unit,
    onOpenSubmit: () -> Unit,
    onOpenAnswerSheet: () -> Unit
) {
    val ext = LocalMentorColors.current
    val urgent = timerSeconds <= 1800 && !examSubmitted
    val metaLabel = ScoringEngine.formatDurationLabel(configuredDurationSeconds)

    Surface(
        color = if (urgent) ext.dangerContainer else ext.headerNavy,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Timer,
                    contentDescription = "Cronômetro global do simulado",
                    tint = if (urgent) ext.danger else ext.headerOnNavy,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = ScoringEngine.formatHhMmSs(timerSeconds),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (urgent) ext.danger else ext.headerOnNavy
                    )
                    Text(
                        text = if (examSubmitted) {
                            "Simulado entregue · $answeredCount/$totalQuestions"
                        } else {
                            "Marcadas: $answeredCount/$totalQuestions · Meta $metaLabel"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (urgent) ext.danger else ext.headerOnNavy.copy(alpha = 0.8f)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (!examSubmitted) {
                    IconButton(
                        onClick = onOpenTimerConfig,
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("configure_exam_timer_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Configurar tempo do simulado",
                            tint = if (urgent) ext.danger else ext.headerOnNavy
                        )
                    }
                    IconButton(
                        onClick = onToggleTimer,
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("toggle_exam_timer_button")
                    ) {
                        Icon(
                            imageVector = if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isRunning) "Pausar cronômetro" else "Retomar cronômetro",
                            tint = if (urgent) ext.danger else ext.headerOnNavy
                        )
                    }
                    Button(
                        onClick = onOpenSubmit,
                        modifier = Modifier.testTag("submit_exam_button")
                    ) {
                        Text("Entregar", style = MaterialTheme.typography.labelMedium)
                    }
                } else {
                    Button(
                        onClick = onOpenAnswerSheet,
                        modifier = Modifier.testTag("view_answer_sheet_button")
                    ) {
                        Text("Relatório Final", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExamTimerConfigDialog(
    currentDurationMinutes: Int,
    onApplyMinutes: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val presets = listOf(
        260 to "4h20 (Oficial)",
        180 to "3h00",
        120 to "2h00",
        60 to "1h00",
        30 to "30 min"
    )
    var customInput by remember(currentDurationMinutes) {
        mutableStateOf(currentDurationMinutes.toString())
    }
    val parsedMinutes = customInput.toIntOrNull()
    val isValid = parsedMinutes != null && parsedMinutes in 5..480

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Configurar Tempo do Simulado") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Escolha um tempo predefinido (padrão edital EAOAP: 4h20 = 260 min) ou informe os minutos desejados.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.forEach { (mins, label) ->
                        FilterChip(
                            selected = parsedMinutes == mins,
                            onClick = { customInput = mins.toString() },
                            label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                            modifier = Modifier.testTag("timer_preset_$mins")
                        )
                    }
                }
                OutlinedTextField(
                    value = customInput,
                    onValueChange = { next ->
                        if (next.length <= 3 && next.all { it.isDigit() }) {
                            customInput = next
                        }
                    },
                    label = { Text("Duração personalizada (minutos)") },
                    supportingText = { Text("Entre 5 e 480 minutos (8h)") },
                    isError = !isValid,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_timer_minutes_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { parsedMinutes?.let(onApplyMinutes) },
                enabled = isValid,
                modifier = Modifier.testTag("apply_timer_config_button")
            ) {
                Text("Aplicar e Reiniciar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
private fun FilterStrip(
    areaFilter: AreaFilter,
    statusFilter: StatusFilter,
    hideAnnulled: Boolean,
    topicFilter: String,
    formatFilter: String,
    allTopics: List<String>,
    allFormats: List<String>,
    filteredCount: Int,
    onSetAreaFilter: (AreaFilter) -> Unit,
    onSetStatusFilter: (StatusFilter) -> Unit,
    onToggleHideAnnulled: () -> Unit,
    onSetTopicFilter: (String) -> Unit,
    onSetFormatFilter: (String) -> Unit,
    onClearFilters: () -> Unit
) {
    var topicExpanded by remember { mutableStateOf(false) }
    var formatExpanded by remember { mutableStateOf(false) }
    val hasActiveFilters = areaFilter != AreaFilter.ALL ||
        statusFilter != StatusFilter.ALL ||
        hideAnnulled ||
        topicFilter != "ALL" ||
        formatFilter != "ALL"

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // Row 1: Area filters + Hide Annulled toggle (combinable)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AreaFilter.entries.forEach { item ->
                FilterChip(
                    selected = areaFilter == item,
                    onClick = { onSetAreaFilter(item) },
                    label = { Text(item.label, style = MaterialTheme.typography.labelMedium) },
                    modifier = Modifier.testTag("filter_area_${item.key.lowercase()}")
                )
            }
            FilterChip(
                selected = hideAnnulled,
                onClick = onToggleHideAnnulled,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.VisibilityOff,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = { Text("Ocultar Anuladas (#)", style = MaterialTheme.typography.labelMedium) },
                modifier = Modifier.testTag("filter_hide_annulled")
            )
        }

        // Row 2: Combinable Status filters (Unanswered / Wrong / Correct / Flagged)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            StatusFilter.entries.forEach { item ->
                FilterChip(
                    selected = statusFilter == item,
                    onClick = { onSetStatusFilter(item) },
                    label = { Text(item.label, style = MaterialTheme.typography.labelMedium) },
                    modifier = Modifier.testTag("filter_status_${item.key.lowercase()}")
                )
            }
        }

        // Row 3: Topic & CIAAR Format dropdowns + Clear Filters pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1f)) {
                OutlinedButton(
                    onClick = { topicExpanded = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp)
                        .testTag("topic_filter_button"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.FilterList, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (topicFilter == "ALL") "Todos os Tópicos" else topicFilter,
                        maxLines = 1,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                DropdownMenu(
                    expanded = topicExpanded,
                    onDismissRequest = { topicExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Todos os Tópicos") },
                        onClick = {
                            topicExpanded = false
                            onSetTopicFilter("ALL")
                        }
                    )
                    allTopics.forEach { topic ->
                        DropdownMenuItem(
                            text = { Text(topic) },
                            onClick = {
                                topicExpanded = false
                                onSetTopicFilter(topic)
                            }
                        )
                    }
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                OutlinedButton(
                    onClick = { formatExpanded = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp)
                        .testTag("format_filter_button"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = if (formatFilter == "ALL") "Formato CIAAR" else formatFilter,
                        maxLines = 1,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                DropdownMenu(
                    expanded = formatExpanded,
                    onDismissRequest = { formatExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Todos os Formatos") },
                        onClick = {
                            formatExpanded = false
                            onSetFormatFilter("ALL")
                        }
                    )
                    allFormats.forEach { fmt ->
                        DropdownMenuItem(
                            text = { Text(fmt) },
                            onClick = {
                                formatExpanded = false
                                onSetFormatFilter(fmt)
                            }
                        )
                    }
                }
            }

            if (hasActiveFilters) {
                TextButton(
                    onClick = onClearFilters,
                    modifier = Modifier.testTag("clear_filters_button")
                ) {
                    Text("Limpar ($filteredCount)", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuestionWorkspaceCard(
    question: Question,
    record: AnswerRecord,
    mode: StudyMode,
    examSubmitted: Boolean,
    hintVisible: Boolean,
    isTablet: Boolean,
    showExamYearBadge: Boolean,
    positionLabel: String,
    hasPrev: Boolean,
    hasNext: Boolean,
    onSelectOption: (String) -> Unit,
    onToggleEliminateOption: (String) -> Unit,
    onConfirmAnswer: () -> Unit,
    onRetryQuestion: () -> Unit,
    onToggleHint: () -> Unit,
    onToggleFlag: () -> Unit,
    onSetErrorCause: (String) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit
) {
    val ext = LocalMentorColors.current
    val showFeedback = when (mode) {
        StudyMode.STUDY -> record.checked
        StudyMode.EXAM -> examSubmitted
    }

    val (timeBg, timeFg) = when {
        record.timeSpentSec >= AppPreferences.PACE_OVER_SECONDS -> ext.dangerContainer to ext.danger
        record.timeSpentSec >= AppPreferences.PACE_WARN_SECONDS -> ext.warningContainer to ext.warning
        else -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(if (isTablet) 20.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Question metadata row + Live Per-Question Stopwatch + Flag
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = question.formattedNumber,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    if (showExamYearBadge) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "${question.examYear}",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Surface(
                        color = if (question.area == "CE") MaterialTheme.colorScheme.primaryContainer else ext.infoContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = if (question.area == "CE") "ANS · Peso 3" else "GIT · Peso 2",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (question.area == "CE") MaterialTheme.colorScheme.onPrimaryContainer else ext.info,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        color = timeBg,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("question_stopwatch_badge")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Timer,
                                contentDescription = "Cronômetro da questão",
                                tint = timeFg,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = ScoringEngine.formatMmSs(record.timeSpentSec),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelSmall,
                                color = timeFg
                            )
                        }
                    }

                    IconButton(
                        onClick = onToggleFlag,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("flag_question_button")
                    ) {
                        Icon(
                            imageVector = if (record.flagged) Icons.Filled.Flag else Icons.Outlined.Flag,
                            contentDescription = if (record.flagged) "Remover marcação de revisão" else "Marcar para revisão",
                            tint = if (record.flagged) ext.warning else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Topic & CIAAR format chips + Official Status badges
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MetaPill(text = question.topic)
                MetaPill(text = question.format)
                if (question.isAdjusted) {
                    MetaPill(
                        text = "Gabarito Ajustado (${question.answer})",
                        bg = ext.warningContainer,
                        fg = ext.warning
                    )
                }
                if (question.isAnnulled) {
                    MetaPill(
                        text = "ANULADA OFICIALMENTE (#)",
                        bg = ext.infoContainer,
                        fg = ext.info
                    )
                }
            }

            if (question.isAnnulled) {
                Surface(
                    color = ext.infoContainer.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, ext.info.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = ext.info,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Questão anulada no gabarito definitivo (#). Você pode ver a dica e o comentário sem penalizar sua taxa de acertos.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Verbatim Stem (including dynamic Base64 images with tap-to-zoom lightbox!)
            RichStemView(stemHtml = question.stemHtml)

            Spacer(modifier = Modifier.height(2.dp))

            if (!showFeedback) {
                Text(
                    text = if (isTablet) {
                        "Toque ou pressione A–D para marcar · Clique direito, botão da caneta, Shift+A–D ou ícone à direita para riscar distratores"
                    } else {
                        "Toque para marcar · Segure ou toque no ícone à direita para riscar distratores"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Options A-D with Strike-Through Elimination + Hover + Secondary-click/Stylus support
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("A", "B", "C", "D").forEach { key ->
                    val rawOption = question.options[key] ?: return@forEach
                    OptionRowCard(
                        optionKey = key,
                        optionHtml = rawOption,
                        isSelected = record.selected == key,
                        isEliminated = key in record.eliminatedOptions,
                        showFeedback = showFeedback,
                        isOfficialCorrect = !question.isAnnulled && question.answer == key,
                        isQuestionAnnulled = question.isAnnulled,
                        onSelect = { onSelectOption(key) },
                        onToggleEliminate = { onToggleEliminateOption(key) }
                    )
                }
            }

            // Action row: Mentor Hint + Confirm Answer / Retry
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (mode == StudyMode.STUDY || examSubmitted) {
                    OutlinedButton(
                        onClick = onToggleHint,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("toggle_hint_button")
                    ) {
                        Icon(Icons.Default.Lightbulb, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (hintVisible) "Ocultar Dica" else "Dica do Mentor")
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                if (mode == StudyMode.STUDY) {
                    if (!record.checked) {
                        Button(
                            onClick = onConfirmAnswer,
                            enabled = record.selected != null || question.isAnnulled,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("confirm_answer_button")
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (question.isAnnulled) "Ver Comentário (#)" else "Confirmar")
                        }
                    } else {
                        OutlinedButton(
                            onClick = onRetryQuestion,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("retry_question_button")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Refazer")
                        }
                    }
                }
            }

            // Mentor Hint Box
            if (hintVisible && question.hint.isNotBlank()) {
                Surface(
                    color = ext.warningContainer,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ext.warning.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(12.dp)) {
                        Icon(
                            imageVector = Icons.Default.Lightbulb,
                            contentDescription = null,
                            tint = ext.warning,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = question.hint,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Immediate Feedback + Root Cause Tagging + Verbatim Explanation
            if (showFeedback) {
                FeedbackAndExplanationCard(
                    question = question,
                    record = record,
                    onSetErrorCause = onSetErrorCause
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Prev / Position / Next Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                OutlinedButton(
                    onClick = onPrev,
                    enabled = hasPrev,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("prev_question_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Anterior")
                }

                Text(
                    text = positionLabel,
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Button(
                    onClick = onNext,
                    enabled = hasNext,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("next_question_button")
                ) {
                    Text("Próxima")
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun OptionRowCard(
    optionKey: String,
    optionHtml: String,
    isSelected: Boolean,
    isEliminated: Boolean,
    showFeedback: Boolean,
    isOfficialCorrect: Boolean,
    isQuestionAnnulled: Boolean,
    onSelect: () -> Unit,
    onToggleEliminate: () -> Unit
) {
    val ext = LocalMentorColors.current
    val annotated = remember(optionHtml) { parseInlineHtmlToAnnotatedString(optionHtml) }
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()

    val (bg, baseBorderColor, badgeBg, badgeFg) = when {
        showFeedback && isOfficialCorrect ->
            Quad(ext.successContainer, ext.success, ext.success, MaterialTheme.colorScheme.onPrimary)
        showFeedback && isSelected && !isOfficialCorrect && !isQuestionAnnulled ->
            Quad(ext.dangerContainer, ext.danger, ext.danger, MaterialTheme.colorScheme.onError)
        isSelected ->
            Quad(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onPrimary)
        isEliminated ->
            Quad(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f), MaterialTheme.colorScheme.outlineVariant, MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
        isHovered && !showFeedback ->
            Quad(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f), MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
        else ->
            Quad(MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurface)
    }

    val borderWidth = if (isSelected || (showFeedback && isOfficialCorrect) || (isHovered && !showFeedback)) 2.dp else 1.dp

    Surface(
        color = bg,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(borderWidth, baseBorderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .hoverable(interactionSource)
            .pointerInput(optionKey, showFeedback) {
                if (showFeedback) return@pointerInput
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                            event.changes.forEach { it.consume() }
                            onToggleEliminate()
                        }
                    }
                }
            }
            .combinedClickable(
                enabled = !showFeedback,
                onClick = onSelect,
                onLongClick = onToggleEliminate
            )
            .testTag("option_$optionKey")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = badgeBg,
                shape = CircleShape,
                modifier = Modifier.size(30.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = optionKey,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelLarge,
                        color = badgeFg
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Text(
                text = annotated,
                style = MaterialTheme.typography.bodyMedium.copy(
                    textDecoration = if (isEliminated && !showFeedback) TextDecoration.LineThrough else TextDecoration.None
                ),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .weight(1f)
                    .alpha(if (isEliminated && !showFeedback) 0.48f else 1f)
            )

            if (!showFeedback) {
                IconButton(
                    onClick = onToggleEliminate,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("eliminate_option_$optionKey")
                ) {
                    Icon(
                        imageVector = Icons.Default.Block,
                        contentDescription = if (isEliminated) "Restaurar alternativa $optionKey" else "Riscar alternativa $optionKey",
                        tint = if (isEliminated) ext.danger else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FeedbackAndExplanationCard(
    question: Question,
    record: AnswerRecord,
    onSetErrorCause: (String) -> Unit
) {
    val ext = LocalMentorColors.current
    val isAnnulled = question.isAnnulled
    val isCorrect = record.isCorrectFor(question)
    val isWrong = record.isWrongFor(question)

    val (bannerBg, bannerFg, titleText, icon) = when {
        isAnnulled -> Quad(
            ext.infoContainer,
            ext.info,
            "ANULADA OFICIALMENTE (#) — Sem penalidade na taxa de acertos (+1 pt no edital)",
            Icons.Default.Info
        )
        isCorrect -> Quad(
            ext.successContainer,
            ext.success,
            "Resposta Correta! Gabarito oficial: ${question.answer}",
            Icons.Default.CheckCircle
        )
        else -> Quad(
            ext.dangerContainer,
            ext.danger,
            "Resposta Incorreta · Marcada: ${record.selected ?: "—"} | Gabarito: ${question.answer}",
            Icons.Default.Error
        )
    }

    Surface(
        color = bannerBg,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, bannerFg.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("feedback_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = icon, contentDescription = null, tint = bannerFg, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = titleText,
                    style = MaterialTheme.typography.titleSmall,
                    color = bannerFg
                )
            }

            if (isWrong) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Qual foi a causa do erro? (alimenta o Painel de Desempenho)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ErrorCause.entries.forEach { cause ->
                            FilterChip(
                                selected = record.errorTag.equals(cause.key, ignoreCase = true),
                                onClick = { onSetErrorCause(cause.key) },
                                label = { Text(cause.label, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag("error_cause_${cause.key.lowercase()}")
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = bannerFg.copy(alpha = 0.2f))

            Text(
                text = "Comentário do Mentor",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = question.explanation,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun EmptyFilteredState(onClearFilters: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Nenhuma questão corresponde aos filtros ativos.",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "Ajuste a combinação de Prova, Área, Status, Tópico ou Formato para continuar praticando.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(onClick = onClearFilters) {
                Text("Limpar Filtros")
            }
        }
    }
}

@Composable
private fun MetaPill(
    text: String,
    bg: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.surfaceVariant,
    fg: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Surface(color = bg, shape = RoundedCornerShape(8.dp)) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
