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
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.filled.WrapText
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Article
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
import androidx.compose.material.icons.filled.FormatUnderlined
import androidx.compose.material.icons.filled.Functions
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.PivotTableChart
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.ScatterPlot
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CellAlign
import com.example.data.CellFillToken
import com.example.data.CellFontFamily
import com.example.data.CellNumberFormat
import com.example.data.ChartType
import com.example.ui.InspectorTab
import com.example.ui.PageMargins
import com.example.ui.PageOrientation
import com.example.ui.PagePaperSize
import com.example.ui.RibbonTab
import com.example.ui.SheetViewMode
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
import com.example.ui.theme.resolveCellFontFamily

private val LocalDenseDesktopRibbon = compositionLocalOf { false }

@Composable
fun DesktopRibbonHeader(
    state: WorkspaceUiState,
    userEmail: String?,
    isCompact: Boolean,
    isDenseDesktop: Boolean = false,
    onSelectRibbonTab: (RibbonTab) -> Unit,
    onToggleRibbonExpanded: () -> Unit,
    onToggleAutoSave: () -> Unit,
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
    onToggleUnderline: () -> Unit,
    onToggleWrapText: () -> Unit,
    onSetFontFamily: (CellFontFamily) -> Unit,
    onSetFontSize: (Int) -> Unit,
    onStepFontSize: (Int) -> Unit,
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
        // 1. Classic PC Excel Emerald Title Bar (AutoSave pill + QAT + Search + Filename + Theme + Account)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ExcelEmeraldDeep)
                .padding(horizontal = 8.dp, vertical = if (isDenseDesktop) 3.dp else 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_gridpro_icon_1797095034679),
                contentDescription = "GridPro",
                modifier = Modifier
                    .size(if (isDenseDesktop) 20.dp else 22.dp)
                    .clip(RoundedCornerShape(5.dp))
            )

            // AutoSave pill switch (on wide/landscape like PC Excel)
            if (!isCompact) {
                Spacer(Modifier.width(8.dp))
                AutoSavePillToggle(
                    enabled = state.autoSaveEnabled,
                    onClick = onToggleAutoSave
                )
            }

            Spacer(Modifier.width(4.dp))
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

            if (!isCompact) {
                Spacer(Modifier.width(8.dp))
                // Translucent Search Bar matching PC Excel title bar
                Surface(
                    color = Color.White.copy(alpha = 0.22f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(if (isDenseDesktop) 24.dp else 26.dp)
                        .pointerHoverIcon(PointerIcon.Hand)
                        .clickable(onClick = onOpenFindReplace)
                        .testTag("title_search_bar")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Search",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.86f),
                            maxLines = 1
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
            } else {
                Spacer(Modifier.width(4.dp))
            }

            // Workbook Title (clickable to rename)
            val wbTitle = state.activeWorkbook?.title ?: "Book1"
            Surface(
                color = Color.Transparent,
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier
                    .then(if (isCompact) Modifier.weight(1f, fill = false) else Modifier)
                    .clickable(onClick = onRenameWorkbook)
                    .testTag("workbook_title_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = if (isCompact) wbTitle else "$wbTitle - GridPro",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (isCompact) {
                Spacer(Modifier.weight(1f))
                QuickAccessIcon(
                    Icons.Default.Search,
                    "Find & Replace (Ctrl+F)",
                    onClick = onOpenFindReplace,
                    testTag = "qat_search"
                )
            } else {
                Spacer(Modifier.width(4.dp))
                QuickAccessIcon(
                    Icons.AutoMirrored.Filled.OpenInNew,
                    "New Window",
                    onClick = onOpenNewWindow,
                    testTag = "qat_new_window"
                )
                QuickAccessIcon(
                    Icons.Default.Keyboard,
                    "Keyboard Shortcuts",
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
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .clickable { accountMenuOpen = true }
                        .testTag("account_menu_button")
                ) {
                    Text(
                        text = userEmail?.substringBefore("@")?.take(12) ?: "Local",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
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

        // 2. Classic PC Excel Ribbon Tab Strip (active tab connects seamlessly into ribbon body)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ExcelEmerald)
                .padding(start = 6.dp, end = 6.dp, top = 2.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                RibbonTab.entries.forEach { tab ->
                    val selected = state.ribbonTab == tab && state.isRibbonExpanded
                    Surface(
                        color = if (selected) sheetColors.ribbonBg else Color.Transparent,
                        shape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp),
                        modifier = Modifier
                            .pointerHoverIcon(PointerIcon.Hand)
                            .clickable { onSelectRibbonTab(tab) }
                            .testTag("ribbon_tab_${tab.name.lowercase()}")
                    ) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontSize = if (isDenseDesktop) 11.5.sp else 12.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.94f),
                            modifier = Modifier.padding(
                                horizontal = if (isDenseDesktop) 10.dp else 13.dp,
                                vertical = if (isDenseDesktop) 4.dp else 6.dp
                            )
                        )
                    }
                }
            }

            // Right-side Quick Charts pill + Ribbon collapse arrow
            Surface(
                color = if (state.inspectorOpen && state.inspectorTab == InspectorTab.CHARTS) {
                    Color.White.copy(alpha = 0.25f)
                } else Color.White.copy(alpha = 0.14f),
                shape = RoundedCornerShape(5.dp),
                modifier = Modifier
                    .padding(end = 4.dp, bottom = 3.dp)
                    .pointerHoverIcon(PointerIcon.Hand)
                    .clickable { onOpenInspector(InspectorTab.CHARTS) }
                    .testTag("toggle_charts_pane")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = if (isDenseDesktop) 2.dp else 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Default.BarChart, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                    Text(
                        text = if (isCompact) "Charts" else "Charts & Pivot",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                }
            }

            IconButton(
                onClick = onToggleRibbonExpanded,
                modifier = Modifier
                    .padding(bottom = 1.dp)
                    .size(if (isDenseDesktop) 24.dp else 28.dp)
            ) {
                Icon(
                    imageVector = if (state.isRibbonExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = "Toggle Ribbon",
                    tint = Color.White,
                    modifier = Modifier.size(17.dp)
                )
            }
        }

        // 3. Classic PC Excel Collapsible Grouped Ribbon Body (2-row groups + subtle bottom captions)
        AnimatedVisibility(visible = state.isRibbonExpanded) {
            CompositionLocalProvider(LocalDenseDesktopRibbon provides isDenseDesktop) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .background(sheetColors.ribbonBg)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 6.dp, vertical = if (isDenseDesktop) 4.dp else 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    when (state.ribbonTab) {
                        RibbonTab.FILE -> {
                            RibbonGroup("Workbook") {
                                RibbonIconButton(Icons.Default.Add, "New Workbook", onClick = onNewWorkbook, testTag = "ribbon_new_wb")
                                RibbonIconButton(Icons.Default.FolderOpen, "Workbooks", onClick = { onOpenInspector(InspectorTab.WORKBOOKS) }, testTag = "ribbon_open_wb")
                                RibbonIconButton(Icons.Default.Save, "Save", onClick = onSaveNow)
                                RibbonIconButton(Icons.AutoMirrored.Filled.OpenInNew, "New Window", onClick = onOpenNewWindow)
                            }
                            RibbonDivider()
                            RibbonGroup("CSV Import / Export") {
                                RibbonIconButton(Icons.Default.FileOpen, "Import CSV", onClick = onImportCsv, testTag = "ribbon_import_csv")
                                RibbonIconButton(Icons.Default.FileDownload, "Export CSV", onClick = onExportCsv, testTag = "ribbon_export_csv")
                            }
                        }

                        RibbonTab.HOME -> {
                            // 1. Clipboard Group: Large Paste + stacked Cut & Copy (matches PC Excel!)
                            RibbonGroup("Clipboard") {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Surface(
                                        color = Color.Transparent,
                                        shape = RoundedCornerShape(4.dp),
                                        modifier = Modifier
                                            .size(width = if (isDenseDesktop) 34.dp else 38.dp, height = if (isDenseDesktop) 46.dp else 52.dp)
                                            .pointerHoverIcon(PointerIcon.Hand)
                                            .clickable(onClick = onPaste)
                                            .testTag("ribbon_paste")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.ContentPaste,
                                                contentDescription = "Paste",
                                                tint = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.size(if (isDenseDesktop) 22.dp else 24.dp)
                                            )
                                        }
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        RibbonCompactIconButton(Icons.Default.ContentCut, "Cut", onClick = { onCopy(true) })
                                        RibbonCompactIconButton(Icons.Default.ContentCopy, "Copy", onClick = { onCopy(false) })
                                    }
                                }
                            }
                            RibbonDivider()

                            // 2. Font Group: 2 PC Excel rows (Font Family + Size + A+ A- on top, B / I / U / Fill / Clear below)
                            RibbonGroup("Font") {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        FontFamilyDropdown(
                                            current = activeCellStyle?.fontFamily ?: CellFontFamily.DEFAULT,
                                            onSelect = onSetFontFamily
                                        )
                                        FontSizeDropdown(
                                            currentSize = activeCellStyle?.fontSizeSp ?: 12,
                                            onSelect = onSetFontSize
                                        )
                                        RibbonMiniTextToggle(
                                            symbol = "A+",
                                            description = "Increase Font Size",
                                            active = false,
                                            onClick = { onStepFontSize(1) }
                                        )
                                        RibbonMiniTextToggle(
                                            symbol = "A-",
                                            description = "Decrease Font Size",
                                            active = false,
                                            onClick = { onStepFontSize(-1) }
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        RibbonCompactToggleButton(
                                            icon = Icons.Default.FormatBold,
                                            label = "Bold",
                                            active = activeCellStyle?.bold == true,
                                            onClick = onToggleBold,
                                            testTag = "ribbon_bold"
                                        )
                                        RibbonCompactToggleButton(
                                            icon = Icons.Default.FormatItalic,
                                            label = "Italic",
                                            active = activeCellStyle?.italic == true,
                                            onClick = onToggleItalic
                                        )
                                        RibbonCompactToggleButton(
                                            icon = Icons.Default.FormatUnderlined,
                                            label = "Underline",
                                            active = activeCellStyle?.underline == true,
                                            onClick = onToggleUnderline,
                                            testTag = "ribbon_underline"
                                        )
                                        FillColorMenuButton(
                                            current = activeCellStyle?.bg ?: CellFillToken.NONE,
                                            onSelect = onSetFillToken
                                        )
                                        RibbonCompactIconButton(
                                            icon = Icons.Default.FormatClear,
                                            label = "Clear Formatting",
                                            onClick = onClearFormatting
                                        )
                                    }
                                }
                            }
                            RibbonDivider()

                            // 3. Alignment Group: 2 compact rows (Left / Center / Right on top, Wrap Text / Sort A-Z / Sort Z-A below)
                            RibbonGroup("Alignment") {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        RibbonCompactToggleButton(
                                            Icons.AutoMirrored.Filled.FormatAlignLeft,
                                            "Align Left",
                                            active = activeCellStyle?.align == CellAlign.LEFT,
                                            onClick = { onSetAlign(CellAlign.LEFT) }
                                        )
                                        RibbonCompactToggleButton(
                                            Icons.Default.FormatAlignCenter,
                                            "Align Center",
                                            active = activeCellStyle?.align == CellAlign.CENTER,
                                            onClick = { onSetAlign(CellAlign.CENTER) }
                                        )
                                        RibbonCompactToggleButton(
                                            Icons.AutoMirrored.Filled.FormatAlignRight,
                                            "Align Right",
                                            active = activeCellStyle?.align == CellAlign.RIGHT,
                                            onClick = { onSetAlign(CellAlign.RIGHT) }
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        RibbonCompactToggleButton(
                                            Icons.AutoMirrored.Filled.WrapText,
                                            "Wrap Text",
                                            active = activeCellStyle?.wrapText == true,
                                            onClick = onToggleWrapText,
                                            testTag = "ribbon_wrap_text"
                                        )
                                        RibbonCompactIconButton(Icons.Default.ArrowUpward, "Sort A-Z", onClick = { onSort(true) })
                                        RibbonCompactIconButton(Icons.Default.ArrowDownward, "Sort Z-A", onClick = { onSort(false) })
                                    }
                                }
                            }
                            RibbonDivider()

                            // 4. Number Group: Format dropdown pill on top + $ % .00 0 icons below (matches PC Excel!)
                            RibbonGroup("Number") {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    NumberFormatDropdown(
                                        current = activeCellStyle?.format ?: CellNumberFormat.GENERAL,
                                        onSelect = onSetNumberFormat
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        RibbonCompactToggleButton(
                                            Icons.Default.AttachMoney,
                                            "Currency",
                                            active = activeCellStyle?.format == CellNumberFormat.CURRENCY,
                                            onClick = { onSetNumberFormat(CellNumberFormat.CURRENCY) },
                                            testTag = "ribbon_currency"
                                        )
                                        RibbonCompactToggleButton(
                                            Icons.Default.Percent,
                                            "Percent",
                                            active = activeCellStyle?.format == CellNumberFormat.PERCENT,
                                            onClick = { onSetNumberFormat(CellNumberFormat.PERCENT) }
                                        )
                                        RibbonMiniTextToggle(
                                            symbol = ".00",
                                            description = "Number Decimal",
                                            active = activeCellStyle?.format == CellNumberFormat.NUMBER,
                                            onClick = { onSetNumberFormat(CellNumberFormat.NUMBER) }
                                        )
                                        RibbonMiniTextToggle(
                                            symbol = "0",
                                            description = "Integer",
                                            active = activeCellStyle?.format == CellNumberFormat.INTEGER,
                                            onClick = { onSetNumberFormat(CellNumberFormat.INTEGER) }
                                        )
                                    }
                                }
                            }
                            RibbonDivider()

                            // 5. Cells Group: +Row / +Col on top, -Row / -Col below
                            RibbonGroup("Cells") {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        RibbonCompactIconButton(Icons.Default.TableRows, "Insert Row", onClick = onInsertRow)
                                        RibbonCompactIconButton(Icons.Default.ViewColumn, "Insert Column", onClick = onInsertCol)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        RibbonCompactIconButton(Icons.Default.DeleteOutline, "Delete Row", onClick = onDeleteRow)
                                        RibbonCompactIconButton(Icons.Default.Remove, "Delete Column", onClick = onDeleteCol)
                                    }
                                }
                            }
                            RibbonDivider()

                            // 6. Editing Group: AutoSum + Find & Replace
                            RibbonGroup("Editing") {
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    RibbonIconButton(
                                        Icons.Default.Functions,
                                        "AutoSum",
                                        onClick = onAutoSum,
                                        testTag = "ribbon_autosum"
                                    )
                                    RibbonIconButton(
                                        Icons.Default.Search,
                                        "Find & Replace",
                                        onClick = onOpenFindReplace
                                    )
                                }
                            }
                        }

                        RibbonTab.INSERT -> {
                            RibbonGroup("Charts") {
                                RibbonIconButton(Icons.Default.BarChart, "Bar Chart", onClick = { onCreateChart(ChartType.BAR) }, testTag = "ribbon_insert_bar")
                                RibbonIconButton(Icons.AutoMirrored.Filled.ShowChart, "Line Chart", onClick = { onCreateChart(ChartType.LINE) }, testTag = "ribbon_insert_line")
                                RibbonIconButton(Icons.Default.PieChart, "Pie Chart", onClick = { onCreateChart(ChartType.PIE) })
                                RibbonIconButton(Icons.Default.ScatterPlot, "Scatter Chart", onClick = { onCreateChart(ChartType.SCATTER) })
                            }
                            RibbonDivider()
                            RibbonGroup("Tables") {
                                RibbonIconButton(Icons.Default.PivotTableChart, "PivotTable", onClick = { onOpenInspector(InspectorTab.PIVOT) }, testTag = "ribbon_pivot")
                                RibbonIconButton(Icons.Default.TableRows, "Insert Row", onClick = onInsertRow)
                                RibbonIconButton(Icons.Default.ViewColumn, "Insert Col", onClick = onInsertCol)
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
                                RibbonToggleIconButton(
                                    icon = Icons.Default.CropPortrait,
                                    label = "Portrait",
                                    active = state.pageOrientation == PageOrientation.PORTRAIT,
                                    onClick = { onSetPageOrientation(PageOrientation.PORTRAIT) },
                                    testTag = "ribbon_orientation_portrait"
                                )
                                RibbonToggleIconButton(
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
                            RibbonGroup("Scale to Fit") {
                                RibbonIconButton(
                                    Icons.Default.Remove,
                                    "Scale Down",
                                    onClick = { onSetPageScalePercent(state.pageScalePercent - 10) },
                                    testTag = "ribbon_page_scale_down"
                                )
                                RibbonChipButton("${state.pageScalePercent}%") {
                                    onSetPageScalePercent(100)
                                }
                                RibbonIconButton(
                                    Icons.Default.Add,
                                    "Scale Up",
                                    onClick = { onSetPageScalePercent(state.pageScalePercent + 10) },
                                    testTag = "ribbon_page_scale_up"
                                )
                            }
                            RibbonDivider()
                            RibbonGroup("Sheet View") {
                                RibbonToggleIconButton(
                                    Icons.Default.GridOn,
                                    "Normal View",
                                    active = state.sheetViewMode == SheetViewMode.NORMAL,
                                    onClick = { onSetSheetViewMode(SheetViewMode.NORMAL) }
                                )
                                RibbonToggleIconButton(
                                    Icons.Default.Article,
                                    "Page Layout",
                                    active = state.sheetViewMode == SheetViewMode.PAGE_LAYOUT,
                                    onClick = { onSetSheetViewMode(SheetViewMode.PAGE_LAYOUT) }
                                )
                                RibbonToggleIconButton(
                                    Icons.Default.ViewModule,
                                    "Page Break Preview",
                                    active = state.sheetViewMode == SheetViewMode.PAGE_BREAK_PREVIEW,
                                    onClick = { onSetSheetViewMode(SheetViewMode.PAGE_BREAK_PREVIEW) }
                                )
                                RibbonChipButton("${metrics.firstPageColCount}C×${metrics.rowsPerPage}R") {
                                    onSetSheetViewMode(SheetViewMode.PAGE_LAYOUT)
                                }
                            }
                        }

                        RibbonTab.FORMULAS -> {
                            RibbonGroup("Function Library") {
                                RibbonIconButton(Icons.Default.Functions, "Insert Function", onClick = onOpenFunctionPicker, testTag = "ribbon_fx_library")
                                RibbonChipButton("AVERAGE") { onInsertFormulaPrefix("AVERAGE") }
                                RibbonChipButton("IF") { onInsertFormulaPrefix("IF") }
                                RibbonChipButton("VLOOKUP") { onInsertFormulaPrefix("VLOOKUP") }
                                RibbonChipButton("SUMIF") { onInsertFormulaPrefix("SUMIF") }
                                RibbonChipButton("STDEV") { onInsertFormulaPrefix("STDEV") }
                            }
                            RibbonDivider()
                            RibbonGroup("Formula Auditing") {
                                RibbonToggleIconButton(
                                    Icons.Default.Functions,
                                    "Show Formulas",
                                    active = state.showFormulas,
                                    onClick = onToggleShowFormulas
                                )
                            }
                        }

                        RibbonTab.DATA -> {
                            RibbonGroup("Sort & Clean") {
                                RibbonIconButton(Icons.Default.ArrowUpward, "Sort A-Z", onClick = { onSort(true) }, testTag = "ribbon_sort_asc")
                                RibbonIconButton(Icons.Default.ArrowDownward, "Sort Z-A", onClick = { onSort(false) }, testTag = "ribbon_sort_desc")
                                RibbonIconButton(Icons.Default.CleaningServices, "Remove Duplicates", onClick = onRemoveDuplicates)
                                RibbonIconButton(Icons.Default.Search, "Find & Replace", onClick = onOpenFindReplace)
                            }
                            RibbonDivider()
                            RibbonGroup("Data Analysis") {
                                RibbonIconButton(Icons.Default.Analytics, "Column Profiler", onClick = { onOpenInspector(InspectorTab.STATS) }, testTag = "ribbon_profiler")
                                RibbonIconButton(Icons.Default.PivotTableChart, "Pivot", onClick = { onOpenInspector(InspectorTab.PIVOT) })
                                RibbonIconButton(Icons.Default.BarChart, "Charts", onClick = { onOpenInspector(InspectorTab.CHARTS) })
                            }
                            RibbonDivider()
                            RibbonGroup("CSV Data") {
                                RibbonIconButton(Icons.Default.FileOpen, "Import CSV", onClick = onImportCsv)
                                RibbonIconButton(Icons.Default.FileDownload, "Export CSV", onClick = onExportCsv)
                            }
                        }

                        RibbonTab.VIEW -> {
                            RibbonGroup("Workbook Views") {
                                RibbonToggleIconButton(
                                    Icons.Default.GridOn,
                                    "Gridlines",
                                    active = state.showGridlines,
                                    onClick = onToggleGridlines
                                )
                                RibbonToggleIconButton(
                                    Icons.Default.Functions,
                                    "Show Formulas",
                                    active = state.showFormulas,
                                    onClick = onToggleShowFormulas
                                )
                                RibbonToggleIconButton(
                                    icon = if (sheetColors.isDark) Icons.Default.LightMode else Icons.Default.DarkMode,
                                    label = if (sheetColors.isDark) "Light Mode" else "Dark Mode",
                                    active = sheetColors.isDark,
                                    onClick = onToggleDarkMode,
                                    testTag = "ribbon_dark_mode"
                                )
                            }
                            RibbonDivider()
                            RibbonGroup("Freeze Panes") {
                                RibbonToggleIconButton(
                                    Icons.Default.TableRows,
                                    "Freeze Top Row",
                                    active = state.frozenRows > 0L,
                                    onClick = onToggleFreezeTopRow
                                )
                                RibbonToggleIconButton(
                                    Icons.Default.ViewColumn,
                                    "Freeze First Column",
                                    active = state.frozenCols > 0L,
                                    onClick = onToggleFreezeFirstCol
                                )
                            }
                            RibbonDivider()
                            RibbonGroup("Window") {
                                RibbonToggleIconButton(
                                    Icons.Default.Splitscreen,
                                    "Fold Split",
                                    active = state.tabletopSplit,
                                    onClick = onToggleTabletopSplit,
                                    testTag = "ribbon_fold_split"
                                )
                                RibbonIconButton(Icons.AutoMirrored.Filled.OpenInNew, "New Window", onClick = onOpenNewWindow)
                                RibbonIconButton(Icons.Default.DeleteOutline, "Delete Column", onClick = onDeleteCol)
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
private fun AutoSavePillToggle(
    enabled: Boolean,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(onClick = onClick)
            .testTag("qat_autosave")
    ) {
        Text(
            text = "AutoSave",
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.5.sp,
            color = Color.White.copy(alpha = 0.9f)
        )
        Box(
            modifier = Modifier
                .width(34.dp)
                .height(17.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(if (enabled) Color.White.copy(alpha = 0.28f) else Color.Black.copy(alpha = 0.25f))
                .border(1.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(9.dp))
                .padding(horizontal = 2.dp),
            contentAlignment = if (enabled) Alignment.CenterEnd else Alignment.CenterStart
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (enabled) {
                    Text(
                        text = "ON",
                        fontSize = 7.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(start = 2.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(11.dp)
                        .clip(CircleShape)
                        .background(if (enabled) Color.White else Color.White.copy(alpha = 0.65f))
                )
            }
        }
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
            .size(30.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = if (enabled) Color.White else Color.White.copy(alpha = 0.4f),
            modifier = Modifier.size(17.dp)
        )
    }
}

@Composable
private fun RibbonGroup(title: String, content: @Composable () -> Unit) {
    val dense = LocalDenseDesktopRibbon.current
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f, fill = false)
        ) {
            content()
        }
        Spacer(Modifier.height(if (dense) 2.dp else 3.dp))
        Text(
            text = title,
            fontSize = if (dense) 8.5.sp else 9.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
            maxLines = 1
        )
    }
}

@Composable
private fun RibbonDivider() {
    VerticalDivider(
        modifier = Modifier
            .fillMaxHeight()
            .padding(horizontal = 2.dp, vertical = 2.dp),
        color = LocalSpreadsheetColors.current.gridLine
    )
}

@Composable
private fun RibbonIconButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String? = null
) {
    val dense = LocalDenseDesktopRibbon.current
    val buttonSize = if (dense) 30.dp else 34.dp
    Surface(
        color = Color.Transparent,
        shape = RoundedCornerShape(4.dp),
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
private fun RibbonToggleIconButton(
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
        shape = RoundedCornerShape(4.dp),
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
private fun RibbonCompactIconButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String? = null
) {
    val dense = LocalDenseDesktopRibbon.current
    val size = if (dense) 22.dp else 25.dp
    Surface(
        color = Color.Transparent,
        shape = RoundedCornerShape(4.dp),
        modifier = Modifier
            .size(size)
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(onClick = onClick)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(if (dense) 14.dp else 16.dp)
            )
        }
    }
}

@Composable
private fun RibbonCompactToggleButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    testTag: String? = null
) {
    val dense = LocalDenseDesktopRibbon.current
    val size = if (dense) 22.dp else 25.dp
    Surface(
        color = if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        shape = RoundedCornerShape(4.dp),
        modifier = Modifier
            .size(size)
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(onClick = onClick)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(if (dense) 14.dp else 16.dp)
            )
        }
    }
}

