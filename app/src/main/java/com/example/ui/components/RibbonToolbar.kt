package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatAlignLeft
import androidx.compose.material.icons.automirrored.filled.FormatAlignRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.BorderOuter
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.CropLandscape
import androidx.compose.material.icons.filled.CropPortrait
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatClear
import androidx.compose.material.icons.filled.FormatColorFill
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.Functions
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.PivotTableChart
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.ScatterPlot
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Splitscreen
import androidx.compose.material.icons.filled.TableRows
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material.icons.filled.ViewModule
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CellAlign
import com.example.data.CellFillToken
import com.example.data.CellNumberFormat
import com.example.data.ChartType
import com.example.ui.InspectorTab
import com.example.ui.PageMargins
import com.example.ui.PageOrientation
import com.example.ui.PagePaperSize
import com.example.ui.RibbonTab
import com.example.ui.SheetViewMode
import com.example.ui.SyncStatus
import com.example.ui.WorkspaceUiState
import com.example.ui.computePageLayoutMetrics
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.CellFillAmber
import com.example.ui.theme.CellFillCoral
import com.example.ui.theme.CellFillMint
import com.example.ui.theme.CellFillSky
import com.example.ui.theme.CellFillSlate
import com.example.ui.theme.ExcelEmerald
import com.example.ui.theme.ExcelEmeraldDeep
import com.example.ui.theme.LocalSpreadsheetColors

private val LocalDenseDesktopRibbon = compositionLocalOf { false }

