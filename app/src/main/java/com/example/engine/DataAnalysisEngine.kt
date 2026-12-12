package com.example.engine

import com.example.data.CellCoord
import com.example.data.CellData
import com.example.data.CellNumberFormat
import com.example.data.CellRange
import com.example.data.CellStyle
import com.example.data.ChartConfig
import kotlin.math.pow
import kotlin.math.sqrt

data class SelectionStats(
    val cellCount: Int,
    val nonEmptyCount: Int,
    val numericCount: Int,
    val sum: Double?,
    val average: Double?,
    val min: Double?,
    val max: Double?,
    val median: Double?,
    val stdDev: Double?
)

data class ColumnProfile(
    val colIndex: Int,
    val colLetter: String,
    val header: String,
    val totalRows: Int,
    val filledRows: Int,
    val uniqueCount: Int,
    val numericCount: Int,
    val sum: Double?,
    val mean: Double?,
    val median: Double?,
    val min: Double?,
    val max: Double?,
    val q1: Double?,
    val q3: Double?,
    val outlierCount: Int
)

enum class PivotAggregator(val label: String) {
    SUM("Sum"),
    AVERAGE("Average"),
    COUNT("Count"),
    MIN("Min"),
    MAX("Max")
}

data class PivotTableResult(
    val headers: List<String>,
    val rows: List<List<String>>,
    val grandTotalRow: List<String>
)

data class ChartSeries(
    val name: String,
    val values: List<Double>
)

data class ExtractedChartData(
    val labels: List<String>,
    val series: List<ChartSeries>
)

object DataAnalysisEngine {

    fun computeSelectionStats(
        range: CellRange,
        evaluatedCells: Map<String, EvaluatedCell>
    ): SelectionStats {
        val coords = range.allCoords()
        var nonEmpty = 0
        val nums = ArrayList<Double>()

        for (coord in coords) {
            val ev = evaluatedCells[coord.toA1()] ?: continue
            if (ev.value !is CellValue.Empty) {
                nonEmpty++
                if (ev.value is CellValue.NumberVal) {
                    nums.add(ev.value.value)
                }
            }
        }

        if (nums.isEmpty()) {
            return SelectionStats(
                cellCount = coords.size,
                nonEmptyCount = nonEmpty,
                numericCount = 0,
                sum = null,
                average = null,
                min = null,
                max = null,
                median = null,
                stdDev = null
            )
        }

        val sorted = nums.sorted()
        val mean = nums.average()
        val mid = sorted.size / 2
        val median = if (sorted.size % 2 == 0) (sorted[mid - 1] + sorted[mid]) / 2.0 else sorted[mid]
        val stdDev = if (nums.size >= 2) {
            sqrt(nums.sumOf { (it - mean).pow(2) } / (nums.size - 1))
        } else 0.0

        return SelectionStats(
            cellCount = coords.size,
            nonEmptyCount = nonEmpty,
            numericCount = nums.size,
            sum = nums.sum(),
            average = mean,
            min = sorted.first(),
            max = sorted.last(),
            median = median,
            stdDev = stdDev
        )
    }

    fun profileColumns(
        colCount: Int,
        rowCount: Int,
        cells: Map<String, CellData>,
        evaluatedCells: Map<String, EvaluatedCell>
    ): List<ColumnProfile> {
        val profiles = mutableListOf<ColumnProfile>()
        for (c in 0 until colCount) {
            val letter = CellCoord.colToLetters(c)
            val headerCoord = CellCoord(c, 0).toA1()
            val header = evaluatedCells[headerCoord]?.displayText?.takeIf { it.isNotBlank() } ?: "Column $letter"

            var lastFilledRow = -1
            for (r in 1 until rowCount) {
                val k = CellCoord(c, r).toA1()
                if (!cells[k]?.raw.isNullOrBlank()) lastFilledRow = r
            }
            if (lastFilledRow < 1 && cells[headerCoord]?.raw.isNullOrBlank()) continue

            val total = maxOf(lastFilledRow, 1)
            val values = ArrayList<String>()
            val nums = ArrayList<Double>()
            for (r in 1..total) {
                val k = CellCoord(c, r).toA1()
                val ev = evaluatedCells[k]
                if (ev != null && ev.value !is CellValue.Empty) {
                    values.add(ev.displayText)
                    if (ev.value is CellValue.NumberVal) nums.add(ev.value.value)
                }
            }
            if (values.isEmpty()) continue

            val sorted = nums.sorted()
            val q1 = percentile(sorted, 0.25)
            val median = percentile(sorted, 0.5)
            val q3 = percentile(sorted, 0.75)
            val outliers = if (q1 != null && q3 != null) {
                val iqr = q3 - q1
                val low = q1 - 1.5 * iqr
                val high = q3 + 1.5 * iqr
                sorted.count { it < low || it > high }
            } else 0

            profiles.add(
                ColumnProfile(
                    colIndex = c,
                    colLetter = letter,
                    header = header,
                    totalRows = total,
                    filledRows = values.size,
                    uniqueCount = values.toSet().size,
                    numericCount = nums.size,
                    sum = if (nums.isNotEmpty()) nums.sum() else null,
                    mean = if (nums.isNotEmpty()) nums.average() else null,
                    median = median,
                    min = sorted.firstOrNull(),
                    max = sorted.lastOrNull(),
                    q1 = q1,
                    q3 = q3,
                    outlierCount = outliers
                )
            )
        }
        return profiles
    }