@Composable
private fun RibbonMiniTextToggle(
    symbol: String,
    description: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val dense = LocalDenseDesktopRibbon.current
    val size = if (dense) 22.dp else 25.dp
    Surface(
        color = if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        shape = RoundedCornerShape(4.dp),
        modifier = Modifier
            .size(size)
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = symbol,
                fontSize = if (dense) 10.sp else 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun NumberFormatDropdown(
    current: CellNumberFormat,
    onSelect: (CellNumberFormat) -> Unit
) {
    val sheetColors = LocalSpreadsheetColors.current
    val dense = LocalDenseDesktopRibbon.current
    var expanded by remember { mutableStateOf(false) }
    val label = when (current) {
        CellNumberFormat.GENERAL -> "General"
        CellNumberFormat.CURRENCY -> "Currency"
        CellNumberFormat.PERCENT -> "Percent"
        CellNumberFormat.NUMBER -> "Number"
        CellNumberFormat.INTEGER -> "Integer"
    }
    Box {
        Surface(
            color = sheetColors.sheetCanvas,
            shape = RoundedCornerShape(3.dp),
            modifier = Modifier
                .width(if (dense) 90.dp else 102.dp)
                .height(if (dense) 21.dp else 24.dp)
                .border(1.dp, sheetColors.gridLine, RoundedCornerShape(3.dp))
                .pointerHoverIcon(PointerIcon.Hand)
                .clickable { expanded = true }
                .testTag("ribbon_number_dropdown")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = label,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = "Number Format",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            listOf(
                CellNumberFormat.GENERAL to "General",
                CellNumberFormat.NUMBER to "Number (1,234.56)",
                CellNumberFormat.CURRENCY to "Currency ($1,234.56)",
                CellNumberFormat.PERCENT to "Percentage (12.3%)",
                CellNumberFormat.INTEGER to "Integer (1,235)"
            ).forEach { (fmt, title) ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = if (fmt == current) "✓ $title" else title,
                            fontWeight = if (fmt == current) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelect(fmt)
                    }
                )
            }
        }
    }
}

