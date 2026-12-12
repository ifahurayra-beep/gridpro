package com.example

import com.example.data.CellCoord
import com.example.data.CellData
import com.example.data.CellNumberFormat
import com.example.data.CellRange
import com.example.data.CellStyle
import com.example.engine.CellValue
import com.example.engine.DataAnalysisEngine
import com.example.engine.FormulaEngine
import com.example.engine.PivotAggregator
import com.example.engine.SheetInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun formulaEngine_evaluatesAggregatesAndCrossSheetRefs() {
        val sheet1 = SheetInput(
            id = "s1",
            name = "Revenue",
            cells = mapOf(
                "A1" to CellData("Item"),
                "B1" to CellData("Amount"),
                "A2" to CellData("Cloud"),
                "B2" to CellData("100"),
                "A3" to CellData("API"),
                "B3" to CellData("250"),
                "A4" to CellData("Services"),
                "B4" to CellData("50"),
                "B5" to CellData("=SUM(B2:B4)"),
                "B6" to CellData("=AVERAGE(B2:B4)"),
                "B7" to CellData("=IF(B5>=400,\"Hit\",\"Miss\")"),
                "B8" to CellData("=VLOOKUP(\"API\",A2:B4,2)")
            )
        )
        val sheet2 = SheetInput(
            id = "s2",
            name = "Summary",
            cells = mapOf(
                "A1" to CellData("=Revenue!B5*2")
            )
        )

        val evaluated = FormulaEngine.evaluateWorkbook(listOf(sheet1, sheet2))
        val s1 = evaluated["s1"]!!
        val s2 = evaluated["s2"]!!

        assertEquals(400.0, (s1["B5"]?.value as CellValue.NumberVal).value, 0.001)
        assertEquals(133.3333, (s1["B6"]?.value as CellValue.NumberVal).value, 0.01)
        assertEquals("Hit", s1["B7"]?.displayText)
        assertEquals(250.0, (s1["B8"]?.value as CellValue.NumberVal).value, 0.001)
        assertEquals(800.0, (s2["A1"]?.value as CellValue.NumberVal).value, 0.001)
    }

    @Test
    fun formulaEngine_detectsCircularReferencesAndDivByZero() {
        val sheet = SheetInput(
            id = "s1",
            name = "Sheet1",
            cells = mapOf(
                "A1" to CellData("=B1+1"),
                "B1" to CellData("=A1+1"),
                "C1" to CellData("=10/0")
            )
        )
        val res = FormulaEngine.evaluateWorkbook(listOf(sheet))["s1"]!!
        assertTrue(res["A1"]?.isError == true)
        assertEquals("#CIRC!", res["A1"]?.displayText)
        assertEquals("#DIV/0!", res["C1"]?.displayText)
    }

    @Test
    fun dataAnalysisEngine_pivotTableAndCsvRoundTrip() {
        val cells = mapOf(
            "A1" to CellData("Region"),
            "B1" to CellData("Quarter"),
            "C1" to CellData("Sales", CellStyle(format = CellNumberFormat.CURRENCY)),
            "A2" to CellData("NA"), "B2" to CellData("Q1"), "C2" to CellData("100"),
            "A3" to CellData("NA"), "B3" to CellData("Q2"), "C3" to CellData("150"),
            "A4" to CellData("EMEA"), "B4" to CellData("Q1"), "C4" to CellData("80")
        )
        val evaluated = FormulaEngine.evaluateWorkbook(listOf(SheetInput("s1", "Sales", cells)))["s1"]!!
        val pivot = DataAnalysisEngine.buildPivotTable(
            sourceRange = CellRange(CellCoord(0, 0), CellCoord(2, 3)),
            rowFieldCol = 0,
            colFieldCol = 1,
            valueFieldCol = 2,
            aggregator = PivotAggregator.SUM,
            evaluatedCells = evaluated
        )
        assertEquals(listOf("Region", "Q1", "Q2", "Total"), pivot.headers)
        assertEquals(2, pivot.rows.size)
        assertEquals("250", pivot.rows[0].last())

        val csv = DataAnalysisEngine.toCsv(cells, evaluated, 10, 5)
        val parsed = DataAnalysisEngine.parseCsv(csv)
        assertEquals("NA", parsed["A2"]?.raw)
        assertEquals("150", parsed["C3"]?.raw)
    }
}
