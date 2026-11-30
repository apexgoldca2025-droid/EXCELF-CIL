package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import org.json.JSONObject

enum class ColumnType(val label: String) {
    TEXT("Texto"),
    NUMBER("Número"),
    DECIMAL("Decimal"),
    DATE("Fecha"),
    EMAIL("Correo"),
}

enum class CellAlignment(val label: String, val excelHorizontal: String) {
    LEFT("Izquierda", "left"),
    CENTER("Centrado", "center"),
    RIGHT("Derecha", "right"),
}

@Entity(tableName = "tables")
data class TableEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val position: Int,
    val alignment: String = CellAlignment.LEFT.name,
    val wrapText: Boolean = false,
)

@Entity(
    tableName = "columns",
    foreignKeys = [
        ForeignKey(
            entity = TableEntity::class,
            parentColumns = ["id"],
            childColumns = ["tableId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("tableId")],
)
data class ColumnEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tableId: Long,
    val name: String,
    val type: String = ColumnType.TEXT.name,
    val position: Int,
)

@Entity(
    tableName = "rows",
    foreignKeys = [
        ForeignKey(
            entity = TableEntity::class,
            parentColumns = ["id"],
            childColumns = ["tableId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("tableId")],
)
data class RowEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tableId: Long,
    val position: Int,
    val cellsJson: String = "{}",
)

data class ColumnDef(
    val id: Long,
    val tableId: Long,
    val name: String,
    val type: ColumnType,
    val position: Int,
)

data class RowData(
    val id: Long,
    val tableId: Long,
    val position: Int,
    val cells: Map<Long, String>,
)

data class SpreadsheetTable(
    val id: Long,
    val name: String,
    val position: Int,
    val columns: List<ColumnDef>,
    val rows: List<RowData>,
    val alignment: CellAlignment = CellAlignment.LEFT,
    val wrapText: Boolean = false,
)

object CellsSerializer {
    fun decode(json: String): Map<Long, String> {
        if (json.isBlank()) return emptyMap()
        return try {
            val obj = JSONObject(json)
            val result = LinkedHashMap<Long, String>(obj.length())
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val colId = key.toLongOrNull() ?: continue
                result[colId] = obj.optString(key, "")
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun encode(cells: Map<Long, String>): String {
        val obj = JSONObject()
        cells.forEach { (colId, value) ->
            obj.put(colId.toString(), value)
        }
        return obj.toString()
    }
}

fun excelColumnLetter(index: Int): String {
    var n = index
    val sb = StringBuilder()
    while (n >= 0) {
        sb.append(('A'.code + (n % 26)).toChar())
        n = (n / 26) - 1
    }
    return sb.reverse().toString()
}
