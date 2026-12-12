package com.example.data

import android.content.Context
import com.google.firebase.Timestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

interface WorkbookStorage {
    val isCloudSynced: Boolean

    fun observeWorkbooks(userId: String): Flow<List<WorkbookRecord>>
    fun observeSheets(userId: String, workbookId: String): Flow<List<SheetRecord>>

    suspend fun createWorkbook(
        title: String,
        template: WorkbookTemplate,
        customCells: Map<String, CellData>? = null
    ): Result<String>

    suspend fun updateWorkbookMetadata(
        workbookId: String,
        title: String? = null,
        activeSheetId: String? = null,
        starred: Boolean? = null
    ): Result<Unit>

    suspend fun saveSheet(
        workbookId: String,
        sheetId: String,
        name: String,
        rowCount: Long,
        colCount: Long,
        frozenRows: Long,
        frozenCols: Long,
        cells: Map<String, CellData>,
        charts: List<ChartConfig>,
        columnWidths: Map<String, Int>
    ): Result<Unit>

    suspend fun addSheet(
        workbook: WorkbookRecord,
        sheetName: String,
        initialCells: Map<String, CellData> = emptyMap(),
        initialCharts: List<ChartConfig> = emptyList()
    ): Result<String>

    suspend fun deleteSheet(workbook: WorkbookRecord, sheetId: String): Result<Unit>
    suspend fun deleteWorkbook(workbookId: String): Result<Unit>
}

