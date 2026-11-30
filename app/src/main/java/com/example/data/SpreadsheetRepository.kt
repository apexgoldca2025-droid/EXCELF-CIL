package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class SpreadsheetRepository(private val dao: SpreadsheetDao) {

    val tablesFlow: Flow<List<SpreadsheetTable>> = combine(
        dao.observeTables(),
        dao.observeColumns(),
        dao.observeRows(),
    ) { tables, columns, rows ->
        val columnsByTable = columns.groupBy { it.tableId }
        val rowsByTable = rows.groupBy { it.tableId }

        tables.map { table ->
            val mappedCols = (columnsByTable[table.id] ?: emptyList())
                .sortedWith(compareBy<ColumnEntity> { it.position }.thenBy { it.id })
                .map { col ->
                    ColumnDef(
                        id = col.id,
                        tableId = col.tableId,
                        name = col.name,
                        type = runCatching { ColumnType.valueOf(col.type) }.getOrDefault(ColumnType.TEXT),
                        position = col.position,
                    )
                }

            val mappedRows = (rowsByTable[table.id] ?: emptyList())
                .sortedWith(compareBy<RowEntity> { it.position }.thenBy { it.id })
                .map { row ->
                    RowData(
                        id = row.id,
                        tableId = row.tableId,
                        position = row.position,
                        cells = CellsSerializer.decode(row.cellsJson),
                    )
                }

            SpreadsheetTable(
                id = table.id,
                name = table.name,
                position = table.position,
                columns = mappedCols,
                rows = mappedRows,
                alignment = runCatching { CellAlignment.valueOf(table.alignment) }
                    .getOrDefault(CellAlignment.LEFT),
                wrapText = table.wrapText,
            )
        }
    }

    suspend fun ensureInitialData() {
        if (dao.getTableCount() == 0) {
            createTableWithDefaultColumns("Tabla 1", 0)
        }
    }

    private suspend fun createTableWithDefaultColumns(name: String, position: Int): Long {
        val tableId = dao.insertTable(TableEntity(name = name, position = position))
        dao.insertColumns(
            listOf(
                ColumnEntity(tableId = tableId, name = "Nombre", type = ColumnType.TEXT.name, position = 0),
                ColumnEntity(tableId = tableId, name = "Apellido", type = ColumnType.TEXT.name, position = 1),
                ColumnEntity(tableId = tableId, name = "Valor", type = ColumnType.TEXT.name, position = 2),
            )
        )
        return tableId
    }

    suspend fun setTableCount(requestedCount: Int) {
        val target = requestedCount.coerceIn(1, 20)
        val current = dao.getTablesSync()
        if (current.size < target) {
            for (i in current.size until target) {
                createTableWithDefaultColumns("Tabla ${i + 1}", i)
            }
        } else if (current.size > target) {
            val toDelete = current.drop(target)
            toDelete.forEach { dao.deleteTableById(it.id) }
        }
    }

    suspend fun addTable(name: String? = null): Long {
        val current = dao.getTablesSync()
        val nextPos = (current.maxOfOrNull { it.position } ?: -1) + 1
        val finalName = name?.takeIf { it.isNotBlank() } ?: "Tabla ${current.size + 1}"
        return createTableWithDefaultColumns(finalName, nextPos)
    }

    suspend fun deleteTable(tableId: Long) {
        val current = dao.getTablesSync()
        if (current.size <= 1) return
        dao.deleteTableById(tableId)
    }

    suspend fun renameTable(tableId: Long, newName: String) {
        dao.renameTable(tableId, newName.ifBlank { "Tabla" })
    }

    suspend fun updateTableAlignment(tableId: Long, alignment: CellAlignment) {
        dao.updateTableAlignment(tableId, alignment.name)
    }

    suspend fun updateTableWrapText(tableId: Long, wrapText: Boolean) {
        dao.updateTableWrapText(tableId, wrapText)
    }

    suspend fun setColumnCount(tableId: Long, requestedCount: Int) {
        val target = requestedCount.coerceIn(1, 25)
        val current = dao.getColumnsForTableSync(tableId)
        if (current.size < target) {
            for (i in current.size until target) {
                dao.insertColumn(
                    ColumnEntity(
                        tableId = tableId,
                        name = "Cuadro ${i + 1}",
                        type = ColumnType.TEXT.name,
                        position = i,
                    )
                )
            }
        } else if (current.size > target) {
            val toDelete = current.drop(target)
            toDelete.forEach { dao.deleteColumnById(it.id) }
        }
    }

    suspend fun addColumn(tableId: Long, name: String, type: ColumnType) {
        val current = dao.getColumnsForTableSync(tableId)
        val nextPos = (current.maxOfOrNull { it.position } ?: -1) + 1
        dao.insertColumn(
            ColumnEntity(
                tableId = tableId,
                name = name.ifBlank { "Campo ${current.size + 1}" },
                type = type.name,
                position = nextPos,
            )
        )
    }

    suspend fun updateColumn(columnId: Long, name: String, type: ColumnType, tableId: Long, position: Int) {
        dao.updateColumn(
            ColumnEntity(
                id = columnId,
                tableId = tableId,
                name = name,
                type = type.name,
                position = position,
            )
        )
    }

    suspend fun moveColumn(tableId: Long, columnId: Long, delta: Int) {
        val cols = dao.getColumnsForTableSync(tableId).toMutableList()
        val index = cols.indexOfFirst { it.id == columnId }
        val targetIndex = index + delta
        if (index == -1 || targetIndex !in cols.indices) return
        val item = cols.removeAt(index)
        cols.add(targetIndex, item)
        cols.forEachIndexed { pos, col ->
            dao.updateColumn(col.copy(position = pos))
        }
    }

    suspend fun deleteColumn(tableId: Long, columnId: Long) {
        val cols = dao.getColumnsForTableSync(tableId)
        if (cols.size <= 1) return
        dao.deleteColumnById(columnId)
    }

    suspend fun createRow(tableId: Long, initialCells: Map<Long, String> = emptyMap()): Long {
        val rows = dao.getRowsForTableSync(tableId)
        val nextPos = (rows.maxOfOrNull { it.position } ?: -1) + 1
        return dao.insertRow(
            RowEntity(
                tableId = tableId,
                position = nextPos,
                cellsJson = CellsSerializer.encode(initialCells),
            )
        )
    }

    suspend fun updateCell(rowId: Long, columnId: Long, value: String) {
        val row = dao.getRowByIdSync(rowId) ?: return
        val map = CellsSerializer.decode(row.cellsJson).toMutableMap()
        map[columnId] = value
        dao.updateRow(row.copy(cellsJson = CellsSerializer.encode(map)))
    }

    suspend fun deleteRow(rowId: Long) {
        dao.deleteRowById(rowId)
    }

    suspend fun clearTableRows(tableId: Long) {
        dao.deleteRowsForTable(tableId)
    }
}
