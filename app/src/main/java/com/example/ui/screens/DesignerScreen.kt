package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatAlignLeft
import androidx.compose.material.icons.automirrored.filled.FormatAlignRight
import androidx.compose.material.icons.automirrored.filled.WrapText
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CellAlignment
import com.example.data.ColumnDef
import com.example.data.ColumnType
import com.example.data.SpreadsheetTable
import com.example.data.excelColumnLetter
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun DesignerScreen(
    tables: List<SpreadsheetTable>,
    activeTable: SpreadsheetTable?,
    onSetTableCount: (Int) -> Unit,
    onRenameActiveTable: (String) -> Unit,
    onDeleteTable: (Long) -> Unit,
    onSetColumnCount: (Int) -> Unit,
    onSetAlignment: (CellAlignment) -> Unit,
    onSetWrapText: (Boolean) -> Unit,
    onAddColumn: (String, ColumnType) -> Unit,
    onUpdateColumn: (ColumnDef, String, ColumnType) -> Unit,
    onMoveColumn: (Long, Int) -> Unit,
    onDeleteColumn: (Long) -> Unit,
    onClearTableRows: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 700.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // 1. Cantidad de Tablas
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Cantidad de tablas (hojas Excel)",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = "Cada tabla será una pestaña independiente en tu archivo Excel.",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }

                        CountStepper(
                            count = tables.size,
                            min = 1,
                            max = 20,
                            onChange = onSetTableCount,
                            testTagPrefix = "table_count",
                        )
                    }

                    if (activeTable != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedTextField(
                                value = activeTable.name,
                                onValueChange = onRenameActiveTable,
                                label = { Text("Nombre de la tabla activa") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("rename_table_input"),
                            )
                            if (tables.size > 1) {
                                IconButton(
                                    onClick = { onDeleteTable(activeTable.id) },
                                    modifier = Modifier.testTag("delete_table_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = stringResource(R.string.cd_delete_table),
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (activeTable != null) {
                // 2. Cantidad de Cuadros / Columnas y Formato de Celdas
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Cantidad de cuadros / columnas",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = "Define los campos del formulario y sus columnas en Excel.",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }

                            CountStepper(
                                count = activeTable.columns.size,
                                min = 1,
                                max = 25,
                                onChange = onSetColumnCount,
                                testTagPrefix = "column_count",
                            )
                        }

                        // Quick Column Count Shortcuts
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(3, 5, 10).forEach { count ->
                                AssistChip(
                                    onClick = { onSetColumnCount(count) },
                                    modifier = Modifier.testTag("quick_cols_$count"),
                                    label = { Text("$count columnas") },
                                )
                            }
                        }

                        // Alineación de texto y ajuste
                        Text(
                            text = "Alineación del texto en celdas:",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CellAlignment.entries.forEach { align ->
                                val selected = activeTable.alignment == align
                                val icon = when (align) {
                                    CellAlignment.LEFT -> Icons.AutoMirrored.Filled.FormatAlignLeft
                                    CellAlignment.CENTER -> Icons.Filled.FormatAlignCenter
                                    CellAlignment.RIGHT -> Icons.AutoMirrored.Filled.FormatAlignRight
                                }
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSetAlignment(align) },
                                    modifier = Modifier.testTag("designer_align_${align.name.lowercase()}"),
                                    leadingIcon = {
                                        Icon(icon, contentDescription = align.label, modifier = Modifier.size(16.dp))
                                    },
                                    label = { Text(align.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.primary,
                                        selectedLeadingIconColor = MaterialTheme.colorScheme.primary,
                                    ),
                                )
                            }

                            FilterChip(
                                selected = activeTable.wrapText,
                                onClick = { onSetWrapText(!activeTable.wrapText) },
                                modifier = Modifier.testTag("designer_wrap_text"),
                                leadingIcon = {
                                    Icon(Icons.AutoMirrored.Filled.WrapText, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text("Ajustar texto") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.primary,
                                    selectedLeadingIconColor = MaterialTheme.colorScheme.primary,
                                ),
                            )
                        }
                    }
                }

                // 3. Column Editor Cards
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    activeTable.columns.forEachIndexed { idx, col ->
                        ColumnEditorCard(
                            column = col,
                            index = idx,
                            total = activeTable.columns.size,
                            onNameChange = { newName -> onUpdateColumn(col, newName, col.type) },
                            onTypeChange = { newType -> onUpdateColumn(col, col.name, newType) },
                            onMoveUp = { onMoveColumn(col.id, -1) },
                            onMoveDown = { onMoveColumn(col.id, 1) },
                            onDelete = { onDeleteColumn(col.id) },
                        )
                    }
                }

                // Add Column & Clear Rows
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            onAddColumn("Cuadro ${activeTable.columns.size + 1}", ColumnType.TEXT)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("add_column_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = stringResource(R.string.cd_add_column),
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Agregar cuadro")
                    }

                    if (activeTable.rows.isNotEmpty()) {
                        OutlinedButton(
                            onClick = onClearTableRows,
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error,
                            ),
                            modifier = Modifier.testTag("clear_rows_button"),
                        ) {
                            Text("Vaciar filas")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun CountStepper(
    count: Int,
    min: Int,
    max: Int,
    onChange: (Int) -> Unit,
    testTagPrefix: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilledTonalIconButton(
            onClick = { if (count > min) onChange(count - 1) },
            enabled = count > min,
            modifier = Modifier.testTag("${testTagPrefix}_minus"),
        ) {
            Icon(Icons.Filled.Remove, contentDescription = "Disminuir")
        }

        Box(
            modifier = Modifier
                .background(
                    MaterialTheme.colorScheme.primaryContainer,
                    RoundedCornerShape(6.dp),
                )
                .padding(horizontal = 14.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = count.toString(),
                fontFamily = JetBrainsMonoFamily,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }

        FilledTonalIconButton(
            onClick = { if (count < max) onChange(count + 1) },
            enabled = count < max,
            modifier = Modifier.testTag("${testTagPrefix}_plus"),
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Aumentar")
        }
    }
}

@Composable
private fun ColumnEditorCard(
    column: ColumnDef,
    index: Int,
    total: Int,
    onNameChange: (String) -> Unit,
    onTypeChange: (ColumnType) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit,
) {
    var typeMenuOpen by remember { mutableStateOf(false) }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .background(
                                MaterialTheme.colorScheme.secondaryContainer,
                                RoundedCornerShape(6.dp),
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = "Columna ${excelColumnLetter(index)}",
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(
                        text = "Cuadro #${index + 1}",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onMoveUp,
                        enabled = index > 0,
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            Icons.Filled.ArrowUpward,
                            contentDescription = "Subir columna",
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    IconButton(
                        onClick = onMoveDown,
                        enabled = index < total - 1,
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            Icons.Filled.ArrowDownward,
                            contentDescription = "Bajar columna",
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    if (total > 1) {
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("delete_col_$index"),
                        ) {
                            Icon(
                                Icons.Filled.DeleteOutline,
                                contentDescription = stringResource(R.string.cd_delete_column),
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = column.name,
                    onValueChange = onNameChange,
                    label = { Text("Nombre del campo / columna") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("col_name_input_$index"),
                )

                Box {
                    OutlinedButton(
                        onClick = { typeMenuOpen = true },
                        modifier = Modifier.testTag("col_type_button_$index"),
                    ) {
                        Text(column.type.label)
                    }
                    DropdownMenu(
                        expanded = typeMenuOpen,
                        onDismissRequest = { typeMenuOpen = false },
                    ) {
                        ColumnType.entries.forEach { type ->
                            DropdownMenuItem(
                                text = { Text(type.label) },
                                onClick = {
                                    onTypeChange(type)
                                    typeMenuOpen = false
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