object WorkbookTemplates {
    fun buildTemplateSheets(
        template: WorkbookTemplate
    ): List<Triple<String, String, Triple<Long, Long, Pair<Map<String, CellData>, List<ChartConfig>>>>> {
        val headerStyle = CellStyle(bold = true, bg = CellFillToken.MINT)
        val totalStyle = CellStyle(bold = true, format = CellNumberFormat.CURRENCY, bg = CellFillToken.SLATE)
        val currencyStyle = CellStyle(align = CellAlign.RIGHT, format = CellNumberFormat.CURRENCY)
        val pctStyle = CellStyle(align = CellAlign.RIGHT, format = CellNumberFormat.PERCENT)
        val intStyle = CellStyle(align = CellAlign.RIGHT, format = CellNumberFormat.INTEGER)

        return when (template) {
            WorkbookTemplate.BLANK -> listOf(
                Triple("sheet_1", "Sheet1", Triple(50L, 26L, emptyMap<String, CellData>() to emptyList()))
            )

            WorkbookTemplate.FINANCIAL_MODEL -> {
                val revCells = linkedMapOf(
                    "A1" to CellData("Segment", headerStyle),
                    "B1" to CellData("Q1 Actual", headerStyle.copy(align = CellAlign.RIGHT)),
                    "C1" to CellData("Q2 Actual", headerStyle.copy(align = CellAlign.RIGHT)),
                    "D1" to CellData("Q3 Actual", headerStyle.copy(align = CellAlign.RIGHT)),
                    "E1" to CellData("Q4 Forecast", headerStyle.copy(align = CellAlign.RIGHT)),
                    "F1" to CellData("FY Total", headerStyle.copy(align = CellAlign.RIGHT)),
                    "G1" to CellData("YoY Growth", headerStyle.copy(align = CellAlign.RIGHT)),

                    "A2" to CellData("Enterprise Cloud", CellStyle(bold = true)),
                    "B2" to CellData("184000", currencyStyle),
                    "C2" to CellData("212500", currencyStyle),
                    "D2" to CellData("249000", currencyStyle),
                    "E2" to CellData("298000", currencyStyle),
                    "F2" to CellData("=SUM(B2:E2)", currencyStyle.copy(bold = true)),
                    "G2" to CellData("=(E2-B2)/B2", pctStyle),

                    "A3" to CellData("Mid-Market SaaS", CellStyle(bold = true)),
                    "B3" to CellData("112000", currencyStyle),
                    "C3" to CellData("128000", currencyStyle),
                    "D3" to CellData("141500", currencyStyle),
                    "E3" to CellData("168000", currencyStyle),
                    "F3" to CellData("=SUM(B3:E3)", currencyStyle.copy(bold = true)),
                    "G3" to CellData("=(E3-B3)/B3", pctStyle),

                    "A4" to CellData("API & Usage", CellStyle(bold = true)),
                    "B4" to CellData("48500", currencyStyle),
                    "C4" to CellData("56200", currencyStyle),
                    "D4" to CellData("67400", currencyStyle),
                    "E4" to CellData("84900", currencyStyle),
                    "F4" to CellData("=SUM(B4:E4)", currencyStyle.copy(bold = true)),
                    "G4" to CellData("=(E4-B4)/B4", pctStyle),

                    "A5" to CellData("Advisory Services", CellStyle(bold = true)),
                    "B5" to CellData("39000", currencyStyle),
                    "C5" to CellData("42500", currencyStyle),
                    "D5" to CellData("44000", currencyStyle),
                    "E5" to CellData("51200", currencyStyle),
                    "F5" to CellData("=SUM(B5:E5)", currencyStyle.copy(bold = true)),
                    "G5" to CellData("=(E5-B5)/B5", pctStyle),

                    "A6" to CellData("Total Revenue", CellStyle(bold = true, bg = CellFillToken.SLATE)),
                    "B6" to CellData("=SUM(B2:B5)", totalStyle),
                    "C6" to CellData("=SUM(C2:C5)", totalStyle),
                    "D6" to CellData("=SUM(D2:D5)", totalStyle),
                    "E6" to CellData("=SUM(E2:E5)", totalStyle),
                    "F6" to CellData("=SUM(F2:F5)", totalStyle),
                    "G6" to CellData("=(E6-B6)/B6", pctStyle.copy(bold = true, bg = CellFillToken.SLATE)),

                    "A8" to CellData("Operating Margin %", CellStyle(bold = true)),
                    "B8" to CellData("0.24", pctStyle),
                    "C8" to CellData("0.265", pctStyle),
                    "D8" to CellData("0.282", pctStyle),
                    "E8" to CellData("0.31", pctStyle),
                    "F8" to CellData("=AVERAGE(B8:E8)", pctStyle.copy(bold = true)),

                    "A9" to CellData("Operating Profit", CellStyle(bold = true, bg = CellFillToken.MINT)),
                    "B9" to CellData("=B6*B8", currencyStyle.copy(bold = true, bg = CellFillToken.MINT)),
                    "C9" to CellData("=C6*C8", currencyStyle.copy(bold = true, bg = CellFillToken.MINT)),
                    "D9" to CellData("=D6*D8", currencyStyle.copy(bold = true, bg = CellFillToken.MINT)),
                    "E9" to CellData("=E6*E8", currencyStyle.copy(bold = true, bg = CellFillToken.MINT)),
                    "F9" to CellData("=SUM(B9:E9)", currencyStyle.copy(bold = true, bg = CellFillToken.MINT))
                )
                val revCharts = listOf(
                    ChartConfig(
                        id = "chart_rev_qtr",
                        title = "Quarterly Revenue by Segment",
                        type = ChartType.BAR,
                        labelRange = "A2:A5",
                        valueRange = "B2:E5",
                        showLegend = true
                    ),
                    ChartConfig(
                        id = "chart_fy_mix",
                        title = "FY Revenue Share",
                        type = ChartType.PIE,
                        labelRange = "A2:A5",
                        valueRange = "F2:F5",
                        showLegend = true
                    )
                )

                val regionalCells = linkedMapOf(
                    "A1" to CellData("Region", headerStyle),
                    "B1" to CellData("Quarter", headerStyle),
                    "C1" to CellData("Channel", headerStyle),
                    "D1" to CellData("Deals", headerStyle.copy(align = CellAlign.RIGHT)),
                    "E1" to CellData("Revenue", headerStyle.copy(align = CellAlign.RIGHT)),

                    "A2" to CellData("North America"), "B2" to CellData("Q1"), "C2" to CellData("Direct"), "D2" to CellData("42", intStyle), "E2" to CellData("182000", currencyStyle),
                    "A3" to CellData("North America"), "B3" to CellData("Q2"), "C3" to CellData("Direct"), "D3" to CellData("49", intStyle), "E3" to CellData("204000", currencyStyle),
                    "A4" to CellData("North America"), "B4" to CellData("Q3"), "C4" to CellData("Partner"), "D4" to CellData("36", intStyle), "E4" to CellData("168000", currencyStyle),
                    "A5" to CellData("EMEA"), "B5" to CellData("Q1"), "C5" to CellData("Direct"), "D5" to CellData("28", intStyle), "E5" to CellData("118000", currencyStyle),
                    "A6" to CellData("EMEA"), "B6" to CellData("Q2"), "C6" to CellData("Partner"), "D6" to CellData("33", intStyle), "E6" to CellData("139500", currencyStyle),
                    "A7" to CellData("EMEA"), "B7" to CellData("Q3"), "C7" to CellData("Direct"), "D7" to CellData("39", intStyle), "E7" to CellData("161000", currencyStyle),
                    "A8" to CellData("APAC"), "B8" to CellData("Q1"), "C8" to CellData("Partner"), "D8" to CellData("21", intStyle), "E8" to CellData("83500", currencyStyle),
                    "A9" to CellData("APAC"), "B9" to CellData("Q2"), "C9" to CellData("Direct"), "D9" to CellData("27", intStyle), "E9" to CellData("105700", currencyStyle),
                    "A10" to CellData("APAC"), "B10" to CellData("Q3"), "C10" to CellData("Direct"), "D10" to CellData("35", intStyle), "E10" to CellData("142900", currencyStyle),
                    "A11" to CellData("Total", CellStyle(bold = true, bg = CellFillToken.SLATE)),
                    "D11" to CellData("=SUM(D2:D10)", intStyle.copy(bold = true, bg = CellFillToken.SLATE)),
                    "E11" to CellData("=SUM(E2:E10)", totalStyle)
                )

                val kpiCells = linkedMapOf(
                    "A1" to CellData("Metric", headerStyle),
                    "B1" to CellData("Current", headerStyle.copy(align = CellAlign.RIGHT)),
                    "C1" to CellData("Target", headerStyle.copy(align = CellAlign.RIGHT)),
                    "D1" to CellData("Status", headerStyle),
                    "A2" to CellData("FY Revenue"),
                    "B2" to CellData("='Revenue Model'!F6", currencyStyle),
                    "C2" to CellData("1900000", currencyStyle),
                    "D2" to CellData("=IF(B2>=C2,\"On Track\",\"Watch\")", CellStyle(bold = true, bg = CellFillToken.MINT)),
                    "A3" to CellData("Avg Margin"),
                    "B3" to CellData("='Revenue Model'!F8", pctStyle),
                    "C3" to CellData("0.26", pctStyle),
                    "D3" to CellData("=IF(B3>=C3,\"Above Target\",\"Below\")", CellStyle(bold = true, bg = CellFillToken.MINT)),
                    "A4" to CellData("Total Operating Profit"),
                    "B4" to CellData("='Revenue Model'!F9", currencyStyle),
                    "C4" to CellData("500000", currencyStyle),
                    "D4" to CellData("=IF(B4>=C4,\"Exceeded\",\"Tracking\")", CellStyle(bold = true, bg = CellFillToken.MINT))
                )

                listOf(
                    Triple("sheet_1", "Revenue Model", Triple(50L, 26L, revCells to revCharts)),
                    Triple("sheet_2", "Regional Breakdown", Triple(50L, 26L, regionalCells to emptyList())),
                    Triple("sheet_3", "KPI & Forecast", Triple(50L, 26L, kpiCells to emptyList()))
                )
            }

            WorkbookTemplate.SAAS_METRICS -> {
                val cells = linkedMapOf(
                    "A1" to CellData("Month", headerStyle),
                    "B1" to CellData("New MRR", headerStyle.copy(align = CellAlign.RIGHT)),
                    "C1" to CellData("Expansion", headerStyle.copy(align = CellAlign.RIGHT)),
                    "D1" to CellData("Churned", headerStyle.copy(align = CellAlign.RIGHT)),
                    "E1" to CellData("Net New MRR", headerStyle.copy(align = CellAlign.RIGHT)),
                    "F1" to CellData("Net Retention", headerStyle.copy(align = CellAlign.RIGHT)),
                    "A2" to CellData("Jul"), "B2" to CellData("42000", currencyStyle), "C2" to CellData("14500", currencyStyle), "D2" to CellData("6200", currencyStyle), "E2" to CellData("=B2+C2-D2", currencyStyle.copy(bold = true)), "F2" to CellData("=(100000+C2-D2)/100000", pctStyle),
                    "A3" to CellData("Aug"), "B3" to CellData("48500", currencyStyle), "C3" to CellData("16800", currencyStyle), "D3" to CellData("5900", currencyStyle), "E3" to CellData("=B3+C3-D3", currencyStyle.copy(bold = true)), "F3" to CellData("=(110000+C3-D3)/110000", pctStyle),
                    "A4" to CellData("Sep"), "B4" to CellData("53200", currencyStyle), "C4" to CellData("19400", currencyStyle), "D4" to CellData("6400", currencyStyle), "E4" to CellData("=B4+C4-D4", currencyStyle.copy(bold = true)), "F4" to CellData("=(120000+C4-D4)/120000", pctStyle),
                    "A5" to CellData("Oct"), "B5" to CellData("61000", currencyStyle), "C5" to CellData("22100", currencyStyle), "D5" to CellData("5500", currencyStyle), "E5" to CellData("=B5+C5-D5", currencyStyle.copy(bold = true)), "F5" to CellData("=(130000+C5-D5)/130000", pctStyle),
                    "A6" to CellData("Nov"), "B6" to CellData("68400", currencyStyle), "C6" to CellData("25600", currencyStyle), "D6" to CellData("6100", currencyStyle), "E6" to CellData("=B6+C6-D6", currencyStyle.copy(bold = true)), "F6" to CellData("=(140000+C6-D6)/140000", pctStyle),
                    "A7" to CellData("Dec"), "B7" to CellData("74900", currencyStyle), "C7" to CellData("29300", currencyStyle), "D7" to CellData("5800", currencyStyle), "E7" to CellData("=B7+C7-D7", currencyStyle.copy(bold = true)), "F7" to CellData("=(150000+C7-D7)/150000", pctStyle),
                    "A8" to CellData("H2 Total", CellStyle(bold = true, bg = CellFillToken.SLATE)),
                    "B8" to CellData("=SUM(B2:B7)", totalStyle),
                    "C8" to CellData("=SUM(C2:C7)", totalStyle),
                    "D8" to CellData("=SUM(D2:D7)", totalStyle),
                    "E8" to CellData("=SUM(E2:E7)", totalStyle),
                    "F8" to CellData("=AVERAGE(F2:F7)", pctStyle.copy(bold = true, bg = CellFillToken.SLATE))
                )
                val charts = listOf(
                    ChartConfig("chart_mrr", "MRR Momentum", ChartType.LINE, "A2:A7", "B2:E7", true)
                )
                listOf(Triple("sheet_1", "MRR Cohorts", Triple(50L, 26L, cells to charts)))
            }

            WorkbookTemplate.INVENTORY_LEDGER -> {
                val cells = linkedMapOf(
                    "A1" to CellData("SKU", headerStyle),
                    "B1" to CellData("Category", headerStyle),
                    "C1" to CellData("On Hand", headerStyle.copy(align = CellAlign.RIGHT)),
                    "D1" to CellData("Reorder Pt", headerStyle.copy(align = CellAlign.RIGHT)),
                    "E1" to CellData("Unit Cost", headerStyle.copy(align = CellAlign.RIGHT)),
                    "F1" to CellData("Stock Value", headerStyle.copy(align = CellAlign.RIGHT)),
                    "G1" to CellData("Status", headerStyle),
                    "A2" to CellData("HW-101"), "B2" to CellData("Sensors"), "C2" to CellData("145", intStyle), "D2" to CellData("50", intStyle), "E2" to CellData("28.50", currencyStyle), "F2" to CellData("=C2*E2", currencyStyle), "G2" to CellData("=IF(C2<=D2,\"Reorder\",\"Healthy\")"),
                    "A3" to CellData("HW-204"), "B3" to CellData("Controllers"), "C3" to CellData("34", intStyle), "D3" to CellData("40", intStyle), "E3" to CellData("64.00", currencyStyle), "F3" to CellData("=C3*E3", currencyStyle), "G3" to CellData("=IF(C3<=D3,\"Reorder\",\"Healthy\")", CellStyle(bold = true, bg = CellFillToken.AMBER)),
                    "A4" to CellData("HW-309"), "B4" to CellData("Displays"), "C4" to CellData("82", intStyle), "D4" to CellData("30", intStyle), "E4" to CellData("112.00", currencyStyle), "F4" to CellData("=C4*E4", currencyStyle), "G4" to CellData("=IF(C4<=D4,\"Reorder\",\"Healthy\")"),
                    "A5" to CellData("SW-410"), "B5" to CellData("Modules"), "C5" to CellData("210", intStyle), "D5" to CellData("60", intStyle), "E5" to CellData("19.75", currencyStyle), "F5" to CellData("=C5*E5", currencyStyle), "G5" to CellData("=IF(C5<=D5,\"Reorder\",\"Healthy\")"),
                    "A6" to CellData("Total", CellStyle(bold = true, bg = CellFillToken.SLATE)),
                    "C6" to CellData("=SUM(C2:C5)", intStyle.copy(bold = true, bg = CellFillToken.SLATE)),
                    "F6" to CellData("=SUM(F2:F5)", totalStyle)
                )
                val charts = listOf(
                    ChartConfig("chart_inv", "Inventory Value by SKU", ChartType.BAR, "A2:A5", "F2:F5", false)
                )
                listOf(Triple("sheet_1", "Stock Ledger", Triple(50L, 26L, cells to charts)))
            }
        }
    }
}