@Composable
fun DesktopRibbonHeader(
    state: WorkspaceUiState,
    userEmail: String?,
    isCompact: Boolean,
    isDenseDesktop: Boolean = false,
    onSelectRibbonTab: (RibbonTab) -> Unit,
    onToggleRibbonExpanded: () -> Unit,
    onSaveNow: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onOpenNewWindow: () -> Unit,
    onShowShortcuts: () -> Unit,
    onRenameWorkbook: () -> Unit,
    onSignInClick: () -> Unit,
    onSignOut: () -> Unit,
    onNewWorkbook: () -> Unit,
    onImportCsv: () -> Unit,
    onExportCsv: () -> Unit,
    onCopy: (Boolean) -> Unit,
    onPaste: () -> Unit,
    onToggleBold: () -> Unit,
    onToggleItalic: () -> Unit,
    onSetAlign: (CellAlign) -> Unit,
    onSetNumberFormat: (CellNumberFormat) -> Unit,
    onSetFillToken: (CellFillToken) -> Unit,
    onClearFormatting: () -> Unit,
    onInsertRow: () -> Unit,
    onDeleteRow: () -> Unit,
    onInsertCol: () -> Unit,
    onDeleteCol: () -> Unit,
    onAutoSum: () -> Unit,
    onOpenFunctionPicker: () -> Unit,
    onInsertFormulaPrefix: (String) -> Unit,
    onCreateChart: (ChartType) -> Unit,
    onOpenInspector: (InspectorTab) -> Unit,
    onSort: (Boolean) -> Unit,
    onRemoveDuplicates: () -> Unit,
    onOpenFindReplace: () -> Unit,
    onToggleGridlines: () -> Unit,
    onToggleShowFormulas: () -> Unit,
    onToggleFreezeTopRow: () -> Unit,
    onToggleFreezeFirstCol: () -> Unit,
    onToggleTabletopSplit: () -> Unit,
    onSetPageOrientation: (PageOrientation) -> Unit,
    onSetPagePaperSize: (PagePaperSize) -> Unit,
    onSetPageMargins: (PageMargins) -> Unit,
    onSetPageScalePercent: (Int) -> Unit,
    onSetSheetViewMode: (SheetViewMode) -> Unit,
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    onToggleDarkMode: () -> Unit = {},
    onSetThemeMode: (AppThemeMode) -> Unit = {}
) {
    val sheetColors = LocalSpreadsheetColors.current
    val activeCellStyle = state.cells[state.activeCell.toA1()]?.style

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(sheetColors.ribbonBg)
    ) {
        // 1. Classic Excel Desktop Title Bar with Quick Access Toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ExcelEmeraldDeep)
                .padding(horizontal = 8.dp, vertical = if (isDenseDesktop) 2.dp else 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_gridpro_icon_1797095034679),
                contentDescription = "GridPro",
                modifier = Modifier
                    .size(if (isDenseDesktop) 22.dp else 26.dp)
                    .clip(RoundedCornerShape(6.dp))
            )
            Spacer(Modifier.width(8.dp))

            // Quick Access Toolbar
            QuickAccessIcon(Icons.Default.Save, "Save (Ctrl+S)", onClick = onSaveNow, testTag = "qat_save")
            QuickAccessIcon(
                Icons.AutoMirrored.Filled.Undo,
                "Undo (Ctrl+Z)",
                enabled = state.canUndo,
                onClick = onUndo,
                testTag = "qat_undo"
            )
            QuickAccessIcon(
                Icons.AutoMirrored.Filled.Redo,
                "Redo (Ctrl+Shift+Z)",
                enabled = state.canRedo,
                onClick = onRedo,
                testTag = "qat_redo"
            )

            Spacer(Modifier.width(8.dp))
            // Workbook Title pill (clickable to rename)
            Surface(
                color = Color.White.copy(alpha = 0.14f),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .weight(1f, fill = false)
                    .clickable(onClick = onRenameWorkbook)
                    .testTag("workbook_title_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = state.activeWorkbook?.title ?: "GridPro Workbook",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!isCompact) {
                        val badgeColor = when (state.syncStatus) {
                            SyncStatus.READY -> Color(0xFF6EE7B7)
                            SyncStatus.DIRTY, SyncStatus.SAVING -> Color(0xFFFDE68A)
                            SyncStatus.ERROR -> Color(0xFFFCA5A5)
                        }
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(badgeColor)
                        )
                        val syncLabel = if (!state.isCloudSynced && state.syncStatus == SyncStatus.READY) {
                            "Local"
                        } else {
                            state.syncStatus.label
                        }
                        Text(
                            text = syncLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            if (!isCompact) {
                QuickAccessIcon(
                    Icons.AutoMirrored.Filled.OpenInNew,
                    "New Window",
                    onClick = onOpenNewWindow,
                    testTag = "qat_new_window"
                )
                QuickAccessIcon(
                    Icons.Default.Keyboard,
                    "Keyboard Shortcuts (Meta+/)",
                    onClick = onShowShortcuts,
                    testTag = "qat_shortcuts"
                )
            }

            QuickAccessIcon(
                icon = if (sheetColors.isDark) Icons.Default.LightMode else Icons.Default.DarkMode,
                description = if (sheetColors.isDark) "Switch to Light Mode" else "Switch to Dark Mode",
                onClick = onToggleDarkMode,
                testTag = "qat_dark_mode"
            )

            var accountMenuOpen by remember { mutableStateOf(false) }
            Box {
                Surface(
                    color = Color.White.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .clickable { accountMenuOpen = true }
                        .testTag("account_menu_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = userEmail?.substringBefore("@")?.take(14) ?: "Local • Sign In",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                }
                DropdownMenu(
                    expanded = accountMenuOpen,
                    onDismissRequest = { accountMenuOpen = false }
                ) {
                    if (userEmail != null) {
                        DropdownMenuItem(
                            text = { Text(userEmail, style = MaterialTheme.typography.bodySmall) },
                            onClick = { accountMenuOpen = false },
                            enabled = false
                        )
                    } else {
                        DropdownMenuItem(
                            text = { Text("Local Mode (No Sign-In)", style = MaterialTheme.typography.bodySmall) },
                            onClick = { accountMenuOpen = false },
                            enabled = false
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Open in New Window") },
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null) },
                        onClick = {
                            accountMenuOpen = false
                            onOpenNewWindow()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Keyboard Shortcuts") },
                        leadingIcon = { Icon(Icons.Default.Keyboard, contentDescription = null) },
                        onClick = {
                            accountMenuOpen = false
                            onShowShortcuts()
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                when (themeMode) {
                                    AppThemeMode.SYSTEM -> "Theme: System (Auto)"
                                    AppThemeMode.DARK -> "Theme: Dark"
                                    AppThemeMode.LIGHT -> "Theme: Light"
                                }
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (sheetColors.isDark) Icons.Default.LightMode else Icons.Default.DarkMode,
                                contentDescription = null
                            )
                        },
                        onClick = {
                            val next = when (themeMode) {
                                AppThemeMode.SYSTEM -> AppThemeMode.DARK
                                AppThemeMode.DARK -> AppThemeMode.LIGHT
                                AppThemeMode.LIGHT -> AppThemeMode.SYSTEM
                            }
                            onSetThemeMode(next)
                            accountMenuOpen = false
                        }
                    )
                    HorizontalDivider()
                    if (userEmail != null) {
                        DropdownMenuItem(
                            text = { Text("Sign Out (Switch to Local)") },
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null) },
                            onClick = {
                                accountMenuOpen = false
                                onSignOut()
                            }
                        )
                    } else {
                        DropdownMenuItem(
                            text = { Text("Sign in with Google (Cloud Sync)") },
                            leadingIcon = { Icon(Icons.Default.FolderOpen, contentDescription = null) },
                            onClick = {
                                accountMenuOpen = false
                                onSignInClick()
                            }
                        )
                    }
                }
            }
        }

        // 2. Excel Ribbon Tab Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ExcelEmerald)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RibbonTab.entries.forEach { tab ->
                    val selected = state.ribbonTab == tab && state.isRibbonExpanded
                    Surface(
                        color = if (selected) sheetColors.ribbonBg else Color.Transparent,
                        shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp),
                        modifier = Modifier
                            .clickable { onSelectRibbonTab(tab) }
                            .testTag("ribbon_tab_${tab.name.lowercase()}")
                    ) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.92f),
                            modifier = Modifier.padding(
                                horizontal = if (isDenseDesktop) 11.dp else 14.dp,
                                vertical = if (isDenseDesktop) 5.dp else 8.dp
                            )
                        )
                    }
                }
            }

            // Quick right-side Analysis Panel toggle + Ribbon collapse (always accessible like desktop Excel)
            Surface(
                color = if (state.inspectorOpen && state.inspectorTab == InspectorTab.CHARTS) {
                    Color.White.copy(alpha = 0.25f)
                } else Color.White.copy(alpha = 0.14f),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .padding(end = 4.dp)
                    .clickable { onOpenInspector(InspectorTab.CHARTS) }
                    .testTag("toggle_charts_pane")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = if (isDenseDesktop) 3.dp else 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Default.BarChart, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                    Text(if (isCompact) "Charts" else "Charts & Pivot", style = MaterialTheme.typography.labelMedium, color = Color.White)
                }
            }

            IconButton(
                onClick = onToggleRibbonExpanded,
                modifier = Modifier.size(if (isDenseDesktop) 28.dp else 34.dp)
            ) {
                Icon(
                    imageVector = if (state.isRibbonExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = "Toggle Ribbon",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // 3. Collapsible Ribbon Command Strip
        AnimatedVisibility(visible = state.isRibbonExpanded) {
            CompositionLocalProvider(LocalDenseDesktopRibbon provides isDenseDesktop) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(sheetColors.ribbonBg)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = if (isDenseDesktop) 3.dp else 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                when (state.ribbonTab) {
                    RibbonTab.FILE -> {
                        RibbonGroup("Workbook") {
                            RibbonButton(Icons.Default.Add, "New", onClick = onNewWorkbook, testTag = "ribbon_new_wb")
                            RibbonButton(Icons.Default.FolderOpen, "Workbooks", onClick = { onOpenInspector(InspectorTab.WORKBOOKS) }, testTag = "ribbon_open_wb")
                            RibbonButton(Icons.Default.Save, "Save", onClick = onSaveNow)
                            RibbonButton(Icons.AutoMirrored.Filled.OpenInNew, "New Win", onClick = onOpenNewWindow)
                        }
                        RibbonDivider()
                        RibbonGroup("CSV Files") {
                            RibbonButton(Icons.Default.FileOpen, "Import CSV", onClick = onImportCsv, testTag = "ribbon_import_csv")
                            RibbonButton(Icons.Default.FileDownload, "Export CSV", onClick = onExportCsv, testTag = "ribbon_export_csv")
                        }
                    }

                    RibbonTab.HOME -> {
                        RibbonGroup("Clipboard") {
                            RibbonButton(Icons.Default.ContentCut, "Cut", onClick = { onCopy(true) })
                            RibbonButton(Icons.Default.ContentCopy, "Copy", onClick = { onCopy(false) })
                            RibbonButton(Icons.Default.ContentPaste, "Paste", onClick = onPaste)
                        }
                        RibbonDivider()
                        RibbonGroup("Font & Fill") {
                            RibbonToggleButton(
                                icon = Icons.Default.FormatBold,
                                label = "Bold",
                                active = activeCellStyle?.bold == true,
                                onClick = onToggleBold,
                                testTag = "ribbon_bold"
                            )
                            RibbonToggleButton(
                                icon = Icons.Default.FormatItalic,
                                label = "Italic",
                                active = activeCellStyle?.italic == true,
                                onClick = onToggleItalic
                            )
                            FillColorMenuButton(
                                current = activeCellStyle?.bg ?: CellFillToken.NONE,
                                onSelect = onSetFillToken
                            )
                            RibbonButton(Icons.Default.FormatClear, "Clear", onClick = onClearFormatting)
                        }
                        RibbonDivider()
                        RibbonGroup("Alignment") {
                            RibbonToggleButton(
                                Icons.AutoMirrored.Filled.FormatAlignLeft,
                                "Left",
                                active = activeCellStyle?.align == CellAlign.LEFT,
                                onClick = { onSetAlign(CellAlign.LEFT) }
                            )
                            RibbonToggleButton(
                                Icons.Default.FormatAlignCenter,
                                "Center",
                                active = activeCellStyle?.align == CellAlign.CENTER,
                                onClick = { onSetAlign(CellAlign.CENTER) }
                            )
                            RibbonToggleButton(
                                Icons.AutoMirrored.Filled.FormatAlignRight,
                                "Right",
                                active = activeCellStyle?.align == CellAlign.RIGHT,
                                onClick = { onSetAlign(CellAlign.RIGHT) }
                            )
                        }
                        RibbonDivider()
                        RibbonGroup("Number") {
                            RibbonToggleButton(
                                Icons.Default.AttachMoney,
                                "Currency",
                                active = activeCellStyle?.format == CellNumberFormat.CURRENCY,
                                onClick = { onSetNumberFormat(CellNumberFormat.CURRENCY) },
                                testTag = "ribbon_currency"
                            )
                            RibbonToggleButton(
                                Icons.Default.Percent,
                                "Percent",
                                active = activeCellStyle?.format == CellNumberFormat.PERCENT,
                                onClick = { onSetNumberFormat(CellNumberFormat.PERCENT) }
                            )
                            RibbonButton(
                                Icons.Default.Functions,
                                "AutoSum",
                                onClick = onAutoSum,
                                testTag = "ribbon_autosum"
                            )
                        }
                        RibbonDivider()
                        RibbonGroup("Cells") {
                            RibbonButton(Icons.Default.TableRows, "+Row", onClick = onInsertRow)
                            RibbonButton(Icons.Default.ViewColumn, "+Col", onClick = onInsertCol)
                            RibbonButton(Icons.Default.DeleteOutline, "-Row", onClick = onDeleteRow)
                        }
                    }

                    RibbonTab.INSERT -> {
                        RibbonGroup("Charts") {
                            RibbonButton(Icons.Default.BarChart, "Bar Chart", onClick = { onCreateChart(ChartType.BAR) }, testTag = "ribbon_insert_bar")
                            RibbonButton(Icons.AutoMirrored.Filled.ShowChart, "Line Chart", onClick = { onCreateChart(ChartType.LINE) }, testTag = "ribbon_insert_line")
                            RibbonButton(Icons.Default.PieChart, "Pie Chart", onClick = { onCreateChart(ChartType.PIE) })
                            RibbonButton(Icons.Default.ScatterPlot, "Scatter", onClick = { onCreateChart(ChartType.SCATTER) })
                        }
                        RibbonDivider()
                        RibbonGroup("Tables & Structure") {
                            RibbonButton(Icons.Default.PivotTableChart, "PivotTable", onClick = { onOpenInspector(InspectorTab.PIVOT) }, testTag = "ribbon_pivot")
                            RibbonButton(Icons.Default.TableRows, "Insert Row", onClick = onInsertRow)
                            RibbonButton(Icons.Default.ViewColumn, "Insert Col", onClick = onInsertCol)
                        }
                    }

                    RibbonTab.PAGE_LAYOUT -> {
                        val metrics = remember(
                            state.colCount,
                            state.columnWidths,
                            state.pageOrientation,
                            state.pagePaperSize,
                            state.pageMargins,
                            state.pageScalePercent
                        ) { computePageLayoutMetrics(state) }

                        RibbonGroup("Orientation") {
                            RibbonToggleButton(
                                icon = Icons.Default.CropPortrait,
                                label = "Portrait",
                                active = state.pageOrientation == PageOrientation.PORTRAIT,
                                onClick = { onSetPageOrientation(PageOrientation.PORTRAIT) },
                                testTag = "ribbon_orientation_portrait"
                            )
                            RibbonToggleButton(
                                icon = Icons.Default.CropLandscape,
                                label = "Landscape",
                                active = state.pageOrientation == PageOrientation.LANDSCAPE,
                                onClick = { onSetPageOrientation(PageOrientation.LANDSCAPE) },
                                testTag = "ribbon_orientation_landscape"
                            )
                        }
                        RibbonDivider()
                        RibbonGroup("Page Setup") {
                            PageSizeMenuButton(
                                current = state.pagePaperSize,
                                onSelect = onSetPagePaperSize
                            )
                            PageMarginsMenuButton(
                                current = state.pageMargins,
                                onSelect = onSetPageMargins
                            )
                        }
                        RibbonDivider()
                        RibbonGroup("Scale") {
                            RibbonButton(
                                Icons.Default.Remove,
                                "Scale Down",
                                onClick = { onSetPageScalePercent(state.pageScalePercent - 10) },
                                testTag = "ribbon_page_scale_down"
                            )
                            RibbonChipButton("${state.pageScalePercent}%") {
                                onSetPageScalePercent(100)
                            }
                            RibbonButton(
                                Icons.Default.Add,
                                "Scale Up",
                                onClick = { onSetPageScalePercent(state.pageScalePercent + 10) },
                                testTag = "ribbon_page_scale_up"
                            )
                        }
                        RibbonDivider()
                        RibbonGroup("Page View") {
                            RibbonToggleButton(
                                Icons.Default.GridOn,
                                "Normal View",
                                active = state.sheetViewMode == SheetViewMode.NORMAL,
                                onClick = { onSetSheetViewMode(SheetViewMode.NORMAL) }
                            )
                            RibbonToggleButton(
                                Icons.Default.Article,
                                "Page Layout",
                                active = state.sheetViewMode == SheetViewMode.PAGE_LAYOUT,
                                onClick = { onSetSheetViewMode(SheetViewMode.PAGE_LAYOUT) }
                            )
                            RibbonToggleButton(
                                Icons.Default.ViewModule,
                                "Page Break Preview",
                                active = state.sheetViewMode == SheetViewMode.PAGE_BREAK_PREVIEW,
                                onClick = { onSetSheetViewMode(SheetViewMode.PAGE_BREAK_PREVIEW) }
                            )
                            RibbonChipButton(
                                "${metrics.firstPageColCount}C×${metrics.rowsPerPage}R"
                            ) {
                                onSetSheetViewMode(SheetViewMode.PAGE_LAYOUT)
                            }
                        }
                    }

                    RibbonTab.FORMULAS -> {
                        RibbonGroup("Function Library") {
                            RibbonButton(Icons.Default.Functions, "Insert fx", onClick = onOpenFunctionPicker, testTag = "ribbon_fx_library")
                            RibbonButton(Icons.Default.Functions, "AutoSum", onClick = onAutoSum)
                            RibbonChipButton("AVERAGE") { onInsertFormulaPrefix("AVERAGE") }
                            RibbonChipButton("IF") { onInsertFormulaPrefix("IF") }
                            RibbonChipButton("VLOOKUP") { onInsertFormulaPrefix("VLOOKUP") }
                            RibbonChipButton("SUMIF") { onInsertFormulaPrefix("SUMIF") }
                            RibbonChipButton("STDEV") { onInsertFormulaPrefix("STDEV") }
                        }
                        RibbonDivider()
                        RibbonGroup("Auditing") {
                            RibbonToggleButton(
                                Icons.Default.Functions,
                                "Formulas",
                                active = state.showFormulas,
                                onClick = onToggleShowFormulas
                            )
                        }
                    }

                    RibbonTab.DATA -> {
                        RibbonGroup("Sort & Clean") {
                            RibbonButton(Icons.Default.ArrowUpward, "Sort A-Z", onClick = { onSort(true) }, testTag = "ribbon_sort_asc")
                            RibbonButton(Icons.Default.ArrowDownward, "Sort Z-A", onClick = { onSort(false) }, testTag = "ribbon_sort_desc")
                            RibbonButton(Icons.Default.CleaningServices, "Dedupe", onClick = onRemoveDuplicates)
                            RibbonButton(Icons.Default.Search, "Find/Rep", onClick = onOpenFindReplace)
                        }
                        RibbonDivider()
                        RibbonGroup("Analyze") {
                            RibbonButton(Icons.Default.Analytics, "Profiler", onClick = { onOpenInspector(InspectorTab.STATS) }, testTag = "ribbon_profiler")
                            RibbonButton(Icons.Default.PivotTableChart, "Pivot", onClick = { onOpenInspector(InspectorTab.PIVOT) })
                            RibbonButton(Icons.Default.BarChart, "Charts", onClick = { onOpenInspector(InspectorTab.CHARTS) })
                        }
                        RibbonDivider()
                        RibbonGroup("Files") {
                            RibbonButton(Icons.Default.FileOpen, "Import CSV", onClick = onImportCsv)
                            RibbonButton(Icons.Default.FileDownload, "Export CSV", onClick = onExportCsv)
                        }
                    }

                    RibbonTab.VIEW -> {
                        RibbonGroup("Sheet View") {
                            RibbonToggleButton(
                                Icons.Default.GridOn,
                                "Gridlines",
                                active = state.showGridlines,
                                onClick = onToggleGridlines
                            )
                            RibbonToggleButton(
                                Icons.Default.Functions,
                                "Formulas",
                                active = state.showFormulas,
                                onClick = onToggleShowFormulas
                            )
                            RibbonToggleButton(
                                icon = if (sheetColors.isDark) Icons.Default.LightMode else Icons.Default.DarkMode,
                                label = if (sheetColors.isDark) "Light Mode" else "Dark Mode",
                                active = sheetColors.isDark,
                                onClick = onToggleDarkMode,
                                testTag = "ribbon_dark_mode"
                            )
                        }
                        RibbonDivider()
                        RibbonGroup("Freeze Panes") {
                            RibbonToggleButton(
                                Icons.Default.TableRows,
                                "Top Row",
                                active = state.frozenRows > 0L,
                                onClick = onToggleFreezeTopRow
                            )
                            RibbonToggleButton(
                                Icons.Default.ViewColumn,
                                "First Col",
                                active = state.frozenCols > 0L,
                                onClick = onToggleFreezeFirstCol
                            )
                        }
                        RibbonDivider()
                        RibbonGroup("Window & Foldable") {
                            RibbonToggleButton(
                                Icons.Default.Splitscreen,
                                "Fold Split",
                                active = state.tabletopSplit,
                                onClick = onToggleTabletopSplit,
                                testTag = "ribbon_fold_split"
                            )
                            RibbonButton(Icons.AutoMirrored.Filled.OpenInNew, "New Win", onClick = onOpenNewWindow)
                            RibbonButton(Icons.Default.DeleteOutline, "-Col", onClick = onDeleteCol)
                        }
                    }
                }
            }
        }
        }
        HorizontalDivider(color = sheetColors.gridLine, thickness = 1.dp)
    }
}

