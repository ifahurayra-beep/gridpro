package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class CellAlign {
    LEFT, CENTER, RIGHT;

    companion object {
        fun fromRaw(raw: String?): CellAlign =
            entries.firstOrNull { it.name == raw } ?: LEFT
    }
}

enum class CellNumberFormat {
    GENERAL, CURRENCY, PERCENT, NUMBER, INTEGER;

    companion object {
        fun fromRaw(raw: String?): CellNumberFormat =
            entries.firstOrNull { it.name == raw } ?: GENERAL
    }
}

enum class CellFillToken(val label: String) {
    NONE("None"),
    MINT("Mint"),
    AMBER("Amber"),
    CORAL("Coral"),
    SKY("Sky"),
    SLATE("Slate");

    companion object {
        fun fromRaw(raw: String?): CellFillToken =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NONE
    }
}

enum class ChartType(val label: String) {
    BAR("Bar"),
    LINE("Line"),
    AREA("Area"),
    PIE("Pie"),
    SCATTER("Scatter");

    companion object {
        fun fromRaw(raw: String?): ChartType =
            entries.firstOrNull { it.name == raw } ?: BAR
    }
}

enum class CellFontFamily(val label: String) {
    DEFAULT("Default"),
    OPEN_SANS("Open Sans"),
    LATO("Lato"),
    MERRIWEATHER("Merriweather"),
    PLAYFAIR("Playfair"),
    JETBRAINS_MONO("Mono"),
    NOTO_BENGALI("বাংলা (Noto)");

    companion object {
        fun fromRaw(raw: String?): CellFontFamily =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DEFAULT
    }
}

data class CellStyle(
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val wrapText: Boolean = false,
    val align: CellAlign = CellAlign.LEFT,
    val format: CellNumberFormat = CellNumberFormat.GENERAL,
    val bg: CellFillToken = CellFillToken.NONE,
    val fontFamily: CellFontFamily = CellFontFamily.DEFAULT,
    val fontSizeSp: Int = 12
) {
    fun isDefault(): Boolean =
        !bold && !italic && !underline && !wrapText &&
            align == CellAlign.LEFT && format == CellNumberFormat.GENERAL &&
            bg == CellFillToken.NONE && fontFamily == CellFontFamily.DEFAULT && fontSizeSp == 12
}

data class CellData(
    val raw: String = "",
    val style: CellStyle = CellStyle()
) {
    fun toFirestoreMap(): Map<String, Any> {
        val map = mutableMapOf<String, Any>("raw" to raw)
        if (style.bold) map["bold"] = true
        if (style.italic) map["italic"] = true
        if (style.underline) map["underline"] = true
        if (style.wrapText) map["wrapText"] = true
        if (style.align != CellAlign.LEFT) map["align"] = style.align.name
        if (style.format != CellNumberFormat.GENERAL) map["format"] = style.format.name
        if (style.bg != CellFillToken.NONE) map["bg"] = style.bg.name
        if (style.fontFamily != CellFontFamily.DEFAULT) map["fontFamily"] = style.fontFamily.name
        if (style.fontSizeSp != 12) map["fontSizeSp"] = style.fontSizeSp
        return map
    }

    companion object {
        fun fromFirestoreMap(map: Map<*, *>?): CellData {
            if (map == null) return CellData()
            val raw = map["raw"] as? String ?: ""
            val bold = map["bold"] as? Boolean ?: false
            val italic = map["italic"] as? Boolean ?: false
            val underline = map["underline"] as? Boolean ?: false
            val wrapText = map["wrapText"] as? Boolean ?: false
            val align = CellAlign.fromRaw(map["align"] as? String)
            val format = CellNumberFormat.fromRaw(map["format"] as? String)
            val bg = CellFillToken.fromRaw(map["bg"] as? String)
            val fontFamily = CellFontFamily.fromRaw(map["fontFamily"] as? String)
            val fontSizeSp = (map["fontSizeSp"] as? Number)?.toInt()?.coerceIn(8, 28) ?: 12
            return CellData(
                raw = raw,
                style = CellStyle(bold, italic, underline, wrapText, align, format, bg, fontFamily, fontSizeSp)
            )
        }
    }
}

