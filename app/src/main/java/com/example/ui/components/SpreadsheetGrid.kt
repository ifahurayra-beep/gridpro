package com.example.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.isShiftPressed
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CellAlign
import com.example.data.CellCoord
import com.example.data.CellFillToken
import com.example.data.CellNumberFormat
import com.example.engine.CellValue
import com.example.ui.WorkspaceUiState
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
import kotlin.math.roundToInt

@Composable
fun SpreadsheetGrid(
    state: WorkspaceUiState,
    onSelectCell: (CellCoord, Boolean) -> Unit,
    onStartEditing: () -> Unit,
    onEditorTextChange: (String) -> Unit,
    onCommitAndMoveDown: () -> Unit,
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
    modifier: Modifier = Modifier
) {
    val sheetColors = LocalSpreadsheetColors.current
    val horizontalScrollState = rememberScrollState()
    val verticalListState = rememberLazyListState()

    val zoom = state.zoomScale
    val rowHeaderWidth = (44 * zoom).dp
    val colHeaderHeight = (26 * zoom).dp
    val rowHeight = (28 * zoom).dp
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

    val selectedRange = state.selectedRange
    var contextMenuCell by remember { mutableStateOf<CellCoord?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(sheetColors.sheetCanvas)
            .testTag("spreadsheet_grid")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Sticky Column Headers (Corner + Frozen Cols + Scrollable Cols with mouse drag resizer)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(colHeaderHeight)
                    .background(sheetColors.headerBg)
            ) {
                // Corner Select-All Cell
                Box(
                    modifier = Modifier
                        .width(rowHeaderWidth)
                        .fillMaxHeight()
                        .border(0.5.dp, sheetColors.gridLine)
                        .pointerHoverIcon(PointerIcon.Hand)
                        .clickable(onClick = onSelectAll)
                        .testTag("grid_select_all_corner"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.SelectAll,
                        contentDescription = "Select All",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp)
                    )
                }

                // Frozen Left Column Headers
                for (c in 0 until frozenCols) {
                    ColumnHeaderCell(
                        colIndex = c,
                        baseWidthDp = baseWidths[c],
                        width = colWidths[c],
                        zoom = zoom,
                        isActive = c in selectedRange.start.col..selectedRange.end.col,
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
                        .horizontalScroll(horizontalScrollState)
                ) {
                    for (c in frozenCols until colCount) {
                        ColumnHeaderCell(
                            colIndex = c,
                            baseWidthDp = baseWidths[c],
                            width = colWidths[c],
                            zoom = zoom,
                            isActive = c in selectedRange.start.col..selectedRange.end.col,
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
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, sheetColors.selectionBorder.copy(alpha = 0.45f))
                ) {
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
                            onSelectCell = onSelectCell,
                            onStartEditing = onStartEditing,
                            onEditorTextChange = onEditorTextChange,
                            onCommitAndMoveDown = onCommitAndMoveDown,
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
                        onSelectCell = onSelectCell,
                        onStartEditing = onStartEditing,
                        onEditorTextChange = onEditorTextChange,
                        onCommitAndMoveDown = onCommitAndMoveDown,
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
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(8.dp)
                .fillMaxHeight()
                .pointerHoverIcon(PointerIcon.Crosshair)
                .pointerInput(colIndex, baseWidthDp, zoom) {
                    var accumPx = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { accumPx = 0f },
                        onHorizontalDrag = { _, dragAmount ->
                            accumPx += dragAmount
                            val deltaDp = with(density) { (accumPx / zoom).toDp().value }.roundToInt()
                            if (deltaDp != 0) {
                                onResize((baseWidthDp + deltaDp).coerceIn(56, 360))
                            }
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
    onSelectCell: (CellCoord, Boolean) -> Unit,
    onStartEditing: () -> Unit,
    onEditorTextChange: (String) -> Unit,
    onCommitAndMoveDown: () -> Unit,
    onRightClickCell: (CellCoord) -> Unit
) {
    val sheetColors = LocalSpreadsheetColors.current
    val selectedRange = state.selectedRange
    val isRowActive = rowIndex in selectedRange.start.row..selectedRange.end.row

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
                .pointerHoverIcon(PointerIcon.Hand)
                .clickable {
                    onSelectCell(CellCoord(0, rowIndex), false)
                    onSelectCell(CellCoord(colCount - 1, rowIndex), true)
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
                onSelectCell = onSelectCell,
                onStartEditing = onStartEditing,
                onEditorTextChange = onEditorTextChange,
                onCommitAndMoveDown = onCommitAndMoveDown,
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
                    onSelectCell = onSelectCell,
                    onStartEditing = onStartEditing,
                    onEditorTextChange = onEditorTextChange,
                    onCommitAndMoveDown = onCommitAndMoveDown,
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
    onSelectCell: (CellCoord, Boolean) -> Unit,
    onStartEditing: () -> Unit,
    onEditorTextChange: (String) -> Unit,
    onCommitAndMoveDown: () -> Unit,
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
                    if (isActive) {
                        onStartEditing()
                    } else {
                        onSelectCell(coord, false)
                    }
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
        if (isInlineEditing) {
            val focusRequester = remember { FocusRequester() }
            LaunchedEffect(key) {
                focusRequester.requestFocus()
            }
            BasicTextField(
                value = state.editorText,
                onValueChange = onEditorTextChange,
                singleLine = true,
                textStyle = TextStyle(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = (12f * zoom).sp,
                    color = MaterialTheme.colorScheme.onSurface
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onCommitAndMoveDown() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .testTag("inline_cell_editor")
            )
        } else {
            Text(
                text = displayString,
                fontFamily = if (isNumeric || evalCell?.isFormula == true || state.showFormulas) {
                    JetBrainsMonoFontFamily
                } else {
                    MaterialTheme.typography.bodySmall.fontFamily
                },
                fontSize = (12f * zoom).sp,
                fontWeight = if (cellData?.style?.bold == true) FontWeight.Bold else FontWeight.Normal,
                fontStyle = if (cellData?.style?.italic == true) FontStyle.Italic else FontStyle.Normal,
                color = if (evalCell?.isError == true) ErrorRed else MaterialTheme.colorScheme.onSurface,
                textAlign = textAlign,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Fill-handle corner square on active cell
        if (isActive && !isInlineEditing) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(6.dp)
                    .background(sheetColors.selectionBorder, CircleShape)
            )
        }
    }
}