@Composable
private fun QuickAccessIcon(
    icon: ImageVector,
    description: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
    testTag: String? = null
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .size(34.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = if (enabled) Color.White else Color.White.copy(alpha = 0.4f),
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun RibbonGroup(title: String, content: @Composable () -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        content()
    }
}

@Composable
private fun RibbonDivider() {
    val dense = LocalDenseDesktopRibbon.current
    VerticalDivider(
        modifier = Modifier
            .height(if (dense) 20.dp else 24.dp)
            .padding(horizontal = 4.dp),
        color = LocalSpreadsheetColors.current.gridLine
    )
}

@Composable
private fun RibbonButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String? = null
) {
    val dense = LocalDenseDesktopRibbon.current
    val buttonSize = if (dense) 30.dp else 34.dp
    Surface(
        color = Color.Transparent,
        shape = RoundedCornerShape(6.dp),
        modifier = Modifier
            .size(buttonSize)
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(onClick = onClick)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(if (dense) 17.dp else 19.dp)
            )
        }
    }
}

@Composable
private fun RibbonToggleButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    testTag: String? = null
) {
    val dense = LocalDenseDesktopRibbon.current
    val buttonSize = if (dense) 30.dp else 34.dp
    Surface(
        color = if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        shape = RoundedCornerShape(6.dp),
        modifier = Modifier
            .size(buttonSize)
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(onClick = onClick)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(if (dense) 17.dp else 19.dp)
            )
        }
    }
}

