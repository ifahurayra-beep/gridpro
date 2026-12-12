package com.example.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CropLandscape
import androidx.compose.material.icons.filled.CropPortrait
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.isShiftPressed
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CellAlign
import com.example.data.CellCoord
import com.example.data.CellFillToken
import com.example.data.CellFontFamily
import com.example.data.CellNumberFormat
import com.example.engine.CellValue
import com.example.ui.PageLayoutMetrics
import com.example.ui.PageOrientation
import com.example.ui.SheetViewMode
import com.example.ui.WorkspaceUiState
import com.example.ui.computePageLayoutMetrics
import com.example.ui.theme.CellFillAmber
import com.example.ui.theme.CellFillAmberDark
import com.example.ui.theme.CellFillCoral
import com.example.ui.theme.CellFillCoralDark
import com.example.ui.theme.CellFillMint
import com.example.ui.theme.CellFillMintDark
import com.example.ui.theme.CellFillSky
import com.example.ui.theme.CellFillSkyDark
import com.example.ui.theme.CellFillSlate
import com.example.ui.theme.CellFillSlateDark
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalSpreadsheetColors
import com.example.ui.theme.resolveCellFontFamily
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberUpdatedState
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun SpreadsheetGrid(
    state: WorkspaceUiState,
    onSelectCell: (CellCoord, Boolean) -> Unit,
    onStartEditing: () -> Unit,
    onEditorTextChange: (String) -> Unit,
    onCommitWithDelta: (rowDelta: Int, colDelta: Int) -> Unit,
    onCancelEditing: () -> Unit,
    onRequestGridFocus: () -> Unit,
    onSelectAll: () -> Unit,
    onWidenColumn: (Int) -> Unit,
    onResizeColumn: (Int, Int) -> Unit,
    onCopy: (Boolean) -> Unit,
    onPaste: () -> Unit,
    onDeleteCells: () -> Unit,
    onAutoSum: () -> Unit,
    onInsertRow: () -> Unit,
    onDeleteRow: () -> Unit,
    onInsertCol: () -> Unit,
    onDeleteCol: () -> Unit,
    onSetNumberFormat: (CellNumberFormat) -> Unit,
    onSetPageOrientation: (PageOrientation) -> Unit,
    onSetPageScalePercent: (Int) -> Unit,
    onSetSheetViewMode: (SheetViewMode) -> Unit,
    horizontalScrollState: ScrollState = rememberScrollState(),
    modifier: Modifier = Modifier
) {
    val sheetColors = LocalSpreadsheetColors.current
    val density = LocalDensity.current
    val verticalListState = rememberLazyListState()

    val zoom = state.zoomScale
    val rowHeaderWidth = (38 * zoom).dp
    val colHeaderHeight = (24 * zoom).dp
    val rowHeight = (26 * zoom).dp
    val colCount = state.colCount.toInt()
    val rowCount = state.rowCount.toInt()
    val frozenRows = state.frozenRows.toInt().coerceIn(0, minOf(4, rowCount - 1))
    val frozenCols = state.frozenCols.toInt().coerceIn(0, minOf(3, colCount - 1))

    val baseWidths: List<Int> = remember(colCount, state.columnWidths) {
        List(colCount) { c ->
            val letter = CellCoord.colToLetters(c)
            state.columnWidths[letter] ?: 110
        }
    }

    val colWidths: List<Dp> = remember(baseWidths, zoom) {
        baseWidths.map { (it * zoom).dp }
    }

    var scrollableBodyWidthPx by remember { mutableIntStateOf(0) }
    val selectedRange = state.selectedRange
    var contextMenuCell by remember { mutableStateOf<CellCoord?>(null) }

    val showPageBreaks = state.sheetViewMode != SheetViewMode.NORMAL
    val pageMetrics = remember(
        colCount,
        state.columnWidths,
        state.pageOrientation,
        state.pagePaperSize,
        state.pageMargins,
        state.pageScalePercent
    ) { computePageLayoutMetrics(state) }

    val latestState by rememberUpdatedState(state)
    val latestColWidths by rememberUpdatedState(colWidths)

    // Keep active cell scrolled into view when navigating via keyboard, Find, or Name Box
    LaunchedEffect(state.activeCell, frozenRows, frozenCols, rowCount, colCount, zoom) {
        val activeRow = state.activeCell.row
        if (activeRow >= frozenRows) {
            val itemIdx = (activeRow - frozenRows).coerceIn(0, (rowCount - frozenRows - 1).coerceAtLeast(0))
            val layoutInfo = verticalListState.layoutInfo
            val visibleItem = layoutInfo.visibleItemsInfo.firstOrNull { it.index == itemIdx }
            val isFullyVisible = visibleItem != null &&
                visibleItem.offset >= layoutInfo.viewportStartOffset &&
                (visibleItem.offset + visibleItem.size) <= layoutInfo.viewportEndOffset
            if (!isFullyVisible && layoutInfo.visibleItemsInfo.isNotEmpty()) {
                verticalListState.scrollToItem(itemIdx)
            }
        }

        val activeCol = state.activeCell.col
        if (activeCol >= frozenCols && scrollableBodyWidthPx > 0) {
            var startPx = 0f
            for (c in frozenCols until activeCol) {
                startPx += with(density) { colWidths.getOrElse(c) { 110.dp }.toPx() }
            }
            val colWidthPx = with(density) { colWidths.getOrElse(activeCol) { 110.dp }.toPx() }
            val endPx = startPx + colWidthPx
            val currentScroll = horizontalScrollState.value.toFloat()
            if (startPx < currentScroll) {
                horizontalScrollState.scrollTo(startPx.roundToInt().coerceAtLeast(0))
            } else if (endPx > currentScroll + scrollableBodyWidthPx) {
                horizontalScrollState.scrollTo(
                    (endPx - scrollableBodyWidthPx).roundToInt().coerceAtLeast(0)
                )
            }
        }
    }

    fun pointToCoord(pos: Offset): CellCoord? {
        val rowHeaderPx = with(density) { rowHeaderWidth.toPx() }
        val colHeaderPx = with(density) { colHeaderHeight.toPx() }
        val rowHeightPx = with(density) { rowHeight.toPx() }.coerceAtLeast(1f)
        if (pos.x < rowHeaderPx || pos.y < colHeaderPx) return null

        val widths = latestColWidths
        val gridX = pos.x - rowHeaderPx
        var frozenWidthAccum = 0f
        var resolvedCol = -1
        for (c in 0 until frozenCols) {
            val wPx = with(density) { widths.getOrElse(c) { 110.dp }.toPx() }
            if (gridX < frozenWidthAccum + wPx) {
                resolvedCol = c
                break
            }
            frozenWidthAccum += wPx
        }
        if (resolvedCol == -1) {
            val scrollX = (gridX - frozenWidthAccum) + horizontalScrollState.value.toFloat()
            var scrollAccum = 0f
            resolvedCol = (colCount - 1).coerceAtLeast(0)
            for (c in frozenCols until colCount) {
                val wPx = with(density) { widths.getOrElse(c) { 110.dp }.toPx() }
                if (scrollX < scrollAccum + wPx) {
                    resolvedCol = c
                    break
                }
                scrollAccum += wPx
            }
        }

        val gridY = pos.y - colHeaderPx
        val frozenHeightPx = frozenRows * rowHeightPx
        val resolvedRow = if (gridY < frozenHeightPx) {
            (gridY / rowHeightPx).toInt().coerceIn(0, (frozenRows - 1).coerceAtLeast(0))
        } else {
            val bodyY = gridY - frozenHeightPx
            val visible = verticalListState.layoutInfo.visibleItemsInfo
            val hit = visible.firstOrNull { item ->
                bodyY >= item.offset && bodyY < (item.offset + item.size)
            }
            if (hit != null) {
                (hit.index + frozenRows).coerceIn(0, (rowCount - 1).coerceAtLeast(0))
            } else {
                val approxIdx = verticalListState.firstVisibleItemIndex +
                    ((bodyY + verticalListState.firstVisibleItemScrollOffset) / rowHeightPx).toInt()
                (approxIdx + frozenRows).coerceIn(0, (rowCount - 1).coerceAtLeast(0))
            }
        }

        return CellCoord(
            col = resolvedCol.coerceIn(0, (colCount - 1).coerceAtLeast(0)),
            row = resolvedRow.coerceIn(0, (rowCount - 1).coerceAtLeast(0))
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(sheetColors.sheetCanvas)
            .testTag("spreadsheet_grid")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (showPageBreaks) {
                PageLayoutStatusBanner(
                    state = state,
                    metrics = pageMetrics,
                    onSetPageOrientation = onSetPageOrientation,
                    onSetPageScalePercent = onSetPageScalePercent,
                    onExitPageView = { onSetSheetViewMode(SheetViewMode.NORMAL) }
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .pointerInput(frozenRows, frozenCols, rowCount, colCount, zoom) {
                    var mousePressOrigin: Offset? = null
                    var mousePressAnchor: CellCoord? = null
                    var isDraggingSelection = false
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull() ?: continue
                            if (change.type != PointerType.Mouse) continue

                            when (event.type) {
                                PointerEventType.Press -> {
                                    if (event.buttons.isPrimaryPressed &&
                                        !event.buttons.isSecondaryPressed &&
                                        !latestState.isEditingCell
                                    ) {
                                        val coord = pointToCoord(change.position)
                                        if (coord != null) {
                                            mousePressOrigin = change.position
                                            mousePressAnchor = coord
                                            isDraggingSelection = false
                                        }
                                    }
                                }
                                PointerEventType.Move -> {
                                    val origin = mousePressOrigin
                                    val anchor = mousePressAnchor
                                    if (origin != null && anchor != null && event.buttons.isPrimaryPressed) {
                                        val dist = hypot(
                                            change.position.x - origin.x,
                                            change.position.y - origin.y
                                        )
                                        if (!isDraggingSelection && dist > 6f) {
                                            isDraggingSelection = true
                                            if (!event.keyboardModifiers.isShiftPressed) {
                                                onSelectCell(anchor, false)
                                            } else {
                                                onSelectCell(anchor, true)
                                            }
                                        }
                                        if (isDraggingSelection) {
                                            event.changes.forEach { it.consume() }
                                            pointToCoord(change.position)?.let { target ->
                                                onSelectCell(target, true)
                                            }
                                        }
                                    } else {
                                        mousePressOrigin = null
                                        mousePressAnchor = null
                                        isDraggingSelection = false
                                    }
                                }
                                PointerEventType.Release -> {
                                    if (isDraggingSelection) {
                                        event.changes.forEach { it.consume() }
                                        onRequestGridFocus()
                                    }
                                    mousePressOrigin = null
                                    mousePressAnchor = null
                                    isDraggingSelection = false
                                }
                                else -> Unit
                            }
                        }
                    }
                }
        ) {
            // 1. Sticky Column Headers (Corner + Frozen Cols + Scrollable Cols with mouse drag resizer)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(colHeaderHeight)
                    .background(sheetColors.headerBg)
            ) {
                // Corner Select-All Cell (classic PC Excel diagonal triangle)
                val triangleColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.48f)
                Box(
                    modifier = Modifier
                        .width(rowHeaderWidth)
                        .fillMaxHeight()
                        .border(0.5.dp, sheetColors.gridLine)
                        .drawWithContent {
                            drawContent()
                            val pad = 4.dp.toPx()
                            val triSize = 9.dp.toPx()
                            val path = Path().apply {
                                moveTo(size.width - pad, size.height - pad)
                                lineTo(size.width - pad - triSize, size.height - pad)
                                lineTo(size.width - pad, size.height - pad - triSize)
                                close()
                            }
                            drawPath(path, color = triangleColor)
                        }
                        .pointerHoverIcon(PointerIcon.Hand)
                        .clickable(onClick = onSelectAll)
                        .testTag("grid_select_all_corner")
                )

                // Frozen Left Column Headers
                for (c in 0 until frozenCols) {
                    ColumnHeaderCell(
                        colIndex = c,
                        baseWidthDp = baseWidths[c],
                        width = colWidths[c],
                        zoom = zoom,
                        isActive = c in selectedRange.start.col..selectedRange.end.col,
                        showPageBreakRight = showPageBreaks && c in pageMetrics.pageBreakEndCols,
                        onSelectColumn = {
                            onSelectCell(CellCoord(c, 0), false)
                            onSelectCell(CellCoord(c, rowCount - 1), true)
                        },
                        onWiden = { onWidenColumn(c) },
                        onResize = { newWidth -> onResizeColumn(c, newWidth) }
                    )
                }

                // Scrollable Column Headers
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .onSizeChanged { scrollableBodyWidthPx = it.width }
                        .horizontalScroll(horizontalScrollState)
                ) {
                    for (c in frozenCols until colCount) {
                        ColumnHeaderCell(
                            colIndex = c,
                            baseWidthDp = baseWidths[c],
                            width = colWidths[c],
                            zoom = zoom,
                            isActive = c in selectedRange.start.col..selectedRange.end.col,
                            showPageBreakRight = showPageBreaks && c in pageMetrics.pageBreakEndCols,
                            onSelectColumn = {
                                onSelectCell(CellCoord(c, 0), false)
                                onSelectCell(CellCoord(c, rowCount - 1), true)
                            },
                            onWiden = { onWidenColumn(c) },
                            onResize = { newWidth -> onResizeColumn(c, newWidth) }
                        )
                    }
                }
            }

            // 2. Frozen Top Rows (if frozenRows > 0)
            if (frozenRows > 0) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    for (r in 0 until frozenRows) {
                        GridDataRow(
                            rowIndex = r,
                            rowHeight = rowHeight,
                            rowHeaderWidth = rowHeaderWidth,
                            colCount = colCount,
                            frozenCols = frozenCols,
                            colWidths = colWidths,
                            horizontalScrollState = horizontalScrollState,
                            state = state,
                            zoom = zoom,
                            showPageBreaks = showPageBreaks,
                            pageMetrics = pageMetrics,
                            onSelectCell = onSelectCell,
                            onStartEditing = onStartEditing,
                            onEditorTextChange = onEditorTextChange,
                            onCommitWithDelta = onCommitWithDelta,
                            onCancelEditing = onCancelEditing,
                            onRequestGridFocus = onRequestGridFocus,
                            onRightClickCell = { coord ->
                                if (!state.selectedRange.contains(coord)) {
                                    onSelectCell(coord, false)
                                }
                                contextMenuCell = coord
                            }
                        )
                    }
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                        thickness = 1.dp
                    )
                }
            }

            // 3. Virtualized Scrollable Body Rows
            LazyColumn(
                state = verticalListState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                items(
                    count = (rowCount - frozenRows).coerceAtLeast(0),
                    key = { idx -> idx + frozenRows }
                ) { idx ->
                    val r = idx + frozenRows
                    GridDataRow(
                        rowIndex = r,
                        rowHeight = rowHeight,
                        rowHeaderWidth = rowHeaderWidth,
                        colCount = colCount,
                        frozenCols = frozenCols,
                        colWidths = colWidths,
                        horizontalScrollState = horizontalScrollState,
                        state = state,
                        zoom = zoom,
                        showPageBreaks = showPageBreaks,
                        pageMetrics = pageMetrics,
                        onSelectCell = onSelectCell,
                        onStartEditing = onStartEditing,
                        onEditorTextChange = onEditorTextChange,
                        onCommitWithDelta = onCommitWithDelta,
                        onCancelEditing = onCancelEditing,
                        onRequestGridFocus = onRequestGridFocus,
                        onRightClickCell = { coord ->
                            if (!state.selectedRange.contains(coord)) {
                                onSelectCell(coord, false)
                            }
                            contextMenuCell = coord
                        }
                    )
                }
            }
        }
        }

        // Desktop Right-Click Context Menu for PC Mouse workflow
        DropdownMenu(
            expanded = contextMenuCell != null,
            onDismissRequest = { contextMenuCell = null }
        ) {
            DropdownMenuItem(
                text = { Text("Cut (Ctrl+X)") },
                onClick = { contextMenuCell = null; onCopy(true) }
            )
            DropdownMenuItem(
                text = { Text("Copy (Ctrl+C)") },
                onClick = { contextMenuCell = null; onCopy(false) }
            )
            DropdownMenuItem(
                text = { Text("Paste (Ctrl+V)") },
                onClick = { contextMenuCell = null; onPaste() }
            )
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text("AutoSum (Alt+=)") },
                onClick = { contextMenuCell = null; onAutoSum() }
            )
            DropdownMenuItem(
                text = { Text("Format as Currency ($)") },
                onClick = { contextMenuCell = null; onSetNumberFormat(CellNumberFormat.CURRENCY) }
            )
            DropdownMenuItem(
                text = { Text("Format as Percent (%)") },
                onClick = { contextMenuCell = null; onSetNumberFormat(CellNumberFormat.PERCENT) }
            )
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text("Insert Row Below") },
                onClick = { contextMenuCell = null; onInsertRow() }
            )
            DropdownMenuItem(
                text = { Text("Delete Row") },
                onClick = { contextMenuCell = null; onDeleteRow() }
            )
            DropdownMenuItem(
                text = { Text("Insert Column Right") },
                onClick = { contextMenuCell = null; onInsertCol() }
            )
            DropdownMenuItem(
                text = { Text("Delete Column") },
                onClick = { contextMenuCell = null; onDeleteCol() }
            )
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text("Clear Contents (Del)") },
                onClick = { contextMenuCell = null; onDeleteCells() }
            )
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun ColumnHeaderCell(
    colIndex: Int,
    baseWidthDp: Int,
    width: Dp,
    zoom: Float,
    isActive: Boolean,
    showPageBreakRight: Boolean,
    onSelectColumn: () -> Unit,
    onWiden: () -> Unit,
    onResize: (Int) -> Unit
) {
    val sheetColors = LocalSpreadsheetColors.current
    val density = LocalDensity.current

    Box(
        modifier = Modifier
            .width(width)
            .fillMaxHeight()
            .background(if (isActive) sheetColors.headerActiveBg else sheetColors.headerBg)
            .border(0.5.dp, sheetColors.gridLine)
            .drawWithContent {
                drawContent()
                if (isActive) {
                    val accentPx = 2.dp.toPx()
                    drawLine(
                        color = sheetColors.selectionBorder,
                        start = Offset(0f, size.height - accentPx / 2f),
                        end = Offset(size.width, size.height - accentPx / 2f),
                        strokeWidth = accentPx
                    )
                }
                if (showPageBreakRight) {
                    val strokePx = 2.dp.toPx()
                    drawLine(
                        color = Color(0xFF1A73E8),
                        start = Offset(size.width - strokePx / 2f, 0f),
                        end = Offset(size.width - strokePx / 2f, size.height),
                        strokeWidth = strokePx
                    )
                }
            }
            .pointerHoverIcon(PointerIcon.Hand)
            .combinedClickable(
                onClick = onSelectColumn,
                onDoubleClick = onWiden
            )
    ) {
        Text(
            text = CellCoord.colToLetters(colIndex),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
            color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.Center)
        )

        // Mouse-draggable column width resize grip on right edge
        val latestBaseWidth by rememberUpdatedState(baseWidthDp)
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(8.dp)
                .fillMaxHeight()
                .pointerHoverIcon(PointerIcon.Crosshair)
                .pointerInput(colIndex, zoom) {
                    var startWidth = latestBaseWidth
                    var accumPx = 0f
                    detectHorizontalDragGestures(
                        onDragStart = {
                            startWidth = latestBaseWidth
                            accumPx = 0f
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            accumPx += dragAmount
                            val deltaDp = with(density) { (accumPx / zoom).toDp().value }.roundToInt()
                            onResize((startWidth + deltaDp).coerceIn(56, 360))
                        }
                    )
                }
        )
    }
}

