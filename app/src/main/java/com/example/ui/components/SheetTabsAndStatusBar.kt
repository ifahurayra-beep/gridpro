package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CellNumberFormat
import com.example.engine.CellValue
import com.example.engine.FormulaEngine
import com.example.ui.SheetViewMode
import com.example.ui.WorkspaceUiState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalSpreadsheetColors
import kotlin.math.roundToInt

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun SheetTabsBar(
    state: WorkspaceUiState,
    isDenseDesktop: Boolean = false,
    onSwitchSheet: (String) -> Unit,
    onAddSheet: () -> Unit,
    onRenameActiveSheet: () -> Unit,
    onDeleteSheet: (String) -> Unit
) {
    val sheetColors = LocalSpreadsheetColors.current

    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(color = sheetColors.gridLine, thickness = 1.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(sheetColors.ribbonBg)
                .padding(horizontal = 8.dp, vertical = if (isDenseDesktop) 2.dp else 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(
                onClick = onAddSheet,
                modifier = Modifier
                    .size(if (isDenseDesktop) 28.dp else 34.dp)
                    .testTag("add_sheet_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add Worksheet",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                state.sheets.forEach { sheet ->
                    val isActive = sheet.id == state.activeSheetId
                    var menuOpen by remember { mutableStateOf(false) }

                    Box {
                        Surface(
                            color = if (isActive) sheetColors.sheetCanvas else Color.Transparent,
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .border(
                                    width = if (isActive) 1.5.dp else 1.dp,
                                    color = if (isActive) sheetColors.selectionBorder else sheetColors.gridLine,
                                    shape = RoundedCornerShape(6.dp)
                                )
                                .combinedClickable(
                                    onClick = { onSwitchSheet(sheet.id) },
                                    onLongClick = { menuOpen = true }
                                )
                                .testTag("sheet_tab_${sheet.id}")
                        ) {
                            Text(
                                text = if (isActive) state.activeSheetName else sheet.name,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(
                                    horizontal = if (isDenseDesktop) 10.dp else 12.dp,
                                    vertical = if (isDenseDesktop) 3.dp else 6.dp
                                )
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
            }
        }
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

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(sheetColors.statusBarBg)
            .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
            .padding(horizontal = 12.dp, vertical = if (isDenseDesktop) 3.dp else 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val statusText = if (!state.isCloudSynced && state.syncStatus.name == "READY") {
            "READY • LOCAL"
        } else {
            state.syncStatus.label.uppercase()
        }
        Text(
            text = statusText,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White.copy(alpha = 0.9f)
        )

        Spacer(Modifier.width(12.dp))

        // Live Selection Quick Stats (just like Desktop Excel Status Bar!)
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (stats.numericCount > 0 && stats.sum != null && stats.average != null) {
                StatusStatChip("AVG", FormulaEngine.formatValue(CellValue.NumberVal(stats.average), CellNumberFormat.NUMBER))
                StatusStatChip("COUNT", stats.nonEmptyCount.toString())
                StatusStatChip("SUM", FormulaEngine.formatValue(CellValue.NumberVal(stats.sum), CellNumberFormat.NUMBER))
                if (!isCompact && stats.min != null && stats.max != null) {
                    StatusStatChip("MIN", FormulaEngine.formatValue(CellValue.NumberVal(stats.min), CellNumberFormat.NUMBER))
                    StatusStatChip("MAX", FormulaEngine.formatValue(CellValue.NumberVal(stats.max), CellNumberFormat.NUMBER))
                }
            } else {
                Text(
                    text = "Cells: ${stats.cellCount}  |  Populated: ${stats.nonEmptyCount}",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.8f)
                )
            }
        }

        // Split quick toggle + 3 Desktop Excel View Mode Icons + Zoom controls
        Surface(
            color = if (state.tabletopSplit) Color.White.copy(alpha = 0.25f) else Color.Transparent,
            shape = RoundedCornerShape(4.dp),
            modifier = Modifier
                .size(26.dp)
                .pointerHoverIcon(PointerIcon.Hand)
                .clickable(onClick = onToggleFoldSplit)
                .testTag("status_split_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Default.Splitscreen,
                    contentDescription = "Split Pane",
                    tint = Color.White,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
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
                    color = if (isSelected) Color.White.copy(alpha = 0.28f) else Color.Transparent,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier
                        .size(26.dp)
                        .pointerHoverIcon(PointerIcon.Hand)
                        .clickable { onSetSheetViewMode(mode) }
                        .testTag(tag)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = mode.label,
                            tint = if (isSelected) Color.White else Color.White.copy(alpha = 0.72f),
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
        Spacer(Modifier.width(8.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .pointerHoverIcon(PointerIcon.Hand)
                    .clickable { onZoomChange(state.zoomScale - 0.1f) }
                    .testTag("zoom_out_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Remove, contentDescription = "Zoom Out", tint = Color.White, modifier = Modifier.size(14.dp))
            }
            Text(
                text = "${(state.zoomScale * 100).roundToInt()}%",
                fontFamily = JetBrainsMonoFontFamily,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                modifier = Modifier
                    .pointerHoverIcon(PointerIcon.Hand)
                    .clickable { onZoomChange(1.0f) }
            )
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .pointerHoverIcon(PointerIcon.Hand)
                    .clickable { onZoomChange(state.zoomScale + 0.1f) }
                    .testTag("zoom_in_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Add, contentDescription = "Zoom In", tint = Color.White, modifier = Modifier.size(14.dp))
            }
        }
    }
}

@Composable
private fun StatusStatChip(label: String, value: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "$label:",
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.72f)
        )
        Text(
            text = value,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.SemiBold,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White
        )
    }
}
