package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.CellAlignment
import com.example.data.ColumnType
import com.example.data.SpreadsheetRepository
import com.example.data.SpreadsheetTable
import com.example.export.ExcelExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.OutputStream

enum class AppTab(val label: String) {
    FORM("Formulario"),
    EXCEL("Tabla Excel"),
    DESIGNER("Diseñador"),
    WEB("Web HTML"),
}

enum class FormMode(val label: String) {
    ALL_FIELDS("Todos"),
    STEP_BY_STEP("Paso a paso"),
}

data class CellEditTarget(
    val rowId: Long,
    val rowIndex: Int,
    val columnId: Long,
    val columnName: String,
    val columnLetter: String,
    val columnType: ColumnType,
    val initialValue: String,
)

data class HeaderEditTarget(
    val columnId: Long,
    val columnLetter: String,
    val columnType: ColumnType,
    val position: Int,
    val initialName: String,
)

data class MainUiState(
    val isLoading: Boolean = true,
    val tables: List<SpreadsheetTable> = emptyList(),
    val activeTable: SpreadsheetTable? = null,
    val selectedTab: AppTab = AppTab.FORM,
    val formMode: FormMode = FormMode.ALL_FIELDS,
    val stepIndex: Int = 0,
    val activeRowId: Long? = null,
    val draftCells: Map<Long, String> = emptyMap(),
    val editingCell: CellEditTarget? = null,
    val editingHeader: HeaderEditTarget? = null,
    val searchQuery: String = "",
    val sortColumnId: Long? = null,
    val sortAscending: Boolean = true,
    val webHtmlCode: String = "",
    val snackbarMessage: String? = null,
)

