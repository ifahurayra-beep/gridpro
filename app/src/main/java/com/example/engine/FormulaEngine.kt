package com.example.engine

import com.example.data.CellCoord
import com.example.data.CellData
import com.example.data.CellNumberFormat
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sqrt

sealed interface CellValue {
    data object Empty : CellValue
    data class NumberVal(val value: Double) : CellValue
    data class TextVal(val value: String) : CellValue
    data class BoolVal(val value: Boolean) : CellValue
    data class ErrorVal(val code: String) : CellValue
}

data class EvaluatedCell(
    val coord: String,
    val raw: String,
    val value: CellValue,
    val displayText: String,
    val isFormula: Boolean,
    val isError: Boolean
)

data class SheetInput(
    val id: String,
    val name: String,
    val cells: Map<String, CellData>
)

object FormulaEngine {

    private val numberFormat = DecimalFormat("#,##0.##")
    private val integerFormat = DecimalFormat("#,##0")
    private val currencyFormat = DecimalFormat("$#,##0.00")
    private val percentFormat = DecimalFormat("0.0%")

    fun evaluateWorkbook(
        sheets: List<SheetInput>
    ): Map<String, Map<String, EvaluatedCell>> {
        val sheetsById = sheets.associateBy { it.id }
        val sheetsByName = sheets.associateBy { it.name.lowercase(Locale.ROOT) }
        val cache = HashMap<Pair<String, String>, CellValue>(256)
        val visiting = HashSet<Pair<String, String>>()

        fun evalCell(sheetId: String, coordKey: String): CellValue {
            val key = sheetId to coordKey.uppercase(Locale.ROOT)
            cache[key]?.let { return it }
            if (key in visiting) {
                return CellValue.ErrorVal("#CIRC!")
            }
            val sheet = sheetsById[sheetId] ?: return CellValue.ErrorVal("#REF!")
            val cellData = sheet.cells[key.second] ?: return CellValue.Empty
            val raw = cellData.raw.trim()
            if (raw.isEmpty()) return CellValue.Empty

            if (!raw.startsWith("=")) {
                val parsed = parseLiteral(raw)
                cache[key] = parsed
                return parsed
            }

            visiting.add(key)
            val result = try {
                val expr = raw.substring(1).trim()
                if (expr.isEmpty()) {
                    CellValue.ErrorVal("#ERROR!")
                } else {
                    val parser = Parser(
                        input = expr,
                        currentSheetId = sheetId,
                        sheetsByName = sheetsByName,
                        evalCell = ::evalCell
                    )
                    parser.parseExpression()
                }
            } catch (_: FormulaParseException) {
                CellValue.ErrorVal("#ERROR!")
            } finally {
                visiting.remove(key)
            }
            cache[key] = result
            return result
        }

        val output = LinkedHashMap<String, Map<String, EvaluatedCell>>(sheets.size)
        for (sheet in sheets) {
            val sheetResult = LinkedHashMap<String, EvaluatedCell>(sheet.cells.size)
            for ((coord, cellData) in sheet.cells) {
                val normalizedCoord = coord.uppercase(Locale.ROOT)
                val value = evalCell(sheet.id, normalizedCoord)
                val display = formatValue(value, cellData.style.format)
                sheetResult[normalizedCoord] = EvaluatedCell(
                    coord = normalizedCoord,
                    raw = cellData.raw,
                    value = value,
                    displayText = display,
                    isFormula = cellData.raw.trimStart().startsWith("="),
                    isError = value is CellValue.ErrorVal
                )
            }
            output[sheet.id] = sheetResult
        }
        return output
    }

    fun formatValue(value: CellValue, format: CellNumberFormat): String = when (value) {
        CellValue.Empty -> ""
        is CellValue.ErrorVal -> value.code
        is CellValue.BoolVal -> if (value.value) "TRUE" else "FALSE"
        is CellValue.TextVal -> value.value
        is CellValue.NumberVal -> {
            val d = value.value
            if (d.isNaN() || d.isInfinite()) {
                "#NUM!"
            } else {
                when (format) {
                    CellNumberFormat.CURRENCY -> currencyFormat.format(d)
                    CellNumberFormat.PERCENT -> percentFormat.format(d)
                    CellNumberFormat.INTEGER -> integerFormat.format(d)
                    CellNumberFormat.NUMBER -> numberFormat.format(d)
                    CellNumberFormat.GENERAL -> {
                        if (abs(d) >= 1_000_000_000 || (d != 0.0 && abs(d) < 0.0001)) {
                            String.format(Locale.US, "%.3E", d)
                        } else if (d == floor(d) && abs(d) < 1e12) {
                            d.toLong().toString()
                        } else {
                            DecimalFormat("0.######").format(d)
                        }
                    }
                }
            }
        }
    }

