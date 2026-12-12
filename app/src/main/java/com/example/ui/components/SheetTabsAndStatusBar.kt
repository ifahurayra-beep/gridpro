package com.example.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Splitscreen
import androidx.compose.material.icons.filled.ViewModule
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CellNumberFormat
import com.example.engine.CellValue
import com.example.engine.FormulaEngine
import com.example.ui.SheetViewMode
import com.example.ui.SyncStatus
import com.example.ui.WorkspaceUiState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalSpreadsheetColors
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun SheetTabsBar(
    state: WorkspaceUiState,
    isCompact: Boolean = false,
    isDenseDesktop: Boolean = false,
    horizontalScrollState: ScrollState? = null,
    onSwitchSheet: (String) -> Unit,
    onAddSheet: () -> Unit,
    onRenameActiveSheet: () -> Unit,
    onDeleteSheet: (String) -> Unit
) {
    val sheetColors = LocalSpreadsheetColors.current
    val tabScrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val barHeight = if (isDenseDesktop) 28.dp else 32.dp

    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(color = sheetColors.gridLine, thickness = 1.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
                .background(sheetColors.sheetTabsBarBg)
                .padding(end = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left sheet navigation arrows (< >) just like PC Excel
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .pointerHoverIcon(PointerIcon.Hand)
                        .clickable {
                            scope.launch {
                                tabScrollState.animateScrollTo((tabScrollState.value - 120).coerceAtLeast(0))
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Scroll Sheet Tabs Left",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .pointerHoverIcon(PointerIcon.Hand)
                        .clickable {
                            scope.launch {
                                tabScrollState.animateScrollTo(
                                    (tabScrollState.value + 120).coerceAtMost(tabScrollState.maxValue)
                                )
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Scroll Sheet Tabs Right",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Flat PC Excel Sheet Tabs flush against top grid
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .horizontalScroll(tabScrollState),
                verticalAlignment = Alignment.CenterVertically
            ) {
                state.sheets.forEach { sheet ->
                    val isActive = sheet.id == state.activeSheetId
                    var menuOpen by remember { mutableStateOf(false) }

                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .background(if (isActive) sheetColors.sheetCanvas else Color.Transparent)
                            .combinedClickable(
                                onClick = { onSwitchSheet(sheet.id) },
                                onLongClick = { menuOpen = true }
                            )
                            .pointerHoverIcon(PointerIcon.Hand)
                            .testTag("sheet_tab_${sheet.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxHeight()
                                .width(IntrinsicSize.Max),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isActive) state.activeSheetName else sheet.name,
                                style = MaterialTheme.typography.labelLarge,
                                fontSize = if (isDenseDesktop) 11.sp else 12.sp,
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(
                                    horizontal = if (isDenseDesktop) 11.dp else 14.dp
                                )
                            )
                            VerticalDivider(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .padding(vertical = if (isActive) 0.dp else 5.dp),
                                color = sheetColors.gridLine
                            )
                        }

                        if (isActive) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .height(2.5.dp)
                                    .background(sheetColors.selectionBorder)
                            )
                        }

                        DropdownMenu(
                            expanded = menuOpen,
                            onDismissRequest = { menuOpen = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Rename Sheet") },
                                onClick = {
                                    menuOpen = false
                                    if (!isActive) onSwitchSheet(sheet.id)
                                    onRenameActiveSheet()
                                }
                            )
                            if (state.sheets.size > 1) {
                                DropdownMenuItem(
                                    text = { Text("Delete Sheet") },
                                    onClick = {
                                        menuOpen = false
                                        onDeleteSheet(sheet.id)
                                    }
                                )
                            }
                        }
                    }
                }

                // + Add Sheet button right next to tabs like PC Excel
                Box(
                    modifier = Modifier
                        .padding(start = 6.dp)
                        .size(24.dp)
                        .clip(CircleShape)
                        .pointerHoverIcon(PointerIcon.Hand)
                        .clickable(onClick = onAddSheet)
                        .testTag("add_sheet_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add Worksheet",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // PC Excel Horizontal Scrollbar Track on right side (non-compact screens)
            if (!isCompact && horizontalScrollState != null) {
                Spacer(Modifier.width(10.dp))
                ExcelHorizontalScrollTrack(
                    scrollState = horizontalScrollState,
                    modifier = Modifier
                        .widthIn(min = 120.dp, max = 220.dp)
                        .height(10.dp)
                )
            }
        }
    }
}

@Composable
private fun ExcelHorizontalScrollTrack(
    scrollState: ScrollState,
    modifier: Modifier = Modifier
) {
    val sheetColors = LocalSpreadsheetColors.current
    val scope = rememberCoroutineScope()
    var trackWidthPx by remember { mutableStateOf(160) }
    val maxScroll = scrollState.maxValue.coerceAtLeast(1)
    val fraction = (scrollState.value.toFloat() / maxScroll).coerceIn(0f, 1f)
    val thumbRatio = if (scrollState.maxValue <= 0) 1f else 0.38f
    val thumbWidthPx = (trackWidthPx * thumbRatio).roundToInt().coerceAtLeast(24)
    val maxOffsetPx = (trackWidthPx - thumbWidthPx).coerceAtLeast(0)
    val offsetX = (fraction * maxOffsetPx).roundToInt()

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(5.dp))
            .background(sheetColors.gridLine.copy(alpha = 0.45f))
            .onSizeChanged { trackWidthPx = it.width }
            .pointerInput(scrollState.maxValue, trackWidthPx) {
                detectTapGestures { pos ->
                    if (scrollState.maxValue > 0 && trackWidthPx > 0) {
                        val targetFraction = (pos.x / trackWidthPx).coerceIn(0f, 1f)
                        scope.launch {
                            scrollState.scrollTo((targetFraction * scrollState.maxValue).roundToInt())
                        }
                    }
                }
            }
            .pointerInput(scrollState.maxValue, trackWidthPx) {
                detectHorizontalDragGestures { change, dragAmount ->
                    change.consume()
                    if (scrollState.maxValue > 0 && maxOffsetPx > 0) {
                        val deltaScroll = (dragAmount / maxOffsetPx) * scrollState.maxValue
                        scope.launch {
                            scrollState.scrollTo(
                                (scrollState.value + deltaScroll.roundToInt()).coerceIn(0, scrollState.maxValue)
                            )
                        }
                    }
                }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(offsetX, 0) }
                .width((thumbWidthPx / androidx.compose.ui.platform.LocalDensity.current.density).dp)
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f))
        )
    }
}