@Composable
private fun RibbonChipButton(label: String, onClick: () -> Unit) {
    val dense = LocalDenseDesktopRibbon.current
    Surface(
        color = LocalSpreadsheetColors.current.ribbonSurface,
        shape = RoundedCornerShape(6.dp),
        modifier = Modifier
            .border(1.dp, LocalSpreadsheetColors.current.gridLine, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(
                horizontal = if (dense) 8.dp else 10.dp,
                vertical = if (dense) 4.dp else 8.dp
            )
        )
    }
}

@Composable
private fun FillColorMenuButton(
    current: CellFillToken,
    onSelect: (CellFillToken) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        RibbonToggleButton(
            icon = Icons.Default.FormatColorFill,
            label = "Fill",
            active = current != CellFillToken.NONE,
            onClick = { expanded = true }
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            CellFillToken.entries.forEach { token ->
                val swatch = when (token) {
                    CellFillToken.NONE -> Color.Transparent
                    CellFillToken.MINT -> CellFillMint
                    CellFillToken.AMBER -> CellFillAmber
                    CellFillToken.CORAL -> CellFillCoral
                    CellFillToken.SKY -> CellFillSky
                    CellFillToken.SLATE -> CellFillSlate
                }
                DropdownMenuItem(
                    text = { Text(token.label) },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(swatch)
                                .border(1.dp, LocalSpreadsheetColors.current.gridLine, RoundedCornerShape(4.dp))
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelect(token)
                    }
                )
            }
        }
    }
}

@Composable
private fun PageSizeMenuButton(
    current: PagePaperSize,
    onSelect: (PagePaperSize) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        RibbonToggleButton(
            icon = Icons.Default.Description,
            label = "Paper Size (${current.label})",
            active = expanded,
            onClick = { expanded = true },
            testTag = "ribbon_paper_size"
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            PagePaperSize.entries.forEach { size ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = if (size == current) "✓ ${size.label}" else size.label,
                            fontWeight = if (size == current) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelect(size)
                    }
                )
            }
        }
    }
}

@Composable
private fun PageMarginsMenuButton(
    current: PageMargins,
    onSelect: (PageMargins) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        RibbonToggleButton(
            icon = Icons.Default.BorderOuter,
            label = "Margins (${current.label})",
            active = current != PageMargins.NORMAL || expanded,
            onClick = { expanded = true },
            testTag = "ribbon_page_margins"
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            PageMargins.entries.forEach { margin ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = if (margin == current) "✓ ${margin.label}" else margin.label,
                            fontWeight = if (margin == current) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelect(margin)
                    }
                )
            }
        }
    }
}