    fun parseLiteral(raw: String): CellValue {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return CellValue.Empty
        if (trimmed.equals("TRUE", ignoreCase = true)) return CellValue.BoolVal(true)
        if (trimmed.equals("FALSE", ignoreCase = true)) return CellValue.BoolVal(false)

        // Handle currency or percentage shorthand like "$1,250.50" or "12.5%"
        if (trimmed.endsWith("%")) {
            val num = trimmed.dropLast(1).replace(",", "").toDoubleOrNull()
            if (num != null) return CellValue.NumberVal(num / 100.0)
        }
        val cleanNum = if (trimmed.startsWith("$")) {
            trimmed.drop(1).replace(",", "")
        } else {
            trimmed.replace(",", "")
        }
        val numeric = cleanNum.toDoubleOrNull()
        if (numeric != null && !trimmed.startsWith("0") || trimmed == "0" || trimmed.startsWith("0.") || trimmed.startsWith("-0.")) {
            if (numeric != null) return CellValue.NumberVal(numeric)
        }
        val plainDouble = trimmed.toDoubleOrNull()
        if (plainDouble != null) return CellValue.NumberVal(plainDouble)
        return CellValue.TextVal(raw)
    }

    fun asDouble(value: CellValue): Double? = when (value) {
        is CellValue.NumberVal -> value.value
        is CellValue.BoolVal -> if (value.value) 1.0 else 0.0
        CellValue.Empty -> 0.0
        is CellValue.TextVal -> value.value.trim().replace(",", "").toDoubleOrNull()
        is CellValue.ErrorVal -> null
    }

    fun asString(value: CellValue): String = when (value) {
        CellValue.Empty -> ""
        is CellValue.NumberVal -> formatValue(value, CellNumberFormat.GENERAL)
        is CellValue.TextVal -> value.value
        is CellValue.BoolVal -> if (value.value) "TRUE" else "FALSE"
        is CellValue.ErrorVal -> value.code
    }

    private class FormulaParseException : RuntimeException()

