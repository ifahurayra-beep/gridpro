package com.example.ui

import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.MainActivity
import com.example.data.CellAlign
import com.example.data.CellCoord
import com.example.data.CellData
import com.example.data.CellFillToken
import com.example.data.CellFontFamily
import com.example.data.CellNumberFormat
import com.example.data.CellRange
import com.example.data.CellStyle
import com.example.data.ChartConfig
import com.example.data.SheetRecord
import com.example.data.UiState
import com.example.data.WorkbookRecord
import com.example.data.WorkbookStorage
import com.example.data.WorkbookTemplate
import com.example.engine.ColumnProfile
import com.example.engine.DataAnalysisEngine
import com.example.engine.EvaluatedCell
import com.example.engine.FormulaEngine
import com.example.engine.PivotTableResult
import com.example.engine.SelectionStats
import com.example.engine.SheetInput
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

enum class RibbonTab(val label: String) {
    FILE("File"),
    HOME("Home"),
    INSERT("Insert"),
    PAGE_LAYOUT("Page Layout"),
    FORMULAS("Formulas"),
    DATA("Data"),
    VIEW("View")
}

enum class SheetViewMode(val label: String) {
    NORMAL("Normal"),
    PAGE_LAYOUT("Page Layout"),
    PAGE_BREAK_PREVIEW("Page Break Preview")
}

enum class PageOrientation(val label: String) {
    PORTRAIT("Portrait"),
    LANDSCAPE("Landscape")
}

enum class PagePaperSize(val label: String, val widthPt: Float, val heightPt: Float) {
    A4("A4", 595f, 842f),
    LETTER("Letter", 612f, 792f),
    LEGAL("Legal", 612f, 1008f)
}

enum class PageMargins(val label: String, val horizontalPt: Float, val verticalPt: Float) {
    NORMAL("Normal", 48f, 54f),
    NARROW("Narrow", 24f, 36f),
    WIDE("Wide", 72f, 72f)
}

enum class InspectorTab(val label: String) {
    CHARTS("Charts"),
    PIVOT("Pivot"),
    STATS("Analysis"),
    WORKBOOKS("Files")
}

enum class SyncStatus(val label: String) {
    READY("Synced"),
    DIRTY("Unsaved"),
    SAVING("Saving..."),
    ERROR("Sync Issue")
}

data class SheetSnapshot(
    val cells: Map<String, CellData>,
    val charts: List<ChartConfig>,
    val rowCount: Long,
    val colCount: Long
)

data class WorkspaceUiState(
    val activeWorkbook: WorkbookRecord? = null,
    val sheets: List<SheetRecord> = emptyList(),
    val activeSheetId: String = "",
    val activeSheetName: String = "Sheet1",
    val rowCount: Long = 50L,
    val colCount: Long = 26L,
    val frozenRows: Long = 0L,
    val frozenCols: Long = 0L,
    val cells: Map<String, CellData> = emptyMap(),
    val evaluatedWorkbook: Map<String, Map<String, EvaluatedCell>> = emptyMap(),
    val charts: List<ChartConfig> = emptyList(),
    val columnWidths: Map<String, Int> = emptyMap(),
    val activeCell: CellCoord = CellCoord(0, 0),
    val selectionAnchor: CellCoord = CellCoord(0, 0),
    val isEditingCell: Boolean = false,
    val editorText: String = "",
    val ribbonTab: RibbonTab = RibbonTab.HOME,
    val isRibbonExpanded: Boolean = true,
    val inspectorOpen: Boolean = false,
    val inspectorTab: InspectorTab = InspectorTab.CHARTS,
    val zoomScale: Float = 1.0f,
    val showGridlines: Boolean = true,
    val showFormulas: Boolean = false,
    val tabletopSplit: Boolean = false,
    val findBarVisible: Boolean = false,
    val autoSaveEnabled: Boolean = true,
    val sheetViewMode: SheetViewMode = SheetViewMode.NORMAL,
    val pageOrientation: PageOrientation = PageOrientation.PORTRAIT,
    val pagePaperSize: PagePaperSize = PagePaperSize.A4,
    val pageMargins: PageMargins = PageMargins.NORMAL,
    val pageScalePercent: Int = 100,
    val syncStatus: SyncStatus = SyncStatus.READY,
    val isCloudSynced: Boolean = false,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val selectionStats: SelectionStats = SelectionStats(1, 0, 0, null, null, null, null, null, null),
    val columnProfiles: List<ColumnProfile> = emptyList()
) {
    val selectedRange: CellRange
        get() = CellRange(selectionAnchor, activeCell).normalized()

    val activeEvaluatedCells: Map<String, EvaluatedCell>
        get() = evaluatedWorkbook[activeSheetId].orEmpty()
}

data class PageLayoutMetrics(
    val pageBreakEndCols: Set<Int>,
    val pageStartCols: Map<Int, Int>,
    val rowsPerPage: Int,
    val firstPageColCount: Int,
    val lastColOfFirstPage: Int
)

