package com.example.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.AppTab
import com.example.data.model.EXAM_SCOPE_ALL
import com.example.data.model.StudyMode
import com.example.ui.components.BackupRestoreDialog
import com.example.ui.components.ExamAnswerSheetDialog
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.EssayScreen
import com.example.ui.screens.NotebookScreen
import com.example.ui.screens.PracticeScreen
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalMentorColors
import com.example.ui.theme.MentorEaoapTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MentorApp(
    viewModel: MentorViewModel,
    onDarkModeChanged: (Boolean) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    var dockedMapVisible by rememberSaveable { mutableStateOf(true) }
    var showMobileMapSheet by rememberSaveable { mutableStateOf(false) }
    var showShortcutsDialog by rememberSaveable { mutableStateOf(false) }
    var showExamDropdown by remember { mutableStateOf(false) }

    // Sync system status/nav bar style with persisted Dark Mode
    LaunchedEffect(state.preferences.darkMode) {
        onDarkModeChanged(state.preferences.darkMode)
    }

    // Pause per-question stopwatch whenever app goes to background
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.onAppForegroundChanged(true)
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> viewModel.onAppForegroundChanged(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Collect one-shot snackbar notifications
    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Handle Android system back button cleanly from secondary tabs
    BackHandler(enabled = state.activeTab != AppTab.PRACTICE) {
        viewModel.selectTab(AppTab.PRACTICE)
    }

    // SAF Launchers (Zero Storage Permissions — Google Play Policy Compliant)
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val json = viewModel.buildBackupJsonString()
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        } ?: error("Não foi possível gravar o arquivo.")
                    }.isSuccess
                }
                if (ok) {
                    viewModel.closeBackupModal()
                    viewModel.emitMessage("Backup JSON exportado com sucesso!")
                } else {
                    viewModel.emitMessage("Não foi possível salvar o arquivo de backup.")
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val raw = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)
                            ?.bufferedReader(Charsets.UTF_8)
                            ?.use { it.readText() }
                    }.getOrNull()
                }
                if (raw.isNullOrBlank()) {
                    viewModel.emitMessage("Arquivo selecionado está vazio ou ilegível.")
                } else {
                    viewModel.importBackupJsonString(raw)
                }
            }
        }
    }

    MentorEaoapTheme(darkTheme = state.preferences.darkMode) {
        val ext = LocalMentorColors.current

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val layoutSpec = AdaptiveLayoutSpec.fromDimensions(maxWidth, maxHeight)

            fun handleHardwareKeyEvent(event: KeyEvent): Boolean {
                if (event.type != KeyEventType.KeyDown) return false

                // Ctrl+1..4 works globally to jump between tabs on Xiaomi Focus Keyboard
                if (event.isCtrlPressed) {
                    when (event.key) {
                        Key.One -> { viewModel.selectTab(AppTab.PRACTICE); return true }
                        Key.Two -> { viewModel.selectTab(AppTab.ANALYTICS); return true }
                        Key.Three -> { viewModel.selectTab(AppTab.NOTEBOOK); return true }
                        Key.Four -> { viewModel.selectTab(AppTab.ESSAY); return true }
                        else -> Unit
                    }
                }

                // Never hijack typing inside Essay editor or dialogs
                val modalOpen = state.showAnswerSheetModal ||
                    state.showBackupModal ||
                    state.showResetDialog ||
                    state.showSubmitExamDialog ||
                    showShortcutsDialog
                if (modalOpen || state.activeTab != AppTab.PRACTICE) return false

                val optionKey = when (event.key) {
                    Key.A, Key.One -> "A"
                    Key.B, Key.Two -> "B"
                    Key.C, Key.Three -> "C"
                    Key.D, Key.Four -> "D"
                    else -> null
                }
                if (optionKey != null) {
                    if (event.isShiftPressed) {
                        viewModel.toggleEliminateOption(optionKey)
                    } else {
                        viewModel.selectOption(optionKey)
                    }
                    return true
                }

                return when (event.key) {
                    Key.DirectionLeft, Key.PageUp -> {
                        viewModel.navigateRelative(-1)
                        true
                    }
                    Key.DirectionRight, Key.PageDown -> {
                        viewModel.navigateRelative(1)
                        true
                    }
                    Key.Enter, Key.Spacebar -> {
                        if (state.preferences.mode == StudyMode.STUDY && !state.currentRecord.checked) {
                            viewModel.confirmAnswer()
                            true
                        } else {
                            false
                        }
                    }
                    Key.F -> {
                        viewModel.toggleFlag()
                        true
                    }
                    Key.H -> {
                        viewModel.toggleHint()
                        true
                    }
                    Key.M -> {
                        if (layoutSpec.useTwoPaneLayout) {
                            dockedMapVisible = !dockedMapVisible
                        } else {
                            showMobileMapSheet = !showMobileMapSheet
                        }
                        true
                    }
                    Key.R -> {
                        if (state.preferences.mode == StudyMode.STUDY && state.currentRecord.checked) {
                            viewModel.retryCurrentQuestion()
                            true
                        } else {
                            false
                        }
                    }
                    else -> false
                }
            }

            Scaffold(
                modifier = Modifier
                    .fillMaxSize()
                    .onPreviewKeyEvent(::handleHardwareKeyEvent),
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = ext.headerNavy,
                            titleContentColor = ext.headerOnNavy,
                            actionIconContentColor = ext.headerOnNavy
                        ),
                        title = {
                            if (layoutSpec.isTabletOrLarge) {
                                Column {
                                    Text(
                                        text = stringResource(id = R.string.app_name),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = state.scopeSubtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ext.headerOnNavy.copy(alpha = 0.8f)
                                    )
                                }
                            } else {
                                // Compact phones: tappable Exam Selector ("Todas as Provas" / "EAOAP 2027" / "EAOAP 2026")
                                Box {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { showExamDropdown = true }
                                            .padding(vertical = 4.dp, horizontal = 2.dp)
                                            .testTag("exam_picker_compact_button")
                                    ) {
                                        Column {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = stringResource(id = R.string.app_name),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Surface(
                                                    color = Color(0xFF38BDF8).copy(alpha = 0.28f),
                                                    shape = RoundedCornerShape(6.dp),
                                                    border = BorderStroke(1.dp, Color(0xFF7DD3FC).copy(alpha = 0.45f))
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(start = 6.dp, end = 2.dp, top = 1.dp, bottom = 1.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = state.scopeShortLabel,
                                                            fontFamily = JetBrainsMonoFontFamily,
                                                            fontWeight = FontWeight.Bold,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = Color.White
                                                        )
                                                        Icon(
                                                            imageVector = Icons.Default.ArrowDropDown,
                                                            contentDescription = "Selecionar prova EAOAP",
                                                            tint = Color.White,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Text(
                                                text = "ANS · toque p/ alternar prova",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ext.headerOnNavy.copy(alpha = 0.78f),
                                                maxLines = 1
                                            )
                                        }
                                    }

                                    DropdownMenu(
                                        expanded = showExamDropdown,
                                        onDismissRequest = { showExamDropdown = false }
                                    ) {
                                        val isAll = state.activeScope == EXAM_SCOPE_ALL
                                        val totalAll = state.allExams.sumOf { it.questions.size }
                                        DropdownMenuItem(
                                            text = {
                                                Column {
                                                    Text(
                                                        text = "Todas as Provas",
                                                        fontWeight = if (isAll) FontWeight.Bold else FontWeight.Normal
                                                    )
                                                    Text(
                                                        text = "$totalAll questões combinadas (${state.allExams.joinToString(" + ") { it.metadata.shortLabel }})",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            },
                                            trailingIcon = if (isAll) {
                                                {
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = "Selecionado",
                                                        tint = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            } else null,
                                            onClick = {
                                                showExamDropdown = false
                                                viewModel.selectExamScope(EXAM_SCOPE_ALL)
                                            },
                                            modifier = Modifier.testTag("exam_option_all")
                                        )

                                        state.allExams.forEach { loaded ->
                                            val meta = loaded.metadata
                                            val isSelected = state.activeScope == meta.examId
                                            DropdownMenuItem(
                                                text = {
                                                    Column {
                                                        Text(
                                                            text = meta.subtitle,
                                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                                        )
                                                        Text(
                                                            text = "${meta.totalQuestions} questões (${meta.answerKeyNotice})",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                },
                                                trailingIcon = if (isSelected) {
                                                    {
                                                        Icon(
                                                            imageVector = Icons.Default.Check,
                                                            contentDescription = "Prova selecionada",
                                                            tint = MaterialTheme.colorScheme.primary
                                                        )
                                                    }
                                                } else null,
                                                onClick = {
                                                    showExamDropdown = false
                                                    viewModel.selectExamScope(meta.examId)
                                                },
                                                modifier = Modifier.testTag("exam_option_${meta.shortLabel}")
                                            )
                                        }
                                    }
                                }
                            }
                        },
                        actions = {
                            // 1-tap segmented Exam Switcher on Xiaomi Pad 7 / Tablets ("Todas" | "2027" | "2026" ...)
                            if (layoutSpec.isTabletOrLarge) {
                                Surface(
                                    color = ext.headerOnNavy.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, ext.headerOnNavy.copy(alpha = 0.22f)),
                                    modifier = Modifier.padding(end = 8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(3.dp),
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val selectorEntries = buildList {
                                            add(EXAM_SCOPE_ALL to "Todas")
                                            state.allExams.forEach { loaded ->
                                                add(loaded.metadata.examId to loaded.metadata.displayTitle)
                                            }
                                        }
                                        selectorEntries.forEach { (scopeId, label) ->
                                            val active = state.activeScope == scopeId
                                            Surface(
                                                color = if (active) Color(0xFF0284C7) else Color.Transparent,
                                                shape = RoundedCornerShape(7.dp),
                                                modifier = Modifier
                                                    .heightIn(min = 34.dp)
                                                    .clip(RoundedCornerShape(7.dp))
                                                    .clickable { viewModel.selectExamScope(scopeId) }
                                                    .testTag("exam_switch_$scopeId")
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                ) {
                                                    Text(
                                                        text = label,
                                                        fontFamily = JetBrainsMonoFontFamily,
                                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = if (active) Color.White else ext.headerOnNavy.copy(alpha = 0.8f)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Surface(
                                color = ext.headerOnNavy.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.padding(end = 4.dp)
                            ) {
                                Text(
                                    text = "${state.answeredCount}/${state.questions.size}",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ext.headerOnNavy,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }

                            if (layoutSpec.isTabletOrLarge) {
                                IconButton(
                                    onClick = { showShortcutsDialog = true },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("keyboard_shortcuts_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Keyboard,
                                        contentDescription = "Atalhos de teclado e caneta para tablet"
                                    )
                                }
                            }

                            IconButton(
                                onClick = viewModel::toggleDarkMode,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("toggle_dark_mode_button")
                            ) {
                                Icon(
                                    imageVector = if (state.preferences.darkMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                                    contentDescription = stringResource(id = R.string.action_toggle_theme)
                                )
                            }

                            IconButton(
                                onClick = viewModel::openBackupModal,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("open_backup_modal_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SaveAlt,
                                    contentDescription = stringResource(id = R.string.action_backup)
                                )
                            }

                            IconButton(
                                onClick = viewModel::openResetDialog,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("open_reset_dialog_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteSweep,
                                    contentDescription = stringResource(id = R.string.action_reset)
                                )
                            }
                        }
                    )
                },
                bottomBar = {
                    if (!layoutSpec.useNavigationRail) {
                        NavigationBar {
                            AppTab.entries.forEach { tab ->
                                NavigationBarItem(
                                    selected = state.activeTab == tab,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = {
                                        TabIconWithBadge(
                                            tab = tab,
                                            dueCount = state.dueTodayCount
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    modifier = Modifier.testTag("nav_${tab.route}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    // NavigationRail on BOTH Xiaomi Pad 7 portrait (Medium ~640dp) & landscape (Expanded ~960dp)
                    if (layoutSpec.useNavigationRail) {
                        NavigationRail(modifier = Modifier.fillMaxHeight()) {
                            AppTab.entries.forEach { tab ->
                                NavigationRailItem(
                                    selected = state.activeTab == tab,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = {
                                        TabIconWithBadge(
                                            tab = tab,
                                            dueCount = state.dueTodayCount
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    modifier = Modifier.testTag("rail_${tab.route}")
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        if (state.isLoading) {
                            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                        } else {
                            when (state.activeTab) {
                                AppTab.PRACTICE -> PracticeScreen(
                                    state = state,
                                    layoutSpec = layoutSpec,
                                    dockedMapVisible = dockedMapVisible,
                                    showMobileMapSheet = showMobileMapSheet,
                                    onToggleMapSurface = {
                                        if (layoutSpec.useTwoPaneLayout) {
                                            dockedMapVisible = !dockedMapVisible
                                        } else {
                                            showMobileMapSheet = !showMobileMapSheet
                                        }
                                    },
                                    onDismissMobileMapSheet = { showMobileMapSheet = false },
                                    onSetMode = viewModel::setStudyMode,
                                    onToggleExamTimer = viewModel::toggleExamTimer,
                                    onConfigureExamDurationMinutes = viewModel::configureExamDurationMinutes,
                                    onOpenSubmitExam = viewModel::openSubmitExamDialog,
                                    onOpenAnswerSheet = viewModel::openAnswerSheet,
                                    onSetAreaFilter = viewModel::setAreaFilter,
                                    onSetStatusFilter = viewModel::setStatusFilter,
                                    onToggleHideAnnulled = viewModel::toggleHideAnnulled,
                                    onSetTopicFilter = viewModel::setTopicFilter,
                                    onSetFormatFilter = viewModel::setFormatFilter,
                                    onClearFilters = viewModel::clearAllFilters,
                                    onSelectOption = viewModel::selectOption,
                                    onToggleEliminateOption = viewModel::toggleEliminateOption,
                                    onConfirmAnswer = viewModel::confirmAnswer,
                                    onRetryQuestion = viewModel::retryCurrentQuestion,
                                    onToggleHint = viewModel::toggleHint,
                                    onToggleFlag = { viewModel.toggleFlag() },
                                    onSetErrorCause = viewModel::setErrorCause,
                                    onJumpToQuestion = { key -> viewModel.jumpToQuestion(key, clearFiltersIfHidden = true) },
                                    onNavigateRelative = viewModel::navigateRelative
                                )

                                AppTab.ANALYTICS -> AnalyticsScreen(
                                    scopeTitle = state.scopeDisplayTitle,
                                    scopeSubtitle = state.scopeSubtitle,
                                    activeScope = state.activeScope,
                                    overview = state.analytics,
                                    layoutSpec = layoutSpec,
                                    onSelectExamScope = viewModel::selectExamScope,
                                    onTrainWeakPoints = viewModel::trainWeakPoints,
                                    onPracticeTopic = { topic ->
                                        viewModel.clearAllFilters()
                                        viewModel.setTopicFilter(topic)
                                        viewModel.selectTab(AppTab.PRACTICE)
                                    },
                                    onCopyDiagnostic = { text ->
                                        clipboard.setText(AnnotatedString(text))
                                        viewModel.emitMessage("Relatório (${state.scopeDisplayTitle}) copiado!")
                                    }
                                )

                                AppTab.NOTEBOOK -> NotebookScreen(
                                    items = state.filteredNotebookItems,
                                    layoutSpec = layoutSpec,
                                    dueTodayCount = state.dueTodayCount,
                                    scheduledCount = state.scheduledFutureCount,
                                    masteredCount = state.masteredCount,
                                    activeFilter = state.notebookFilter,
                                    onSetFilter = viewModel::setNotebookFilter,
                                    onRateSrs = viewModel::rateSrs,
                                    onToggleMastered = viewModel::toggleMastered,
                                    onRetryAndJump = viewModel::retryAndJump,
                                    onOpenQuestion = { key -> viewModel.jumpToQuestion(key, clearFiltersIfHidden = true) }
                                )

                                AppTab.ESSAY -> EssayScreen(
                                    availableProposals = state.availableEssayProposals,
                                    essayTextsByExam = state.preferences.essayTextsByExam,
                                    layoutSpec = layoutSpec,
                                    onEssayTextChange = viewModel::updateEssayText,
                                    onCopyEssay = { title, text ->
                                        clipboard.setText(AnnotatedString(text))
                                        viewModel.emitMessage("Redação ($title) copiada!")
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Tablet Keyboard & Stylus Shortcuts Dialog
        if (showShortcutsDialog) {
            KeyboardShortcutsDialog(onDismiss = { showShortcutsDialog = false })
        }

        // Exam Final Answer Sheet + Area & Topic Breakdown Modal
        if (state.showAnswerSheetModal) {
            ExamAnswerSheetDialog(
                scopeTitle = state.scopeDisplayTitle,
                answerKeyNotice = state.scopeAnswerKeyNotice,
                isAllExamsScope = state.preferences.isAllExamsScope,
                questions = state.questions,
                records = state.records,
                simulatedEssayGrade = state.preferences.simulatedEssayGrade,
                onEssayGradeChange = viewModel::updateSimulatedEssayGrade,
                onJumpToQuestion = { key -> viewModel.jumpToQuestion(key, clearFiltersIfHidden = true) },
                onRestartExam = viewModel::restartNewExam,
                onDismiss = viewModel::closeAnswerSheet
            )
        }

        // Submit Exam Confirmation Dialog
        if (state.showSubmitExamDialog) {
            AlertDialog(
                onDismissRequest = viewModel::dismissSubmitExamDialog,
                title = { Text("Finalizar Simulado (${state.scopeDisplayTitle})?") },
                text = {
                    Text(
                        "Você marcou ${state.answeredCount} de ${state.questions.size} questões. Ao finalizar, o gabarito definitivo (${state.scopeAnswerKeyNotice}) será revelado com relatório por área (GIT × CE), por tópico e Cartão-Resposta."
                    )
                },
                confirmButton = {
                    Button(
                        onClick = viewModel::submitExamConfirmed,
                        modifier = Modifier.testTag("confirm_submit_exam_button")
                    ) {
                        Text("Finalizar Agora")
                    }
                },
                dismissButton = {
                    TextButton(onClick = viewModel::dismissSubmitExamDialog) {
                        Text("Continuar Prova")
                    }
                }
            )
        }

        // Backup / Restore JSON Dialog
        if (state.showBackupModal) {
            BackupRestoreDialog(
                onExportFile = {
                    exportLauncher.launch("mentor_eaoap_ans_backup.json")
                },
                onCopyJson = {
                    scope.launch {
                        val json = viewModel.buildBackupJsonString()
                        clipboard.setText(AnnotatedString(json))
                        viewModel.emitMessage("JSON de backup multi-prova copiado!")
                    }
                },
                onImportFile = {
                    importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                },
                onImportPastedJson = { raw ->
                    viewModel.importBackupJsonString(raw)
                },
                onDismiss = viewModel::closeBackupModal
            )
        }

        // Reset Active Scope Progress Confirmation Dialog
        if (state.showResetDialog) {
            AlertDialog(
                onDismissRequest = viewModel::dismissResetDialog,
                title = { Text("Resetar progresso (${state.scopeDisplayTitle})?") },
                text = {
                    Text(
                        if (state.preferences.isAllExamsScope) {
                            "Esta ação apaga respostas, tempos cronometrados, agendamentos SM-2 e rascunhos de redação de TODAS as provas carregadas. Exporte um backup antes se desejar manter uma cópia."
                        } else {
                            "Esta ação apaga respostas, tempos cronometrados, agendamentos SM-2 e o rascunho de redação apenas de ${state.scopeDisplayTitle}. O progresso das demais provas permanece salvo."
                        }
                    )
                },
                confirmButton = {
                    Button(
                        onClick = viewModel::confirmResetAllProgress,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        ),
                        modifier = Modifier.testTag("confirm_reset_button")
                    ) {
                        Text("Resetar ${state.scopeShortLabel}")
                    }
                },
                dismissButton = {
                    TextButton(onClick = viewModel::dismissResetDialog) {
                        Text("Cancelar")
                    }
                }
            )
        }
    }
}

@Composable
private fun TabIconWithBadge(tab: AppTab, dueCount: Int) {
    val icon: ImageVector = when (tab) {
        AppTab.PRACTICE -> Icons.Default.Quiz
        AppTab.ANALYTICS -> Icons.Default.Analytics
        AppTab.NOTEBOOK -> Icons.Default.BookmarkAdded
        AppTab.ESSAY -> Icons.Default.EditNote
    }
    if (tab == AppTab.NOTEBOOK && dueCount > 0) {
        BadgedBox(
            badge = {
                Badge {
                    Text(if (dueCount > 99) "99+" else "$dueCount")
                }
            }
        ) {
            Icon(imageVector = icon, contentDescription = tab.label)
        }
    } else {
        Icon(imageVector = icon, contentDescription = tab.label)
    }
}
