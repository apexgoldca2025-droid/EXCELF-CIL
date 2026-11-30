package com.example

import com.example.data.CellAlignment
import com.example.data.ColumnDef
import com.example.data.ColumnType
import com.example.data.RowData
import com.example.data.SpreadsheetTable
import com.example.data.excelColumnLetter
import com.example.export.ExcelExporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream

class ExcelExporterTest {

    @Test
    fun excelColumnLetter_mapsExpectedLetters() {
        assertEquals("A", excelColumnLetter(0))
        assertEquals("B", excelColumnLetter(1))
        assertEquals("Z", excelColumnLetter(25))
        assertEquals("AA", excelColumnLetter(26))
    }

    @Test
    fun writeXlsx_producesValidMultiSheetArchiveWithUppercaseHeadersBordersAndAutoWrap() {
        val tables = listOf(
            SpreadsheetTable(
                id = 1L,
                name = "Clientes",
                position = 0,
                columns = listOf(
                    ColumnDef(10L, 1L, "Nombre", ColumnType.TEXT, 0),
                    ColumnDef(11L, 1L, "Correo", ColumnType.EMAIL, 1),
                    ColumnDef(12L, 1L, "Observaciones", ColumnType.TEXT, 2),
                ),
                rows = listOf(
                    RowData(
                        id = 100L,
                        tableId = 1L,
                        position = 0,
                        cells = mapOf(
                            10L to "Ana",
                            11L to "ana.belandria@empresa.com",
                            12L to "Este es un comentario muy largo para verificar que se ajusta el texto sin ensanchar la columna demasiado",
                        ),
                    )
                ),
                alignment = CellAlignment.CENTER,
                wrapText = false,
            ),
            SpreadsheetTable(
                id = 2L,
                name = "Inventario",
                position = 1,
                columns = listOf(
                    ColumnDef(20L, 2L, "Producto", ColumnType.TEXT, 0),
                    ColumnDef(21L, 2L, "Cantidad", ColumnType.NUMBER, 1),
                ),
                rows = emptyList(),
            ),
        )

        val out = ByteArrayOutputStream()
        ExcelExporter.writeXlsx(tables, out)
        val bytes = out.toByteArray()
        assertTrue(bytes.isNotEmpty())

        val entries = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                entries[entry.name] = zis.readBytes().toString(Charsets.UTF_8)
                entry = zis.nextEntry
            }
        }

        assertTrue(entries.containsKey("[Content_Types].xml"))
        assertTrue(entries.containsKey("xl/workbook.xml"))
        assertTrue(entries.containsKey("xl/worksheets/sheet1.xml"))
        assertTrue(entries.containsKey("xl/worksheets/sheet2.xml"))

        val sheet1 = entries["xl/worksheets/sheet1.xml"].orEmpty()
        assertTrue(sheet1.contains("NOMBRE"))
        assertTrue(sheet1.contains("CORREO"))
        assertTrue(sheet1.contains("ana.belandria@empresa.com"))
        // Long text triggers wrapped bordered center style s="8", short text uses s="5"
        assertTrue(sheet1.contains("""s="5""""))
        assertTrue(sheet1.contains("""s="8""""))
        // Email width = 25 + 4 = 29; long comment capped at 36
        assertTrue(sheet1.contains("""width="29""""))
        assertTrue(sheet1.contains("""width="36""""))
    }

    @Test
    fun writeCsv_writesUtf8BomAndUppercaseHeaders() {
        val table = SpreadsheetTable(
            id = 1L,
            name = "Registro",
            position = 0,
            columns = listOf(
                ColumnDef(1L, 1L, "Nombre", ColumnType.TEXT, 0),
                ColumnDef(2L, 1L, "Apellido", ColumnType.TEXT, 1),
            ),
            rows = listOf(
                RowData(10L, 1L, 0, mapOf(1L to "José", 2L to "Pérez"))
            ),
        )

        val out = ByteArrayOutputStream()
        ExcelExporter.writeCsv(table, out)
        val csv = out.toString(Charsets.UTF_8.name())
        assertTrue(csv.startsWith("\uFEFF"))
        assertTrue(csv.contains("\"NOMBRE\",\"APELLIDO\""))
        assertTrue(csv.contains("\"José\",\"Pérez\""))
    }
}