fun computePageLayoutMetrics(state: WorkspaceUiState): PageLayoutMetrics {
    val colCount = state.colCount.toInt().coerceAtLeast(1)
    val pageWidthPt = if (state.pageOrientation == PageOrientation.PORTRAIT) {
        state.pagePaperSize.widthPt
    } else {
        state.pagePaperSize.heightPt
    }
    val pageHeightPt = if (state.pageOrientation == PageOrientation.PORTRAIT) {
        state.pagePaperSize.heightPt
    } else {
        state.pagePaperSize.widthPt
    }
    val scaleFactor = 100f / state.pageScalePercent.coerceIn(40, 160)
    val printableWidthDp = (pageWidthPt - 2f * state.pageMargins.horizontalPt).coerceAtLeast(160f) * 1.14f * scaleFactor
    val printableHeightPt = (pageHeightPt - 2f * state.pageMargins.verticalPt).coerceAtLeast(180f) * scaleFactor
    val rowsPerPage = (printableHeightPt / 22f).toInt().coerceIn(5, 120)

    val breakCols = LinkedHashSet<Int>()
    val startCols = LinkedHashMap<Int, Int>()
    var currentWidth = 0f
    var pageColIdx = 0
    var firstPageCols = 0
    var firstPageLastCol = 0
    startCols[0] = 0

    for (c in 0 until colCount) {
        val letter = CellCoord.colToLetters(c)
        val w = (state.columnWidths[letter] ?: 110).toFloat()
        if (currentWidth > 0f && currentWidth + w > printableWidthDp) {
            breakCols.add(c - 1)
            if (pageColIdx == 0) {
                firstPageCols = c
                firstPageLastCol = c - 1
            }
            pageColIdx++
            startCols[c] = pageColIdx
            currentWidth = w
        } else {
            currentWidth += w
        }
    }
    if (pageColIdx == 0) {
        firstPageCols = colCount
        firstPageLastCol = colCount - 1
    }

    return PageLayoutMetrics(
        pageBreakEndCols = breakCols,
        pageStartCols = startCols,
        rowsPerPage = rowsPerPage,
        firstPageColCount = firstPageCols,
        lastColOfFirstPage = firstPageLastCol
    )
}

