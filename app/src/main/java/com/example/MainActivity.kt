package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.TableView
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.AppTab
import com.example.ui.MainViewModel
import com.example.ui.components.TableSelectorBar
import com.example.ui.screens.DesignerScreen
import com.example.ui.screens.ExcelTableScreen
import com.example.ui.screens.FormScreen
import com.example.ui.screens.WebCodeScreen
import com.example.ui.theme.TablaFormTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TablaFormTheme(darkTheme = false) {
                TablaFormApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TablaFormApp(
    viewModel: MainViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    if (state.selectedTab != AppTab.FORM) {
        BackHandler {
            viewModel.selectTab(AppTab.FORM)
        }
    }

    val xlsxSaveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        )
    ) { uri ->
        if (uri != null) {
            val out = context.contentResolver.openOutputStream(uri)
            if (out != null) {
                viewModel.exportXlsxToStream(out)
            } else {
                viewModel.showMessage("No se pudo abrir la ubicación elegida.")
            }
        }
    }

    val csvSaveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            val out = context.contentResolver.openOutputStream(uri)
            if (out != null) {
                viewModel.exportCsvToStream(out)
            } else {
                viewModel.showMessage("No se pudo abrir la ubicación elegida.")
            }
        }
    }

    val htmlSaveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/html")
    ) { uri ->
        if (uri != null) {
            val out = context.contentResolver.openOutputStream(uri)
            if (out != null) {
                viewModel.exportHtmlToStream(out)
            } else {
                viewModel.showMessage("No se pudo abrir la ubicación elegida.")
            }
        }
    }

    fun launchShareXlsx() {
        scope.launch {
            runCatching {
                val uri = viewModel.createShareXlsxUri()
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, "Compartir archivo Excel"))
            }.onFailure {
                viewModel.showMessage("Error al compartir el archivo Excel.")
            }
        }
    }

    fun launchShareHtml() {
        scope.launch {
            runCatching {
                val uri = viewModel.createShareHtmlUri()
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/html"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, "Compartir página HTML"))
            }.onFailure {
                viewModel.showMessage("Error al compartir el archivo HTML.")
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 700.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                CenterAlignedTopAppBar(
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .background(
                                        color = MaterialTheme.colorScheme.primary,
                                        shape = RoundedCornerShape(8.dp),
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.TableView,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.app_name),
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { xlsxSaveLauncher.launch("EXCELFACIL_Excel.xlsx") },
                            modifier = Modifier.testTag("topbar_export_xlsx"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Download,
                                contentDescription = stringResource(R.string.cd_export_xlsx),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    },
                )
            },
            bottomBar = {
                Column(
                    modifier = Modifier.background(MaterialTheme.colorScheme.surface)
                ) {
                    if (!useNavRail) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                            AppTab.entries.forEach { tab ->
                                val selected = state.selectedTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab) },
                                    modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurface,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurface,
                                    ),
                                    icon = {
                                        Icon(
                                            imageVector = tabIcon(tab, selected),
                                            contentDescription = tab.label,
                                        )
                                    },
                                    label = { Text(tab.label) },
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        text = "Desarrollado por Alfredo Belandria",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(vertical = 4.dp),
                    )
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = state.selectedTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}"),
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurface,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurface,
                                ),
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label) },
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    if (state.selectedTab != AppTab.WEB && state.tables.isNotEmpty()) {
                        TableSelectorBar(
                            tables = state.tables,
                            activeTableId = state.activeTable?.id,
                            onSelectTable = viewModel::selectTable,
                            onAddTable = viewModel::addNewTable,
                        )
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        when (state.selectedTab) {
                            AppTab.FORM -> FormScreen(
                                table = state.activeTable,
                                formMode = state.formMode,
                                stepIndex = state.stepIndex,
                                activeRowId = state.activeRowId,
                                draftCells = state.draftCells,
                                onFormModeChange = viewModel::setFormMode,
                                onStepSelect = viewModel::setStepIndex,
                                onPrevStep = viewModel::prevStep,
                                onNextStep = viewModel::nextStep,
                                onStartNewRow = viewModel::startNewRow,
                                onFieldChange = viewModel::onFormFieldChanged,
                                onSubmitRow = viewModel::submitFormRow,
                                onOpenExcelTab = { viewModel.selectTab(AppTab.EXCEL) },
                                onOpenDesignerTab = { viewModel.selectTab(AppTab.DESIGNER) },
                            )

                            AppTab.EXCEL -> ExcelTableScreen(
                                table = state.activeTable,
                                totalTablesCount = state.tables.size,
                                activeRowId = state.activeRowId,
                                editingCell = state.editingCell,
                                editingHeader = state.editingHeader,
                                searchQuery = state.searchQuery,
                                sortColumnId = state.sortColumnId,
                                sortAscending = state.sortAscending,
                                onAddEmptyRow = viewModel::addEmptyRow,
                                onSelectRowToForm = { rowId ->
                                    viewModel.loadRowIntoForm(rowId, switchToForm = true)
                                },
                                onDeleteRow = viewModel::deleteRow,
                                onOpenCellEditor = viewModel::openCellEditor,
                                onDismissCellEditor = viewModel::dismissCellEditor,
                                onSaveCellEdit = viewModel::saveDirectCellEdit,
                                onOpenHeaderEditor = viewModel::openHeaderEditor,
                                onDismissHeaderEditor = viewModel::dismissHeaderEditor,
                                onSaveHeaderEdit = viewModel::saveDirectHeaderEdit,
                                onSetAlignment = viewModel::setTableAlignment,
                                onSetWrapText = viewModel::setTableWrapText,
                                onSearchQueryChange = viewModel::setSearchQuery,
                                onSelectSortColumn = viewModel::selectSortColumn,
                                onExportXlsx = { xlsxSaveLauncher.launch("EXCELFACIL_Excel.xlsx") },
                                onShareXlsx = ::launchShareXlsx,
                                onExportCsv = {
                                    val name = state.activeTable?.name?.ifBlank { "tabla" } ?: "tabla"
                                    csvSaveLauncher.launch("$name.csv")
                                },
                            )

                            AppTab.DESIGNER -> DesignerScreen(
                                tables = state.tables,
                                activeTable = state.activeTable,
                                onSetTableCount = viewModel::setTableCount,
                                onRenameActiveTable = viewModel::renameActiveTable,
                                onDeleteTable = viewModel::deleteTable,
                                onSetColumnCount = viewModel::setColumnCount,
                                onSetAlignment = viewModel::setTableAlignment,
                                onSetWrapText = viewModel::setTableWrapText,
                                onAddColumn = viewModel::addColumn,
                                onUpdateColumn = { col, name, type ->
                                    viewModel.updateColumn(col.id, name, type, col.position)
                                },
                                onMoveColumn = viewModel::moveColumn,
                                onDeleteColumn = viewModel::deleteColumn,
                                onClearTableRows = viewModel::clearActiveTableRows,
                            )

                            AppTab.WEB -> WebCodeScreen(
                                htmlCode = state.webHtmlCode,
                                onSaveHtml = { htmlSaveLauncher.launch("disenador_tabla_excel.html") },
                                onShareHtml = ::launchShareHtml,
                                onCopiedMessage = viewModel::showMessage,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun tabIcon(tab: AppTab, selected: Boolean) = when (tab) {
    AppTab.FORM -> if (selected) Icons.Filled.Description else Icons.Outlined.Description
    AppTab.EXCEL -> if (selected) Icons.Filled.TableView else Icons.Outlined.TableView
    AppTab.DESIGNER -> if (selected) Icons.Filled.Tune else Icons.Outlined.Tune
    AppTab.WEB -> if (selected) Icons.Filled.Code else Icons.Outlined.Code
}