data class ChartConfig(
    val id: String = "",
    val title: String = "Chart",
    val type: ChartType = ChartType.BAR,
    val labelRange: String = "A2:A6",
    val valueRange: String = "B2:C6",
    val showLegend: Boolean = true
) {
    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "id" to id,
        "title" to title,
        "type" to type.name,
        "labelRange" to labelRange,
        "valueRange" to valueRange,
        "showLegend" to showLegend
    )

    companion object {
        fun fromFirestoreMap(map: Map<*, *>?): ChartConfig? {
            if (map == null) return null
            val id = map["id"] as? String ?: return null
            return ChartConfig(
                id = id,
                title = map["title"] as? String ?: "Chart",
                type = ChartType.fromRaw(map["type"] as? String),
                labelRange = map["labelRange"] as? String ?: "A2:A6",
                valueRange = map["valueRange"] as? String ?: "B2:B6",
                showLegend = map["showLegend"] as? Boolean ?: true
            )
        }
    }
}

data class CellCoord(val col: Int, val row: Int) {
    fun toA1(): String = "${colToLetters(col)}${row + 1}"

    companion object {
        fun colToLetters(colIndex: Int): String {
            var idx = colIndex
            val sb = StringBuilder()
            while (idx >= 0) {
                sb.append(('A' + (idx % 26)))
                idx = (idx / 26) - 1
            }
            return sb.reverse().toString()
        }

        fun lettersToCol(letters: String): Int? {
            if (letters.isEmpty()) return null
            var result = 0
            for (ch in letters.uppercase()) {
                if (ch !in 'A'..'Z') return null
                result = result * 26 + (ch - 'A' + 1)
            }
            return result - 1
        }

        fun parseA1(ref: String): CellCoord? {
            val cleaned = ref.trim().replace("$", "")
            if (cleaned.isEmpty()) return null
            val splitIdx = cleaned.indexOfFirst { it.isDigit() }
            if (splitIdx <= 0) return null
            val colStr = cleaned.substring(0, splitIdx)
            val rowStr = cleaned.substring(splitIdx)
            val col = lettersToCol(colStr) ?: return null
            val rowNum = rowStr.toIntOrNull() ?: return null
            if (rowNum < 1) return null
            return CellCoord(col = col, row = rowNum - 1)
        }
    }
}

data class CellRange(val start: CellCoord, val end: CellCoord) {
    fun normalized(): CellRange {
        val minCol = minOf(start.col, end.col)
        val maxCol = maxOf(start.col, end.col)
        val minRow = minOf(start.row, end.row)
        val maxRow = maxOf(start.row, end.row)
        return CellRange(CellCoord(minCol, minRow), CellCoord(maxCol, maxRow))
    }

    fun contains(coord: CellCoord): Boolean {
        val n = normalized()
        return coord.col in n.start.col..n.end.col && coord.row in n.start.row..n.end.row
    }

    fun isSingleCell(): Boolean = start == end

    fun toA1Range(): String {
        val n = normalized()
        return if (n.start == n.end) n.start.toA1() else "${n.start.toA1()}:${n.end.toA1()}"
    }

    fun allCoords(): List<CellCoord> {
        val n = normalized()
        val list = ArrayList<CellCoord>((n.end.row - n.start.row + 1) * (n.end.col - n.start.col + 1))
        for (r in n.start.row..n.end.row) {
            for (c in n.start.col..n.end.col) {
                list.add(CellCoord(c, r))
            }
        }
        return list
    }

    companion object {
        fun parse(rangeText: String): CellRange? {
            val parts = rangeText.trim().split(":")
            return when (parts.size) {
                1 -> {
                    val c = CellCoord.parseA1(parts[0]) ?: return null
                    CellRange(c, c)
                }
                2 -> {
                    val s = CellCoord.parseA1(parts[0]) ?: return null
                    val e = CellCoord.parseA1(parts[1]) ?: return null
                    CellRange(s, e).normalized()
                }
                else -> null
            }
        }
    }
}

@Keep
@IgnoreExtraProperties
data class WorkbookRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val activeSheetId: String = "sheet_1",
    val sheetOrder: List<String> = listOf("sheet_1"),
    val description: String = "",
    val starred: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SheetRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "Sheet1",
    val rowCount: Long = 50L,
    val colCount: Long = 26L,
    val frozenRows: Long = 0L,
    val frozenCols: Long = 0L,
    val cells: Map<String, Map<String, Any>> = emptyMap(),
    val charts: List<Map<String, Any>> = emptyList(),
    val columnWidths: Map<String, Long> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun typedCells(): Map<String, CellData> =
        cells.mapValues { (_, v) -> CellData.fromFirestoreMap(v) }

    fun typedCharts(): List<ChartConfig> =
        charts.mapNotNull { ChartConfig.fromFirestoreMap(it) }

    fun typedColumnWidths(): Map<String, Int> =
        columnWidths.mapValues { (_, v) -> (v as? Number)?.toInt() ?: 112 }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