@Composable
fun DesktopStatusBar(
    state: WorkspaceUiState,
    isCompact: Boolean,
    isDenseDesktop: Boolean = false,
    onZoomChange: (Float) -> Unit,
    onToggleFoldSplit: () -> Unit,
    onSetSheetViewMode: (SheetViewMode) -> Unit
) {
    val sheetColors = LocalSpreadsheetColors.current
    val stats = state.selectionStats

    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(color = sheetColors.gridLine, thickness = 1.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(sheetColors.statusBarBg)
                .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                .padding(horizontal = 10.dp, vertical = if (isDenseDesktop) 3.dp else 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val statusText = when {
                !state.isCloudSynced && state.syncStatus == SyncStatus.READY -> "Ready"
                state.syncStatus == SyncStatus.READY -> "Ready • Synced"
                else -> state.syncStatus.label
            }
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = sheetColors.statusBarText
            )

            Spacer(Modifier.width(12.dp))

            // Live Selection Quick Stats (PC Excel Status Bar)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (stats.numericCount > 0 && stats.sum != null && stats.average != null) {
                    StatusStatChip("Average", FormulaEngine.formatValue(CellValue.NumberVal(stats.average), CellNumberFormat.NUMBER))
                    StatusStatChip("Count", stats.nonEmptyCount.toString())
                    StatusStatChip("Sum", FormulaEngine.formatValue(CellValue.NumberVal(stats.sum), CellNumberFormat.NUMBER))
                    if (!isCompact && stats.min != null && stats.max != null) {
                        StatusStatChip("Min", FormulaEngine.formatValue(CellValue.NumberVal(stats.min), CellNumberFormat.NUMBER))
                        StatusStatChip("Max", FormulaEngine.formatValue(CellValue.NumberVal(stats.max), CellNumberFormat.NUMBER))
                    }
                } else if (!isCompact) {
                    Text(
                        text = "Cells: ${stats.cellCount}  |  Filled: ${stats.nonEmptyCount}",
                        style = MaterialTheme.typography.labelMedium,
                        color = sheetColors.statusBarText.copy(alpha = 0.72f)
                    )
                }
            }

            // Split quick toggle
            Surface(
                color = if (state.tabletopSplit) sheetColors.selectionFill else Color.Transparent,
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier
                    .size(24.dp)
                    .pointerHoverIcon(PointerIcon.Hand)
                    .clickable(onClick = onToggleFoldSplit)
                    .testTag("status_split_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Default.Splitscreen,
                        contentDescription = "Split Pane",
                        tint = if (state.tabletopSplit) MaterialTheme.colorScheme.primary else sheetColors.statusBarText.copy(alpha = 0.8f),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            Spacer(Modifier.width(6.dp))
            VerticalDivider(modifier = Modifier.height(14.dp), color = sheetColors.gridLine)
            Spacer(Modifier.width(6.dp))

            // 3 Classic PC Excel View Icons: Normal | Page Layout | Page Break Preview
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                listOf(
                    Triple(SheetViewMode.NORMAL, Icons.Default.GridOn, "view_mode_normal"),
                    Triple(SheetViewMode.PAGE_LAYOUT, Icons.Default.Article, "view_mode_page_layout"),
                    Triple(SheetViewMode.PAGE_BREAK_PREVIEW, Icons.Default.ViewModule, "view_mode_page_break")
                ).forEach { (mode, icon, tag) ->
                    val isSelected = state.sheetViewMode == mode
                    Surface(
                        color = if (isSelected) sheetColors.sheetCanvas else Color.Transparent,
                        shape = RoundedCornerShape(3.dp),
                        modifier = Modifier
                            .size(24.dp)
                            .then(
                                if (isSelected) Modifier.border(1.dp, sheetColors.selectionBorder, RoundedCornerShape(3.dp))
                                else Modifier
                            )
                            .pointerHoverIcon(PointerIcon.Hand)
                            .clickable { onSetSheetViewMode(mode) }
                            .testTag(tag)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = icon,
                                contentDescription = mode.label,
                                tint = if (isSelected) MaterialTheme.colorScheme.primary else sheetColors.statusBarText.copy(alpha = 0.72f),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.width(8.dp))

            // PC Excel Zoom Slider: -  |====●====|  +  100%
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .pointerHoverIcon(PointerIcon.Hand)
                        .clickable { onZoomChange(state.zoomScale - 0.1f) }
                        .testTag("zoom_out_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Remove,
                        contentDescription = "Zoom Out",
                        tint = sheetColors.statusBarText,
                        modifier = Modifier.size(13.dp)
                    )
                }

                if (!isCompact) {
                    CompactExcelZoomSlider(
                        zoomScale = state.zoomScale,
                        onZoomChange = onZoomChange,
                        modifier = Modifier.width(68.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .pointerHoverIcon(PointerIcon.Hand)
                        .clickable { onZoomChange(state.zoomScale + 0.1f) }
                        .testTag("zoom_in_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = "Zoom In",
                        tint = sheetColors.statusBarText,
                        modifier = Modifier.size(13.dp)
                    )
                }

                Text(
                    text = "${(state.zoomScale * 100).roundToInt()}%",
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelMedium,
                    color = sheetColors.statusBarText,
                    modifier = Modifier
                        .pointerHoverIcon(PointerIcon.Hand)
                        .clickable { onZoomChange(1.0f) }
                )
            }
        }
    }
}