    private class Parser(
        private val input: String,
        private val currentSheetId: String,
        private val sheetsByName: Map<String, SheetInput>,
        private val evalCell: (String, String) -> CellValue
    ) {
        private var pos = 0

        private fun peek(): Char? = if (pos < input.length) input[pos] else null

        private fun skipWhitespace() {
            while (pos < input.length && input[pos].isWhitespace()) pos++
        }

        fun parseExpression(): CellValue {
            val res = parseComparison()
            skipWhitespace()
            if (pos < input.length) throw FormulaParseException()
            return res
        }

        private fun parseComparison(): CellValue {
            var left = parseConcat()
            while (true) {
                skipWhitespace()
                val op = when {
                    input.startsWith("<=", pos) -> "<="
                    input.startsWith(">=", pos) -> ">="
                    input.startsWith("<>", pos) -> "<>"
                    input.startsWith("!=", pos) -> "!="
                    peek() == '=' -> "="
                    peek() == '<' -> "<"
                    peek() == '>' -> ">"
                    else -> null
                } ?: break
                pos += op.length
                val right = parseConcat()
                left = compareValues(left, right, op)
            }
            return left
        }

        private fun parseConcat(): CellValue {
            var left = parseAddSub()
            while (true) {
                skipWhitespace()
                if (peek() != '&') break
                pos++
                val right = parseAddSub()
                if (left is CellValue.ErrorVal) return left
                if (right is CellValue.ErrorVal) return right
                left = CellValue.TextVal(asString(left) + asString(right))
            }
            return left
        }

        private fun parseAddSub(): CellValue {
            var left = parseMulDiv()
            while (true) {
                skipWhitespace()
                val ch = peek()
                if (ch != '+' && ch != '-') break
                pos++
                val right = parseMulDiv()
                left = applyBinaryNumeric(left, right) { a, b -> if (ch == '+') a + b else a - b }
            }
            return left
        }

        private fun parseMulDiv(): CellValue {
            var left = parsePower()
            while (true) {
                skipWhitespace()
                val ch = peek()
                if (ch != '*' && ch != '/') break
                pos++
                val right = parsePower()
                left = if (ch == '*') {
                    applyBinaryNumeric(left, right) { a, b -> a * b }
                } else {
                    if (left is CellValue.ErrorVal) return left
                    if (right is CellValue.ErrorVal) return right
                    val a = asDouble(left) ?: return CellValue.ErrorVal("#VALUE!")
                    val b = asDouble(right) ?: return CellValue.ErrorVal("#VALUE!")
                    if (b == 0.0) return CellValue.ErrorVal("#DIV/0!")
                    CellValue.NumberVal(a / b)
                }
            }
            return left
        }

        private fun parsePower(): CellValue {
            var left = parseUnary()
            skipWhitespace()
            if (peek() == '^') {
                pos++
                val right = parsePower()
                left = applyBinaryNumeric(left, right) { a, b -> a.pow(b) }
            }
            return left
        }

        private fun parseUnary(): CellValue {
            skipWhitespace()
            val ch = peek()
            if (ch == '+' || ch == '-') {
                pos++
                val inner = parseUnary()
                if (inner is CellValue.ErrorVal) return inner
                val num = asDouble(inner) ?: return CellValue.ErrorVal("#VALUE!")
                return CellValue.NumberVal(if (ch == '-') -num else num)
            }
            var value = parsePrimary()
            skipWhitespace()
            if (peek() == '%') {
                pos++
                if (value is CellValue.ErrorVal) return value
                val num = asDouble(value) ?: return CellValue.ErrorVal("#VALUE!")
                value = CellValue.NumberVal(num / 100.0)
            }
            return value
        }

        private fun parsePrimary(): CellValue {
            skipWhitespace()
            val ch = peek() ?: throw FormulaParseException()

            // Parenthesized expression
            if (ch == '(') {
                pos++
                val inner = parseComparison()
                skipWhitespace()
                if (peek() != ')') throw FormulaParseException()
                pos++
                return inner
            }

            // String literal
            if (ch == '"') {
                pos++
                val sb = StringBuilder()
                while (pos < input.length) {
                    val c = input[pos++]
                    if (c == '"') {
                        if (pos < input.length && input[pos] == '"') {
                            sb.append('"')
                            pos++
                        } else {
                            return CellValue.TextVal(sb.toString())
                        }
                    } else {
                        sb.append(c)
                    }
                }
                throw FormulaParseException()
            }

            // Number literal
            if (ch.isDigit() || ch == '.') {
                val start = pos
                while (pos < input.length && (input[pos].isDigit() || input[pos] == '.')) pos++
                if (pos < input.length && (input[pos] == 'e' || input[pos] == 'E')) {
                    pos++
                    if (pos < input.length && (input[pos] == '+' || input[pos] == '-')) pos++
                    while (pos < input.length && input[pos].isDigit()) pos++
                }
                val num = input.substring(start, pos).toDoubleOrNull() ?: throw FormulaParseException()
                return CellValue.NumberVal(num)
            }

            // Quoted sheet reference: 'Sheet Name'!A1
            if (ch == '\'') {
                val endQuote = input.indexOf('\'', pos + 1)
                if (endQuote <= pos) throw FormulaParseException()
                val sheetName = input.substring(pos + 1, endQuote)
                pos = endQuote + 1
                if (peek() != '!') throw FormulaParseException()
                pos++
                val targetSheetId = sheetsByName[sheetName.lowercase(Locale.ROOT)]?.id
                    ?: return CellValue.ErrorVal("#REF!")
                val refToken = readRefToken()
                val coord = CellCoord.parseA1(refToken) ?: return CellValue.ErrorVal("#REF!")
                return evalCell(targetSheetId, coord.toA1())
            }

            // Identifier: Function call, Sheet!Cell, Cell ref, TRUE/FALSE
            if (ch.isLetter() || ch == '$') {
                val tokenStart = pos
                while (pos < input.length && (input[pos].isLetterOrDigit() || input[pos] == '_' || input[pos] == '$')) {
                    pos++
                }
                val ident = input.substring(tokenStart, pos)
                skipWhitespace()

                // Cross-sheet reference: Sheet2!A1
                if (peek() == '!') {
                    pos++
                    val targetSheetId = sheetsByName[ident.lowercase(Locale.ROOT)]?.id
                        ?: return CellValue.ErrorVal("#REF!")
                    val refToken = readRefToken()
                    val coord = CellCoord.parseA1(refToken) ?: return CellValue.ErrorVal("#REF!")
                    return evalCell(targetSheetId, coord.toA1())
                }

                // Function call: FUNC(...)
                if (peek() == '(') {
                    pos++
                    return evaluateFunction(ident.uppercase(Locale.ROOT))
                }

                // Boolean literal
                if (ident.equals("TRUE", ignoreCase = true)) return CellValue.BoolVal(true)
                if (ident.equals("FALSE", ignoreCase = true)) return CellValue.BoolVal(false)

                // Single cell reference
                val coord = CellCoord.parseA1(ident)
                if (coord != null) {
                    return evalCell(currentSheetId, coord.toA1())
                }
                return CellValue.ErrorVal("#NAME?")
            }

            throw FormulaParseException()
        }

        private fun readRefToken(): String {
            val start = pos
            while (pos < input.length && (input[pos].isLetterOrDigit() || input[pos] == '$')) pos++
            return input.substring(start, pos)
        }

        private sealed interface FnArg {
            data class Single(val value: CellValue) : FnArg
            data class Range(val sheetId: String, val rows: List<List<CellValue>>) : FnArg
        }

        private fun parseFunctionArgs(): List<FnArg> {
            skipWhitespace()
            val args = mutableListOf<FnArg>()
            if (peek() == ')') {
                pos++
                return args
            }
            while (true) {
                skipWhitespace()
                val savedPos = pos
                val rangeArg = tryParseRangeArg()
                if (rangeArg != null) {
                    args.add(rangeArg)
                } else {
                    pos = savedPos
                    args.add(FnArg.Single(parseComparison()))
                }
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    ')' -> {
                        pos++
                        break
                    }
                    else -> throw FormulaParseException()
                }
            }
            return args
        }