private data class LocalBundle(
    val workbooks: List<WorkbookRecord>,
    val sheetsByWorkbook: Map<String, List<SheetRecord>>
)

class LocalWorkbookStore(context: Context) : WorkbookStorage {
    override val isCloudSynced: Boolean = false

    private val storageFile = File(context.applicationContext.filesDir, "gridpro_local_workbooks.json")
    private val mutex = Mutex()
    private val state = MutableStateFlow(loadFromDisk())

    override fun observeWorkbooks(userId: String): Flow<List<WorkbookRecord>> =
        state.map { bundle ->
            bundle.workbooks.sortedWith(
                compareByDescending<WorkbookRecord> { it.starred }
                    .thenByDescending { it.updatedAt?.seconds ?: 0L }
            )
        }

    override fun observeSheets(userId: String, workbookId: String): Flow<List<SheetRecord>> =
        state.map { bundle ->
            bundle.sheetsByWorkbook[workbookId].orEmpty()
        }

    override suspend fun createWorkbook(
        title: String,
        template: WorkbookTemplate,
        customCells: Map<String, CellData>?
    ): Result<String> = withContext(Dispatchers.IO) {
        mutex.withLock {
            val cleanTitle = title.trim().ifBlank { "Untitled Workbook" }.take(120)
            val wbId = "local_wb_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val now = Timestamp.now()

            val seedSheets = if (customCells != null) {
                listOf(
                    Triple(
                        "sheet_1",
                        "Imported",
                        Triple(
                            maxOf(50L, (customCells.keys.mapNotNull { CellCoord.parseA1(it)?.row }.maxOrNull() ?: 0) + 20L),
                            maxOf(26L, (customCells.keys.mapNotNull { CellCoord.parseA1(it)?.col }.maxOrNull() ?: 0) + 6L),
                            customCells to emptyList<ChartConfig>()
                        )
                    )
                )
            } else {
                WorkbookTemplates.buildTemplateSheets(template)
            }

            val sheetOrder = seedSheets.map { it.first }
            val wb = WorkbookRecord(
                id = wbId,
                userId = "local_user",
                title = cleanTitle,
                activeSheetId = sheetOrder.first(),
                sheetOrder = sheetOrder,
                description = template.subtitle.take(300),
                starred = (template == WorkbookTemplate.FINANCIAL_MODEL),
                createdAt = now,
                updatedAt = now
            )

            val freezeRows = if (template == WorkbookTemplate.BLANK) 0L else 1L
            val freezeCols = if (template == WorkbookTemplate.FINANCIAL_MODEL) 1L else 0L
            val sheetRecords = seedSheets.map { (sheetId, sheetName, payload) ->
                val (rows, cols, dataPair) = payload
                val (cellMap, chartList) = dataPair
                SheetRecord(
                    id = sheetId,
                    userId = "local_user",
                    name = sheetName.take(60),
                    rowCount = rows.coerceIn(10L, 500L),
                    colCount = cols.coerceIn(5L, 52L),
                    frozenRows = freezeRows,
                    frozenCols = freezeCols,
                    cells = cellMap.mapValues { (_, c) -> c.toFirestoreMap() },
                    charts = chartList.map { it.toFirestoreMap() },
                    columnWidths = mapOf("A" to 140L, "B" to 116L, "C" to 116L),
                    createdAt = now,
                    updatedAt = now
                )
            }

            val cur = state.value
            val next = LocalBundle(
                workbooks = cur.workbooks + wb,
                sheetsByWorkbook = cur.sheetsByWorkbook + (wbId to sheetRecords)
            )
            saveToDisk(next)
            state.value = next
            Result.success(wbId)
        }
    }

