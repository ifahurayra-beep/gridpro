package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Functions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.WorkspaceUiState
import com.example.ui.theme.FormulaAccentBlue
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalSpreadsheetColors

@Composable
fun FormulaBar(
    state: WorkspaceUiState,
    isDenseDesktop: Boolean = false,
    onJumpToRef: (String) -> Unit,
    onOpenFunctionPicker: () -> Unit,
    onStartEditing: () -> Unit,
    onEditorTextChange: (String) -> Unit,
    onCommit: () -> Unit,
    onCancel: () -> Unit,
    onRequestGridFocus: () -> Unit = {}
) {
    val sheetColors = LocalSpreadsheetColors.current
    var showJumpDialog by remember { mutableStateOf(false) }

    val rangeLabel = state.selectedRange.toA1Range()
    val isFormula = state.editorText.trimStart().startsWith("=")
    val barHeight = if (isDenseDesktop) 34.dp else 40.dp
    val fieldHeight = if (isDenseDesktop) 26.dp else 30.dp

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(barHeight)
            .background(sheetColors.ribbonBg)
            .padding(horizontal = 6.dp, vertical = if (isDenseDesktop) 3.dp else 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Classic PC Excel Name Box (click to jump to any cell or range)
        Surface(
            color = sheetColors.sheetCanvas,
            shape = RoundedCornerShape(4.dp),
            modifier = Modifier
                .width(if (isDenseDesktop) 74.dp else 84.dp)
                .height(fieldHeight)
                .border(1.dp, sheetColors.gridLine, RoundedCornerShape(4.dp))
                .clickable { showJumpDialog = true }
                .testTag("name_box")
        ) {
            Row(
                modifier = Modifier.padding(start = 8.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = rangeLabel,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = "Go To Cell",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        // Classic PC Excel [ ✕  ✓  fx ] Strip
        Row(
            modifier = Modifier
                .height(fieldHeight)
                .background(sheetColors.sheetCanvas, RoundedCornerShape(4.dp))
                .border(1.dp, sheetColors.gridLine, RoundedCornerShape(4.dp))
                .padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    if (state.isEditingCell) {
                        onCancel()
                        onRequestGridFocus()
                    }
                },
                enabled = state.isEditingCell,
                modifier = Modifier
                    .size(26.dp)
                    .testTag("formula_cancel_button")
            ) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "Cancel Edit",
                    tint = if (state.isEditingCell) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                    modifier = Modifier.size(15.dp)
                )
            }
            IconButton(
                onClick = {
                    if (state.isEditingCell) {
                        onCommit()
                        onRequestGridFocus()
                    }
                },
                enabled = state.isEditingCell,
                modifier = Modifier
                    .size(26.dp)
                    .testTag("formula_commit_button")
            ) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = "Commit Edit",
                    tint = if (state.isEditingCell) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                    modifier = Modifier.size(15.dp)
                )
            }
            VerticalDivider(
                modifier = Modifier.height(16.dp),
                color = sheetColors.gridLine
            )
            IconButton(
                onClick = onOpenFunctionPicker,
                modifier = Modifier
                    .size(26.dp)
                    .testTag("formula_fx_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Functions,
                    contentDescription = "Insert Function",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(15.dp)
                )
            }
        }

        // Formula Input Field
        Box(
            modifier = Modifier
                .weight(1f)
                .height(fieldHeight)
                .background(sheetColors.sheetCanvas, RoundedCornerShape(4.dp))
                .border(
                    width = if (state.isEditingCell) 1.5.dp else 1.dp,
                    color = if (state.isEditingCell) sheetColors.selectionBorder else sheetColors.gridLine,
                    shape = RoundedCornerShape(4.dp)
                )
                .padding(horizontal = 10.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            if (state.editorText.isEmpty() && !state.isEditingCell) {
                Text(
                    text = "Enter value or formula (e.g. =SUM(B2:B5))",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    maxLines = 1
                )
            }
            var barFieldValue by remember {
                mutableStateOf(
                    TextFieldValue(
                        text = state.editorText,
                        selection = TextRange(state.editorText.length)
                    )
                )
            }
            LaunchedEffect(state.editorText) {
                if (barFieldValue.text != state.editorText) {
                    barFieldValue = TextFieldValue(
                        text = state.editorText,
                        selection = TextRange(state.editorText.length)
                    )
                }
            }
            BasicTextField(
                value = barFieldValue,
                onValueChange = { next ->
                    barFieldValue = next
                    if (!state.isEditingCell) onStartEditing()
                    onEditorTextChange(next.text)
                },
                singleLine = true,
                textStyle = TextStyle(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 13.sp,
                    color = when {
                        isFormula && sheetColors.isDark -> androidx.compose.ui.graphics.Color(0xFF60A5FA)
                        isFormula -> FormulaAccentBlue
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = {
                        onCommit()
                        onRequestGridFocus()
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .onPreviewKeyEvent { keyEvent ->
                        if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                        when (keyEvent.key) {
                            Key.Enter, Key.NumPadEnter -> {
                                onCommit()
                                onRequestGridFocus()
                                true
                            }
                            Key.Escape -> {
                                onCancel()
                                onRequestGridFocus()
                                true
                            }
                            else -> false
                        }
                    }
                    .onFocusChanged { focusState ->
                        if (focusState.isFocused && !state.isEditingCell) {
                            onStartEditing()
                        }
                    }
                    .testTag("formula_bar_input")
            )
        }
    }
    HorizontalDivider(color = sheetColors.gridLine, thickness = 1.dp)

    if (showJumpDialog) {
        var refInput by remember { mutableStateOf(rangeLabel) }
        AlertDialog(
            onDismissRequest = { showJumpDialog = false },
            title = { Text("Go To Cell or Range") },
            text = {
                OutlinedTextField(
                    value = refInput,
                    onValueChange = { refInput = it.uppercase() },
                    label = { Text("Reference (e.g. A1 or B2:D10)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onJumpToRef(refInput)
                        showJumpDialog = false
                    }
                ) {
                    Text("Go")
                }
            },
            dismissButton = {
                TextButton(onClick = { showJumpDialog = false }) { Text("Cancel") }
            }
        )
    }
}