@Composable
private fun FontFamilyDropdown(
    current: CellFontFamily,
    onSelect: (CellFontFamily) -> Unit
) {
    val sheetColors = LocalSpreadsheetColors.current
    val dense = LocalDenseDesktopRibbon.current
    var expanded by remember { mutableStateOf(false) }

    Box {
        Surface(
            color = sheetColors.sheetCanvas,
            shape = RoundedCornerShape(3.dp),
            modifier = Modifier
                .width(if (dense) 86.dp else 96.dp)
                .height(if (dense) 21.dp else 24.dp)
                .border(1.dp, sheetColors.gridLine, RoundedCornerShape(3.dp))
                .pointerHoverIcon(PointerIcon.Hand)
                .clickable { expanded = true }
                .testTag("ribbon_font_family")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = current.label,
                    fontFamily = resolveCellFontFamily(current, isNumericOrFormula = false),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = "Select Font",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            CellFontFamily.entries.forEach { family ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = if (family == current) "✓ ${family.label}" else family.label,
                            fontFamily = resolveCellFontFamily(family, isNumericOrFormula = false),
                            fontWeight = if (family == current) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelect(family)
                    }
                )
            }
        }
    }
}

@Composable
private fun FontSizeDropdown(
    currentSize: Int,
    onSelect: (Int) -> Unit
) {
    val sheetColors = LocalSpreadsheetColors.current
    val dense = LocalDenseDesktopRibbon.current
    var expanded by remember { mutableStateOf(false) }

    Box {
        Surface(
            color = sheetColors.sheetCanvas,
            shape = RoundedCornerShape(3.dp),
            modifier = Modifier
                .width(if (dense) 42.dp else 46.dp)
                .height(if (dense) 21.dp else 24.dp)
                .border(1.dp, sheetColors.gridLine, RoundedCornerShape(3.dp))
                .pointerHoverIcon(PointerIcon.Hand)
                .clickable { expanded = true }
                .testTag("ribbon_font_size")
        ) {
            Row(
                modifier = Modifier.padding(start = 6.dp, end = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = currentSize.toString(),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = "Select Font Size",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            listOf(9, 10, 11, 12, 14, 16, 18, 20, 24).forEach { sz ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = if (sz == currentSize) "✓ $sz" else sz.toString(),
                            fontWeight = if (sz == currentSize) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelect(sz)
                    }
                )
            }
        }
    }
}

@Composable
private fun RibbonChipButton(label: String, onClick: () -> Unit) {
    val dense = LocalDenseDesktopRibbon.current
    Surface(
        color = LocalSpreadsheetColors.current.ribbonSurface,
        shape = RoundedCornerShape(4.dp),
        modifier = Modifier
            .border(1.dp, LocalSpreadsheetColors.current.gridLine, RoundedCornerShape(4.dp))
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(
                horizontal = if (dense) 8.dp else 10.dp,
                vertical = if (dense) 4.dp else 6.dp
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
        RibbonCompactToggleButton(
            icon = Icons.Default.FormatColorFill,
            label = "Fill Color",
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
        RibbonToggleIconButton(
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
        RibbonToggleIconButton(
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