    private fun percentile(sorted: List<Double>, p: Double): Double? {
        if (sorted.isEmpty()) return null
        if (sorted.size == 1) return sorted[0]
        val pos = p * (sorted.size - 1)
        val lo = pos.toInt()
        val hi = (lo + 1).coerceAtMost(sorted.lastIndex)
        val frac = pos - lo
        return sorted[lo] * (1.0 - frac) + sorted[hi] * frac
    }

    fun detectTableBounds(
        cells: Map<String, CellData>,
        rowCount: Int,
        colCount: Int
    ): CellRange {
        var maxR = 0
        var maxC = 0
        for ((key, cell) in cells) {
            if (cell.raw.isBlank()) continue
            val coord = CellCoord.parseA1(key) ?: continue
            if (coord.row < rowCount && coord.col < colCount) {
                if (coord.row > maxR) maxR = coord.row
                if (coord.col > maxC) maxC = coord.col
            }
        }
        return CellRange(CellCoord(0, 0), CellCoord(maxC, maxR))
    }

    fun buildPivotTable(
        sourceRange: CellRange,
        rowFieldCol: Int,
        colFieldCol: Int?,
        valueFieldCol: Int,
        aggregator: PivotAggregator,
        evaluatedCells: Map<String, EvaluatedCell>
    ): PivotTableResult {
        val norm = sourceRange.normalized()
        if (norm.end.row <= norm.start.row) {
            return PivotTableResult(listOf("Row"), emptyList(), listOf("Grand Total", "0"))
        }

        val rowHeaderTitle = evaluatedCells[CellCoord(rowFieldCol, norm.start.row).toA1()]?.displayText
            ?.ifBlank { "Row" } ?: "Row"

        val rowKeys = LinkedHashSet<String>()
        val colKeys = LinkedHashSet<String>()
        val buckets = HashMap<Pair<String, String>, MutableList<Double>>()

        for (r in (norm.start.row + 1)..norm.end.row) {
            val rowKey = evaluatedCells[CellCoord(rowFieldCol, r).toA1()]?.displayText
                ?.ifBlank { "(Blank)" } ?: "(Blank)"
            val colKey = if (colFieldCol != null) {
                evaluatedCells[CellCoord(colFieldCol, r).toA1()]?.displayText
                    ?.ifBlank { "(Blank)" } ?: "(Blank)"
            } else {
                aggregator.label
            }
            val valCell = evaluatedCells[CellCoord(valueFieldCol, r).toA1()]?.value
            val num = when (valCell) {
                is CellValue.NumberVal -> valCell.value
                else -> if (aggregator == PivotAggregator.COUNT && valCell != null && valCell !is CellValue.Empty) 1.0 else null
            }

            rowKeys.add(rowKey)
            colKeys.add(colKey)
            if (num != null) {
                buckets.getOrPut(rowKey to colKey) { mutableListOf() }.add(num)
            }
        }

        val sortedCols = colKeys.toList()
        val headers = buildList {
            add(rowHeaderTitle)
            addAll(sortedCols)
            if (colFieldCol != null) add("Total")
        }

        val resultRows = mutableListOf<List<String>>()
        val colTotals = MutableList(sortedCols.size) { mutableListOf<Double>() }
        val grandValues = mutableListOf<Double>()

        for (rk in rowKeys) {
            val rowCells = mutableListOf<String>()
            rowCells.add(rk)
            val rowValues = mutableListOf<Double>()

            sortedCols.forEachIndexed { idx, ck ->
                val vals = buckets[rk to ck].orEmpty()
                rowValues.addAll(vals)
                colTotals[idx].addAll(vals)
                grandValues.addAll(vals)
                rowCells.add(formatAgg(vals, aggregator))
            }

            if (colFieldCol != null) {
                rowCells.add(formatAgg(rowValues, aggregator))
            }
            resultRows.add(rowCells)
        }

        val grandRow = buildList {
            add("Grand Total")
            colTotals.forEach { add(formatAgg(it, aggregator)) }
            if (colFieldCol != null) add(formatAgg(grandValues, aggregator))
        }

        return PivotTableResult(headers = headers, rows = resultRows, grandTotalRow = grandRow)
    }

