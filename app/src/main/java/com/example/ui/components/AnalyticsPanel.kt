package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CellCoord
import com.example.data.CellNumberFormat
import com.example.data.ChartConfig
import com.example.data.ChartType
import com.example.data.UiState
import com.example.data.WorkbookRecord
import com.example.engine.CellValue
import com.example.engine.DataAnalysisEngine
import com.example.engine.FormulaEngine
import com.example.engine.PivotAggregator
import com.example.engine.PivotTableResult
import com.example.ui.InspectorTab
import com.example.ui.WorkspaceUiState
import com.example.ui.theme.ChartSeriesColors
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalSpreadsheetColors
import kotlin.math.max

@Composable
fun AnalyticsInspectorPanel(
    state: WorkspaceUiState,
    workbooksState: UiState<List<WorkbookRecord>>,
    onSelectTab: (InspectorTab) -> Unit,
    onClose: () -> Unit,
    onAddChart: (ChartConfig) -> Unit,
    onDeleteChart: (String) -> Unit,
    onInsertPivotSheet: (PivotTableResult, String) -> Unit,
    onSelectWorkbook: (String) -> Unit,
    onNewWorkbook: () -> Unit,
    onToggleStar: (WorkbookRecord) -> Unit,
    onDeleteWorkbook: (String) -> Unit,
    onOpenInNewWindow: (String) -> Unit,
    onImportCsv: () -> Unit,
    onExportCsv: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sheetColors = LocalSpreadsheetColors.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(sheetColors.ribbonBg)
            .testTag("analytics_inspector_panel")
    ) {
        // Header + Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(sheetColors.ribbonSurface)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                InspectorTab.entries.forEach { tab ->
                    val active = state.inspectorTab == tab
                    Surface(
                        color = if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .clickable { onSelectTab(tab) }
                            .testTag("inspector_tab_${tab.name.lowercase()}")
                    ) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .size(32.dp)
                    .testTag("close_inspector_button")
            ) {
                Icon(Icons.Default.Close, contentDescription = "Close Panel", modifier = Modifier.size(18.dp))
            }
        }
        HorizontalDivider(color = sheetColors.gridLine)

        when (state.inspectorTab) {
            InspectorTab.CHARTS -> ChartsStudioTab(state, onAddChart, onDeleteChart)
            InspectorTab.PIVOT -> PivotBuilderTab(state, onInsertPivotSheet)
            InspectorTab.STATS -> ColumnProfilerTab(state)
            InspectorTab.WORKBOOKS -> WorkbookFilesTab(
                state = state,
                workbooksState = workbooksState,
                onSelectWorkbook = onSelectWorkbook,
                onNewWorkbook = onNewWorkbook,
                onToggleStar = onToggleStar,
                onDeleteWorkbook = onDeleteWorkbook,
                onOpenInNewWindow = onOpenInNewWindow,
                onImportCsv = onImportCsv,
                onExportCsv = onExportCsv
            )
        }
    }
}

