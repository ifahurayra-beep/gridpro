package com.example

import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.KeyEvent as AndroidKeyEvent
import android.view.KeyboardShortcutGroup
import android.view.KeyboardShortcutInfo
import android.view.Menu
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusTarget
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.CellCoord
import com.example.data.LocalWorkbookStore
import com.example.data.UiState
import com.example.data.WorkbookRepository
import com.example.ui.AuthScreen
import com.example.ui.InspectorTab
import com.example.ui.RibbonTab
import com.example.ui.SpreadsheetViewModel
import com.example.ui.components.AnalyticsInspectorPanel
import com.example.ui.components.CreateWorkbookDialog
import com.example.ui.components.DesktopRibbonHeader
import com.example.ui.components.DesktopStatusBar
import com.example.ui.components.FindReplaceDialog
import com.example.ui.components.FormulaBar
import com.example.ui.components.FunctionPickerDialog
import com.example.ui.components.RenameDialog
import com.example.ui.components.SheetTabsBar
import com.example.ui.components.SpreadsheetGrid
import com.example.ui.findActivity
import com.example.ui.signOutUser
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.ExcelEmeraldDeep
import com.example.ui.theme.GridProTheme
import com.example.ui.theme.LocalSpreadsheetColors
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.collectLatest

class MainActivity : ComponentActivity() {

    companion object {
        const val EXTRA_WORKBOOK_ID = "extra_workbook_id"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val initialWorkbookId = intent?.getStringExtra(EXTRA_WORKBOOK_ID)
        setContent {
            val prefs = remember { getSharedPreferences("gridpro_prefs", Context.MODE_PRIVATE) }
            var themeMode by remember {
                val saved = prefs.getString("app_theme_mode", AppThemeMode.SYSTEM.name)
                mutableStateOf(
                    AppThemeMode.entries.firstOrNull { it.name == saved } ?: AppThemeMode.SYSTEM
                )
            }
            val setThemeMode: (AppThemeMode) -> Unit = { mode ->
                themeMode = mode
                prefs.edit().putString("app_theme_mode", mode.name).apply()
            }
            val systemDark = isSystemInDarkTheme()
            val isCurrentlyDark = when (themeMode) {
                AppThemeMode.SYSTEM -> systemDark
                AppThemeMode.DARK -> true
                AppThemeMode.LIGHT -> false
            }
            val toggleDarkMode: () -> Unit = {
                setThemeMode(if (isCurrentlyDark) AppThemeMode.LIGHT else AppThemeMode.DARK)
            }
            GridProTheme(themeMode = themeMode) {
                AppNavigation(
                    initialWorkbookId = initialWorkbookId,
                    themeMode = themeMode,
                    onToggleDarkMode = toggleDarkMode,
                    onSetThemeMode = setThemeMode
                )
            }
        }
    }