    private fun formatAgg(vals: List<Double>, agg: PivotAggregator): String {
        if (vals.isEmpty()) return "0"
        val res = when (agg) {
            PivotAggregator.SUM -> vals.sum()
            PivotAggregator.AVERAGE -> vals.average()
            PivotAggregator.COUNT -> vals.size.toDouble()
            PivotAggregator.MIN -> vals.min()
            PivotAggregator.MAX -> vals.max()
        }
        return FormulaEngine.formatValue(CellValue.NumberVal(res), CellNumberFormat.NUMBER)
    }

    fun extractChartData(
        config: ChartConfig,
        cells: Map<String, CellData>,
        evaluatedCells: Map<String, EvaluatedCell>
    ): ExtractedChartData {
        val labelRange = CellRange.parse(config.labelRange) ?: return ExtractedChartData(emptyList(), emptyList())
        val valueRange = CellRange.parse(config.valueRange) ?: return ExtractedChartData(emptyList(), emptyList())

        val labelNorm = labelRange.normalized()
        val valueNorm = valueRange.normalized()

        val labels = mutableListOf<String>()
        for (r in labelNorm.start.row..labelNorm.end.row) {
            val coord = CellCoord(labelNorm.start.col, r).toA1()
            labels.add(evaluatedCells[coord]?.displayText?.ifBlank { coord } ?: coord)
        }

        val seriesList = mutableListOf<ChartSeries>()
        for (c in valueNorm.start.col..valueNorm.end.col) {
            val headerCoord = CellCoord(c, (valueNorm.start.row - 1).coerceAtLeast(0)).toA1()
            val seriesName = if (valueNorm.start.row > 0) {
                evaluatedCells[headerCoord]?.displayText?.ifBlank { "Col ${CellCoord.colToLetters(c)}" }
                    ?: "Col ${CellCoord.colToLetters(c)}"
            } else {
                "Series ${CellCoord.colToLetters(c)}"
            }
            val values = mutableListOf<Double>()
            for (r in valueNorm.start.row..valueNorm.end.row) {
                val coord = CellCoord(c, r).toA1()
                val v = evaluatedCells[coord]?.value
                val d = when (v) {
                    is CellValue.NumberVal -> v.value
                    else -> cells[coord]?.raw?.replace(",", "")?.replace("$", "")?.toDoubleOrNull() ?: 0.0
                }
                values.add(d)
            }
            seriesList.add(ChartSeries(name = seriesName, values = values))
        }

        return ExtractedChartData(labels = labels, series = seriesList)
    }

    fun sortRangeByColumn(
        cells: Map<String, CellData>,
        evaluatedCells: Map<String, EvaluatedCell>,
        range: CellRange,
        sortCol: Int,
        ascending: Boolean,
        hasHeader: Boolean
    ): Map<String, CellData> {
        val norm = range.normalized()
        val startRow = if (hasHeader && norm.end.row > norm.start.row) norm.start.row + 1 else norm.start.row
        if (startRow >= norm.end.row) return cells

        val rowSnapshots = (startRow..norm.end.row).map { r ->
            val rowCells = (norm.start.col..norm.end.col).map { c ->
                cells[CellCoord(c, r).toA1()]
            }
            val sortEval = evaluatedCells[CellCoord(sortCol, r).toA1()]?.value ?: CellValue.Empty
            rowCells to sortEval
        }

        val sorted = rowSnapshots.sortedWith { a, b ->
            val cmp = compareForSort(a.second, b.second)
            if (ascending) cmp else -cmp
        }

        val mutable = cells.toMutableMap()
        sorted.forEachIndexed { idx, (rowCells, _) ->
            val targetRow = startRow + idx
            rowCells.forEachIndexed { colOffset, cellData ->
                val coord = CellCoord(norm.start.col + colOffset, targetRow).toA1()
                if (cellData == null || (cellData.raw.isEmpty() && cellData.style.isDefault())) {
                    mutable.remove(coord)
                } else {
                    mutable[coord] = cellData
                }
            }
        }
        return mutable
    }

    private fun compareForSort(a: CellValue, b: CellValue): Int {
        if (a is CellValue.Empty && b is CellValue.Empty) return 0
        if (a is CellValue.Empty) return 1
        if (b is CellValue.Empty) return -1
        if (a is CellValue.NumberVal && b is CellValue.NumberVal) return a.value.compareTo(b.value)
        return FormulaEngine.asString(a).compareTo(FormulaEngine.asString(b), ignoreCase = true)
    }

