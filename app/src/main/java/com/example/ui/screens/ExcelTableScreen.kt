package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatAlignLeft
import androidx.compose.material.icons.automirrored.filled.FormatAlignRight
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.WrapText
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CellAlignment
import com.example.data.ColumnType
import com.example.data.SpreadsheetTable
import com.example.data.excelColumnLetter
import com.example.ui.CellEditTarget
import com.example.ui.HeaderEditTarget
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun ExcelTableScreen(
    table: SpreadsheetTable?,
    totalTablesCount: Int,
    activeRowId: Long?,
    editingCell: CellEditTarget?,
    editingHeader: HeaderEditTarget?,
    searchQuery: String,
    sortColumnId: Long?,
    sortAscending: Boolean,
    onAddEmptyRow: () -> Unit,
    onSelectRowToForm: (Long) -> Unit,
    onDeleteRow: (Long) -> Unit,
    onOpenCellEditor: (CellEditTarget) -> Unit,
    onDismissCellEditor: () -> Unit,
    onSaveCellEdit: (rowId: Long, columnId: Long, newValue: String) -> Unit,
    onOpenHeaderEditor: (HeaderEditTarget) -> Unit,
    onDismissHeaderEditor: () -> Unit,
    onSaveHeaderEdit: (HeaderEditTarget, String) -> Unit,
    onSetAlignment: (CellAlignment) -> Unit,
    onSetWrapText: (Boolean) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectSortColumn: (Long?) -> Unit,
    onExportXlsx: () -> Unit,
    onShareXlsx: () -> Unit,
    onExportCsv: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (table == null) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Cargando hoja...")
        }
        return
    }

    val displayedRows = remember(table.rows, searchQuery, sortColumnId, sortAscending) {
        val query = searchQuery.trim().lowercase()
        val filtered = if (query.isEmpty()) {
            table.rows
        } else {
            table.rows.filter { row ->
                row.cells.values.any { it.lowercase().contains(query) }
            }
        }
        if (sortColumnId == null) {
            filtered
        } else {
            filtered.sortedWith { a, b ->
                val va = a.cells[sortColumnId].orEmpty()
                val vb = b.cells[sortColumnId].orEmpty()
                val na = va.replace(",", ".").toDoubleOrNull()
                val nb = vb.replace(",", ".").toDoubleOrNull()
                val cmp = if (na != null && nb != null) {
                    na.compareTo(nb)
                } else {
                    va.lowercase().compareTo(vb.lowercase())
                }
                if (sortAscending) cmp else -cmp
            }
        }
    }

    // Detect duplicate IDs in first column (useful for Cédula / Matrícula / ID)
    val duplicateFirstColCount = remember(table.rows, table.columns) {
        val firstCol = table.columns.firstOrNull() ?: return@remember 0
        val seen = HashSet<String>()
        var dupes = 0
        table.rows.forEach { row ->
            val v = row.cells[firstCol.id]?.trim()?.lowercase().orEmpty()
            if (v.isNotEmpty() && !seen.add(v)) dupes++
        }
        dupes
    }

    var sortMenuOpen by remember { mutableStateOf(false) }

    val gridHorizontalScroll = rememberScrollState()
    val rowNumWidth = 56.dp
    val actionColWidth = 64.dp
    val columnWidths = remember(table.columns, displayedRows) {
        table.columns.map { col ->
            val maxLen = maxOf(
                col.name.length,
                displayedRows.maxOfOrNull { it.cells[col.id].orEmpty().length } ?: 0
            )
            val widthDp = (maxLen * 8 + 28).coerceIn(136, 250)
            widthDp.dp
        }
    }

    val cellBoxAlignment = when (table.alignment) {
        CellAlignment.LEFT -> Alignment.CenterStart
        CellAlignment.CENTER -> Alignment.Center
        CellAlignment.RIGHT -> Alignment.CenterEnd
    }
    val cellTextAlign = when (table.alignment) {
        CellAlignment.LEFT -> TextAlign.Start
        CellAlignment.CENTER -> TextAlign.Center
        CellAlignment.RIGHT -> TextAlign.End
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Excel 2016 Ribbon & Database Controls Card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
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
                        )
                        val countLabel = if (searchQuery.isNotBlank()) {
                            "${displayedRows.size} de ${table.rows.size} registros"
                        } else {
                            "${table.rows.size} registros · ${table.columns.size} cols · $totalTablesCount ${if (totalTablesCount == 1) "hoja" else "hojas"}"
                        }
                        Text(
                            text = countLabel,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    FilledTonalButton(
                        onClick = onAddEmptyRow,
                        modifier = Modifier.testTag("add_row_excel_button"),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Fila")
                    }
                }

                // Search & Sort Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = { Text("Buscar por nombre, cédula, grado...") },
                        leadingIcon = {
                            Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                        },
                        trailingIcon = if (searchQuery.isNotEmpty()) {
                            {
                                IconButton(onClick = { onSearchQueryChange("") }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Limpiar búsqueda", modifier = Modifier.size(18.dp))
                                }
                            }
                        } else null,
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("excel_search_input"),
                    )

                    Box {
                        OutlinedButton(
                            onClick = { sortMenuOpen = true },
                            modifier = Modifier.testTag("excel_sort_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = "Ordenar", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            val sortColName = table.columns.firstOrNull { it.id == sortColumnId }?.name
                            Text(
                                text = if (sortColName != null) {
                                    "${sortColName.take(8)} ${if (sortAscending) "↑" else "↓"}"
                                } else {
                                    "Ordenar"
                                },
                                maxLines = 1,
                            )
                        }
                        DropdownMenu(
                            expanded = sortMenuOpen,
                            onDismissRequest = { sortMenuOpen = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("Orden original") },
                                onClick = {
                                    onSelectSortColumn(null)
                                    sortMenuOpen = false
                                },
                            )
                            table.columns.forEach { col ->
                                DropdownMenuItem(
                                    text = {
                                        val marker = if (sortColumnId == col.id) {
                                            if (sortAscending) " (A→Z)" else " (Z→A)"
                                        } else ""
                                        Text("${col.name}$marker")
                                    },
                                    onClick = {
                                        onSelectSortColumn(col.id)
                                        sortMenuOpen = false
                                    },
                                )
                            }
                        }
                    }
                }

                // Alignment, Wrap Text & Export Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CellAlignment.entries.forEach { align ->
                        val selected = table.alignment == align
                        val icon = when (align) {
                            CellAlignment.LEFT -> Icons.AutoMirrored.Filled.FormatAlignLeft
                            CellAlignment.CENTER -> Icons.Filled.FormatAlignCenter
                            CellAlignment.RIGHT -> Icons.AutoMirrored.Filled.FormatAlignRight
                        }
                        FilterChip(
                            selected = selected,
                            onClick = { onSetAlignment(align) },
                            modifier = Modifier.testTag("align_${align.name.lowercase()}"),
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
                        selected = table.wrapText,
                        onClick = { onSetWrapText(!table.wrapText) },
                        modifier = Modifier.testTag("toggle_wrap_text"),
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

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onExportXlsx,
                        modifier = Modifier.testTag("export_xlsx_button"),
                    ) {
                        Icon(
                            Icons.Filled.Download,
                            contentDescription = stringResource(R.string.cd_export_xlsx),
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Guardar Excel (.xlsx)")
                    }
                    OutlinedButton(
                        onClick = onShareXlsx,
                        modifier = Modifier.testTag("share_xlsx_button"),
                    ) {
                        Icon(
                            Icons.Filled.Share,
                            contentDescription = stringResource(R.string.cd_share_file),
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Compartir .xlsx")
                    }
                    OutlinedButton(
                        onClick = onExportCsv,
                        modifier = Modifier.testTag("export_csv_button"),
                    ) {
                        Text("CSV")
                    }
                }

                if (duplicateFirstColCount > 0) {
                    Text(
                        text = "Aviso: se detectaron $duplicateFirstColCount valores repetidos en \"${table.columns.firstOrNull()?.name.orEmpty()}\".",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        // Excel-Style Editable Grid
        Surface(
            shape = RoundedCornerShape(6.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .horizontalScroll(gridHorizontalScroll),
                ) {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        // Row 0: Excel Letters (A, B, C...)
                        item(key = "header_letters") {
                            Row(
                                modifier = Modifier.background(MaterialTheme.colorScheme.surfaceVariant),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                GridHeaderCell(
                                    text = "",
                                    width = rowNumWidth,
                                    isMono = true,
                                    boxAlignment = Alignment.Center,
                                    textAlign = TextAlign.Center,
                                )
                                table.columns.forEachIndexed { idx, _ ->
                                    GridHeaderCell(
                                        text = excelColumnLetter(idx),
                                        width = columnWidths[idx],
                                        isMono = true,
                                        boxAlignment = Alignment.Center,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                                GridHeaderCell(
                                    text = "",
                                    width = actionColWidth,
                                    isMono = true,
                                    boxAlignment = Alignment.Center,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }

                        // Row 1: Editable Column Titles (Bold Uppercase)
                        item(key = "header_names") {
                            Row(
                                modifier = Modifier.background(MaterialTheme.colorScheme.primaryContainer),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                GridHeaderCell(
                                    text = "#",
                                    width = rowNumWidth,
                                    isMono = true,
                                    isColumnTitle = true,
                                    boxAlignment = Alignment.Center,
                                    textAlign = TextAlign.Center,
                                )
                                table.columns.forEachIndexed { idx, col ->
                                    GridHeaderCell(
                                        text = col.name.uppercase(),
                                        width = columnWidths[idx],
                                        isMono = false,
                                        isColumnTitle = true,
                                        boxAlignment = cellBoxAlignment,
                                        textAlign = cellTextAlign,
                                        modifier = Modifier
                                            .clickable {
                                                onOpenHeaderEditor(
                                                    HeaderEditTarget(
                                                        columnId = col.id,
                                                        columnLetter = excelColumnLetter(idx),
                                                        columnType = col.type,
                                                        position = col.position,
                                                        initialName = col.name,
                                                    )
                                                )
                                            }
                                            .testTag("header_title_$idx"),
                                    )
                                }
                                GridHeaderCell(
                                    text = "Ed.",
                                    width = actionColWidth,
                                    isMono = false,
                                    isColumnTitle = true,
                                    boxAlignment = Alignment.Center,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }

                        if (displayedRows.isEmpty()) {
                            item(key = "empty_rows") {
                                Row(
                                    modifier = Modifier
                                        .padding(28.dp)
                                        .widthIn(min = 320.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.TableChart,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(32.dp),
                                    )
                                    Column {
                                        Text(
                                            text = if (searchQuery.isNotBlank()) "Sin coincidencias" else "Tabla vacía",
                                            style = MaterialTheme.typography.titleSmall,
                                        )
                                        Text(
                                            text = if (searchQuery.isNotBlank()) {
                                                "No se encontraron registros con \"$searchQuery\"."
                                            } else {
                                                "Llena el formulario y pulsa Agregar, o toca un título para editarlo."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                    }
                                }
                            }
                        } else {
                            itemsIndexed(
                                items = displayedRows,
                                key = { _, row -> row.id },
                            ) { rIdx, row ->
                                val isLinkedRow = row.id == activeRowId
                                val rowBg = if (isLinkedRow) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surface
                                }

                                Row(
                                    modifier = Modifier.background(rowBg),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(rowNumWidth)
                                            .defaultMinSize(minHeight = 48.dp)
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                                            .clickable { onSelectRowToForm(row.id) }
                                            .padding(vertical = 8.dp)
                                            .testTag("row_selector_$rIdx"),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = "${rIdx + 1}",
                                            fontFamily = JetBrainsMonoFamily,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isLinkedRow) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                        )
                                    }

                                    table.columns.forEachIndexed { cIdx, col ->
                                        val value = row.cells[col.id].orEmpty()
                                        val autoWrap = table.wrapText || value.length > 26
                                        Box(
                                            modifier = Modifier
                                                .width(columnWidths[cIdx])
                                                .defaultMinSize(minHeight = 48.dp)
                                                .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                                                .clickable {
                                                    onOpenCellEditor(
                                                        CellEditTarget(
                                                            rowId = row.id,
                                                            rowIndex = rIdx,
                                                            columnId = col.id,
                                                            columnName = col.name,
                                                            columnLetter = excelColumnLetter(cIdx),
                                                            columnType = col.type,
                                                            initialValue = value,
                                                        )
                                                    )
                                                }
                                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                                .testTag("cell_${rIdx}_${cIdx}"),
                                            contentAlignment = cellBoxAlignment,
                                        ) {
                                            Text(
                                                text = value,
                                                style = MaterialTheme.typography.bodyMedium,
                                                textAlign = cellTextAlign,
                                                maxLines = if (autoWrap) 5 else 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier
                                            .width(actionColWidth)
                                            .defaultMinSize(minHeight = 48.dp)
                                            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        IconButton(
                                            onClick = { onSelectRowToForm(row.id) },
                                            modifier = Modifier.size(30.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Edit,
                                                contentDescription = "Editar fila en formulario",
                                                modifier = Modifier.size(16.dp),
                                                tint = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                        IconButton(
                                            onClick = { onDeleteRow(row.id) },
                                            modifier = Modifier
                                                .size(30.dp)
                                                .testTag("delete_row_$rIdx"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.DeleteOutline,
                                                contentDescription = stringResource(R.string.cd_delete_row),
                                                modifier = Modifier.size(16.dp),
                                                tint = MaterialTheme.colorScheme.error,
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
    }

    if (editingCell != null) {
        CellEditDialog(
            target = editingCell,
            onDismiss = onDismissCellEditor,
            onConfirm = { newVal ->
                onSaveCellEdit(editingCell.rowId, editingCell.columnId, newVal)
            },
        )
    }

    if (editingHeader != null) {
        HeaderEditDialog(
            target = editingHeader,
            onDismiss = onDismissHeaderEditor,
            onConfirm = { newTitle ->
                onSaveHeaderEdit(editingHeader, newTitle)
            },
        )
    }
}

@Composable
private fun GridHeaderCell(
    text: String,
    width: androidx.compose.ui.unit.Dp,
    isMono: Boolean,
    isColumnTitle: Boolean = false,
    boxAlignment: Alignment,
    textAlign: TextAlign,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .width(width)
            .height(if (isColumnTitle) 42.dp else 28.dp)
            .border(0.5.dp, MaterialTheme.colorScheme.outline)
            .padding(horizontal = 8.dp),
        contentAlignment = boxAlignment,
    ) {
        Text(
            text = text,
            fontFamily = if (isMono) JetBrainsMonoFamily else MaterialTheme.typography.titleSmall.fontFamily,
            style = if (isColumnTitle) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = textAlign,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun CellEditDialog(
    target: CellEditTarget,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var text by remember(target) { mutableStateOf(target.initialValue) }
    val keyboardType = when (target.columnType) {
        ColumnType.NUMBER -> KeyboardType.Number
        ColumnType.DECIMAL -> KeyboardType.Decimal
        ColumnType.EMAIL -> KeyboardType.Email
        else -> KeyboardType.Text
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = "Celda ${target.columnLetter}${target.rowIndex + 2} · ${target.columnName}",
                style = MaterialTheme.typography.titleMedium,
            )
        },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("Valor de la celda") },
                singleLine = false,
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("cell_dialog_input"),
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(text) },
                modifier = Modifier.testTag("cell_dialog_save"),
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        },
    )
}

@Composable
private fun HeaderEditDialog(
    target: HeaderEditTarget,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var title by remember(target) { mutableStateOf(target.initialName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = "Editar título de columna ${target.columnLetter}",
                style = MaterialTheme.typography.titleMedium,
            )
        },
        text = {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Título de columna") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("header_dialog_input"),
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(title) },
                modifier = Modifier.testTag("header_dialog_save"),
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        },
    )
}