        private fun tryParseRangeArg(): FnArg.Range? {
            var targetSheetId = currentSheetId
            if (peek() == '\'') {
                val endQuote = input.indexOf('\'', pos + 1)
                if (endQuote <= pos) return null
                val sheetName = input.substring(pos + 1, endQuote)
                pos = endQuote + 1
                if (peek() != '!') return null
                pos++
                targetSheetId = sheetsByName[sheetName.lowercase(Locale.ROOT)]?.id ?: return null
            } else {
                val mark = pos
                while (pos < input.length && (input[pos].isLetterOrDigit() || input[pos] == '_')) pos++
                if (peek() == '!') {
                    val sheetName = input.substring(mark, pos)
                    pos++
                    targetSheetId = sheetsByName[sheetName.lowercase(Locale.ROOT)]?.id ?: return null
                } else {
                    pos = mark
                }
            }

            val startRef = readRefToken()
            val startCoord = CellCoord.parseA1(startRef) ?: return null
            skipWhitespace()
            if (peek() != ':') return null
            pos++
            skipWhitespace()
            val endRef = readRefToken()
            val endCoord = CellCoord.parseA1(endRef) ?: return null
            skipWhitespace()
            val nextChar = peek()
            if (nextChar != ',' && nextChar != ')') return null

            val minCol = minOf(startCoord.col, endCoord.col)
            val maxCol = maxOf(startCoord.col, endCoord.col)
            val minRow = minOf(startCoord.row, endCoord.row)
            val maxRow = maxOf(startCoord.row, endCoord.row)

            val matrix = ArrayList<List<CellValue>>(maxRow - minRow + 1)
            for (r in minRow..maxRow) {
                val rowList = ArrayList<CellValue>(maxCol - minCol + 1)
                for (c in minCol..maxCol) {
                    rowList.add(evalCell(targetSheetId, CellCoord(c, r).toA1()))
                }
                matrix.add(rowList)
            }
            return FnArg.Range(targetSheetId, matrix)
        }

        private fun flattenValues(args: List<FnArg>): List<CellValue> {
            val out = ArrayList<CellValue>()
            for (arg in args) {
                when (arg) {
                    is FnArg.Single -> out.add(arg.value)
                    is FnArg.Range -> arg.rows.forEach { out.addAll(it) }
                }
            }
            return out
        }

        private fun extractNumbers(args: List<FnArg>, treatSingleLiteralTextAsNum: Boolean = true): List<Double> {
            val nums = ArrayList<Double>()
            for (arg in args) {
                when (arg) {
                    is FnArg.Single -> {
                        when (val v = arg.value) {
                            is CellValue.NumberVal -> nums.add(v.value)
                            is CellValue.BoolVal -> nums.add(if (v.value) 1.0 else 0.0)
                            is CellValue.TextVal -> if (treatSingleLiteralTextAsNum) {
                                v.value.toDoubleOrNull()?.let { nums.add(it) }
                            }
                            else -> Unit
                        }
                    }
                    is FnArg.Range -> {
                        for (row in arg.rows) {
                            for (v in row) {
                                if (v is CellValue.NumberVal) nums.add(v.value)
                            }
                        }
                    }
                }
            }
            return nums
        }