    override fun onProvideKeyboardShortcuts(
        data: MutableList<KeyboardShortcutGroup>?,
        menu: Menu?,
        deviceId: Int
    ) {
        val fileAndWorkbook = KeyboardShortcutGroup(
            "Workbook & Files",
            listOf(
                KeyboardShortcutInfo("Save workbook", AndroidKeyEvent.KEYCODE_S, AndroidKeyEvent.META_CTRL_ON),
                KeyboardShortcutInfo("New workbook", AndroidKeyEvent.KEYCODE_N, AndroidKeyEvent.META_CTRL_ON),
                KeyboardShortcutInfo("Open workbooks", AndroidKeyEvent.KEYCODE_O, AndroidKeyEvent.META_CTRL_ON),
                KeyboardShortcutInfo("Find & Replace", AndroidKeyEvent.KEYCODE_F, AndroidKeyEvent.META_CTRL_ON),
                KeyboardShortcutInfo("Insert Function (fx)", AndroidKeyEvent.KEYCODE_F3, AndroidKeyEvent.META_SHIFT_ON)
            )
        )
        val gridEditing = KeyboardShortcutGroup(
            "Grid Editing & Formatting",
            listOf(
                KeyboardShortcutInfo("Undo", AndroidKeyEvent.KEYCODE_Z, AndroidKeyEvent.META_CTRL_ON),
                KeyboardShortcutInfo("Redo", AndroidKeyEvent.KEYCODE_Z, AndroidKeyEvent.META_CTRL_ON or AndroidKeyEvent.META_SHIFT_ON),
                KeyboardShortcutInfo("Copy selection", AndroidKeyEvent.KEYCODE_C, AndroidKeyEvent.META_CTRL_ON),
                KeyboardShortcutInfo("Cut selection", AndroidKeyEvent.KEYCODE_X, AndroidKeyEvent.META_CTRL_ON),
                KeyboardShortcutInfo("Paste", AndroidKeyEvent.KEYCODE_V, AndroidKeyEvent.META_CTRL_ON),
                KeyboardShortcutInfo("Bold", AndroidKeyEvent.KEYCODE_B, AndroidKeyEvent.META_CTRL_ON),
                KeyboardShortcutInfo("Italic", AndroidKeyEvent.KEYCODE_I, AndroidKeyEvent.META_CTRL_ON),
                KeyboardShortcutInfo("AutoSum", AndroidKeyEvent.KEYCODE_EQUALS, AndroidKeyEvent.META_ALT_ON),
                KeyboardShortcutInfo("Select table", AndroidKeyEvent.KEYCODE_A, AndroidKeyEvent.META_CTRL_ON),
                KeyboardShortcutInfo("Edit active cell", AndroidKeyEvent.KEYCODE_F2, 0),
                KeyboardShortcutInfo("Clear cell contents", AndroidKeyEvent.KEYCODE_DEL, 0)
            )
        )
        val viewAndTabs = KeyboardShortcutGroup(
            "View & Ribbon Navigation",
            listOf(
                KeyboardShortcutInfo("Zoom In", AndroidKeyEvent.KEYCODE_EQUALS, AndroidKeyEvent.META_CTRL_ON),
                KeyboardShortcutInfo("Zoom Out", AndroidKeyEvent.KEYCODE_MINUS, AndroidKeyEvent.META_CTRL_ON),
                KeyboardShortcutInfo("Reset Zoom", AndroidKeyEvent.KEYCODE_0, AndroidKeyEvent.META_CTRL_ON),
                KeyboardShortcutInfo("Toggle Formulas View", AndroidKeyEvent.KEYCODE_GRAVE, AndroidKeyEvent.META_CTRL_ON),
                KeyboardShortcutInfo("Switch Ribbon Tab 1-6", AndroidKeyEvent.KEYCODE_1, AndroidKeyEvent.META_CTRL_ON)
            )
        )
        data?.add(fileAndWorkbook)
        data?.add(gridEditing)
        data?.add(viewAndTabs)
    }
}