    override suspend fun updateWorkbookMetadata(
        workbookId: String,
        title: String?,
        activeSheetId: String?,
        starred: Boolean?
    ): Result<Unit> = withContext(Dispatchers.IO) {
        mutex.withLock {
            val cur = state.value
            val now = Timestamp.now()
            val updatedWbs = cur.workbooks.map { wb ->
                if (wb.id != workbookId) wb
                else wb.copy(
                    title = title?.trim()?.takeIf { it.isNotEmpty() }?.take(120) ?: wb.title,
                    activeSheetId = activeSheetId?.trim()?.takeIf { it.isNotEmpty() }?.take(64) ?: wb.activeSheetId,
                    starred = starred ?: wb.starred,
                    updatedAt = now
                )
            }
            val next = cur.copy(workbooks = updatedWbs)
            saveToDisk(next)
            state.value = next
            Result.success(Unit)
        }
    }

    override suspend fun saveSheet(
        workbookId: String,
        sheetId: String,
        name: String,
        rowCount: Long,
        colCount: Long,
        frozenRows: Long,
        frozenCols: Long,
        cells: Map<String, CellData>,
        charts: List<ChartConfig>,
        columnWidths: Map<String, Int>
    ): Result<Unit> = withContext(Dispatchers.IO) {
        mutex.withLock {
            val cur = state.value
            val now = Timestamp.now()
            val nonEmptyCells = cells.filterValues { it.raw.isNotEmpty() || !it.style.isDefault() }
                .entries.take(5000)
                .associate { (k, v) -> k to v.toFirestoreMap() }

            val curSheets = cur.sheetsByWorkbook[workbookId].orEmpty()
            val updatedSheets = curSheets.map { sh ->
                if (sh.id != sheetId) sh
                else sh.copy(
                    name = name.trim().ifBlank { "Sheet" }.take(60),
                    rowCount = rowCount.coerceIn(10L, 500L),
                    colCount = colCount.coerceIn(5L, 52L),
                    frozenRows = frozenRows.coerceIn(0L, 10L),
                    frozenCols = frozenCols.coerceIn(0L, 5L),
                    cells = nonEmptyCells,
                    charts = charts.take(12).map { it.toFirestoreMap() },
                    columnWidths = columnWidths.entries.take(52).associate { (k, v) -> k to v.toLong() },
                    updatedAt = now
                )
            }
            val updatedWbs = cur.workbooks.map { wb ->
                if (wb.id == workbookId) wb.copy(updatedAt = now) else wb
            }
            val next = LocalBundle(
                workbooks = updatedWbs,
                sheetsByWorkbook = cur.sheetsByWorkbook + (workbookId to updatedSheets)
            )
            saveToDisk(next)
            state.value = next
            Result.success(Unit)
        }
    }