@Composable
private fun ChartsStudioTab(
    state: WorkspaceUiState,
    onAddChart: (ChartConfig) -> Unit,
    onDeleteChart: (String) -> Unit
) {
    var showBuilder by remember { mutableStateOf(false) }
    var chartTitle by remember { mutableStateOf("Range Analysis") }
    var chartType by remember { mutableStateOf(ChartType.BAR) }
    var labelRange by remember { mutableStateOf("A2:A5") }
    var valueRange by remember { mutableStateOf("B2:E5") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Live Charts", style = MaterialTheme.typography.titleMedium)
                OutlinedButton(
                    onClick = { showBuilder = !showBuilder },
                    modifier = Modifier.testTag("toggle_chart_builder")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (showBuilder) "Hide Builder" else "New Chart")
                }
            }
        }

        if (showBuilder) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = chartTitle,
                            onValueChange = { chartTitle = it },
                            label = { Text("Chart Title") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ChartType.entries.forEach { t ->
                                val active = chartType == t
                                Surface(
                                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.clickable { chartType = t }
                                ) {
                                    Text(
                                        text = t.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = labelRange,
                                onValueChange = { labelRange = it.uppercase() },
                                label = { Text("Labels") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = valueRange,
                                onValueChange = { valueRange = it.uppercase() },
                                label = { Text("Values") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Button(
                            onClick = {
                                onAddChart(
                                    ChartConfig(
                                        title = chartTitle.ifBlank { "Chart" },
                                        type = chartType,
                                        labelRange = labelRange,
                                        valueRange = valueRange,
                                        showLegend = true
                                    )
                                )
                                showBuilder = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Add Chart to Sheet")
                        }
                    }
                }
            }
        }

        if (state.charts.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("No charts on this sheet yet", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Select a table range and tap Insert -> Bar/Line/Pie Chart or click New Chart above.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(state.charts, key = { it.id }) { chart ->
                ChartCard(
                    config = chart,
                    state = state,
                    onDelete = { onDeleteChart(chart.id) }
                )
            }
        }
    }
}

@Composable
private fun ChartCard(
    config: ChartConfig,
    state: WorkspaceUiState,
    onDelete: () -> Unit
) {
    val extracted = remember(config, state.cells, state.evaluatedWorkbook) {
        DataAnalysisEngine.extractChartData(config, state.cells, state.activeEvaluatedCells)
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(config.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        text = "${config.type.label}  |  ${config.labelRange} vs ${config.valueRange}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "Remove Chart", modifier = Modifier.size(16.dp))
                }
            }

            if (extracted.labels.isEmpty() || extracted.series.isEmpty()) {
                Text(
                    "Range has no plottable numeric values.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val gridColor = LocalSpreadsheetColors.current.gridLine
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp)
                        .background(LocalSpreadsheetColors.current.sheetCanvas, RoundedCornerShape(8.dp))
                        .padding(10.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val allVals = extracted.series.flatMap { it.values }
                        val maxVal = max(allVals.maxOrNull() ?: 1.0, 1.0)

                        when (config.type) {
                            ChartType.BAR -> {
                                // Subtle horizontal grid lines
                                for (g in 0..3) {
                                    val y = size.height * (g / 3f)
                                    drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                                }
                                val catCount = extracted.labels.size
                                val serCount = extracted.series.size.coerceAtLeast(1)
                                val groupW = size.width / catCount.coerceAtLeast(1)
                                val barW = (groupW * 0.72f) / serCount
                                val gap = groupW * 0.14f

                                for (i in 0 until catCount) {
                                    extracted.series.forEachIndexed { sIdx, series ->
                                        val v = series.values.getOrElse(i) { 0.0 }.coerceAtLeast(0.0)
                                        val h = ((v / maxVal) * (size.height - 6f)).toFloat()
                                        val x = i * groupW + gap + sIdx * barW
                                        drawRect(
                                            color = ChartSeriesColors[sIdx % ChartSeriesColors.size],
                                            topLeft = Offset(x, size.height - h),
                                            size = Size((barW - 2f).coerceAtLeast(4f), h)
                                        )
                                    }
                                }
                            }

                            ChartType.LINE, ChartType.AREA -> {
                                for (g in 0..3) {
                                    val y = size.height * (g / 3f)
                                    drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                                }
                                val n = extracted.labels.size.coerceAtLeast(2)
                                val stepX = size.width / (n - 1).coerceAtLeast(1)
                                extracted.series.forEachIndexed { sIdx, series ->
                                    val color = ChartSeriesColors[sIdx % ChartSeriesColors.size]
                                    val linePath = Path()
                                    val areaPath = Path()
                                    series.values.forEachIndexed { idx, v ->
                                        val x = idx * stepX
                                        val y = size.height - ((v.coerceAtLeast(0.0) / maxVal) * (size.height - 10f)).toFloat()
                                        if (idx == 0) {
                                            linePath.moveTo(x, y)
                                            areaPath.moveTo(x, size.height)
                                            areaPath.lineTo(x, y)
                                        } else {
                                            linePath.lineTo(x, y)
                                            areaPath.lineTo(x, y)
                                        }
                                    }
                                    if (config.type == ChartType.AREA && series.values.isNotEmpty()) {
                                        areaPath.lineTo((series.values.size - 1) * stepX, size.height)
                                        areaPath.close()
                                        drawPath(areaPath, color = color.copy(alpha = 0.22f))
                                    }
                                    drawPath(linePath, color = color, style = Stroke(width = 4f, cap = StrokeCap.Round))
                                    series.values.forEachIndexed { idx, v ->
                                        val x = idx * stepX
                                        val y = size.height - ((v.coerceAtLeast(0.0) / maxVal) * (size.height - 10f)).toFloat()
                                        drawCircle(color, radius = 5.5f, center = Offset(x, y))
                                    }
                                }
                            }

                            ChartType.SCATTER -> {
                                for (g in 0..3) {
                                    val y = size.height * (g / 3f)
                                    drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                                }
                                val n = extracted.labels.size.coerceAtLeast(2)
                                val stepX = size.width / (n - 1).coerceAtLeast(1)
                                extracted.series.forEachIndexed { sIdx, series ->
                                    val color = ChartSeriesColors[sIdx % ChartSeriesColors.size]
                                    series.values.forEachIndexed { idx, v ->
                                        val x = idx * stepX
                                        val y = size.height - ((v.coerceAtLeast(0.0) / maxVal) * (size.height - 12f)).toFloat()
                                        drawCircle(color, radius = 7.5f, center = Offset(x, y))
                                    }
                                }
                            }

                            ChartType.PIE -> {
                                val firstVals = extracted.series.firstOrNull()?.values.orEmpty().map { it.coerceAtLeast(0.0) }
                                val total = firstVals.sum().takeIf { it > 0 } ?: 1.0
                                val diameter = minOf(size.width, size.height) - 12f
                                val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
                                var startAngle = -90f
                                firstVals.forEachIndexed { idx, v ->
                                    val sweep = ((v / total) * 360.0).toFloat()
                                    drawArc(
                                        color = ChartSeriesColors[idx % ChartSeriesColors.size],
                                        startAngle = startAngle,
                                        sweepAngle = sweep,
                                        useCenter = true,
                                        topLeft = topLeft,
                                        size = Size(diameter, diameter)
                                    )
                                    startAngle += sweep
                                }
                            }
                        }
                    }
                }

                // Category Labels Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    extracted.labels.take(6).forEach { lbl ->
                        Text(
                            text = lbl,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Legend
                if (config.showLegend) {
                    val legendItems = if (config.type == ChartType.PIE) extracted.labels else extracted.series.map { it.name }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        legendItems.forEachIndexed { idx, name ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(ChartSeriesColors[idx % ChartSeriesColors.size])
                                )
                                Text(name, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PivotBuilderTab(
    state: WorkspaceUiState,
    onInsertPivotSheet: (PivotTableResult, String) -> Unit
) {
    val bounds = remember(state.cells, state.rowCount, state.colCount) {
        DataAnalysisEngine.detectTableBounds(state.cells, state.rowCount.toInt(), state.colCount.toInt())
    }
    val colHeaders = remember(bounds, state.activeEvaluatedCells) {
        (bounds.start.col..bounds.end.col).map { c ->
            val h = state.activeEvaluatedCells[CellCoord(c, bounds.start.row).toA1()]?.displayText
            c to (h?.ifBlank { "Col ${CellCoord.colToLetters(c)}" } ?: "Col ${CellCoord.colToLetters(c)}")
        }
    }

    var rowFieldCol by remember(colHeaders) { mutableIntStateOf(colHeaders.firstOrNull()?.first ?: 0) }
    var colFieldCol by remember(colHeaders) { mutableStateOf<Int?>(colHeaders.getOrNull(1)?.first) }
    var valFieldCol by remember(colHeaders) { mutableIntStateOf(colHeaders.lastOrNull()?.first ?: 0) }
    var aggregator by remember { mutableStateOf(PivotAggregator.SUM) }

    val pivot = remember(bounds, rowFieldCol, colFieldCol, valFieldCol, aggregator, state.activeEvaluatedCells) {
        DataAnalysisEngine.buildPivotTable(
            sourceRange = bounds,
            rowFieldCol = rowFieldCol,
            colFieldCol = colFieldCol,
            valueFieldCol = valFieldCol,
            aggregator = aggregator,
            evaluatedCells = state.activeEvaluatedCells
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("PivotTable Studio", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "Source: ${bounds.toA1Range()} on ${state.activeSheetName}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ColumnFieldSelector("Row Group", colHeaders, rowFieldCol) { rowFieldCol = it }
                    OptionalColumnFieldSelector("Column Split", colHeaders, colFieldCol) { colFieldCol = it }
                    ColumnFieldSelector("Values", colHeaders, valFieldCol) { valFieldCol = it }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PivotAggregator.entries.forEach { agg ->
                            val active = agg == aggregator
                            Surface(
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.clickable { aggregator = agg }
                            ) {
                                Text(
                                    text = agg.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            val sheetColors = LocalSpreadsheetColors.current
            Card(
                colors = CardDefaults.cardColors(containerColor = sheetColors.sheetCanvas),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, sheetColors.gridLine, RoundedCornerShape(10.dp))
            ) {
                Column(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    PivotRowView(pivot.headers, isHeader = true)
                    HorizontalDivider(color = sheetColors.gridLine)
                    pivot.rows.forEach { row ->
                        PivotRowView(row, isHeader = false)
                        HorizontalDivider(color = sheetColors.gridLine.copy(alpha = 0.5f))
                    }
                    PivotRowView(pivot.grandTotalRow, isHeader = true)
                }
            }
        }

        item {
            Button(
                onClick = { onInsertPivotSheet(pivot, "Pivot_${state.activeSheetName}") },
                enabled = pivot.rows.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("insert_pivot_sheet_button")
            ) {
                Text("Insert PivotTable as New Sheet")
            }
        }
    }
}

@Composable
private fun PivotRowView(cells: List<String>, isHeader: Boolean) {
    Row(
        modifier = Modifier
            .background(if (isHeader) LocalSpreadsheetColors.current.headerBg else Color.Transparent)
            .padding(vertical = 6.dp, horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        cells.forEachIndexed { idx, value ->
            Text(
                text = value,
                fontFamily = if (idx > 0) JetBrainsMonoFontFamily else MaterialTheme.typography.bodySmall.fontFamily,
                fontWeight = if (isHeader || idx == 0) FontWeight.Bold else FontWeight.Normal,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.width(96.dp)
            )
        }
    }
}

@Composable
private fun ColumnFieldSelector(
    label: String,
    options: List<Pair<Int, String>>,
    selectedCol: Int,
    onSelect: (Int) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    val selectedName = options.firstOrNull { it.first == selectedCol }?.second ?: "Col A"
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Box {
            OutlinedButton(onClick = { open = true }) {
                Text(selectedName, maxLines = 1)
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                options.forEach { (col, name) ->
                    DropdownMenuItem(
                        text = { Text(name) },
                        onClick = {
                            open = false
                            onSelect(col)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun OptionalColumnFieldSelector(
    label: String,
    options: List<Pair<Int, String>>,
    selectedCol: Int?,
    onSelect: (Int?) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    val selectedName = if (selectedCol == null) "None" else options.firstOrNull { it.first == selectedCol }?.second ?: "None"
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Box {
            OutlinedButton(onClick = { open = true }) {
                Text(selectedName, maxLines = 1)
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                DropdownMenuItem(
                    text = { Text("None (Single Column)") },
                    onClick = {
                        open = false
                        onSelect(null)
                    }
                )
                options.forEach { (col, name) ->
                    DropdownMenuItem(
                        text = { Text(name) },
                        onClick = {
                            open = false
                            onSelect(col)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ColumnProfilerTab(state: WorkspaceUiState) {
    val stats = state.selectionStats
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("Selection Summary (${state.selectedRange.toA1Range()})", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatLine("Total Cells", stats.cellCount.toString())
                    StatLine("Numeric Cells", stats.numericCount.toString())
                    stats.sum?.let { StatLine("Sum", FormulaEngine.formatValue(CellValue.NumberVal(it), CellNumberFormat.NUMBER)) }
                    stats.average?.let { StatLine("Mean", FormulaEngine.formatValue(CellValue.NumberVal(it), CellNumberFormat.NUMBER)) }
                    stats.median?.let { StatLine("Median", FormulaEngine.formatValue(CellValue.NumberVal(it), CellNumberFormat.NUMBER)) }
                    stats.stdDev?.let { StatLine("Std Dev", FormulaEngine.formatValue(CellValue.NumberVal(it), CellNumberFormat.NUMBER)) }
                    stats.min?.let { StatLine("Min / Max", "${FormulaEngine.formatValue(CellValue.NumberVal(it), CellNumberFormat.NUMBER)} / ${FormulaEngine.formatValue(CellValue.NumberVal(stats.max ?: it), CellNumberFormat.NUMBER)}") }
                }
            }
        }

        item {
            Text("Column Profiling & IQR Outliers", style = MaterialTheme.typography.titleMedium)
        }

        items(state.columnProfiles, key = { it.colIndex }) { prof ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${prof.colLetter}: ${prof.header}",
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (prof.outlierCount > 0) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "${prof.outlierCount} outlier(s)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    StatLine("Filled / Unique", "${prof.filledRows}/${prof.totalRows}  |  ${prof.uniqueCount} unique")
                    prof.mean?.let {
                        StatLine("Mean / Median", "${FormulaEngine.formatValue(CellValue.NumberVal(it), CellNumberFormat.NUMBER)} / ${FormulaEngine.formatValue(CellValue.NumberVal(prof.median ?: it), CellNumberFormat.NUMBER)}")
                    }
                    if (prof.q1 != null && prof.q3 != null) {
                        StatLine("Q1 – Q3 (IQR)", "${FormulaEngine.formatValue(CellValue.NumberVal(prof.q1), CellNumberFormat.NUMBER)} – ${FormulaEngine.formatValue(CellValue.NumberVal(prof.q3), CellNumberFormat.NUMBER)}")
                    }
                }
            }
        }
    }
}

@Composable
private fun StatLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun WorkbookFilesTab(
    state: WorkspaceUiState,
    workbooksState: UiState<List<WorkbookRecord>>,
    onSelectWorkbook: (String) -> Unit,
    onNewWorkbook: () -> Unit,
    onToggleStar: (WorkbookRecord) -> Unit,
    onDeleteWorkbook: (String) -> Unit,
    onOpenInNewWindow: (String) -> Unit,
    onImportCsv: () -> Unit,
    onExportCsv: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(onClick = onNewWorkbook, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New")
                }
                OutlinedButton(onClick = onImportCsv, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.FileOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Import CSV")
                }
                OutlinedButton(onClick = onExportCsv, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Export")
                }
            }
        }

        when (workbooksState) {
            UiState.Loading -> item {
                Text(
                    if (state.isCloudSynced) "Loading cloud workbooks..." else "Loading local workbooks...",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            is UiState.Error -> item {
                Text(workbooksState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            is UiState.Success -> {
                items(workbooksState.data, key = { it.id }) { wb ->
                    val isCurrent = wb.id == state.activeWorkbook?.id
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (isCurrent) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectWorkbook(wb.id) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = wb.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${wb.sheetOrder.size} sheet(s)  |  ${wb.description}",
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { onToggleStar(wb) }, modifier = Modifier.size(34.dp)) {
                                Icon(
                                    imageVector = if (wb.starred) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                    contentDescription = "Star Workbook",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(onClick = { onOpenInNewWindow(wb.id) }, modifier = Modifier.size(34.dp)) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = "Open in New Window",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            if (workbooksState.data.size > 1) {
                                IconButton(onClick = { onDeleteWorkbook(wb.id) }, modifier = Modifier.size(34.dp)) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "Delete Workbook",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