private data class LocalNavState(
    val activeTableId: Long? = null,
    val selectedTab: AppTab = AppTab.FORM,
    val formMode: FormMode = FormMode.ALL_FIELDS,
    val stepIndex: Int = 0,
    val activeRowId: Long? = null,
    val draftCells: Map<Long, String> = emptyMap(),
    val editingCell: CellEditTarget? = null,
    val editingHeader: HeaderEditTarget? = null,
    val searchQuery: String = "",
    val sortColumnId: Long? = null,
    val sortAscending: Boolean = true,
    val webHtmlCode: String = "",
    val snackbarMessage: String? = null,
    val isInitialized: Boolean = false,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SpreadsheetRepository(
        AppDatabase.getInstance(application).spreadsheetDao()
    )

    private val localState = MutableStateFlow(LocalNavState())
    private val cellSyncMutex = Mutex()

    val uiState: StateFlow<MainUiState> = combine(
        repository.tablesFlow,
        localState,
    ) { tables, local ->
        val activeTable = tables.firstOrNull { it.id == local.activeTableId } ?: tables.firstOrNull()
        val safeStepIndex = if (activeTable != null && activeTable.columns.isNotEmpty()) {
            local.stepIndex.coerceIn(0, activeTable.columns.lastIndex)
        } else {
            0
        }
        val activeRowExists = activeTable?.rows?.any { it.id == local.activeRowId } == true
        val effectiveRowId = if (activeRowExists) local.activeRowId else null
        val sortColValid = activeTable?.columns?.any { it.id == local.sortColumnId } == true

        MainUiState(
            isLoading = !local.isInitialized && tables.isEmpty(),
            tables = tables,
            activeTable = activeTable,
            selectedTab = local.selectedTab,
            formMode = local.formMode,
            stepIndex = safeStepIndex,
            activeRowId = effectiveRowId,
            draftCells = local.draftCells,
            editingCell = local.editingCell,
            editingHeader = local.editingHeader,
            searchQuery = local.searchQuery,
            sortColumnId = if (sortColValid) local.sortColumnId else null,
            sortAscending = local.sortAscending,
            webHtmlCode = local.webHtmlCode,
            snackbarMessage = local.snackbarMessage,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainUiState(),
    )

    init {
        viewModelScope.launch {
            repository.ensureInitialData()
            val html = withContext(Dispatchers.IO) {
                runCatching {
                    getApplication<Application>().assets.open("web_designer.html")
                        .bufferedReader()
                        .use { it.readText() }
                }.getOrDefault("")
            }
            localState.update { it.copy(isInitialized = true, webHtmlCode = html) }
        }
    }

    fun selectTab(tab: AppTab) {
        localState.update { it.copy(selectedTab = tab) }
    }

    fun selectTable(tableId: Long) {
        localState.update {
            it.copy(
                activeTableId = tableId,
                activeRowId = null,
                draftCells = emptyMap(),
                stepIndex = 0,
                searchQuery = "",
                sortColumnId = null,
            )
        }
    }

    fun setFormMode(mode: FormMode) {
        localState.update { it.copy(formMode = mode) }
    }

    fun setStepIndex(index: Int) {
        localState.update { it.copy(stepIndex = index.coerceAtLeast(0)) }
    }

    fun nextStep() {
        val cols = uiState.value.activeTable?.columns ?: return
        if (cols.isEmpty()) return
        val current = uiState.value.stepIndex
        if (current < cols.lastIndex) {
            localState.update { it.copy(stepIndex = current + 1) }
        }
    }

    fun prevStep() {
        val current = uiState.value.stepIndex
        if (current > 0) {
            localState.update { it.copy(stepIndex = current - 1) }
        }
    }

    fun startNewRow() {
        localState.update {
            it.copy(
                activeRowId = null,
                draftCells = emptyMap(),
                stepIndex = 0,
            )
        }
    }

    fun loadRowIntoForm(rowId: Long, switchToForm: Boolean = false) {
        val table = uiState.value.activeTable ?: return
        val row = table.rows.firstOrNull { it.id == rowId } ?: return
        localState.update {
            it.copy(
                activeRowId = row.id,
                draftCells = row.cells,
                selectedTab = if (switchToForm) AppTab.FORM else it.selectedTab,
            )
        }
    }

    fun onFormFieldChanged(columnId: Long, value: String) {
        val updatedDraft = localState.value.draftCells.toMutableMap().apply {
            this[columnId] = value
        }
        localState.update { it.copy(draftCells = updatedDraft) }

        val editingRowId = localState.value.activeRowId
        if (editingRowId != null) {
            viewModelScope.launch {
                cellSyncMutex.withLock {
                    repository.updateCell(editingRowId, columnId, value)
                }
            }
        }
    }

    fun submitFormRow() {
        val table = uiState.value.activeTable ?: return
        val draft = localState.value.draftCells

        val nonEmptyCells = LinkedHashMap<Long, String>()
        table.columns.forEach { col ->
            val raw = draft[col.id].orEmpty()
            if (raw.isNotBlank()) {
                nonEmptyCells[col.id] = raw
            }
        }

        if (nonEmptyCells.isEmpty() && localState.value.activeRowId == null) {
            showMessage("Escribe al menos un dato para agregar a la tabla.")
            return
        }

        val currentEditingRowId = localState.value.activeRowId
        localState.update {
            it.copy(
                activeRowId = null,
                draftCells = emptyMap(),
                stepIndex = 0,
            )
        }

        viewModelScope.launch {
            cellSyncMutex.withLock {
                if (currentEditingRowId == null) {
                    repository.createRow(table.id, nonEmptyCells)
                    showMessage("Datos agregados ordenadamente a la tabla Excel.")
                } else {
                    nonEmptyCells.forEach { (colId, value) ->
                        repository.updateCell(currentEditingRowId, colId, value)
                    }
                    showMessage("Fila actualizada. Formulario listo para un nuevo registro.")
                }
            }
        }
    }

    fun addEmptyRow() {
        val tableId = uiState.value.activeTable?.id ?: return
        viewModelScope.launch {
            cellSyncMutex.withLock {
                val createdId = repository.createRow(tableId)
                localState.update {
                    it.copy(
                        activeRowId = createdId,
                        draftCells = emptyMap(),
                    )
                }
            }
        }
    }

    fun deleteRow(rowId: Long) {
        viewModelScope.launch {
            cellSyncMutex.withLock {
                repository.deleteRow(rowId)
                if (localState.value.activeRowId == rowId) {
                    localState.update { it.copy(activeRowId = null, draftCells = emptyMap()) }
                }
            }
        }
    }

    fun openCellEditor(target: CellEditTarget) {
        localState.update { it.copy(editingCell = target) }
    }

    fun dismissCellEditor() {
        localState.update { it.copy(editingCell = null) }
    }

    fun saveDirectCellEdit(rowId: Long, columnId: Long, newValue: String) {
        localState.update { state ->
            val updatedDraft = if (state.activeRowId == rowId) {
                state.draftCells.toMutableMap().apply { this[columnId] = newValue }
            } else {
                state.draftCells
            }
            state.copy(editingCell = null, draftCells = updatedDraft)
        }
        viewModelScope.launch {
            cellSyncMutex.withLock {
                repository.updateCell(rowId, columnId, newValue)
            }
        }
    }

    fun openHeaderEditor(target: HeaderEditTarget) {
        localState.update { it.copy(editingHeader = target) }
    }

    fun dismissHeaderEditor() {
        localState.update { it.copy(editingHeader = null) }
    }

    fun saveDirectHeaderEdit(target: HeaderEditTarget, newName: String) {
        val tableId = uiState.value.activeTable?.id ?: return
        localState.update { it.copy(editingHeader = null) }
        viewModelScope.launch {
            repository.updateColumn(
                columnId = target.columnId,
                name = newName.ifBlank { "Columna" },
                type = target.columnType,
                tableId = tableId,
                position = target.position,
            )
            showMessage("Título de columna guardado en la tabla.")
        }
    }

    // Table Formatting & Database Search / Sort
    fun setTableAlignment(alignment: CellAlignment) {
        val tableId = uiState.value.activeTable?.id ?: return
        viewModelScope.launch {
            repository.updateTableAlignment(tableId, alignment)
        }
    }

    fun setTableWrapText(wrapText: Boolean) {
        val tableId = uiState.value.activeTable?.id ?: return
        viewModelScope.launch {
            repository.updateTableWrapText(tableId, wrapText)
        }
    }

    fun setSearchQuery(query: String) {
        localState.update { it.copy(searchQuery = query) }
    }

    fun selectSortColumn(columnId: Long?) {
        localState.update { current ->
            if (columnId == null) {
                current.copy(sortColumnId = null, sortAscending = true)
            } else if (current.sortColumnId == columnId) {
                current.copy(sortAscending = !current.sortAscending)
            } else {
                current.copy(sortColumnId = columnId, sortAscending = true)
            }
        }
    }

    // Designer operations
    fun setTableCount(count: Int) {
        viewModelScope.launch {
            repository.setTableCount(count)
        }
    }

    fun addNewTable() {
        viewModelScope.launch {
            val newId = repository.addTable()
            selectTable(newId)
        }
    }

    fun deleteTable(tableId: Long) {
        viewModelScope.launch {
            repository.deleteTable(tableId)
        }
    }

    fun renameActiveTable(name: String) {
        val tableId = uiState.value.activeTable?.id ?: return
        viewModelScope.launch {
            repository.renameTable(tableId, name)
        }
    }

    fun setColumnCount(count: Int) {
        val tableId = uiState.value.activeTable?.id ?: return
        viewModelScope.launch {
            repository.setColumnCount(tableId, count)
        }
    }

    fun addColumn(name: String, type: ColumnType) {
        val tableId = uiState.value.activeTable?.id ?: return
        viewModelScope.launch {
            repository.addColumn(tableId, name, type)
        }
    }

    fun updateColumn(columnId: Long, name: String, type: ColumnType, position: Int) {
        val tableId = uiState.value.activeTable?.id ?: return
        viewModelScope.launch {
            repository.updateColumn(columnId, name, type, tableId, position)
        }
    }

    fun moveColumn(columnId: Long, delta: Int) {
        val tableId = uiState.value.activeTable?.id ?: return
        viewModelScope.launch {
            repository.moveColumn(tableId, columnId, delta)
        }
    }

    fun deleteColumn(columnId: Long) {
        val tableId = uiState.value.activeTable?.id ?: return
        viewModelScope.launch {
            repository.deleteColumn(tableId, columnId)
        }
    }

    fun clearActiveTableRows() {
        val tableId = uiState.value.activeTable?.id ?: return
        viewModelScope.launch {
            cellSyncMutex.withLock {
                repository.clearTableRows(tableId)
                localState.update {
                    it.copy(
                        activeRowId = null,
                        draftCells = emptyMap(),
                        snackbarMessage = "Filas eliminadas de la tabla.",
                    )
                }
            }
        }
    }

    // Export operations
    fun exportXlsxToStream(outputStream: OutputStream) {
        val tables = uiState.value.tables
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching { ExcelExporter.writeXlsx(tables, outputStream) }
            }
            if (result.isSuccess) {
                showMessage("Archivo Excel (.xlsx) guardado correctamente.")
            } else {
                showMessage("No se pudo guardar el archivo Excel.")
            }
        }
    }

    fun exportCsvToStream(outputStream: OutputStream) {
        val table = uiState.value.activeTable ?: return
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching { ExcelExporter.writeCsv(table, outputStream) }
            }
            if (result.isSuccess) {
                showMessage("Archivo CSV guardado correctamente.")
            } else {
                showMessage("No se pudo guardar el archivo CSV.")
            }
        }
    }

    fun exportHtmlToStream(outputStream: OutputStream) {
        val html = uiState.value.webHtmlCode
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    outputStream.bufferedWriter().use { it.write(html) }
                }
            }
            if (result.isSuccess) {
                showMessage("Página web HTML guardada correctamente.")
            } else {
                showMessage("No se pudo guardar el archivo HTML.")
            }
        }
    }

    suspend fun createShareXlsxUri(): Uri {
        val tables = uiState.value.tables
        val context = getApplication<Application>()
        return withContext(Dispatchers.IO) {
            ExcelExporter.createShareUri(context, "EXCELFACIL_Tablas.xlsx") { out ->
                ExcelExporter.writeXlsx(tables, out)
            }
        }
    }

    suspend fun createShareHtmlUri(): Uri {
        val html = uiState.value.webHtmlCode
        val context = getApplication<Application>()
        return withContext(Dispatchers.IO) {
            ExcelExporter.createShareUri(context, "disenador_tabla_excel.html") { out ->
                out.bufferedWriter().use { it.write(html) }
            }
        }
    }

    fun showMessage(message: String) {
        localState.update { it.copy(snackbarMessage = message) }
    }

    fun clearMessage() {
        localState.update { it.copy(snackbarMessage = null) }
    }
}