        private fun evaluateFunction(name: String): CellValue {
            val args = parseFunctionArgs()
            // Propagate errors except for IFERROR
            if (name != "IFERROR") {
                for (arg in args) {
                    if (arg is FnArg.Single && arg.value is CellValue.ErrorVal) {
                        return arg.value
                    }
                }
            }

            return when (name) {
                "SUM" -> {
                    val nums = extractNumbers(args)
                    CellValue.NumberVal(nums.sum())
                }
                "AVERAGE", "AVG" -> {
                    val nums = extractNumbers(args)
                    if (nums.isEmpty()) CellValue.ErrorVal("#DIV/0!")
                    else CellValue.NumberVal(nums.sum() / nums.size)
                }
                "MIN" -> {
                    val nums = extractNumbers(args)
                    CellValue.NumberVal(nums.minOrNull() ?: 0.0)
                }
                "MAX" -> {
                    val nums = extractNumbers(args)
                    CellValue.NumberVal(nums.maxOrNull() ?: 0.0)
                }
                "MEDIAN" -> {
                    val nums = extractNumbers(args).sorted()
                    if (nums.isEmpty()) CellValue.ErrorVal("#NUM!")
                    else {
                        val mid = nums.size / 2
                        val med = if (nums.size % 2 == 0) (nums[mid - 1] + nums[mid]) / 2.0 else nums[mid]
                        CellValue.NumberVal(med)
                    }
                }
                "STDEV", "STDEV.S" -> {
                    val nums = extractNumbers(args)
                    if (nums.size < 2) CellValue.ErrorVal("#DIV/0!")
                    else {
                        val mean = nums.average()
                        val sumSq = nums.sumOf { (it - mean).pow(2) }
                        CellValue.NumberVal(sqrt(sumSq / (nums.size - 1)))
                    }
                }
                "STDEVP", "STDEV.P" -> {
                    val nums = extractNumbers(args)
                    if (nums.isEmpty()) CellValue.ErrorVal("#DIV/0!")
                    else {
                        val mean = nums.average()
                        val sumSq = nums.sumOf { (it - mean).pow(2) }
                        CellValue.NumberVal(sqrt(sumSq / nums.size))
                    }
                }
                "VAR", "VAR.S" -> {
                    val nums = extractNumbers(args)
                    if (nums.size < 2) CellValue.ErrorVal("#DIV/0!")
                    else {
                        val mean = nums.average()
                        CellValue.NumberVal(nums.sumOf { (it - mean).pow(2) } / (nums.size - 1))
                    }
                }
                "COUNT" -> {
                    val nums = extractNumbers(args)
                    CellValue.NumberVal(nums.size.toDouble())
                }
                "COUNTA" -> {
                    val count = flattenValues(args).count { it !is CellValue.Empty }
                    CellValue.NumberVal(count.toDouble())
                }
                "SUMPRODUCT" -> {
                    val matrices = args.filterIsInstance<FnArg.Range>().map { it.rows }
                    if (matrices.isEmpty()) return CellValue.ErrorVal("#VALUE!")
                    val rCount = matrices[0].size
                    val cCount = matrices[0].firstOrNull()?.size ?: 0
                    if (matrices.any { it.size != rCount || (it.firstOrNull()?.size ?: 0) != cCount }) {
                        return CellValue.ErrorVal("#VALUE!")
                    }
                    var total = 0.0
                    for (r in 0 until rCount) {
                        for (c in 0 until cCount) {
                            var prod = 1.0
                            for (m in matrices) {
                                val v = m[r][c]
                                prod *= (v as? CellValue.NumberVal)?.value ?: 0.0
                            }
                            total += prod
                        }
                    }
                    CellValue.NumberVal(total)
                }
                "ROUND" -> singleOrTwoNumFn(args) { v, d ->
                    val factor = 10.0.pow(d.toInt())
                    round(v * factor) / factor
                }
                "ROUNDUP" -> singleOrTwoNumFn(args) { v, d ->
                    val factor = 10.0.pow(d.toInt())
                    if (v >= 0) ceil(v * factor) / factor else floor(v * factor) / factor
                }
                "ROUNDDOWN" -> singleOrTwoNumFn(args) { v, d ->
                    val factor = 10.0.pow(d.toInt())
                    if (v >= 0) floor(v * factor) / factor else ceil(v * factor) / factor
                }
                "ABS" -> singleNumFn(args) { abs(it) }
                "SQRT" -> singleNumFn(args) { if (it < 0) Double.NaN else sqrt(it) }
                "INT" -> singleNumFn(args) { floor(it) }
                "POWER" -> {
                    if (args.size != 2) CellValue.ErrorVal("#VALUE!")
                    else {
                        val base = (args[0] as? FnArg.Single)?.value?.let(::asDouble)
                        val exp = (args[1] as? FnArg.Single)?.value?.let(::asDouble)
                        if (base == null || exp == null) CellValue.ErrorVal("#VALUE!")
                        else CellValue.NumberVal(base.pow(exp))
                    }
                }
                "MOD" -> {
                    if (args.size != 2) CellValue.ErrorVal("#VALUE!")
                    else {
                        val a = (args[0] as? FnArg.Single)?.value?.let(::asDouble)
                        val b = (args[1] as? FnArg.Single)?.value?.let(::asDouble)
                        if (a == null || b == null) CellValue.ErrorVal("#VALUE!")
                        else if (b == 0.0) CellValue.ErrorVal("#DIV/0!")
                        else CellValue.NumberVal(a % b)
                    }
                }
                "IF" -> {
                    if (args.size < 2 || args.size > 3) return CellValue.ErrorVal("#VALUE!")
                    val condVal = (args[0] as? FnArg.Single)?.value ?: return CellValue.ErrorVal("#VALUE!")
                    val cond = when (condVal) {
                        is CellValue.BoolVal -> condVal.value
                        is CellValue.NumberVal -> condVal.value != 0.0
                        is CellValue.TextVal -> condVal.value.equals("TRUE", ignoreCase = true)
                        CellValue.Empty -> false
                        is CellValue.ErrorVal -> return condVal
                    }
                    if (cond) {
                        (args[1] as? FnArg.Single)?.value ?: CellValue.Empty
                    } else {
                        if (args.size == 3) (args[2] as? FnArg.Single)?.value ?: CellValue.Empty
                        else CellValue.BoolVal(false)
                    }
                }
                "IFERROR" -> {
                    if (args.size != 2) return CellValue.ErrorVal("#VALUE!")
                    val first = (args[0] as? FnArg.Single)?.value ?: return CellValue.ErrorVal("#VALUE!")
                    if (first is CellValue.ErrorVal) {
                        (args[1] as? FnArg.Single)?.value ?: CellValue.Empty
                    } else first
                }
                "AND" -> {
                    val vals = flattenValues(args)
                    val bools = vals.mapNotNull {
                        when (it) {
                            is CellValue.BoolVal -> it.value
                            is CellValue.NumberVal -> it.value != 0.0
                            else -> null
                        }
                    }
                    if (bools.isEmpty()) CellValue.ErrorVal("#VALUE!") else CellValue.BoolVal(bools.all { it })
                }
                "OR" -> {
                    val vals = flattenValues(args)
                    val bools = vals.mapNotNull {
                        when (it) {
                            is CellValue.BoolVal -> it.value
                            is CellValue.NumberVal -> it.value != 0.0
                            else -> null
                        }
                    }
                    if (bools.isEmpty()) CellValue.ErrorVal("#VALUE!") else CellValue.BoolVal(bools.any { it })
                }
                "NOT" -> {
                    val v = (args.firstOrNull() as? FnArg.Single)?.value ?: return CellValue.ErrorVal("#VALUE!")
                    val b = when (v) {
                        is CellValue.BoolVal -> v.value
                        is CellValue.NumberVal -> v.value != 0.0
                        else -> return CellValue.ErrorVal("#VALUE!")
                    }
                    CellValue.BoolVal(!b)
                }
                "COUNTIF" -> {
                    if (args.size != 2) return CellValue.ErrorVal("#VALUE!")
                    val range = args[0] as? FnArg.Range ?: return CellValue.ErrorVal("#VALUE!")
                    val criteria = (args[1] as? FnArg.Single)?.value ?: return CellValue.ErrorVal("#VALUE!")
                    val count = range.rows.flatten().count { matchesCriteria(it, criteria) }
                    CellValue.NumberVal(count.toDouble())
                }
                "SUMIF" -> evalConditionalAggregate(args, isAverage = false)
                "AVERAGEIF" -> evalConditionalAggregate(args, isAverage = true)
                "VLOOKUP" -> evalVLookup(args)
                "HLOOKUP" -> evalHLookup(args)
                "INDEX" -> evalIndex(args)
                "MATCH" -> evalMatch(args)
                "CONCAT", "CONCATENATE" -> {
                    val sb = StringBuilder()
                    for (v in flattenValues(args)) {
                        sb.append(asString(v))
                    }
                    CellValue.TextVal(sb.toString())
                }
                "LEN" -> {
                    val v = (args.firstOrNull() as? FnArg.Single)?.value ?: CellValue.Empty
                    CellValue.NumberVal(asString(v).length.toDouble())
                }
                "UPPER" -> {
                    val v = (args.firstOrNull() as? FnArg.Single)?.value ?: CellValue.Empty
                    CellValue.TextVal(asString(v).uppercase(Locale.ROOT))
                }
                "LOWER" -> {
                    val v = (args.firstOrNull() as? FnArg.Single)?.value ?: CellValue.Empty
                    CellValue.TextVal(asString(v).lowercase(Locale.ROOT))
                }
                "TRIM" -> {
                    val v = (args.firstOrNull() as? FnArg.Single)?.value ?: CellValue.Empty
                    CellValue.TextVal(asString(v).trim().replace(Regex("\\s+"), " "))
                }
                "LEFT" -> {
                    val v = (args.firstOrNull() as? FnArg.Single)?.value ?: CellValue.Empty
                    val n = (args.getOrNull(1) as? FnArg.Single)?.value?.let(::asDouble)?.toInt() ?: 1
                    val s = asString(v)
                    CellValue.TextVal(s.take(n.coerceAtLeast(0)))
                }
                "RIGHT" -> {
                    val v = (args.firstOrNull() as? FnArg.Single)?.value ?: CellValue.Empty
                    val n = (args.getOrNull(1) as? FnArg.Single)?.value?.let(::asDouble)?.toInt() ?: 1
                    val s = asString(v)
                    CellValue.TextVal(s.takeLast(n.coerceAtLeast(0)))
                }
                "MID" -> {
                    val s = asString((args.getOrNull(0) as? FnArg.Single)?.value ?: CellValue.Empty)
                    val start = ((args.getOrNull(1) as? FnArg.Single)?.value?.let(::asDouble)?.toInt() ?: 1) - 1
                    val len = (args.getOrNull(2) as? FnArg.Single)?.value?.let(::asDouble)?.toInt() ?: 0
                    if (start < 0 || len < 0) CellValue.ErrorVal("#VALUE!")
                    else if (start >= s.length) CellValue.TextVal("")
                    else CellValue.TextVal(s.substring(start, (start + len).coerceAtMost(s.length)))
                }
                "TODAY" -> {
                    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                    CellValue.TextVal(fmt.format(Date()))
                }
                "NOW" -> {
                    val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
                    CellValue.TextVal(fmt.format(Date()))
                }
                else -> CellValue.ErrorVal("#NAME?")
            }
        }