    override suspend fun addSheet(
        workbook: WorkbookRecord,
        sheetName: String,
        initialCells: Map<String, CellData>,
        initialCharts: List<ChartConfig>
    ): Result<String> = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (workbook.sheetOrder.size >= 20) {
                return@withLock Result.failure(IllegalStateException("Maximum 20 sheets per workbook reached"))
            }
            val sheetId = "sheet_${UUID.randomUUID().toString().replace("-", "").take(10)}"
            val now = Timestamp.now()
            val newSheet = SheetRecord(
                id = sheetId,
                userId = "local_user",
                name = sheetName.trim().ifBlank { "Sheet${workbook.sheetOrder.size + 1}" }.take(60),
                rowCount = 50L,
                colCount = 26L,
                frozenRows = if (initialCells.isEmpty()) 0L else 1L,
                frozenCols = 0L,
                cells = initialCells.mapValues { (_, c) -> c.toFirestoreMap() },
                charts = initialCharts.take(12).map { it.toFirestoreMap() },
                columnWidths = mapOf("A" to 148L),
                createdAt = now,
                updatedAt = now
            )

            val cur = state.value
            val updatedWbs = cur.workbooks.map { wb ->
                if (wb.id != workbook.id) wb
                else wb.copy(
                    sheetOrder = wb.sheetOrder + sheetId,
                    activeSheetId = sheetId,
                    updatedAt = now
                )
            }
            val updatedSheets = cur.sheetsByWorkbook[workbook.id].orEmpty() + newSheet
            val next = LocalBundle(
                workbooks = updatedWbs,
                sheetsByWorkbook = cur.sheetsByWorkbook + (workbook.id to updatedSheets)
            )
            saveToDisk(next)
            state.value = next
            Result.success(sheetId)
        }
    }

    override suspend fun deleteSheet(workbook: WorkbookRecord, sheetId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                if (workbook.sheetOrder.size <= 1) {
                    return@withLock Result.failure(IllegalStateException("Workbook must keep at least one sheet"))
                }
                val now = Timestamp.now()
                val newOrder = workbook.sheetOrder.filterNot { it == sheetId }
                val nextActive = if (workbook.activeSheetId == sheetId) newOrder.first() else workbook.activeSheetId
                val cur = state.value
                val updatedWbs = cur.workbooks.map { wb ->
                    if (wb.id != workbook.id) wb
                    else wb.copy(sheetOrder = newOrder, activeSheetId = nextActive, updatedAt = now)
                }
                val updatedSheets = cur.sheetsByWorkbook[workbook.id].orEmpty().filterNot { it.id == sheetId }
                val next = LocalBundle(
                    workbooks = updatedWbs,
                    sheetsByWorkbook = cur.sheetsByWorkbook + (workbook.id to updatedSheets)
                )
                saveToDisk(next)
                state.value = next
                Result.success(Unit)
            }
        }

    override suspend fun deleteWorkbook(workbookId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val cur = state.value
                val next = LocalBundle(
                    workbooks = cur.workbooks.filterNot { it.id == workbookId },
                    sheetsByWorkbook = cur.sheetsByWorkbook - workbookId
                )
                saveToDisk(next)
                state.value = next
                Result.success(Unit)
            }
        }

    private fun loadFromDisk(): LocalBundle {
        return try {
            if (!storageFile.exists()) return LocalBundle(emptyList(), emptyMap())
            val root = JSONObject(storageFile.readText())
            val wbArr = root.optJSONArray("workbooks") ?: JSONArray()
            val sheetsObj = root.optJSONObject("sheetsByWorkbook") ?: JSONObject()

            val workbooks = buildList {
                for (i in 0 until wbArr.length()) {
                    val o = wbArr.optJSONObject(i) ?: continue
                    val orderArr = o.optJSONArray("sheetOrder") ?: JSONArray()
                    val order = buildList {
                        for (j in 0 until orderArr.length()) {
                            add(orderArr.optString(j))
                        }
                    }.ifEmpty { listOf("sheet_1") }
                    add(
                        WorkbookRecord(
                            id = o.optString("id"),
                            userId = "local_user",
                            title = o.optString("title", "Workbook"),
                            activeSheetId = o.optString("activeSheetId", order.first()),
                            sheetOrder = order,
                            description = o.optString("description", ""),
                            starred = o.optBoolean("starred", false),
                            createdAt = Timestamp(o.optLong("createdAtSec", 0L), 0),
                            updatedAt = Timestamp(o.optLong("updatedAtSec", 0L), 0)
                        )
                    )
                }
            }

            val sheetsMap = LinkedHashMap<String, List<SheetRecord>>()
            for (wb in workbooks) {
                val arr = sheetsObj.optJSONArray(wb.id) ?: JSONArray()
                val list = buildList {
                    for (i in 0 until arr.length()) {
                        val s = arr.optJSONObject(i) ?: continue
                        val cellsJson = s.optJSONObject("cells") ?: JSONObject()
                        val cells = LinkedHashMap<String, Map<String, Any>>()
                        val keys = cellsJson.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            val c = cellsJson.optJSONObject(k) ?: continue
                            val m = LinkedHashMap<String, Any>()
                            m["raw"] = c.optString("raw", "")
                            if (c.has("bold")) m["bold"] = c.optBoolean("bold")
                            if (c.has("italic")) m["italic"] = c.optBoolean("italic")
                            if (c.has("underline")) m["underline"] = c.optBoolean("underline")
                            if (c.has("wrapText")) m["wrapText"] = c.optBoolean("wrapText")
                            if (c.has("align")) m["align"] = c.optString("align")
                            if (c.has("format")) m["format"] = c.optString("format")
                            if (c.has("bg")) m["bg"] = c.optString("bg")
                            if (c.has("fontFamily")) m["fontFamily"] = c.optString("fontFamily")
                            if (c.has("fontSizeSp")) m["fontSizeSp"] = c.optInt("fontSizeSp", 12)
                            cells[k] = m
                        }

                        val chartsJson = s.optJSONArray("charts") ?: JSONArray()
                        val charts = buildList {
                            for (j in 0 until chartsJson.length()) {
                                val ch = chartsJson.optJSONObject(j) ?: continue
                                add(
                                    mapOf<String, Any>(
                                        "id" to ch.optString("id"),
                                        "title" to ch.optString("title", "Chart"),
                                        "type" to ch.optString("type", "BAR"),
                                        "labelRange" to ch.optString("labelRange", "A2:A6"),
                                        "valueRange" to ch.optString("valueRange", "B2:B6"),
                                        "showLegend" to ch.optBoolean("showLegend", true)
                                    )
                                )
                            }
                        }

                        val widthsJson = s.optJSONObject("columnWidths") ?: JSONObject()
                        val widths = LinkedHashMap<String, Long>()
                        val wKeys = widthsJson.keys()
                        while (wKeys.hasNext()) {
                            val wk = wKeys.next()
                            widths[wk] = widthsJson.optLong(wk, 116L)
                        }

                        add(
                            SheetRecord(
                                id = s.optString("id"),
                                userId = "local_user",
                                name = s.optString("name", "Sheet1"),
                                rowCount = s.optLong("rowCount", 50L),
                                colCount = s.optLong("colCount", 26L),
                                frozenRows = s.optLong("frozenRows", 0L),
                                frozenCols = s.optLong("frozenCols", 0L),
                                cells = cells,
                                charts = charts,
                                columnWidths = widths,
                                createdAt = Timestamp(s.optLong("createdAtSec", 0L), 0),
                                updatedAt = Timestamp(s.optLong("updatedAtSec", 0L), 0)
                            )
                        )
                    }
                }
                sheetsMap[wb.id] = list
            }
            LocalBundle(workbooks, sheetsMap)
        } catch (_: Exception) {
            LocalBundle(emptyList(), emptyMap())
        }
    }

    private fun saveToDisk(bundle: LocalBundle) {
        try {
            val root = JSONObject()
            val wbArr = JSONArray()
            for (wb in bundle.workbooks) {
                val o = JSONObject().apply {
                    put("id", wb.id)
                    put("title", wb.title)
                    put("activeSheetId", wb.activeSheetId)
                    put("sheetOrder", JSONArray(wb.sheetOrder))
                    put("description", wb.description)
                    put("starred", wb.starred)
                    put("createdAtSec", wb.createdAt?.seconds ?: 0L)
                    put("updatedAtSec", wb.updatedAt?.seconds ?: 0L)
                }
                wbArr.put(o)
            }
            root.put("workbooks", wbArr)

            val sheetsObj = JSONObject()
            for ((wbId, list) in bundle.sheetsByWorkbook) {
                val arr = JSONArray()
                for (sh in list) {
                    val cellsJson = JSONObject()
                    for ((cellKey, cellMap) in sh.cells) {
                        val c = JSONObject()
                        for ((k, v) in cellMap) {
                            c.put(k, v)
                        }
                        cellsJson.put(cellKey, c)
                    }
                    val chartsJson = JSONArray()
                    for (ch in sh.charts) {
                        val co = JSONObject()
                        for ((k, v) in ch) {
                            co.put(k, v)
                        }
                        chartsJson.put(co)
                    }
                    val widthsJson = JSONObject()
                    for ((wk, wv) in sh.columnWidths) {
                        widthsJson.put(wk, wv)
                    }
                    val s = JSONObject().apply {
                        put("id", sh.id)
                        put("name", sh.name)
                        put("rowCount", sh.rowCount)
                        put("colCount", sh.colCount)
                        put("frozenRows", sh.frozenRows)
                        put("frozenCols", sh.frozenCols)
                        put("cells", cellsJson)
                        put("charts", chartsJson)
                        put("columnWidths", widthsJson)
                        put("createdAtSec", sh.createdAt?.seconds ?: 0L)
                        put("updatedAtSec", sh.updatedAt?.seconds ?: 0L)
                    }
                    arr.put(s)
                }
                sheetsObj.put(wbId, arr)
            }
            root.put("sheetsByWorkbook", sheetsObj)

            storageFile.writeText(root.toString())
        } catch (_: Exception) {
            // Keep running smoothly in memory even if disk write fails
        }
    }
}