@Composable
fun AppNavigation(
    initialWorkbookId: String?,
    auth: FirebaseAuth? = null,
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    onToggleDarkMode: () -> Unit = {},
    onSetThemeMode: (AppThemeMode) -> Unit = {}
) {
    val context = LocalContext.current
    val resolvedAuth = remember(auth, context) {
        auth ?: if (FirebaseApp.getApps(context).isNotEmpty()) Firebase.auth else null
    }
    var currentUser by remember(resolvedAuth) { mutableStateOf(resolvedAuth?.currentUser) }
    var showSignInScreen by remember { mutableStateOf(false) }

    DisposableEffect(resolvedAuth) {
        if (resolvedAuth == null) {
            onDispose { }
        } else {
            val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                currentUser = firebaseAuth.currentUser
                if (firebaseAuth.currentUser != null) {
                    showSignInScreen = false
                }
            }
            resolvedAuth.addAuthStateListener(listener)
            onDispose { resolvedAuth.removeAuthStateListener(listener) }
        }
    }

    val user = currentUser
    when {
        user == null && showSignInScreen -> {
            BackHandler { showSignInScreen = false }
            AuthScreen(
                onAuthSuccess = {
                    showSignInScreen = false
                    currentUser = resolvedAuth?.currentUser
                },
                onContinueWithoutSignIn = { showSignInScreen = false },
                autoAttemptOnLaunch = false
            )
        }
        user == null || resolvedAuth == null -> {
            key("local") {
                val viewModel: SpreadsheetViewModel = viewModel(
                    key = "local",
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            SpreadsheetViewModel(
                                repository = LocalWorkbookStore(app),
                                currentUserId = "local_user",
                                initialWorkbookId = initialWorkbookId
                            )
                        }
                    }
                )
                SpreadsheetWorkspaceScreen(
                    viewModel = viewModel,
                    userEmail = null,
                    onRequestSignIn = { showSignInScreen = true },
                    themeMode = themeMode,
                    onToggleDarkMode = onToggleDarkMode,
                    onSetThemeMode = onSetThemeMode
                )
            }
        }
        else -> {
            val uid = user.uid
            key(uid) {
                val viewModel: SpreadsheetViewModel = viewModel(
                    key = uid,
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val dbId = app.getString(R.string.firestore_database_id)
                            val db = FirebaseFirestore.getInstance(dbId)
                            SpreadsheetViewModel(
                                repository = WorkbookRepository(db, resolvedAuth),
                                currentUserId = uid,
                                initialWorkbookId = initialWorkbookId
                            )
                        }
                    }
                )
                SpreadsheetWorkspaceScreen(
                    viewModel = viewModel,
                    userEmail = user.email,
                    onRequestSignIn = {},
                    themeMode = themeMode,
                    onToggleDarkMode = onToggleDarkMode,
                    onSetThemeMode = onSetThemeMode
                )
            }
        }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun SpreadsheetWorkspaceScreen(
    viewModel: SpreadsheetViewModel,
    userEmail: String?,
    onRequestSignIn: () -> Unit,
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    onToggleDarkMode: () -> Unit = {},
    onSetThemeMode: (AppThemeMode) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val state by viewModel.workspace.collectAsStateWithLifecycle()
    val workbooksState by viewModel.workbooksState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var showFunctionPicker by remember { mutableStateOf(false) }
    var showNewWorkbookDialog by remember { mutableStateOf(false) }
    var showFindReplaceDialog by remember { mutableStateOf(false) }
    var showRenameWorkbookDialog by remember { mutableStateOf(false) }
    var showRenameSheetDialog by remember { mutableStateOf(false) }
    val gridHorizontalScrollState = rememberScrollState()

    val csvImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val csvText = readTextFromUri(context, uri)
            val fileName = queryDisplayName(context, uri) ?: "Imported.csv"
            if (csvText != null) {
                viewModel.importCsvAsWorkbook(fileName, csvText)
            }
        }
    }

    val csvExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) {
            val csvContent = viewModel.exportActiveSheetCsv()
            writeTextToUri(context, uri, csvContent)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collectLatest { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val rootFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        rootFocusRequester.requestFocus()
    }
    LaunchedEffect(state.isEditingCell) {
        if (!state.isEditingCell) {
            rootFocusRequester.requestFocus()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        modifier = Modifier
            .fillMaxSize()
            .focusRequester(rootFocusRequester)
            .focusTarget()
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) {
                    return@onPreviewKeyEvent false
                }
                val isRepeat = event.nativeKeyEvent.repeatCount > 0
                val isNavKey = event.key == Key.DirectionUp ||
                    event.key == Key.DirectionDown ||
                    event.key == Key.DirectionLeft ||
                    event.key == Key.DirectionRight ||
                    event.key == Key.PageUp ||
                    event.key == Key.PageDown ||
                    event.key == Key.Tab ||
                    event.key == Key.Enter ||
                    event.key == Key.NumPadEnter
                if (isRepeat && !isNavKey) {
                    return@onPreviewKeyEvent false
                }

                val ctrl = event.isCtrlPressed
                val shift = event.isShiftPressed
                val alt = event.isAltPressed

                when {
                    ctrl && event.key == Key.S -> {
                        viewModel.saveNow(silent = false); true
                    }
                    ctrl && event.key == Key.N -> {
                        showNewWorkbookDialog = true; true
                    }
                    ctrl && event.key == Key.O -> {
                        viewModel.openInspector(InspectorTab.WORKBOOKS); true
                    }
                    ctrl && event.key == Key.F -> {
                        showFindReplaceDialog = true; true
                    }
                    ctrl && shift && event.key == Key.Z -> {
                        viewModel.redo(); true
                    }
                    ctrl && event.key == Key.Z -> {
                        viewModel.undo(); true
                    }
                    ctrl && event.key == Key.B -> {
                        viewModel.toggleBold(); true
                    }
                    ctrl && event.key == Key.I -> {
                        viewModel.toggleItalic(); true
                    }
                    ctrl && event.key == Key.U -> {
                        viewModel.toggleUnderline(); true
                    }
                    ctrl && event.key == Key.C && !state.isEditingCell -> {
                        viewModel.copySelection(cut = false); true
                    }
                    ctrl && event.key == Key.X && !state.isEditingCell -> {
                        viewModel.copySelection(cut = true); true
                    }
                    ctrl && event.key == Key.V && !state.isEditingCell -> {
                        viewModel.pasteAtSelection(); true
                    }
                    ctrl && event.key == Key.A && !state.isEditingCell -> {
                        viewModel.selectAll(); true
                    }
                    ctrl && event.key == Key.Equals -> {
                        viewModel.setZoom(state.zoomScale + 0.1f); true
                    }
                    ctrl && event.key == Key.Minus -> {
                        viewModel.setZoom(state.zoomScale - 0.1f); true
                    }
                    ctrl && event.key == Key.Zero -> {
                        viewModel.setZoom(1.0f); true
                    }
                    ctrl && event.key == Key.Grave -> {
                        viewModel.toggleShowFormulas(); true
                    }
                    alt && event.key == Key.Equals -> {
                        viewModel.applyAutoSum(); true
                    }
                    ctrl && event.key == Key.One -> { viewModel.setRibbonTab(RibbonTab.FILE); true }
                    ctrl && event.key == Key.Two -> { viewModel.setRibbonTab(RibbonTab.HOME); true }
                    ctrl && event.key == Key.Three -> { viewModel.setRibbonTab(RibbonTab.INSERT); true }
                    ctrl && event.key == Key.Four -> { viewModel.setRibbonTab(RibbonTab.PAGE_LAYOUT); true }
                    ctrl && event.key == Key.Five -> { viewModel.setRibbonTab(RibbonTab.FORMULAS); true }
                    ctrl && event.key == Key.Six -> { viewModel.setRibbonTab(RibbonTab.DATA); true }
                    ctrl && event.key == Key.Seven -> { viewModel.setRibbonTab(RibbonTab.VIEW); true }
                    event.key == Key.F2 && !state.isEditingCell -> {
                        viewModel.startEditing(); true
                    }
                    event.key == Key.Escape -> {
                        when {
                            state.isEditingCell -> { viewModel.cancelEditing(); true }
                            showFunctionPicker -> { showFunctionPicker = false; true }
                            showFindReplaceDialog -> { showFindReplaceDialog = false; true }
                            showNewWorkbookDialog -> { showNewWorkbookDialog = false; true }
                            else -> false
                        }
                    }
                    !state.isEditingCell && event.key == Key.DirectionUp -> {
                        viewModel.moveSelection(0, -1, extend = shift); true
                    }
                    !state.isEditingCell && event.key == Key.DirectionDown -> {
                        viewModel.moveSelection(0, 1, extend = shift); true
                    }
                    !state.isEditingCell && event.key == Key.DirectionLeft -> {
                        viewModel.moveSelection(-1, 0, extend = shift); true
                    }
                    !state.isEditingCell && event.key == Key.DirectionRight -> {
                        viewModel.moveSelection(1, 0, extend = shift); true
                    }
                    !state.isEditingCell && event.key == Key.PageUp -> {
                        viewModel.moveSelection(0, -15, extend = shift); true
                    }
                    !state.isEditingCell && event.key == Key.PageDown -> {
                        viewModel.moveSelection(0, 15, extend = shift); true
                    }
                    !state.isEditingCell && event.key == Key.MoveHome -> {
                        viewModel.selectCell(
                            CellCoord(col = 0, row = if (ctrl) 0 else state.activeCell.row),
                            extendSelection = shift
                        )
                        true
                    }
                    !state.isEditingCell && event.key == Key.Tab -> {
                        viewModel.moveSelection(if (shift) -1 else 1, 0, extend = false); true
                    }
                    !state.isEditingCell && (event.key == Key.Enter || event.key == Key.NumPadEnter) -> {
                        viewModel.moveSelection(0, if (shift) -1 else 1, extend = false); true
                    }
                    !state.isEditingCell && (event.key == Key.Delete || event.key == Key.Backspace) -> {
                        viewModel.deleteSelectedCells(); true
                    }
                    !state.isEditingCell && !ctrl && !alt -> {
                        val cp = event.nativeKeyEvent.unicodeChar
                        if (cp >= 32 && cp != 127) {
                            viewModel.startEditing(cp.toChar().toString())
                            true
                        } else false
                    }
                    else -> false
                }
            }
    ) { _ ->
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isCompact = maxWidth < 580.dp
            val isShortLandscape = maxHeight < 520.dp && maxWidth >= 560.dp
            val isExpanded = maxWidth >= 900.dp

            var autoDockedTablet by remember { mutableStateOf(false) }
            LaunchedEffect(isExpanded, isShortLandscape) {
                if (isExpanded && !isShortLandscape && !autoDockedTablet) {
                    autoDockedTablet = true
                    viewModel.setInspectorOpen(true)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ExcelEmeraldDeep)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    .background(LocalSpreadsheetColors.current.sheetCanvas)
            ) {
                // Status bar spacer matching emerald desktop title chrome
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ExcelEmeraldDeep)
                        .statusBarsPadding()
                )

                DesktopRibbonHeader(
                    state = state,
                    userEmail = userEmail,
                    isCompact = isCompact,
                    isDenseDesktop = isShortLandscape,
                    onSelectRibbonTab = viewModel::setRibbonTab,
                    onToggleRibbonExpanded = viewModel::toggleRibbonExpanded,
                    onToggleAutoSave = viewModel::toggleAutoSave,
                    onSaveNow = { viewModel.saveNow(silent = false) },
                    onUndo = viewModel::undo,
                    onRedo = viewModel::redo,
                    onOpenNewWindow = { viewModel.openWorkbookInNewWindow(context) },
                    onShowShortcuts = { context.findActivity()?.requestShowKeyboardShortcuts() },
                    onRenameWorkbook = { showRenameWorkbookDialog = true },
                    onSignInClick = onRequestSignIn,
                    onSignOut = { signOutUser(credentialManager, scope) },
                    onNewWorkbook = { showNewWorkbookDialog = true },
                    onImportCsv = { csvImportLauncher.launch(arrayOf("text/*", "text/csv", "application/csv")) },
                    onExportCsv = {
                        val safeName = (state.activeSheetName.ifBlank { "sheet" }) + ".csv"
                        csvExportLauncher.launch(safeName)
                    },
                    onCopy = viewModel::copySelection,
                    onPaste = viewModel::pasteAtSelection,
                    onToggleBold = viewModel::toggleBold,
                    onToggleItalic = viewModel::toggleItalic,
                    onToggleUnderline = viewModel::toggleUnderline,
                    onToggleWrapText = viewModel::toggleWrapText,
                    onSetFontFamily = viewModel::setFontFamily,
                    onSetFontSize = viewModel::setFontSize,
                    onStepFontSize = viewModel::stepFontSize,
                    onSetAlign = viewModel::setAlign,
                    onSetNumberFormat = viewModel::setNumberFormat,
                    onSetFillToken = viewModel::setFillToken,
                    onClearFormatting = viewModel::clearFormatting,
                    onInsertRow = viewModel::insertRowBelow,
                    onDeleteRow = viewModel::deleteActiveRow,
                    onInsertCol = viewModel::insertColRight,
                    onDeleteCol = viewModel::deleteActiveCol,
                    onAutoSum = viewModel::applyAutoSum,
                    onOpenFunctionPicker = { showFunctionPicker = true },
                    onInsertFormulaPrefix = viewModel::insertFormulaTemplate,
                    onCreateChart = viewModel::createChartFromSelection,
                    onOpenInspector = viewModel::openInspector,
                    onSort = { asc -> viewModel.sortSelection(ascending = asc) },
                    onRemoveDuplicates = viewModel::removeDuplicates,
                    onOpenFindReplace = { showFindReplaceDialog = true },
                    onToggleGridlines = viewModel::toggleGridlines,
                    onToggleShowFormulas = viewModel::toggleShowFormulas,
                    onToggleFreezeTopRow = viewModel::toggleFreezeTopRow,
                    onToggleFreezeFirstCol = viewModel::toggleFreezeFirstCol,
                    onToggleTabletopSplit = viewModel::toggleTabletopSplit,
                    onSetPageOrientation = viewModel::setPageOrientation,
                    onSetPagePaperSize = viewModel::setPagePaperSize,
                    onSetPageMargins = viewModel::setPageMargins,
                    onSetPageScalePercent = viewModel::setPageScalePercent,
                    onSetSheetViewMode = viewModel::setSheetViewMode,
                    themeMode = themeMode,
                    onToggleDarkMode = onToggleDarkMode,
                    onSetThemeMode = onSetThemeMode
                )

                FormulaBar(
                    state = state,
                    isDenseDesktop = isShortLandscape,
                    onJumpToRef = viewModel::jumpToReference,
                    onOpenFunctionPicker = { showFunctionPicker = true },
                    onStartEditing = { viewModel.startEditing() },
                    onEditorTextChange = viewModel::updateEditorText,
                    onCommit = { viewModel.commitEditor(moveRowDelta = 1) },
                    onCancel = viewModel::cancelEditing,
                    onRequestGridFocus = { rootFocusRequester.requestFocus() }
                )

                // Adaptive Main Workspace:
                // - Tabletop Split: Grid on top, Analytics Studio on bottom (works on mobile & foldables!)
                // - Medium/Expanded Tablet: Side-by-side Grid + Docked Analytics Pane
                // - Compact Phone: Full Grid + ModalBottomSheet for Inspector (or Split when toggled)
                val bodyModifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()

                if (workbooksState is UiState.Loading && state.activeWorkbook == null) {
                    Box(modifier = bodyModifier, contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            CircularProgressIndicator()
                            Text(
                                text = if (state.isCloudSynced) "Syncing your cloud workbooks..." else "Opening local workbook...",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                } else if (state.tabletopSplit && state.inspectorOpen) {
                    Column(modifier = bodyModifier) {
                        SpreadsheetGrid(
                            state = state,
                            onSelectCell = viewModel::selectCell,
                            onStartEditing = { viewModel.startEditing() },
                            onEditorTextChange = viewModel::updateEditorText,
                            onCommitWithDelta = { dr, dc -> viewModel.commitEditor(moveRowDelta = dr, moveColDelta = dc) },
                            onCancelEditing = viewModel::cancelEditing,
                            onRequestGridFocus = { rootFocusRequester.requestFocus() },
                            onSelectAll = viewModel::selectAll,
                            onWidenColumn = { col -> viewModel.adjustColumnWidth(col, 32) },
                            onResizeColumn = viewModel::setColumnWidth,
                            onCopy = viewModel::copySelection,
                            onPaste = viewModel::pasteAtSelection,
                            onDeleteCells = viewModel::deleteSelectedCells,
                            onAutoSum = viewModel::applyAutoSum,
                            onInsertRow = viewModel::insertRowBelow,
                            onDeleteRow = viewModel::deleteActiveRow,
                            onInsertCol = viewModel::insertColRight,
                            onDeleteCol = viewModel::deleteActiveCol,
                            onSetNumberFormat = viewModel::setNumberFormat,
                            onSetPageOrientation = viewModel::setPageOrientation,
                            onSetPageScalePercent = viewModel::setPageScalePercent,
                            onSetSheetViewMode = viewModel::setSheetViewMode,
                            horizontalScrollState = gridHorizontalScrollState,
                            modifier = Modifier
                                .weight(0.55f)
                                .fillMaxWidth()
                        )
                        HorizontalDivider(color = LocalSpreadsheetColors.current.selectionBorder, thickness = 2.dp)
                        AnalyticsInspectorPanel(
                            state = state,
                            workbooksState = workbooksState,
                            onSelectTab = viewModel::openInspector,
                            onClose = viewModel::closeInspector,
                            onAddChart = viewModel::addChart,
                            onDeleteChart = viewModel::deleteChart,
                            onInsertPivotSheet = viewModel::insertPivotAsSheet,
                            onSelectWorkbook = viewModel::selectWorkbook,
                            onNewWorkbook = { showNewWorkbookDialog = true },
                            onToggleStar = viewModel::toggleStarWorkbook,
                            onDeleteWorkbook = viewModel::deleteWorkbook,
                            onOpenInNewWindow = { id -> viewModel.openWorkbookInNewWindow(context, id) },
                            onImportCsv = { csvImportLauncher.launch(arrayOf("text/*", "text/csv", "application/csv")) },
                            onExportCsv = {
                                val safeName = (state.activeSheetName.ifBlank { "sheet" }) + ".csv"
                                csvExportLauncher.launch(safeName)
                            },
                            modifier = Modifier
                                .weight(0.45f)
                                .fillMaxWidth()
                        )
                    }
                } else if (!isCompact && state.inspectorOpen) {
                    val inspectorWidth = when {
                        isExpanded -> 380.dp
                        isShortLandscape -> 268.dp
                        else -> 310.dp
                    }
                    Row(modifier = bodyModifier) {
                        SpreadsheetGrid(
                            state = state,
                            onSelectCell = viewModel::selectCell,
                            onStartEditing = { viewModel.startEditing() },
                            onEditorTextChange = viewModel::updateEditorText,
                            onCommitWithDelta = { dr, dc -> viewModel.commitEditor(moveRowDelta = dr, moveColDelta = dc) },
                            onCancelEditing = viewModel::cancelEditing,
                            onRequestGridFocus = { rootFocusRequester.requestFocus() },
                            onSelectAll = viewModel::selectAll,
                            onWidenColumn = { col -> viewModel.adjustColumnWidth(col, 32) },
                            onResizeColumn = viewModel::setColumnWidth,
                            onCopy = viewModel::copySelection,
                            onPaste = viewModel::pasteAtSelection,
                            onDeleteCells = viewModel::deleteSelectedCells,
                            onAutoSum = viewModel::applyAutoSum,
                            onInsertRow = viewModel::insertRowBelow,
                            onDeleteRow = viewModel::deleteActiveRow,
                            onInsertCol = viewModel::insertColRight,
                            onDeleteCol = viewModel::deleteActiveCol,
                            onSetNumberFormat = viewModel::setNumberFormat,
                            onSetPageOrientation = viewModel::setPageOrientation,
                            onSetPageScalePercent = viewModel::setPageScalePercent,
                            onSetSheetViewMode = viewModel::setSheetViewMode,
                            horizontalScrollState = gridHorizontalScrollState,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        VerticalDivider(color = LocalSpreadsheetColors.current.gridLine, thickness = 1.dp)
                        AnalyticsInspectorPanel(
                            state = state,
                            workbooksState = workbooksState,
                            onSelectTab = viewModel::openInspector,
                            onClose = viewModel::closeInspector,
                            onAddChart = viewModel::addChart,
                            onDeleteChart = viewModel::deleteChart,
                            onInsertPivotSheet = viewModel::insertPivotAsSheet,
                            onSelectWorkbook = viewModel::selectWorkbook,
                            onNewWorkbook = { showNewWorkbookDialog = true },
                            onToggleStar = viewModel::toggleStarWorkbook,
                            onDeleteWorkbook = viewModel::deleteWorkbook,
                            onOpenInNewWindow = { id -> viewModel.openWorkbookInNewWindow(context, id) },
                            onImportCsv = { csvImportLauncher.launch(arrayOf("text/*", "text/csv", "application/csv")) },
                            onExportCsv = {
                                val safeName = (state.activeSheetName.ifBlank { "sheet" }) + ".csv"
                                csvExportLauncher.launch(safeName)
                            },
                            modifier = Modifier
                                .width(inspectorWidth)
                                .fillMaxHeight()
                        )
                    }
                } else {
                    Box(modifier = bodyModifier) {
                        SpreadsheetGrid(
                            state = state,
                            onSelectCell = viewModel::selectCell,
                            onStartEditing = { viewModel.startEditing() },
                            onEditorTextChange = viewModel::updateEditorText,
                            onCommitWithDelta = { dr, dc -> viewModel.commitEditor(moveRowDelta = dr, moveColDelta = dc) },
                            onCancelEditing = viewModel::cancelEditing,
                            onRequestGridFocus = { rootFocusRequester.requestFocus() },
                            onSelectAll = viewModel::selectAll,
                            onWidenColumn = { col -> viewModel.adjustColumnWidth(col, 32) },
                            onResizeColumn = viewModel::setColumnWidth,
                            onCopy = viewModel::copySelection,
                            onPaste = viewModel::pasteAtSelection,
                            onDeleteCells = viewModel::deleteSelectedCells,
                            onAutoSum = viewModel::applyAutoSum,
                            onInsertRow = viewModel::insertRowBelow,
                            onDeleteRow = viewModel::deleteActiveRow,
                            onInsertCol = viewModel::insertColRight,
                            onDeleteCol = viewModel::deleteActiveCol,
                            onSetNumberFormat = viewModel::setNumberFormat,
                            onSetPageOrientation = viewModel::setPageOrientation,
                            onSetPageScalePercent = viewModel::setPageScalePercent,
                            onSetSheetViewMode = viewModel::setSheetViewMode,
                            horizontalScrollState = gridHorizontalScrollState,
                            modifier = Modifier.fillMaxSize()
                        )

                        if (isCompact && state.inspectorOpen) {
                            ModalBottomSheet(
                                onDismissRequest = viewModel::closeInspector
                            ) {
                                Box(modifier = Modifier.height(480.dp)) {
                                    AnalyticsInspectorPanel(
                                        state = state,
                                        workbooksState = workbooksState,
                                        onSelectTab = viewModel::openInspector,
                                        onClose = viewModel::closeInspector,
                                        onAddChart = viewModel::addChart,
                                        onDeleteChart = viewModel::deleteChart,
                                        onInsertPivotSheet = viewModel::insertPivotAsSheet,
                                        onSelectWorkbook = viewModel::selectWorkbook,
                                        onNewWorkbook = { showNewWorkbookDialog = true },
                                        onToggleStar = viewModel::toggleStarWorkbook,
                                        onDeleteWorkbook = viewModel::deleteWorkbook,
                                        onOpenInNewWindow = { id -> viewModel.openWorkbookInNewWindow(context, id) },
                                        onImportCsv = { csvImportLauncher.launch(arrayOf("text/*", "text/csv", "application/csv")) },
                                        onExportCsv = {
                                            val safeName = (state.activeSheetName.ifBlank { "sheet" }) + ".csv"
                                            csvExportLauncher.launch(safeName)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                SheetTabsBar(
                    state = state,
                    isCompact = isCompact,
                    isDenseDesktop = isShortLandscape,
                    horizontalScrollState = gridHorizontalScrollState,
                    onSwitchSheet = viewModel::switchSheet,
                    onAddSheet = { viewModel.addSheet() },
                    onRenameActiveSheet = { showRenameSheetDialog = true },
                    onDeleteSheet = viewModel::deleteSheet
                )

                DesktopStatusBar(
                    state = state,
                    isCompact = isCompact,
                    isDenseDesktop = isShortLandscape,
                    onZoomChange = viewModel::setZoom,
                    onToggleFoldSplit = viewModel::toggleTabletopSplit,
                    onSetSheetViewMode = viewModel::setSheetViewMode
                )
            }
        }
    }

    if (showFunctionPicker) {
        FunctionPickerDialog(
            onDismiss = { showFunctionPicker = false },
            onSelectFunction = { fnName -> viewModel.insertFormulaTemplate(fnName) }
        )
    }

    if (showNewWorkbookDialog) {
        CreateWorkbookDialog(
            onDismiss = { showNewWorkbookDialog = false },
            onCreate = { title, template -> viewModel.createWorkbook(title, template) }
        )
    }

    if (showFindReplaceDialog) {
        FindReplaceDialog(
            onDismiss = { showFindReplaceDialog = false },
            onFindNext = viewModel::findFirstMatch,
            onReplaceAll = viewModel::findAndReplace
        )
    }

    if (showRenameWorkbookDialog) {
        RenameDialog(
            title = "Rename Workbook",
            initialValue = state.activeWorkbook?.title ?: "Workbook",
            onDismiss = { showRenameWorkbookDialog = false },
            onConfirm = viewModel::renameActiveWorkbook
        )
    }

    if (showRenameSheetDialog) {
        RenameDialog(
            title = "Rename Worksheet",
            initialValue = state.activeSheetName,
            onDismiss = { showRenameSheetDialog = false },
            onConfirm = viewModel::renameActiveSheet
        )
    }
}

private fun readTextFromUri(context: Context, uri: Uri): String? {
    return try {
        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
    } catch (_: Exception) {
        null
    }
}

private fun writeTextToUri(context: Context, uri: Uri, content: String) {
    try {
        context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(content) }
    } catch (_: Exception) {
        // Handled gracefully
    }
}

private fun queryDisplayName(context: Context, uri: Uri): String? {
    return try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    } catch (_: Exception) {
        null
    }
}