class SpreadsheetViewModel(
    private val repository: WorkbookStorage,
    private val currentUserId: String,
    private val initialWorkbookId: String? = null
) : ViewModel() {

    private val _selectedWorkbookId = MutableStateFlow(initialWorkbookId)
    private val _workspace = MutableStateFlow(WorkspaceUiState(isCloudSynced = repository.isCloudSynced))
    val workspace: StateFlow<WorkspaceUiState> = _workspace.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages = _messages.asSharedFlow()

    private var seededStarter = false
    private var autoSaveJob: Job? = null
    private var sheetsObserverJob: Job? = null

    private val undoStack = ArrayDeque<SheetSnapshot>()
    private val redoStack = ArrayDeque<SheetSnapshot>()
    private var clipboardCells: Map<String, CellData> = emptyMap()
    private var clipboardOrigin: CellCoord = CellCoord(0, 0)
    private var clipboardSize: Pair<Int, Int> = 1 to 1

    val workbooksState: StateFlow<UiState<List<WorkbookRecord>>> =
        repository.observeWorkbooks(currentUserId)
            .map<List<WorkbookRecord>, UiState<List<WorkbookRecord>>> { list ->
                UiState.Success(list)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                emit(UiState.Error(rootError.message ?: "Failed to load workbooks"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    init {
        viewModelScope.launch {
            workbooksState.collectLatest { state ->
                if (state is UiState.Success) {
                    val list = state.data
                    if (list.isEmpty() && !seededStarter) {
                        seededStarter = true
                        val created = repository.createWorkbook(
                            title = "Book1",
                            template = WorkbookTemplate.BLANK
                        )
                        created.onSuccess { id ->
                            _selectedWorkbookId.value = id
                        }.onFailure { err ->
                            _messages.tryEmit(err.localizedMessage ?: "Failed to initialize workbook")
                        }
                    } else if (list.isNotEmpty()) {
                        val currentId = _selectedWorkbookId.value
                        val chosen = list.firstOrNull { it.id == currentId } ?: list.first()
                        if (_selectedWorkbookId.value != chosen.id) {
                            _selectedWorkbookId.value = chosen.id
                        }
                        _workspace.update { it.copy(activeWorkbook = chosen) }
                    }
                }
            }
        }

        viewModelScope.launch {
            _selectedWorkbookId.collectLatest { wbId ->
                sheetsObserverJob?.cancel()
                if (wbId.isNullOrBlank()) return@collectLatest
                sheetsObserverJob = launch {
                    repository.observeSheets(currentUserId, wbId)
                        .catch { error ->
                            val firestoreError = generateSequence(error) { it.cause }
                                .filterIsInstance<FirebaseFirestoreException>()
                                .firstOrNull()
                            if (firestoreError == null && error is CancellationException) throw error
                            _messages.tryEmit(firestoreError?.message ?: error.message ?: "Failed to sync sheets")
                        }
                        .collectLatest { rawSheets ->
                            val wb = (workbooksState.value as? UiState.Success)?.data
                                ?.firstOrNull { it.id == wbId }
                            val orderMap = wb?.sheetOrder?.withIndex()?.associate { it.value to it.index }.orEmpty()
                            val ordered = rawSheets.sortedBy { orderMap[it.id] ?: Int.MAX_VALUE }
                            val targetSheetId = wb?.activeSheetId?.takeIf { id -> ordered.any { it.id == id } }
                                ?: ordered.firstOrNull()?.id.orEmpty()
                            val activeSheet = ordered.firstOrNull { it.id == targetSheetId }

                            if (activeSheet != null) {
                                val switchedSheet = _workspace.value.activeSheetId != activeSheet.id ||
                                    _workspace.value.activeWorkbook?.id != wbId
                                if (switchedSheet) {
                                    undoStack.clear()
                                    redoStack.clear()
                                    loadSheetIntoWorkspace(wb, ordered, activeSheet)
                                } else {
                                    _workspace.update {
                                        it.copy(
                                            activeWorkbook = wb ?: it.activeWorkbook,
                                            sheets = ordered
                                        )
                                    }
                                }
                            }
                        }
                }
            }
        }
    }

    private fun loadSheetIntoWorkspace(
        workbook: WorkbookRecord?,
        sheets: List<SheetRecord>,
        activeSheet: SheetRecord
    ) {
        val typedCells = activeSheet.typedCells()
        val typedCharts = activeSheet.typedCharts()
        val typedWidths = activeSheet.typedColumnWidths()
        val activeCoord = _workspace.value.activeCell
        val rawText = typedCells[activeCoord.toA1()]?.raw.orEmpty()

        val state = _workspace.value.copy(
            activeWorkbook = workbook ?: _workspace.value.activeWorkbook,
            sheets = sheets,
            activeSheetId = activeSheet.id,
            activeSheetName = activeSheet.name,
            rowCount = activeSheet.rowCount.coerceIn(10L, 500L),
            colCount = activeSheet.colCount.coerceIn(5L, 52L),
            frozenRows = activeSheet.frozenRows.coerceIn(0L, 10L),
            frozenCols = activeSheet.frozenCols.coerceIn(0L, 5L),
            cells = typedCells,
            charts = typedCharts,
            columnWidths = typedWidths,
            editorText = rawText,
            isEditingCell = false,
            canUndo = undoStack.isNotEmpty(),
            canRedo = redoStack.isNotEmpty(),
            syncStatus = SyncStatus.READY
        )
        _workspace.value = recomputeDerived(state)
    }

    private fun recomputeDerived(state: WorkspaceUiState): WorkspaceUiState {
        val sheetInputs = state.sheets.map { sheet ->
            if (sheet.id == state.activeSheetId) {
                SheetInput(sheet.id, state.activeSheetName, state.cells)
            } else {
                SheetInput(sheet.id, sheet.name, sheet.typedCells())
            }
        }.ifEmpty {
            listOf(SheetInput(state.activeSheetId.ifBlank { "sheet_1" }, state.activeSheetName, state.cells))
        }

        val evaluated = FormulaEngine.evaluateWorkbook(sheetInputs)
        val activeEval = evaluated[state.activeSheetId].orEmpty()
        val stats = DataAnalysisEngine.computeSelectionStats(state.selectedRange, activeEval)
        val profiles = DataAnalysisEngine.profileColumns(
            colCount = state.colCount.toInt(),
            rowCount = state.rowCount.toInt(),
            cells = state.cells,
            evaluatedCells = activeEval
        )
        return state.copy(
            evaluatedWorkbook = evaluated,
            selectionStats = stats,
            columnProfiles = profiles
        )
    }

    private fun pushUndoSnapshot() {
        val s = _workspace.value
        if (undoStack.size >= 40) undoStack.removeFirst()
        undoStack.addLast(SheetSnapshot(s.cells, s.charts, s.rowCount, s.colCount))
        redoStack.clear()
    }

    private fun applyMutation(
        recordUndo: Boolean = true,
        transform: (WorkspaceUiState) -> WorkspaceUiState
    ) {
        if (recordUndo) pushUndoSnapshot()
        val updated = recomputeDerived(transform(_workspace.value)).copy(
            canUndo = undoStack.isNotEmpty(),
            canRedo = redoStack.isNotEmpty(),
            syncStatus = SyncStatus.DIRTY
        )
        _workspace.value = updated
        scheduleAutoSave()
    }

    private fun scheduleAutoSave() {
        if (!_workspace.value.autoSaveEnabled) return
        autoSaveJob?.cancel()
        autoSaveJob = viewModelScope.launch {
            delay(850L)
            saveNow(silent = true)
        }
    }

    fun toggleAutoSave() {
        val next = !_workspace.value.autoSaveEnabled
        _workspace.update { it.copy(autoSaveEnabled = next) }
        if (next && _workspace.value.syncStatus == SyncStatus.DIRTY) {
            saveNow(silent = true)
        }
    }

    fun saveNow(silent: Boolean = false) {
        val s = _workspace.value
        val wbId = s.activeWorkbook?.id ?: return
        val sheetId = s.activeSheetId.takeIf { it.isNotBlank() } ?: return
        viewModelScope.launch {
            _workspace.update { it.copy(syncStatus = SyncStatus.SAVING) }
            val result = repository.saveSheet(
                workbookId = wbId,
                sheetId = sheetId,
                name = s.activeSheetName,
                rowCount = s.rowCount,
                colCount = s.colCount,
                frozenRows = s.frozenRows,
                frozenCols = s.frozenCols,
                cells = s.cells,
                charts = s.charts,
                columnWidths = s.columnWidths
            )
            result.onSuccess {
                _workspace.update { it.copy(syncStatus = SyncStatus.READY) }
                if (!silent) {
                    _messages.tryEmit(if (repository.isCloudSynced) "Workbook saved to cloud" else "Workbook saved locally")
                }
            }.onFailure { err ->
                _workspace.update { it.copy(syncStatus = SyncStatus.ERROR) }
                _messages.tryEmit(err.localizedMessage ?: "Failed to save sheet")
            }
        }
    }

    fun selectWorkbook(workbookId: String) {
        if (workbookId == _selectedWorkbookId.value) return
        saveNow(silent = true)
        _selectedWorkbookId.value = workbookId
    }

    fun switchSheet(sheetId: String) {
        val wb = _workspace.value.activeWorkbook ?: return
        if (sheetId == _workspace.value.activeSheetId) return
        saveNow(silent = true)
        val target = _workspace.value.sheets.firstOrNull { it.id == sheetId } ?: return
        undoStack.clear()
        redoStack.clear()
        loadSheetIntoWorkspace(wb, _workspace.value.sheets, target)
        viewModelScope.launch {
            repository.updateWorkbookMetadata(wb.id, activeSheetId = sheetId)
        }
    }

    fun addSheet(name: String? = null) {
        val wb = _workspace.value.activeWorkbook ?: return
        saveNow(silent = true)
        val sheetName = name ?: "Sheet${_workspace.value.sheets.size + 1}"
        viewModelScope.launch {
            repository.addSheet(wb, sheetName).onFailure {
                _messages.tryEmit(it.localizedMessage ?: "Could not add sheet")
            }
        }
    }

    fun renameActiveSheet(newName: String) {
        val clean = newName.trim().take(60)
        if (clean.isEmpty()) return
        applyMutation(recordUndo = false) { it.copy(activeSheetName = clean) }
        saveNow(silent = true)
    }

    fun deleteSheet(sheetId: String) {
        val wb = _workspace.value.activeWorkbook ?: return
        viewModelScope.launch {
            repository.deleteSheet(wb, sheetId).onFailure {
                _messages.tryEmit(it.localizedMessage ?: "Cannot delete last sheet")
            }
        }
    }

    fun createWorkbook(title: String, template: WorkbookTemplate) {
        viewModelScope.launch {
            repository.createWorkbook(title, template)
                .onSuccess { id ->
                    _selectedWorkbookId.value = id
                    _messages.tryEmit("Created \"$title\"")
                }
                .onFailure {
                    _messages.tryEmit(it.localizedMessage ?: "Failed to create workbook")
                }
        }
    }

    fun renameActiveWorkbook(newTitle: String) {
        val wbId = _workspace.value.activeWorkbook?.id ?: return
        val clean = newTitle.trim().take(120)
        if (clean.isEmpty()) return
        viewModelScope.launch {
            repository.updateWorkbookMetadata(wbId, title = clean)
                .onSuccess { _messages.tryEmit("Renamed to \"$clean\"") }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Rename failed") }
        }
    }

    fun toggleStarWorkbook(wb: WorkbookRecord) {
        viewModelScope.launch {
            repository.updateWorkbookMetadata(wb.id, starred = !wb.starred)
        }
    }

    fun deleteWorkbook(wbId: String) {
        viewModelScope.launch {
            repository.deleteWorkbook(wbId).onFailure {
                _messages.tryEmit(it.localizedMessage ?: "Delete failed")
            }
        }
    }

    fun selectCell(coord: CellCoord, extendSelection: Boolean = false) {
        val s = _workspace.value
        val clamped = CellCoord(
            col = coord.col.coerceIn(0, s.colCount.toInt() - 1),
            row = coord.row.coerceIn(0, s.rowCount.toInt() - 1)
        )
        if (s.isEditingCell && clamped != s.activeCell) {
            commitEditor()
        }
        val anchor = if (extendSelection) s.selectionAnchor else clamped
        val raw = _workspace.value.cells[clamped.toA1()]?.raw.orEmpty()
        val updated = _workspace.value.copy(
            activeCell = clamped,
            selectionAnchor = anchor,
            isEditingCell = false,
            editorText = raw
        )
        val activeEval = updated.activeEvaluatedCells
        _workspace.value = updated.copy(
            selectionStats = DataAnalysisEngine.computeSelectionStats(updated.selectedRange, activeEval)
        )
    }

    fun jumpToReference(refText: String) {
        val range = CellRange.parse(refText)
        if (range != null) {
            val s = _workspace.value
            val start = CellCoord(
                range.start.col.coerceIn(0, s.colCount.toInt() - 1),
                range.start.row.coerceIn(0, s.rowCount.toInt() - 1)
            )
            val end = CellCoord(
                range.end.col.coerceIn(0, s.colCount.toInt() - 1),
                range.end.row.coerceIn(0, s.rowCount.toInt() - 1)
            )
            val raw = s.cells[start.toA1()]?.raw.orEmpty()
            val updated = s.copy(
                selectionAnchor = start,
                activeCell = end,
                isEditingCell = false,
                editorText = raw
            )
            _workspace.value = updated.copy(
                selectionStats = DataAnalysisEngine.computeSelectionStats(
                    updated.selectedRange,
                    updated.activeEvaluatedCells
                )
            )
        } else {
            _messages.tryEmit("Invalid cell reference: $refText")
        }
    }

    fun selectAll() {
        val s = _workspace.value
        val bounds = DataAnalysisEngine.detectTableBounds(s.cells, s.rowCount.toInt(), s.colCount.toInt())
        val updated = s.copy(
            selectionAnchor = bounds.start,
            activeCell = bounds.end,
            isEditingCell = false
        )
        _workspace.value = updated.copy(
            selectionStats = DataAnalysisEngine.computeSelectionStats(
                updated.selectedRange,
                updated.activeEvaluatedCells
            )
        )
    }

    fun moveSelection(dCol: Int, dRow: Int, extend: Boolean = false) {
        val s = _workspace.value
        selectCell(CellCoord(s.activeCell.col + dCol, s.activeCell.row + dRow), extendSelection = extend)
    }

    fun startEditing(initialChar: String? = null) {
        val s = _workspace.value
        val existingRaw = s.cells[s.activeCell.toA1()]?.raw.orEmpty()
        _workspace.update {
            it.copy(
                isEditingCell = true,
                editorText = initialChar ?: existingRaw
            )
        }
    }

    fun updateEditorText(text: String) {
        _workspace.update { it.copy(editorText = text) }
    }

    fun cancelEditing() {
        val s = _workspace.value
        val raw = s.cells[s.activeCell.toA1()]?.raw.orEmpty()
        _workspace.update { it.copy(isEditingCell = false, editorText = raw) }
    }

    fun commitEditor(moveRowDelta: Int = 0, moveColDelta: Int = 0) {
        val s = _workspace.value
        val key = s.activeCell.toA1()
        val newRaw = s.editorText
        val oldCell = s.cells[key]
        if ((oldCell?.raw.orEmpty()) != newRaw) {
            applyMutation { state ->
                val mutable = state.cells.toMutableMap()
                val style = oldCell?.style ?: CellStyle()
                if (newRaw.isEmpty() && style.isDefault()) {
                    mutable.remove(key)
                } else {
                    mutable[key] = CellData(raw = newRaw, style = style)
                }
                state.copy(cells = mutable, isEditingCell = false)
            }
        } else {
            _workspace.update { it.copy(isEditingCell = false) }
        }
        if (moveRowDelta != 0 || moveColDelta != 0) {
            moveSelection(moveColDelta, moveRowDelta, extend = false)
        }
    }

    fun insertFormulaTemplate(formulaPrefix: String) {
        val s = _workspace.value
        val range = s.selectedRange
        val formula = if (!range.isSingleCell()) {
            "=$formulaPrefix(${range.toA1Range()})"
        } else {
            "=$formulaPrefix("
        }
        _workspace.update { it.copy(isEditingCell = true, editorText = formula) }
    }

    fun applyAutoSum() {
        val s = _workspace.value
        val range = s.selectedRange
        if (!range.isSingleCell()) {
            // Put SUM below the selection if bottom-adjacent row is in grid
            val targetRow = (range.end.row + 1).coerceAtMost(s.rowCount.toInt() - 1)
            applyMutation { state ->
                val mutable = state.cells.toMutableMap()
                for (c in range.start.col..range.end.col) {
                    val colRange = CellRange(CellCoord(c, range.start.row), CellCoord(c, range.end.row)).toA1Range()
                    val targetCoord = CellCoord(c, targetRow).toA1()
                    val existing = mutable[targetCoord]?.style ?: CellStyle(bold = true, format = CellNumberFormat.NUMBER)
                    mutable[targetCoord] = CellData("=SUM($colRange)", existing.copy(bold = true))
                }
                val dest = CellCoord(range.start.col, targetRow)
                state.copy(
                    cells = mutable,
                    activeCell = dest,
                    selectionAnchor = dest,
                    editorText = mutable[dest.toA1()]?.raw.orEmpty()
                )
            }
            return
        }

        // Single cell: scan upwards for contiguous numeric cells
        val col = s.activeCell.col
        val row = s.activeCell.row
        if (row == 0) {
            insertFormulaTemplate("SUM")
            return
        }
        var topRow = row - 1
        while (topRow > 0) {
            val prev = s.activeEvaluatedCells[CellCoord(col, topRow - 1).toA1()]?.value
            if (prev is com.example.engine.CellValue.NumberVal) topRow-- else break
        }
        val sumRange = CellRange(CellCoord(col, topRow), CellCoord(col, row - 1)).toA1Range()
        val formula = "=SUM($sumRange)"
        applyMutation { state ->
            val mutable = state.cells.toMutableMap()
            val oldStyle = mutable[state.activeCell.toA1()]?.style ?: CellStyle(bold = true)
            mutable[state.activeCell.toA1()] = CellData(formula, oldStyle.copy(bold = true))
            state.copy(cells = mutable, editorText = formula, isEditingCell = false)
        }
    }

    fun deleteSelectedCells() {
        val range = _workspace.value.selectedRange
        applyMutation { state ->
            val mutable = state.cells.toMutableMap()
            for (coord in range.allCoords()) {
                val key = coord.toA1()
                val existing = mutable[key] ?: continue
                if (existing.style.isDefault()) mutable.remove(key)
                else mutable[key] = existing.copy(raw = "")
            }
            state.copy(cells = mutable, editorText = "", isEditingCell = false)
        }
    }

    fun copySelection(cut: Boolean = false) {
        val s = _workspace.value
        val range = s.selectedRange
        val copied = LinkedHashMap<String, CellData>()
        for (coord in range.allCoords()) {
            val relCoord = CellCoord(coord.col - range.start.col, coord.row - range.start.row)
            s.cells[coord.toA1()]?.let { copied[relCoord.toA1()] = it }
        }
        clipboardCells = copied
        clipboardOrigin = range.start
        clipboardSize = (range.end.col - range.start.col + 1) to (range.end.row - range.start.row + 1)
        if (cut) deleteSelectedCells()
        _messages.tryEmit(if (cut) "Cut ${range.toA1Range()}" else "Copied ${range.toA1Range()}")
    }

    fun pasteAtSelection() {
        if (clipboardCells.isEmpty()) return
        val s = _workspace.value
        val dest = s.selectedRange.start
        val (w, h) = clipboardSize
        applyMutation { state ->
            val mutable = state.cells.toMutableMap()
            for (r in 0 until h) {
                for (c in 0 until w) {
                    val targetCol = dest.col + c
                    val targetRow = dest.row + r
                    if (targetCol >= state.colCount || targetRow >= state.rowCount) continue
                    val targetKey = CellCoord(targetCol, targetRow).toA1()
                    val srcKey = CellCoord(c, r).toA1()
                    val src = clipboardCells[srcKey]
                    if (src == null) mutable.remove(targetKey)
                    else mutable[targetKey] = src
                }
            }
            val newRaw = mutable[state.activeCell.toA1()]?.raw.orEmpty()
            state.copy(cells = mutable, editorText = newRaw)
        }
    }

    fun undo() {
        val prev = undoStack.removeLastOrNull() ?: return
        val cur = _workspace.value
        redoStack.addLast(SheetSnapshot(cur.cells, cur.charts, cur.rowCount, cur.colCount))
        val updated = recomputeDerived(
            cur.copy(
                cells = prev.cells,
                charts = prev.charts,
                rowCount = prev.rowCount,
                colCount = prev.colCount,
                editorText = prev.cells[cur.activeCell.toA1()]?.raw.orEmpty(),
                isEditingCell = false,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                syncStatus = SyncStatus.DIRTY
            )
        )
        _workspace.value = updated
        scheduleAutoSave()
    }

    fun redo() {
        val next = redoStack.removeLastOrNull() ?: return
        val cur = _workspace.value
        undoStack.addLast(SheetSnapshot(cur.cells, cur.charts, cur.rowCount, cur.colCount))
        val updated = recomputeDerived(
            cur.copy(
                cells = next.cells,
                charts = next.charts,
                rowCount = next.rowCount,
                colCount = next.colCount,
                editorText = next.cells[cur.activeCell.toA1()]?.raw.orEmpty(),
                isEditingCell = false,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                syncStatus = SyncStatus.DIRTY
            )
        )
        _workspace.value = updated
        scheduleAutoSave()
    }

    fun toggleBold() {
        updateSelectedStyle { style, allMatch -> style.copy(bold = !allMatch) }
    }

    fun toggleItalic() {
        updateSelectedStyle { style, allMatch -> style.copy(italic = !allMatch) }
    }

    fun toggleUnderline() {
        updateSelectedStyle { style, allMatch -> style.copy(underline = !allMatch) }
    }

    fun toggleWrapText() {
        updateSelectedStyle { style, allMatch -> style.copy(wrapText = !allMatch) }
    }

    fun setAlign(align: CellAlign) {
        applyStyleTransform { it.copy(align = align) }
    }

    fun setNumberFormat(format: CellNumberFormat) {
        applyStyleTransform { it.copy(format = format) }
    }

    fun setFillToken(token: CellFillToken) {
        applyStyleTransform { it.copy(bg = token) }
    }

    fun setFontFamily(fontFamily: CellFontFamily) {
        applyStyleTransform { it.copy(fontFamily = fontFamily) }
    }

    fun setFontSize(sizeSp: Int) {
        val clamped = sizeSp.coerceIn(8, 28)
        applyStyleTransform { it.copy(fontSizeSp = clamped) }
    }

    fun stepFontSize(delta: Int) {
        val activeSize = _workspace.value.cells[_workspace.value.activeCell.toA1()]?.style?.fontSizeSp ?: 12
        val target = (activeSize + delta).coerceIn(8, 28)
        applyStyleTransform { it.copy(fontSizeSp = target) }
    }

    fun clearFormatting() {
        applyStyleTransform { CellStyle() }
    }

    private fun updateSelectedStyle(transform: (CellStyle, Boolean) -> CellStyle) {
        val s = _workspace.value
        val coords = s.selectedRange.allCoords()
        val allBoldOrItalic = coords.all { coord ->
            val st = s.cells[coord.toA1()]?.style ?: CellStyle()
            transform(st, false) != st
        }.not()
        applyMutation { state ->
            val mutable = state.cells.toMutableMap()
            for (coord in coords) {
                val key = coord.toA1()
                val cur = mutable[key] ?: CellData()
                val nextStyle = transform(cur.style, allBoldOrItalic)
                if (cur.raw.isEmpty() && nextStyle.isDefault()) mutable.remove(key)
                else mutable[key] = cur.copy(style = nextStyle)
            }
            state.copy(cells = mutable)
        }
    }

    private fun applyStyleTransform(transform: (CellStyle) -> CellStyle) {
        val coords = _workspace.value.selectedRange.allCoords()
        applyMutation { state ->
            val mutable = state.cells.toMutableMap()
            for (coord in coords) {
                val key = coord.toA1()
                val cur = mutable[key] ?: CellData()
                val nextStyle = transform(cur.style)
                if (cur.raw.isEmpty() && nextStyle.isDefault()) mutable.remove(key)
                else mutable[key] = cur.copy(style = nextStyle)
            }
            state.copy(cells = mutable)
        }
    }

    fun insertRowBelow() {
        val s = _workspace.value
        val insertAt = s.activeCell.row + 1
        applyMutation { state ->
            val shifted = LinkedHashMap<String, CellData>()
            for ((key, cell) in state.cells) {
                val coord = CellCoord.parseA1(key) ?: continue
                if (coord.row >= insertAt) {
                    val newRow = coord.row + 1
                    if (newRow < state.rowCount) {
                        shifted[CellCoord(coord.col, newRow).toA1()] = cell
                    }
                } else {
                    shifted[key] = cell
                }
            }
            state.copy(
                cells = shifted,
                rowCount = (state.rowCount + 1L).coerceAtMost(500L)
            )
        }
    }

    fun deleteActiveRow() {
        val s = _workspace.value
        val targetRow = s.activeCell.row
        applyMutation { state ->
            val shifted = LinkedHashMap<String, CellData>()
            for ((key, cell) in state.cells) {
                val coord = CellCoord.parseA1(key) ?: continue
                when {
                    coord.row < targetRow -> shifted[key] = cell
                    coord.row > targetRow -> shifted[CellCoord(coord.col, coord.row - 1).toA1()] = cell
                }
            }
            state.copy(cells = shifted, editorText = shifted[state.activeCell.toA1()]?.raw.orEmpty())
        }
    }

    fun insertColRight() {
        val s = _workspace.value
        val insertAt = s.activeCell.col + 1
        applyMutation { state ->
            val shifted = LinkedHashMap<String, CellData>()
            for ((key, cell) in state.cells) {
                val coord = CellCoord.parseA1(key) ?: continue
                if (coord.col >= insertAt) {
                    val newCol = coord.col + 1
                    if (newCol < state.colCount) {
                        shifted[CellCoord(newCol, coord.row).toA1()] = cell
                    }
                } else {
                    shifted[key] = cell
                }
            }
            state.copy(
                cells = shifted,
                colCount = (state.colCount + 1L).coerceAtMost(52L)
            )
        }
    }

    fun deleteActiveCol() {
        val s = _workspace.value
        val targetCol = s.activeCell.col
        applyMutation { state ->
            val shifted = LinkedHashMap<String, CellData>()
            for ((key, cell) in state.cells) {
                val coord = CellCoord.parseA1(key) ?: continue
                when {
                    coord.col < targetCol -> shifted[key] = cell
                    coord.col > targetCol -> shifted[CellCoord(coord.col - 1, coord.row).toA1()] = cell
                }
            }
            state.copy(cells = shifted, editorText = shifted[state.activeCell.toA1()]?.raw.orEmpty())
        }
    }

    fun adjustColumnWidth(colIndex: Int, deltaDp: Int) {
        val letter = CellCoord.colToLetters(colIndex)
        val cur = _workspace.value.columnWidths[letter] ?: 116
        setColumnWidth(colIndex, cur + deltaDp)
    }

    fun setColumnWidth(colIndex: Int, widthDp: Int) {
        val letter = CellCoord.colToLetters(colIndex)
        val next = widthDp.coerceIn(56, 360)
        _workspace.update { state ->
            state.copy(
                columnWidths = state.columnWidths + (letter to next),
                syncStatus = SyncStatus.DIRTY
            )
        }
        scheduleAutoSave()
    }

    fun toggleFreezeTopRow() {
        _workspace.update {
            it.copy(
                frozenRows = if (it.frozenRows > 0L) 0L else 1L,
                syncStatus = SyncStatus.DIRTY
            )
        }
        scheduleAutoSave()
    }

    fun toggleFreezeFirstCol() {
        _workspace.update {
            it.copy(
                frozenCols = if (it.frozenCols > 0L) 0L else 1L,
                syncStatus = SyncStatus.DIRTY
            )
        }
        scheduleAutoSave()
    }

    fun sortSelection(ascending: Boolean, hasHeader: Boolean = true) {
        val s = _workspace.value
        val range = if (s.selectedRange.isSingleCell()) {
            DataAnalysisEngine.detectTableBounds(s.cells, s.rowCount.toInt(), s.colCount.toInt())
        } else {
            s.selectedRange
        }
        val sortCol = s.activeCell.col.coerceIn(range.start.col, range.end.col)
        applyMutation { state ->
            val sorted = DataAnalysisEngine.sortRangeByColumn(
                cells = state.cells,
                evaluatedCells = state.activeEvaluatedCells,
                range = range,
                sortCol = sortCol,
                ascending = ascending,
                hasHeader = hasHeader
            )
            state.copy(cells = sorted, editorText = sorted[state.activeCell.toA1()]?.raw.orEmpty())
        }
        _messages.tryEmit("Sorted ${range.toA1Range()} by Col ${CellCoord.colToLetters(sortCol)}")
    }

    fun removeDuplicates() {
        val s = _workspace.value
        val range = if (s.selectedRange.isSingleCell()) {
            DataAnalysisEngine.detectTableBounds(s.cells, s.rowCount.toInt(), s.colCount.toInt())
        } else {
            s.selectedRange
        }
        val (cleaned, removed) = DataAnalysisEngine.removeDuplicatesInRange(s.cells, range)
        if (removed == 0) {
            _messages.tryEmit("No duplicate rows found in ${range.toA1Range()}")
        } else {
            applyMutation { state -> state.copy(cells = cleaned) }
            _messages.tryEmit("Removed $removed duplicate row(s)")
        }
    }

    fun findAndReplace(query: String, replacement: String, matchCase: Boolean) {
        val (updated, count) = DataAnalysisEngine.findAndReplace(
            cells = _workspace.value.cells,
            query = query,
            replacement = replacement,
            matchCase = matchCase
        )
        if (count == 0) {
            _messages.tryEmit("No matches found for \"$query\"")
        } else {
            applyMutation { state ->
                state.copy(cells = updated, editorText = updated[state.activeCell.toA1()]?.raw.orEmpty())
            }
            _messages.tryEmit("Replaced $count occurrence(s)")
        }
    }

    fun findFirstMatch(query: String) {
        if (query.isBlank()) return
        val s = _workspace.value
        val matchKey = s.cells.entries
            .firstOrNull { (_, cell) -> cell.raw.contains(query, ignoreCase = true) }
            ?.key
            ?: s.activeEvaluatedCells.entries
                .firstOrNull { (_, ev) -> ev.displayText.contains(query, ignoreCase = true) }
                ?.key
        val coord = matchKey?.let { CellCoord.parseA1(it) }
        if (coord != null) {
            selectCell(coord)
        } else {
            _messages.tryEmit("No cell matching \"$query\"")
        }
    }

    fun addChart(config: ChartConfig) {
        val withId = config.copy(
            id = config.id.ifBlank { "chart_${UUID.randomUUID().toString().take(8)}" }
        )
        applyMutation { state ->
            state.copy(
                charts = (state.charts + withId).take(12),
                inspectorOpen = true,
                inspectorTab = InspectorTab.CHARTS
            )
        }
        _messages.tryEmit("Added ${withId.type.label} chart")
    }

    fun createChartFromSelection(type: com.example.data.ChartType) {
        val s = _workspace.value
        val range = if (s.selectedRange.isSingleCell()) {
            DataAnalysisEngine.detectTableBounds(s.cells, s.rowCount.toInt(), s.colCount.toInt())
        } else {
            s.selectedRange
        }
        val n = range.normalized()
        val hasHeaderRow = n.start.row < n.end.row
        val dataStartRow = if (hasHeaderRow) n.start.row + 1 else n.start.row
        val labelRange = CellRange(
            CellCoord(n.start.col, dataStartRow),
            CellCoord(n.start.col, n.end.row)
        ).toA1Range()
        val valStartCol = if (n.end.col > n.start.col) n.start.col + 1 else n.start.col
        val valueRange = CellRange(
            CellCoord(valStartCol, dataStartRow),
            CellCoord(n.end.col, n.end.row)
        ).toA1Range()
        addChart(
            ChartConfig(
                title = "${s.activeSheetName} (${type.label})",
                type = type,
                labelRange = labelRange,
                valueRange = valueRange,
                showLegend = true
            )
        )
    }

    fun deleteChart(chartId: String) {
        applyMutation { state ->
            state.copy(charts = state.charts.filterNot { it.id == chartId })
        }
    }

    fun insertPivotAsSheet(pivot: PivotTableResult, title: String) {
        val wb = _workspace.value.activeWorkbook ?: return
        val cells = LinkedHashMap<String, CellData>()
        val headerStyle = CellStyle(bold = true, bg = CellFillToken.MINT)
        val totalStyle = CellStyle(bold = true, bg = CellFillToken.SLATE)

        pivot.headers.forEachIndexed { c, text ->
            cells[CellCoord(c, 0).toA1()] = CellData(
                raw = text,
                style = if (c == 0) headerStyle else headerStyle.copy(align = CellAlign.RIGHT)
            )
        }
        pivot.rows.forEachIndexed { rIdx, row ->
            row.forEachIndexed { c, value ->
                cells[CellCoord(c, rIdx + 1).toA1()] = CellData(
                    raw = value,
                    style = if (c == 0) CellStyle(bold = true) else CellStyle(align = CellAlign.RIGHT)
                )
            }
        }
        val grandRowIdx = pivot.rows.size + 1
        pivot.grandTotalRow.forEachIndexed { c, value ->
            cells[CellCoord(c, grandRowIdx).toA1()] = CellData(
                raw = value,
                style = if (c == 0) totalStyle else totalStyle.copy(align = CellAlign.RIGHT)
            )
        }

        viewModelScope.launch {
            repository.addSheet(wb, title.take(60), initialCells = cells)
                .onSuccess { _messages.tryEmit("Inserted Pivot sheet \"$title\"") }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Failed to insert Pivot sheet") }
        }
    }

    fun importCsvAsWorkbook(title: String, csvText: String) {
        val parsed = DataAnalysisEngine.parseCsv(csvText)
        if (parsed.isEmpty()) {
            _messages.tryEmit("CSV file appears empty")
            return
        }
        viewModelScope.launch {
            repository.createWorkbook(
                title = title.removeSuffix(".csv").ifBlank { "Imported CSV" },
                template = WorkbookTemplate.BLANK,
                customCells = parsed
            ).onSuccess { id ->
                _selectedWorkbookId.value = id
                _messages.tryEmit("Imported ${parsed.size} cells from CSV")
            }.onFailure {
                _messages.tryEmit(it.localizedMessage ?: "CSV import failed")
            }
        }
    }

    fun exportActiveSheetCsv(): String {
        val s = _workspace.value
        return DataAnalysisEngine.toCsv(
            cells = s.cells,
            evaluatedCells = s.activeEvaluatedCells,
            rowCount = s.rowCount.toInt(),
            colCount = s.colCount.toInt()
        )
    }

    fun openWorkbookInNewWindow(context: Context, workbookId: String? = _workspace.value.activeWorkbook?.id) {
        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
            if (!workbookId.isNullOrBlank()) {
                putExtra(MainActivity.EXTRA_WORKBOOK_ID, workbookId)
            }
        }
        context.startActivity(intent)
    }

    fun setRibbonTab(tab: RibbonTab) {
        _workspace.update {
            if (it.ribbonTab == tab && !it.isRibbonExpanded) {
                it.copy(ribbonTab = tab, isRibbonExpanded = true)
            } else {
                it.copy(ribbonTab = tab, isRibbonExpanded = true)
            }
        }
    }

    fun toggleRibbonExpanded() {
        _workspace.update { it.copy(isRibbonExpanded = !it.isRibbonExpanded) }
    }

    fun openInspector(tab: InspectorTab) {
        _workspace.update {
            if (it.inspectorOpen && it.inspectorTab == tab) {
                it.copy(inspectorOpen = false)
            } else {
                it.copy(inspectorOpen = true, inspectorTab = tab)
            }
        }
    }

    fun closeInspector() {
        _workspace.update { it.copy(inspectorOpen = false) }
    }

    fun setInspectorOpen(open: Boolean) {
        _workspace.update { it.copy(inspectorOpen = open) }
    }

    fun setZoom(scale: Float) {
        _workspace.update { it.copy(zoomScale = scale.coerceIn(0.75f, 1.5f)) }
    }

    fun toggleGridlines() {
        _workspace.update { it.copy(showGridlines = !it.showGridlines) }
    }

    fun toggleShowFormulas() {
        _workspace.update { it.copy(showFormulas = !it.showFormulas) }
    }

    fun toggleTabletopSplit() {
        _workspace.update {
            val next = !it.tabletopSplit
            it.copy(
                tabletopSplit = next,
                inspectorOpen = if (next) true else it.inspectorOpen
            )
        }
    }

    fun toggleFindBar(visible: Boolean? = null) {
        _workspace.update { it.copy(findBarVisible = visible ?: !it.findBarVisible) }
    }

    fun setSheetViewMode(mode: SheetViewMode) {
        _workspace.update { it.copy(sheetViewMode = mode) }
    }

    fun setPageOrientation(orientation: PageOrientation) {
        _workspace.update { it.copy(pageOrientation = orientation) }
    }

    fun setPagePaperSize(size: PagePaperSize) {
        _workspace.update { it.copy(pagePaperSize = size) }
    }

    fun setPageMargins(margins: PageMargins) {
        _workspace.update { it.copy(pageMargins = margins) }
    }

    fun setPageScalePercent(percent: Int) {
        _workspace.update { it.copy(pageScalePercent = percent.coerceIn(40, 160)) }
    }
}