@Composable
private fun CompactExcelZoomSlider(
    zoomScale: Float,
    onZoomChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val sheetColors = LocalSpreadsheetColors.current
    var sliderWidthPx by remember { mutableStateOf(68) }
    val minZoom = 0.75f
    val maxZoom = 1.50f
    val norm = ((zoomScale - minZoom) / (maxZoom - minZoom)).coerceIn(0f, 1f)
    val thumbSizeDp = 10.dp
    val density = androidx.compose.ui.platform.LocalDensity.current
    val thumbPx = with(density) { thumbSizeDp.toPx() }
    val usablePx = (sliderWidthPx - thumbPx).coerceAtLeast(1f)
    val thumbOffsetPx = (norm * usablePx).roundToInt()

    Box(
        modifier = modifier
            .height(18.dp)
            .onSizeChanged { sliderWidthPx = it.width }
            .pointerHoverIcon(PointerIcon.Hand)
            .pointerInput(Unit) {
                detectTapGestures { pos ->
                    val frac = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onZoomChange(minZoom + frac * (maxZoom - minZoom))
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val frac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onZoomChange(minZoom + frac * (maxZoom - minZoom))
                }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        // Track
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(sheetColors.statusBarText.copy(alpha = 0.3f), RoundedCornerShape(1.dp))
        )
        // Center 100% tick
        val centerNorm = ((1.0f - minZoom) / (maxZoom - minZoom))
        Box(
            modifier = Modifier
                .offset { IntOffset((centerNorm * sliderWidthPx).roundToInt(), 0) }
                .width(1.5.dp)
                .height(7.dp)
                .background(sheetColors.statusBarText.copy(alpha = 0.45f))
        )
        // Thumb
        Box(
            modifier = Modifier
                .offset { IntOffset(thumbOffsetPx, 0) }
                .size(thumbSizeDp)
                .clip(CircleShape)
                .background(sheetColors.statusBarText.copy(alpha = 0.85f))
        )
    }
}

@Composable
private fun StatusStatChip(label: String, value: String) {
    val sheetColors = LocalSpreadsheetColors.current
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "$label:",
            style = MaterialTheme.typography.labelMedium,
            color = sheetColors.statusBarText.copy(alpha = 0.72f)
        )
        Text(
            text = value,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.SemiBold,
            style = MaterialTheme.typography.labelMedium,
            color = sheetColors.statusBarText
        )
    }
}