    fun findAndReplace(
        cells: Map<String, CellData>,
        query: String,
        replacement: String,
        matchCase: Boolean
    ): Pair<Map<String, CellData>, Int> {
        if (query.isEmpty()) return cells to 0
        val mutable = cells.toMutableMap()
        var count = 0
        for ((coord, data) in cells) {
            if (data.raw.contains(query, ignoreCase = !matchCase)) {
                val updated = data.raw.replace(query, replacement, ignoreCase = !matchCase)
                mutable[coord] = data.copy(raw = updated)
                count++
            }
        }
        return mutable to count
    }

    fun removeDuplicatesInRange(
        cells: Map<String, CellData>,
        range: CellRange
    ): Pair<Map<String, CellData>, Int> {
        val norm = range.normalized()
        if (norm.end.row <= norm.start.row) return cells to 0
        val seen = HashSet<List<String>>()
        val keptRows = mutableListOf<List<CellData?>>()
        var removed = 0

        for (r in norm.start.row..norm.end.row) {
            val rowData = (norm.start.col..norm.end.col).map { c -> cells[CellCoord(c, r).toA1()] }
            val sig = rowData.map { it?.raw?.trim().orEmpty() }
            if (sig.all { it.isEmpty() } || seen.add(sig)) {
                keptRows.add(rowData)
            } else {
                removed++
            }
        }

        if (removed == 0) return cells to 0
        val mutable = cells.toMutableMap()
        for (r in norm.start.row..norm.end.row) {
            val idx = r - norm.start.row
            val rowData = keptRows.getOrNull(idx)
            for (c in norm.start.col..norm.end.col) {
                val coord = CellCoord(c, r).toA1()
                val item = rowData?.getOrNull(c - norm.start.col)
                if (item == null || (item.raw.isEmpty() && item.style.isDefault())) {
                    mutable.remove(coord)
                } else {
                    mutable[coord] = item
                }
            }
        }
        return mutable to removed
    }

    fun parseCsv(csvText: String): Map<String, CellData> {
        val result = LinkedHashMap<String, CellData>()
        var row = 0
        var col = 0
        val current = StringBuilder()
        var inQuotes = false
        var i = 0

        fun flushCell() {
            val text = current.toString()
            current.setLength(0)
            if (text.isNotEmpty() && row < 500 && col < 52) {
                val isHeader = row == 0
                val isNum = text.replace(",", "").replace("$", "").replace("%", "").toDoubleOrNull() != null
                result[CellCoord(col, row).toA1()] = CellData(
                    raw = text,
                    style = CellStyle(
                        bold = isHeader,
                        format = when {
                            text.startsWith("$") && isNum -> CellNumberFormat.CURRENCY
                            text.endsWith("%") && isNum -> CellNumberFormat.PERCENT
                            else -> CellNumberFormat.GENERAL
                        }
                    )
                )
            }
        }

        while (i < csvText.length) {
            val ch = csvText[i]
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < csvText.length && csvText[i + 1] == '"') {
                        current.append('"')
                        i += 2
                        continue
                    } else {
                        inQuotes = false
                    }
                } else {
                    current.append(ch)
                }
            } else {
                when (ch) {
                    '"' -> inQuotes = true
                    ',' -> {
                        flushCell()
                        col++
                    }
                    '\r' -> {
                        if (i + 1 < csvText.length && csvText[i + 1] == '\n') i++
                        flushCell()
                        row++
                        col = 0
                    }
                    '\n' -> {
                        flushCell()
                        row++
                        col = 0
                    }
                    else -> current.append(ch)
                }
            }
            i++
        }
        if (current.isNotEmpty() || col > 0) {
            flushCell()
        }
        return result
    }

    fun toCsv(
        cells: Map<String, CellData>,
        evaluatedCells: Map<String, EvaluatedCell>,
        rowCount: Int,
        colCount: Int
    ): String {
        val bounds = detectTableBounds(cells, rowCount, colCount)
        val sb = StringBuilder()
        for (r in 0..bounds.end.row) {
            for (c in 0..bounds.end.col) {
                if (c > 0) sb.append(',')
                val coord = CellCoord(c, r).toA1()
                val text = evaluatedCells[coord]?.displayText ?: cells[coord]?.raw.orEmpty()
                if (text.contains(',') || text.contains('"') || text.contains('\n')) {
                    sb.append('"').append(text.replace("\"", "\"\"")).append('"')
                } else {
                    sb.append(text)
                }
            }
            sb.append('\n')
        }
        return sb.toString()
    }
}
