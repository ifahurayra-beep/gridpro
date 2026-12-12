package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Functions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.WorkbookTemplate
import com.example.ui.theme.JetBrainsMonoFontFamily

data class FormulaDoc(
    val name: String,
    val signature: String,
    val category: String,
    val description: String
)

private val FORMULA_CATALOG = listOf(
    FormulaDoc("SUM", "SUM(range)", "Math", "Adds all numbers in a range of cells."),
    FormulaDoc("AVERAGE", "AVERAGE(range)", "Stats", "Returns the arithmetic mean of numeric cells."),
    FormulaDoc("MEDIAN", "MEDIAN(range)", "Stats", "Returns the median value of a numeric range."),
    FormulaDoc("STDEV", "STDEV(range)", "Stats", "Sample standard deviation of numeric cells."),
    FormulaDoc("MIN", "MIN(range)", "Stats", "Smallest numeric value in range."),
    FormulaDoc("MAX", "MAX(range)", "Stats", "Largest numeric value in range."),
    FormulaDoc("COUNT", "COUNT(range)", "Stats", "Counts cells containing numbers."),
    FormulaDoc("COUNTA", "COUNTA(range)", "Stats", "Counts non-empty cells."),
    FormulaDoc("SUMIF", "SUMIF(range, criteria, [sum_range])", "Conditional", "Sums cells meeting a condition like \">100\"."),
    FormulaDoc("COUNTIF", "COUNTIF(range, criteria)", "Conditional", "Counts cells matching criteria."),
    FormulaDoc("AVERAGEIF", "AVERAGEIF(range, criteria, [avg_range])", "Conditional", "Averages cells matching criteria."),
    FormulaDoc("IF", "IF(condition, true_val, false_val)", "Logic", "Returns one value if true, another if false."),
    FormulaDoc("IFERROR", "IFERROR(value, fallback)", "Logic", "Returns fallback if expression evaluates to an error."),
    FormulaDoc("VLOOKUP", "VLOOKUP(key, table_range, col_index)", "Lookup", "Looks up a key in the first column and returns col_index."),
    FormulaDoc("INDEX", "INDEX(range, row, [col])", "Lookup", "Returns cell value at row/col offset."),
    FormulaDoc("MATCH", "MATCH(key, range)", "Lookup", "Finds 1-based position of key in range."),
    FormulaDoc("SUMPRODUCT", "SUMPRODUCT(range1, range2)", "Math", "Multiplies corresponding cells and sums products."),
    FormulaDoc("ROUND", "ROUND(number, digits)", "Math", "Rounds number to specified decimal places."),
    FormulaDoc("CONCAT", "CONCAT(text1, text2, ...)", "Text", "Joins multiple strings or cell values."),
    FormulaDoc("TODAY", "TODAY()", "Date", "Returns current date (YYYY-MM-DD).")
)

@Composable
fun FunctionPickerDialog(
    onDismiss: () -> Unit,
    onSelectFunction: (String) -> Unit
) {
    var filter by remember { mutableStateOf("") }
    val filtered = remember(filter) {
        if (filter.isBlank()) FORMULA_CATALOG
        else FORMULA_CATALOG.filter {
            it.name.contains(filter, ignoreCase = true) ||
                it.category.contains(filter, ignoreCase = true) ||
                it.description.contains(filter, ignoreCase = true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Functions, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Insert Function")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = filter,
                    onValueChange = { filter = it },
                    placeholder = { Text("Search SUM, VLOOKUP, STDEV...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filtered, key = { it.name }) { doc ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            tonalElevation = 1.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectFunction(doc.name)
                                    onDismiss()
                                }
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = doc.signature,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = doc.category,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = doc.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun CreateWorkbookDialog(
    onDismiss: () -> Unit,
    onCreate: (String, WorkbookTemplate) -> Unit
) {
    var selectedTemplate by remember { mutableStateOf(WorkbookTemplate.FINANCIAL_MODEL) }
    var title by remember { mutableStateOf(selectedTemplate.label) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Workbook") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Workbook Title") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_workbook_title_input")
                )
                Text("Start from template", style = MaterialTheme.typography.labelLarge)
                WorkbookTemplate.entries.forEach { tpl ->
                    val active = tpl == selectedTemplate
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedTemplate = tpl
                                title = tpl.label
                            }
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = tpl.label,
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = tpl.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onCreate(title.ifBlank { selectedTemplate.label }, selectedTemplate)
                    onDismiss()
                },
                modifier = Modifier.testTag("confirm_create_workbook_button")
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun FindReplaceDialog(
    onDismiss: () -> Unit,
    onFindNext: (String) -> Unit,
    onReplaceAll: (String, String, Boolean) -> Unit
) {
    var findText by remember { mutableStateOf("") }
    var replaceText by remember { mutableStateOf("") }
    var matchCase by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Find & Replace") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = findText,
                    onValueChange = { findText = it },
                    label = { Text("Find") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = replaceText,
                    onValueChange = { replaceText = it },
                    label = { Text("Replace with") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { matchCase = !matchCase }
                ) {
                    Checkbox(checked = matchCase, onCheckedChange = { matchCase = it })
                    Spacer(Modifier.width(4.dp))
                    Text("Match case", style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onFindNext(findText) },
                    enabled = findText.isNotEmpty()
                ) {
                    Text("Find")
                }
                Button(
                    onClick = {
                        onReplaceAll(findText, replaceText, matchCase)
                        onDismiss()
                    },
                    enabled = findText.isNotEmpty()
                ) {
                    Text("Replace All")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun RenameDialog(
    title: String,
    initialValue: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var value by remember { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(value)
                    onDismiss()
                },
                enabled = value.trim().isNotEmpty()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