        private fun singleNumFn(args: List<FnArg>, fn: (Double) -> Double): CellValue {
            if (args.size != 1) return CellValue.ErrorVal("#VALUE!")
            val v = (args[0] as? FnArg.Single)?.value?.let(::asDouble) ?: return CellValue.ErrorVal("#VALUE!")
            val res = fn(v)
            return if (res.isNaN() || res.isInfinite()) CellValue.ErrorVal("#NUM!") else CellValue.NumberVal(res)
        }

        private fun singleOrTwoNumFn(args: List<FnArg>, fn: (Double, Double) -> Double): CellValue {
            if (args.isEmpty() || args.size > 2) return CellValue.ErrorVal("#VALUE!")
            val v = (args[0] as? FnArg.Single)?.value?.let(::asDouble) ?: return CellValue.ErrorVal("#VALUE!")
            val d = if (args.size == 2) {
                (args[1] as? FnArg.Single)?.value?.let(::asDouble) ?: return CellValue.ErrorVal("#VALUE!")
            } else 0.0
            return CellValue.NumberVal(fn(v, d))
        }

        private fun evalConditionalAggregate(args: List<FnArg>, isAverage: Boolean): CellValue {
            if (args.size < 2 || args.size > 3) return CellValue.ErrorVal("#VALUE!")
            val condRange = args[0] as? FnArg.Range ?: return CellValue.ErrorVal("#VALUE!")
            val criteria = (args[1] as? FnArg.Single)?.value ?: return CellValue.ErrorVal("#VALUE!")
            val sumRange = if (args.size == 3) (args[2] as? FnArg.Range ?: return CellValue.ErrorVal("#VALUE!")) else condRange

            val condCells = condRange.rows.flatten()
            val sumCells = sumRange.rows.flatten()
            val matched = ArrayList<Double>()
            for (i in condCells.indices) {
                if (i < sumCells.size && matchesCriteria(condCells[i], criteria)) {
                    (sumCells[i] as? CellValue.NumberVal)?.value?.let { matched.add(it) }
                }
            }
            return if (isAverage) {
                if (matched.isEmpty()) CellValue.ErrorVal("#DIV/0!") else CellValue.NumberVal(matched.average())
            } else {
                CellValue.NumberVal(matched.sum())
            }
        }

