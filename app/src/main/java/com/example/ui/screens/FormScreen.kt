package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ColumnDef
import com.example.data.ColumnType
import com.example.data.SpreadsheetTable
import com.example.data.excelColumnLetter
import com.example.ui.FormMode
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PlusJakartaSansFamily

@Composable
fun FormScreen(
    table: SpreadsheetTable?,
    formMode: FormMode,
    stepIndex: Int,
    activeRowId: Long?,
    draftCells: Map<Long, String>,
    onFormModeChange: (FormMode) -> Unit,
    onStepSelect: (Int) -> Unit,
    onPrevStep: () -> Unit,
    onNextStep: () -> Unit,
    onStartNewRow: () -> Unit,
    onFieldChange: (Long, String) -> Unit,
    onSubmitRow: () -> Unit,
    onOpenExcelTab: () -> Unit,
    onOpenDesignerTab: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (table == null) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Cargando tabla...")
        }
        return
    }

    val activeRowNumber = table.rows.indexOfFirst { it.id == activeRowId }.let { idx ->
        if (idx >= 0) idx + 1 else table.rows.size + 1
    }
    val isEditingExisting = activeRowId != null

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Compact Top Strip: Table info + Mode switch + Limpiar
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = table.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (isEditingExisting) {
                                    "Editando Fila #$activeRowNumber"
                                } else {
                                    "Nuevo registro · Fila #$activeRowNumber (${table.columns.size} cuadros)"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TextButton(
                                onClick = onStartNewRow,
                                modifier = Modifier.testTag("clear_form_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ClearAll,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Limpiar")
                            }
                            TextButton(
                                onClick = onOpenExcelTab,
                                modifier = Modifier.testTag("jump_to_excel_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.TableView,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Tabla (${table.rows.size})")
                            }
                        }
                    }

                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        FormMode.entries.forEachIndexed { index, mode ->
                            SegmentedButton(
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = FormMode.entries.size,
                                ),
                                selected = formMode == mode,
                                onClick = { onFormModeChange(mode) },
                                modifier = Modifier.testTag("form_mode_${mode.name.lowercase()}"),
                                label = { Text(mode.label, fontSize = 13.sp) },
                            )
                        }
                    }
                }
            }

            if (table.columns.isEmpty()) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("Esta tabla no tiene cuadros configurados.")
                        Button(onClick = onOpenDesignerTab) {
                            Icon(Icons.Filled.Tune, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Configurar cuadros")
                        }
                    }
                }
                return@Column
            }

            if (formMode == FormMode.STEP_BY_STEP) {
                val safeStep = stepIndex.coerceIn(0, table.columns.lastIndex)
                val currentCol = table.columns[safeStep]
                val progress = (safeStep + 1).toFloat() / table.columns.size.toFloat()

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    table.columns.forEachIndexed { idx, col ->
                        val hasValue = !draftCells[col.id].isNullOrBlank()
                        FilterChip(
                            selected = idx == safeStep,
                            onClick = { onStepSelect(idx) },
                            modifier = Modifier.testTag("step_chip_$idx"),
                            leadingIcon = if (hasValue) {
                                {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp),
                                    )
                                }
                            } else null,
                            label = {
                                Text("${excelColumnLetter(idx)} · ${col.name}", fontSize = 12.sp)
                            },
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Cuadro ${safeStep + 1} de ${table.columns.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${(progress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                    )
                }

                AnimatedContent(
                    targetState = currentCol,
                    label = "step_card",
                ) { col ->
                    CompactFormCellBox(
                        column = col,
                        columnIndex = safeStep,
                        excelRowNumber = activeRowNumber + 1,
                        value = draftCells[col.id].orEmpty(),
                        isLast = safeStep == table.columns.lastIndex,
                        onValueChange = { onFieldChange(col.id, it) },
                        onImeNext = onNextStep,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onPrevStep,
                        enabled = safeStep > 0,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("prev_step_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Anterior")
                    }

                    OutlinedButton(
                        onClick = onNextStep,
                        enabled = safeStep < table.columns.lastIndex,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("next_step_button"),
                    ) {
                        Text("Siguiente")
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            } else {
                // COMPACT MULTI-COLUMN GRID: shows most/all form boxes at once clearly
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val columnsPerRow = if (maxWidth >= 560.dp) 3 else 2
                    val rowsOfCols = table.columns.chunked(columnsPerRow)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        rowsOfCols.forEachIndexed { rowGroupIdx, group ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                group.forEachIndexed { innerIdx, col ->
                                    val globalIdx = rowGroupIdx * columnsPerRow + innerIdx
                                    CompactFormCellBox(
                                        column = col,
                                        columnIndex = globalIdx,
                                        excelRowNumber = activeRowNumber + 1,
                                        value = draftCells[col.id].orEmpty(),
                                        isLast = globalIdx == table.columns.lastIndex,
                                        onValueChange = { onFieldChange(col.id, it) },
                                        onImeNext = {},
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                repeat(columnsPerRow - group.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            // Primary "Agregar" Action Button
            Button(
                onClick = onSubmitRow,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("submit_add_row_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (isEditingExisting) "Actualizar y limpiar" else "Agregar a la tabla Excel",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
            }

            // Compact Live Row Preview Strip
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "Vista previa fila #$activeRowNumber (toca un cuadro para editarlo)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        table.columns.forEachIndexed { idx, col ->
                            val cellRef = "${excelColumnLetter(idx)}${activeRowNumber + 1}"
                            val value = draftCells[col.id].orEmpty()
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .widthIn(min = 84.dp, max = 140.dp)
                                    .clickable {
                                        onFormModeChange(FormMode.STEP_BY_STEP)
                                        onStepSelect(idx)
                                    },
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                                    Text(
                                        text = "$cellRef · ${col.name}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = value.ifBlank { "—" },
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun CompactFormCellBox(
    column: ColumnDef,
    columnIndex: Int,
    excelRowNumber: Int,
    value: String,
    isLast: Boolean,
    onValueChange: (String) -> Unit,
    onImeNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val letter = excelColumnLetter(columnIndex)
    var isFocused by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    val keyboardType = when (column.type) {
        ColumnType.NUMBER -> KeyboardType.Number
        ColumnType.DECIMAL -> KeyboardType.Decimal
        ColumnType.EMAIL -> KeyboardType.Email
        ColumnType.DATE -> KeyboardType.Text
        ColumnType.TEXT -> KeyboardType.Text
    }

    val borderColor = if (isFocused) {
        MaterialTheme.colorScheme.primary
    } else if (value.isNotBlank()) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.outline
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(if (isFocused) 2.dp else 1.dp, borderColor),
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable { focusRequester.requestFocus() },
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            color = if (isFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(4.dp),
                        )
                        .padding(horizontal = 5.dp, vertical = 1.dp),
                ) {
                    Text(
                        text = "$letter$excelRowNumber",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isFocused) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                    )
                }

                Text(
                    text = column.name,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        color = if (isFocused) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(4.dp),
                    )
                    .padding(horizontal = 8.dp, vertical = 7.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = "Escribir...",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = keyboardType,
                        imeAction = if (isLast) ImeAction.Done else ImeAction.Next,
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { onImeNext() },
                        onDone = { onImeNext() },
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .onFocusChanged { isFocused = it.isFocused }
                        .testTag("form_input_${columnIndex}"),
                )
            }
        }
    }
}
