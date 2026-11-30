package com.example.export

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.CellAlignment
import com.example.data.ColumnType
import com.example.data.SpreadsheetTable
import com.example.data.excelColumnLetter
import java.io.File
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object ExcelExporter {

    private const val MIN_COL_WIDTH = 14
    private const val MAX_COL_WIDTH = 36

    fun writeXlsx(tables: List<SpreadsheetTable>, outputStream: OutputStream) {
        val safeTables = if (tables.isEmpty()) {
            listOf(SpreadsheetTable(1L, "Tabla 1", 0, emptyList(), emptyList()))
        } else {
            tables
        }

        val usedNames = HashSet<String>()
        val sheetNames = safeTables.mapIndexed { idx, table ->
            val sanitized = table.name
                .replace(Regex("[\\\\/?*\\[\\]:]"), " ")
                .trim()
                .ifEmpty { "Tabla ${idx + 1}" }
                .take(28)
            var candidate = sanitized
            var suffix = 2
            while (!usedNames.add(candidate.lowercase(Locale.ROOT))) {
                candidate = "${sanitized.take(25)}_$suffix"
                suffix++
            }
            candidate
        }

        ZipOutputStream(outputStream).use { zip ->
            writeZipEntry(zip, "[Content_Types].xml", buildContentTypesXml(safeTables.size))
            writeZipEntry(zip, "_rels/.rels", ROOT_RELS_XML)
            writeZipEntry(zip, "xl/workbook.xml", buildWorkbookXml(sheetNames))
            writeZipEntry(zip, "xl/_rels/workbook.xml.rels", buildWorkbookRelsXml(safeTables.size))
            writeZipEntry(zip, "xl/styles.xml", STYLES_XML)

            safeTables.forEachIndexed { idx, table ->
                writeZipEntry(zip, "xl/worksheets/sheet${idx + 1}.xml", buildWorksheetXml(table))
            }
        }
    }

    fun writeCsv(table: SpreadsheetTable, outputStream: OutputStream) {
        outputStream.bufferedWriter(StandardCharsets.UTF_8).use { writer ->
            writer.write("\uFEFF")
            writer.write(table.columns.joinToString(",") { csvEscape(it.name.uppercase(Locale.getDefault())) })
            writer.write("\r\n")
            table.rows.forEach { row ->
                val line = table.columns.joinToString(",") { col ->
                    csvEscape(row.cells[col.id].orEmpty())
                }
                writer.write(line)
                writer.write("\r\n")
            }
        }
    }

    fun createShareUri(
        context: Context,
        fileName: String,
        writer: (OutputStream) -> Unit,
    ): Uri {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, fileName)
        file.outputStream().use(writer)
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    private fun csvEscape(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    private fun writeZipEntry(zip: ZipOutputStream, path: String, content: String) {
        zip.putNextEntry(ZipEntry(path))
        zip.write(content.toByteArray(StandardCharsets.UTF_8))
        zip.closeEntry()
    }

    private fun xmlEscape(text: String): String {
        val sb = StringBuilder(text.length)
        for (ch in text) {
            when (ch) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '"' -> sb.append("&quot;")
                '\'' -> sb.append("&apos;")
                else -> if (ch.code >= 0x20 || ch == '\t' || ch == '\n' || ch == '\r') sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun buildContentTypesXml(sheetCount: Int): String {
        val overrides = (1..sheetCount).joinToString("\n") { idx ->
            """  <Override PartName="/xl/worksheets/sheet$idx.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>"""
        }
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
$overrides
</Types>"""
    }

    private fun buildWorkbookXml(sheetNames: List<String>): String {
        val sheets = sheetNames.mapIndexed { idx, name ->
            """    <sheet name="${xmlEscape(name)}" sheetId="${idx + 1}" r:id="rId${idx + 1}"/>"""
        }.joinToString("\n")
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
$sheets
  </sheets>
</workbook>"""
    }

    private fun buildWorkbookRelsXml(sheetCount: Int): String {
        val sheetRels = (1..sheetCount).joinToString("\n") { idx ->
            """  <Relationship Id="rId$idx" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet$idx.xml"/>"""
        }
        val styleRelId = sheetCount + 1
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
$sheetRels
  <Relationship Id="rId$styleRelId" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""
    }

    // Style IDs:
    // 0: empty cell (no border)
    // 1..3: Header (Bold, Uppercase, All Borders, Left/Center/Right, wrapText=1)
    // 4..6: Data with text (All Borders, Left/Center/Right, wrapText=0)
    // 7..9: Data with text (All Borders, Left/Center/Right, wrapText=1)
    private fun headerStyleId(alignment: CellAlignment): Int = when (alignment) {
        CellAlignment.LEFT -> 1
        CellAlignment.CENTER -> 2
        CellAlignment.RIGHT -> 3
    }

    private fun dataStyleId(alignment: CellAlignment, wrapText: Boolean): Int {
        val base = when (alignment) {
            CellAlignment.LEFT -> 4
            CellAlignment.CENTER -> 5
            CellAlignment.RIGHT -> 6
        }
        return if (wrapText) base + 3 else base
    }

    private fun buildWorksheetXml(table: SpreadsheetTable): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append('\n')
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        sb.append('\n')

        val colWidths = table.columns.map { col ->
            val headerLen = col.name.uppercase(Locale.getDefault()).length
            val maxDataLen = table.rows.maxOfOrNull { row ->
                row.cells[col.id].orEmpty()
                    .split('\n')
                    .maxOfOrNull { it.length } ?: 0
            } ?: 0
            (maxOf(headerLen, maxDataLen) + 4).coerceIn(MIN_COL_WIDTH, MAX_COL_WIDTH)
        }

        if (table.columns.isNotEmpty()) {
            sb.append("  <cols>\n")
            colWidths.forEachIndexed { idx, width ->
                sb.append("""    <col min="${idx + 1}" max="${idx + 1}" width="$width" customWidth="1"/>""")
                sb.append('\n')
            }
            sb.append("  </cols>\n")
        }

        val hStyle = headerStyleId(table.alignment)

        sb.append("  <sheetData>\n")
        if (table.columns.isNotEmpty()) {
            sb.append("""    <row r="1">""")
            table.columns.forEachIndexed { cIdx, col ->
                val ref = "${excelColumnLetter(cIdx)}1"
                val upperTitle = col.name.uppercase(Locale.getDefault())
                sb.append("""<c r="$ref" s="$hStyle" t="inlineStr"><is><t xml:space="preserve">${xmlEscape(upperTitle)}</t></is></c>""")
            }
            sb.append("</row>\n")
        }

        table.rows.forEachIndexed { rIdx, row ->
            val excelRow = rIdx + 2
            sb.append("""    <row r="$excelRow">""")
            table.columns.forEachIndexed { cIdx, col ->
                val ref = "${excelColumnLetter(cIdx)}$excelRow"
                val raw = row.cells[col.id].orEmpty()
                if (raw.isBlank()) {
                    sb.append("""<c r="$ref" s="0"/>""")
                } else {
                    val colWidth = colWidths.getOrElse(cIdx) { MAX_COL_WIDTH }
                    val needsWrap = table.wrapText || raw.length > (colWidth - 2) || raw.contains('\n')
                    val dStyle = dataStyleId(table.alignment, needsWrap)
                    val numeric = if (col.type == ColumnType.NUMBER || col.type == ColumnType.DECIMAL) {
                        raw.replace(",", ".").toDoubleOrNull()
                    } else {
                        null
                    }
                    if (numeric != null && numeric.isFinite()) {
                        sb.append("""<c r="$ref" s="$dStyle" t="n"><v>$numeric</v></c>""")
                    } else {
                        sb.append("""<c r="$ref" s="$dStyle" t="inlineStr"><is><t xml:space="preserve">${xmlEscape(raw)}</t></is></c>""")
                    }
                }
            }
            sb.append("</row>\n")
        }

        sb.append("  </sheetData>\n")
        sb.append("</worksheet>")
        return sb.toString()
    }

    private const val ROOT_RELS_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

    private const val STYLES_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="2">
    <font><sz val="11"/><color rgb="FF000000"/><name val="Arial"/></font>
    <font><b/><sz val="11"/><color rgb="FF000000"/><name val="Arial"/></font>
  </fonts>
  <fills count="3">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFE9F5EE"/></patternFill></fill>
  </fills>
  <borders count="2">
    <border><left/><right/><top/><bottom/><diagonal/></border>
    <border>
      <left style="thin"><color rgb="FF000000"/></left>
      <right style="thin"><color rgb="FF000000"/></right>
      <top style="thin"><color rgb="FF000000"/></top>
      <bottom style="thin"><color rgb="FF000000"/></bottom>
      <diagonal/>
    </border>
  </borders>
  <cellStyleXfs count="1">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0"/>
  </cellStyleXfs>
  <cellXfs count="10">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="left" vertical="center" wrapText="1"/></xf>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center" wrapText="1"/></xf>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center" wrapText="1"/></xf>
    <xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyBorder="1" applyAlignment="1"><alignment horizontal="left" vertical="center"/></xf>
    <xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
    <xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
    <xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyBorder="1" applyAlignment="1"><alignment horizontal="left" vertical="center" wrapText="1"/></xf>
    <xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center" wrapText="1"/></xf>
    <xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center" wrapText="1"/></xf>
  </cellXfs>
</styleSheet>"""
}