        private fun evalVLookup(args: List<FnArg>): CellValue {
            if (args.size < 3 || args.size > 4) return CellValue.ErrorVal("#VALUE!")
            val key = (args[0] as? FnArg.Single)?.value ?: return CellValue.ErrorVal("#VALUE!")
            val table = args[1] as? FnArg.Range ?: return CellValue.ErrorVal("#VALUE!")
            val colIndex = (args[2] as? FnArg.Single)?.value?.let(::asDouble)?.toInt() ?: return CellValue.ErrorVal("#VALUE!")
            if (colIndex < 1 || colIndex > (table.rows.firstOrNull()?.size ?: 0)) return CellValue.ErrorVal("#REF!")
            for (row in table.rows) {
                if (row.isNotEmpty() && valuesEqual(row[0], key)) {
                    return row[colIndex - 1]
                }
            }
            return CellValue.ErrorVal("#N/A")
        }

        private fun evalHLookup(args: List<FnArg>): CellValue {
            if (args.size < 3 || args.size > 4) return CellValue.ErrorVal("#VALUE!")
            val key = (args[0] as? FnArg.Single)?.value ?: return CellValue.ErrorVal("#VALUE!")
            val table = args[1] as? FnArg.Range ?: return CellValue.ErrorVal("#VALUE!")
            val rowIndex = (args[2] as? FnArg.Single)?.value?.let(::asDouble)?.toInt() ?: return CellValue.ErrorVal("#VALUE!")
            if (rowIndex < 1 || rowIndex > table.rows.size) return CellValue.ErrorVal("#REF!")
            val firstRow = table.rows.firstOrNull() ?: return CellValue.ErrorVal("#N/A")
            val matchCol = firstRow.indexOfFirst { valuesEqual(it, key) }
            return if (matchCol >= 0) table.rows[rowIndex - 1][matchCol] else CellValue.ErrorVal("#N/A")
        }