@Composable
private fun GridDataRow(
    rowIndex: Int,
    rowHeight: Dp,
    rowHeaderWidth: Dp,
    colCount: Int,
    frozenCols: Int,
    colWidths: List<Dp>,
    horizontalScrollState: ScrollState,
    state: WorkspaceUiState,
    zoom: Float,
    showPageBreaks: Boolean,
    pageMetrics: PageLayoutMetrics,
    onSelectCell: (CellCoord, Boolean) -> Unit,
    onStartEditing: () -> Unit,
    onEditorTextChange: (String) -> Unit,
    onCommitWithDelta: (Int, Int) -> Unit,
    onCancelEditing: () -> Unit,
    onRequestGridFocus: () -> Unit,
    onRightClickCell: (CellCoord) -> Unit
) {
    val sheetColors = LocalSpreadsheetColors.current
    val selectedRange = state.selectedRange
    val isRowActive = rowIndex in selectedRange.start.row..selectedRange.end.row
    val isPageRowEnd = showPageBreaks && ((rowIndex + 1) % pageMetrics.rowsPerPage == 0)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(rowHeight)
    ) {
        // Row Header
        Box(
            modifier = Modifier
                .width(rowHeaderWidth)
                .fillMaxHeight()
                .background(if (isRowActive) sheetColors.headerActiveBg else sheetColors.headerBg)
                .border(0.5.dp, sheetColors.gridLine)
                .drawWithContent {
                    drawContent()
                    if (isRowActive) {
                        val accentPx = 2.dp.toPx()
                        drawLine(
                            color = sheetColors.selectionBorder,
                            start = Offset(size.width - accentPx / 2f, 0f),
                            end = Offset(size.width - accentPx / 2f, size.height),
                            strokeWidth = accentPx
                        )
                    }
                    if (isPageRowEnd) {
                        val strokePx = 2.dp.toPx()
                        drawLine(
                            color = Color(0xFF1A73E8),
                            start = Offset(0f, size.height - strokePx / 2f),
                            end = Offset(size.width, size.height - strokePx / 2f),
                            strokeWidth = strokePx
                        )
                    }
                }
                .pointerHoverIcon(PointerIcon.Hand)
                .clickable {
                    onSelectCell(CellCoord(0, rowIndex), false)
                    onSelectCell(CellCoord(colCount - 1, rowIndex), true)
                    onRequestGridFocus()
                },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = (rowIndex + 1).toString(),
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = (11 * zoom).sp,
                fontWeight = if (isRowActive) FontWeight.Bold else FontWeight.Normal,
                color = if (isRowActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Frozen Columns
        for (c in 0 until frozenCols) {
            GridCell(
                coord = CellCoord(c, rowIndex),
                width = colWidths[c],
                state = state,
                zoom = zoom,
                showPageBreaks = showPageBreaks,
                pageMetrics = pageMetrics,
                isPageColEnd = showPageBreaks && c in pageMetrics.pageBreakEndCols,
                isPageRowEnd = isPageRowEnd,
                onSelectCell = onSelectCell,
                onStartEditing = onStartEditing,
                onEditorTextChange = onEditorTextChange,
                onCommitWithDelta = onCommitWithDelta,
                onCancelEditing = onCancelEditing,
                onRequestGridFocus = onRequestGridFocus,
                onRightClickCell = onRightClickCell
            )
        }

        // Scrollable Columns
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .horizontalScroll(horizontalScrollState)
        ) {
            for (c in frozenCols until colCount) {
                GridCell(
                    coord = CellCoord(c, rowIndex),
                    width = colWidths[c],
                    state = state,
                    zoom = zoom,
                    showPageBreaks = showPageBreaks,
                    pageMetrics = pageMetrics,
                    isPageColEnd = showPageBreaks && c in pageMetrics.pageBreakEndCols,
                    isPageRowEnd = isPageRowEnd,
                    onSelectCell = onSelectCell,
                    onStartEditing = onStartEditing,
                    onEditorTextChange = onEditorTextChange,
                    onCommitWithDelta = onCommitWithDelta,
                    onCancelEditing = onCancelEditing,
                    onRequestGridFocus = onRequestGridFocus,
                    onRightClickCell = onRightClickCell
                )
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun GridCell(
    coord: CellCoord,
    width: Dp,
    state: WorkspaceUiState,
    zoom: Float,
    showPageBreaks: Boolean,
    pageMetrics: PageLayoutMetrics,
    isPageColEnd: Boolean,
    isPageRowEnd: Boolean,
    onSelectCell: (CellCoord, Boolean) -> Unit,
    onStartEditing: () -> Unit,
    onEditorTextChange: (String) -> Unit,
    onCommitWithDelta: (Int, Int) -> Unit,
    onCancelEditing: () -> Unit,
    onRequestGridFocus: () -> Unit,
    onRightClickCell: (CellCoord) -> Unit
) {
    val sheetColors = LocalSpreadsheetColors.current
    val key = coord.toA1()
    val cellData = state.cells[key]
    val evalCell = state.activeEvaluatedCells[key]
    val isActive = state.activeCell == coord
    val isInRange = state.selectedRange.contains(coord)
    val isInlineEditing = isActive && state.isEditingCell
    var isHovered by remember { mutableStateOf(false) }

    val customFill = when (cellData?.style?.bg ?: CellFillToken.NONE) {
        CellFillToken.NONE -> Color.Transparent
        CellFillToken.MINT -> if (sheetColors.isDark) CellFillMintDark else CellFillMint
        CellFillToken.AMBER -> if (sheetColors.isDark) CellFillAmberDark else CellFillAmber
        CellFillToken.CORAL -> if (sheetColors.isDark) CellFillCoralDark else CellFillCoral
        CellFillToken.SKY -> if (sheetColors.isDark) CellFillSkyDark else CellFillSky
        CellFillToken.SLATE -> if (sheetColors.isDark) CellFillSlateDark else CellFillSlate
    }

    val bgColor = when {
        isActive -> if (customFill != Color.Transparent) customFill else sheetColors.sheetCanvas
        isInRange -> sheetColors.selectionFill
        customFill != Color.Transparent -> customFill
        isHovered -> sheetColors.selectionFill.copy(alpha = 0.45f)
        else -> sheetColors.sheetCanvas
    }

    val borderColor = when {
        isActive -> sheetColors.selectionBorder
        state.showGridlines -> sheetColors.gridLine
        else -> Color.Transparent
    }

    val isNumeric = evalCell?.value is CellValue.NumberVal
    val textAlign = when (cellData?.style?.align) {
        CellAlign.CENTER -> TextAlign.Center
        CellAlign.RIGHT -> TextAlign.End
        CellAlign.LEFT -> if (isNumeric) TextAlign.End else TextAlign.Start
        null -> if (isNumeric) TextAlign.End else TextAlign.Start
    }

    val displayString = when {
        state.showFormulas && cellData != null && cellData.raw.isNotEmpty() -> cellData.raw
        evalCell != null -> evalCell.displayText
        else -> cellData?.raw.orEmpty()
    }

    Box(
        modifier = Modifier
            .width(width)
            .fillMaxHeight()
            .background(bgColor)
            .border(
                width = if (isActive) 2.dp else 0.5.dp,
                color = borderColor
            )
            .drawWithContent {
                drawContent()
                if (showPageBreaks) {
                    val lineColor = Color(0xFF1A73E8)
                    val strokePx = 2.dp.toPx()
                    val dashEffect = if (state.sheetViewMode == SheetViewMode.PAGE_LAYOUT) {
                        PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                    } else null
                    if (isPageColEnd) {
                        drawLine(
                            color = lineColor,
                            start = Offset(size.width - strokePx / 2f, 0f),
                            end = Offset(size.width - strokePx / 2f, size.height),
                            strokeWidth = strokePx,
                            pathEffect = dashEffect
                        )
                    }
                    if (isPageRowEnd) {
                        drawLine(
                            color = lineColor,
                            start = Offset(0f, size.height - strokePx / 2f),
                            end = Offset(size.width, size.height - strokePx / 2f),
                            strokeWidth = strokePx,
                            pathEffect = dashEffect
                        )
                    }
                }
            }
            .pointerHoverIcon(if (isInlineEditing) PointerIcon.Text else PointerIcon.Crosshair)
            .pointerInput(coord) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        when (event.type) {
                            PointerEventType.Enter -> isHovered = true
                            PointerEventType.Exit -> isHovered = false
                            PointerEventType.Press -> {
                                if (event.buttons.isSecondaryPressed) {
                                    event.changes.forEach { it.consume() }
                                    onRightClickCell(coord)
                                } else if (event.keyboardModifiers.isShiftPressed) {
                                    event.changes.forEach { it.consume() }
                                    onSelectCell(coord, true)
                                }
                            }
                            else -> Unit
                        }
                    }
                }
            }
            .combinedClickable(
                onClick = {
                    onSelectCell(coord, false)
                    onRequestGridFocus()
                },
                onDoubleClick = {
                    onSelectCell(coord, false)
                    onStartEditing()
                },
                onLongClick = {
                    onSelectCell(coord, true)
                }
            )
            .padding(horizontal = 6.dp)
            .testTag("cell_$key"),
        contentAlignment = when (textAlign) {
            TextAlign.Center -> Alignment.Center
            TextAlign.End -> Alignment.CenterEnd
            else -> Alignment.CenterStart
        }
    ) {
        val cellFontFamily = resolveCellFontFamily(
            token = cellData?.style?.fontFamily ?: CellFontFamily.DEFAULT,
            isNumericOrFormula = isNumeric || evalCell?.isFormula == true || state.showFormulas
        )
        val cellFontSize = ((cellData?.style?.fontSizeSp ?: 12).toFloat() * zoom).sp

        if (isInlineEditing) {
            val focusRequester = remember { FocusRequester() }
            var textFieldValue by remember(key, isInlineEditing) {
                mutableStateOf(
                    TextFieldValue(
                        text = state.editorText,
                        selection = TextRange(state.editorText.length)
                    )
                )
            }
            LaunchedEffect(state.editorText, isInlineEditing) {
                if (isInlineEditing && textFieldValue.text != state.editorText) {
                    textFieldValue = TextFieldValue(
                        text = state.editorText,
                        selection = TextRange(state.editorText.length)
                    )
                }
            }
            LaunchedEffect(key, isInlineEditing) {
                focusRequester.requestFocus()
            }
            BasicTextField(
                value = textFieldValue,
                onValueChange = { next ->
                    textFieldValue = next
                    onEditorTextChange(next.text)
                },
                singleLine = true,
                textStyle = TextStyle(
                    fontFamily = if ((cellData?.style?.fontFamily ?: CellFontFamily.DEFAULT) == CellFontFamily.DEFAULT) {
                        JetBrainsMonoFontFamily
                    } else {
                        cellFontFamily
                    },
                    fontSize = cellFontSize,
                    color = MaterialTheme.colorScheme.onSurface
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = {
                        onCommitWithDelta(1, 0)
                        onRequestGridFocus()
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .onPreviewKeyEvent { keyEvent ->
                        if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                        val shift = keyEvent.isShiftPressed
                        when (keyEvent.key) {
                            Key.Enter, Key.NumPadEnter -> {
                                onCommitWithDelta(if (shift) -1 else 1, 0)
                                onRequestGridFocus()
                                true
                            }
                            Key.Tab -> {
                                onCommitWithDelta(0, if (shift) -1 else 1)
                                onRequestGridFocus()
                                true
                            }
                            Key.Escape -> {
                                onCancelEditing()
                                onRequestGridFocus()
                                true
                            }
                            else -> false
                        }
                    }
                    .testTag("inline_cell_editor")
            )
        } else {
            val wrap = cellData?.style?.wrapText == true
            Text(
                text = displayString,
                fontFamily = cellFontFamily,
                fontSize = cellFontSize,
                fontWeight = if (cellData?.style?.bold == true) FontWeight.Bold else FontWeight.Normal,
                fontStyle = if (cellData?.style?.italic == true) FontStyle.Italic else FontStyle.Normal,
                textDecoration = if (cellData?.style?.underline == true) TextDecoration.Underline else TextDecoration.None,
                color = if (evalCell?.isError == true) ErrorRed else MaterialTheme.colorScheme.onSurface,
                textAlign = textAlign,
                softWrap = wrap,
                maxLines = if (wrap) 3 else 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Page start corner badge when viewing Page Layout / Page Break Preview
        if (showPageBreaks && coord.col in pageMetrics.pageStartCols && (coord.row % pageMetrics.rowsPerPage == 0)) {
            val hIdx = pageMetrics.pageStartCols[coord.col] ?: 0
            val vIdx = coord.row / pageMetrics.rowsPerPage
            val pageNumber = vIdx * pageMetrics.pageStartCols.size.coerceAtLeast(1) + hIdx + 1
            Surface(
                color = Color(0xFF1A73E8).copy(alpha = 0.14f),
                shape = RoundedCornerShape(3.dp),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 1.dp, end = 2.dp)
            ) {
                Text(
                    text = "P$pageNumber",
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1A73E8),
                    modifier = Modifier.padding(horizontal = 3.dp, vertical = 0.dp)
                )
            }
        }

        // Classic PC Excel square fill-handle on active cell bottom-right corner
        if (isActive && !isInlineEditing) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(5.5.dp)
                    .background(sheetColors.selectionBorder)
                    .border(0.75.dp, sheetColors.sheetCanvas)
            )
        }
    }
}

@Composable
private fun PageLayoutStatusBanner(
    state: WorkspaceUiState,
    metrics: PageLayoutMetrics,
    onSetPageOrientation: (PageOrientation) -> Unit,
    onSetPageScalePercent: (Int) -> Unit,
    onExitPageView: () -> Unit
) {
    val sheetColors = LocalSpreadsheetColors.current
    val bannerBg = if (sheetColors.isDark) Color(0xFF162436) else Color(0xFFE8F0FE)
    val accentBlue = if (sheetColors.isDark) Color(0xFF60A5FA) else Color(0xFF1A73E8)
    val textPrimary = if (sheetColors.isDark) Color(0xFFDBEAFE) else Color(0xFF1E293B)
    val chipSurface = if (sheetColors.isDark) Color(0xFF1E293B) else Color.White
    val lastColLetter = CellCoord.colToLetters(metrics.lastColOfFirstPage)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(bannerBg)
            .border(0.5.dp, accentBlue.copy(alpha = 0.3f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = state.sheetViewMode.label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = accentBlue
        )
        Text(
            text = "${state.pageOrientation.label} • ${state.pagePaperSize.label} • 1 Page: A–$lastColLetter (${metrics.firstPageColCount} cols) × ${metrics.rowsPerPage} rows",
            style = MaterialTheme.typography.labelSmall,
            color = textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Surface(
            color = if (state.pageOrientation == PageOrientation.PORTRAIT) accentBlue else chipSurface,
            shape = RoundedCornerShape(4.dp),
            modifier = Modifier
                .size(24.dp)
                .pointerHoverIcon(PointerIcon.Hand)
                .clickable { onSetPageOrientation(PageOrientation.PORTRAIT) }
                .testTag("banner_orientation_portrait")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Default.CropPortrait,
                    contentDescription = "Portrait",
                    tint = if (state.pageOrientation == PageOrientation.PORTRAIT) Color.White else accentBlue,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
        Surface(
            color = if (state.pageOrientation == PageOrientation.LANDSCAPE) accentBlue else chipSurface,
            shape = RoundedCornerShape(4.dp),
            modifier = Modifier
                .size(24.dp)
                .pointerHoverIcon(PointerIcon.Hand)
                .clickable { onSetPageOrientation(PageOrientation.LANDSCAPE) }
                .testTag("banner_orientation_landscape")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Default.CropLandscape,
                    contentDescription = "Landscape",
                    tint = if (state.pageOrientation == PageOrientation.LANDSCAPE) Color.White else accentBlue,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clickable { onSetPageScalePercent(state.pageScalePercent - 10) },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Remove, contentDescription = "Scale Down", tint = accentBlue, modifier = Modifier.size(13.dp))
            }
            Text(
                text = "${state.pageScalePercent}%",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = accentBlue,
                modifier = Modifier.clickable { onSetPageScalePercent(100) }
            )
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clickable { onSetPageScalePercent(state.pageScalePercent + 10) },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Add, contentDescription = "Scale Up", tint = accentBlue, modifier = Modifier.size(13.dp))
            }
        }
        Box(
            modifier = Modifier
                .size(22.dp)
                .pointerHoverIcon(PointerIcon.Hand)
                .clickable(onClick = onExitPageView),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Close, contentDescription = "Exit Page View", tint = textPrimary.copy(alpha = 0.7f), modifier = Modifier.size(14.dp))
        }
    }
}