        private fun evalIndex(args: List<FnArg>): CellValue {
            if (args.size < 2 || args.size > 3) return CellValue.ErrorVal("#VALUE!")
            val table = args[0] as? FnArg.Range ?: return CellValue.ErrorVal("#VALUE!")
            val r = (args[1] as? FnArg.Single)?.value?.let(::asDouble)?.toInt() ?: return CellValue.ErrorVal("#VALUE!")
            val c = if (args.size == 3) {
                (args[2] as? FnArg.Single)?.value?.let(::asDouble)?.toInt() ?: return CellValue.ErrorVal("#VALUE!")
            } else 1
            if (r < 1 || r > table.rows.size || c < 1 || c > (table.rows[0].size)) return CellValue.ErrorVal("#REF!")
            return table.rows[r - 1][c - 1]
        }

        private fun evalMatch(args: List<FnArg>): CellValue {
            if (args.size < 2 || args.size > 3) return CellValue.ErrorVal("#VALUE!")
            val key = (args[0] as? FnArg.Single)?.value ?: return CellValue.ErrorVal("#VALUE!")
            val range = args[1] as? FnArg.Range ?: return CellValue.ErrorVal("#VALUE!")
            val flat = range.rows.flatten()
            val idx = flat.indexOfFirst { valuesEqual(it, key) }
            return if (idx >= 0) CellValue.NumberVal((idx + 1).toDouble()) else CellValue.ErrorVal("#N/A")
        }

        private fun matchesCriteria(candidate: CellValue, criteria: CellValue): Boolean {
            if (criteria is CellValue.TextVal) {
                val cText = criteria.value.trim()
                val ops = listOf(">=", "<=", "<>", "!=", ">", "<", "=")
                for (op in ops) {
                    if (cText.startsWith(op)) {
                        val rhsStr = cText.substring(op.length).trim()
                        val rhsVal = parseLiteral(rhsStr)
                        val res = compareValues(candidate, rhsVal, op)
                        return (res as? CellValue.BoolVal)?.value == true
                    }
                }
            }
            return valuesEqual(candidate, criteria)
        }

        private fun valuesEqual(a: CellValue, b: CellValue): Boolean {
            if (a is CellValue.NumberVal && b is CellValue.NumberVal) return abs(a.value - b.value) < 1e-9
            if (a is CellValue.BoolVal && b is CellValue.BoolVal) return a.value == b.value
            return asString(a).equals(asString(b), ignoreCase = true)
        }

        private fun applyBinaryNumeric(left: CellValue, right: CellValue, fn: (Double, Double) -> Double): CellValue {
            if (left is CellValue.ErrorVal) return left
            if (right is CellValue.ErrorVal) return right
            val a = asDouble(left) ?: return CellValue.ErrorVal("#VALUE!")
            val b = asDouble(right) ?: return CellValue.ErrorVal("#VALUE!")
            return CellValue.NumberVal(fn(a, b))
        }

        private fun compareValues(left: CellValue, right: CellValue, op: String): CellValue {
            if (left is CellValue.ErrorVal) return left
            if (right is CellValue.ErrorVal) return right
            val numL = (left as? CellValue.NumberVal)?.value
            val numR = (right as? CellValue.NumberVal)?.value
            val cmp = if (numL != null && numR != null) {
                numL.compareTo(numR)
            } else {
                asString(left).compareTo(asString(right), ignoreCase = true)
            }
            val result = when (op) {
                "=" -> cmp == 0
                "<>", "!=" -> cmp != 0
                "<" -> cmp < 0
                "<=" -> cmp <= 0
                ">" -> cmp > 0
                ">=" -> cmp >= 0
                else -> false
            }
            return CellValue.BoolVal(result)
        }
    }
}
