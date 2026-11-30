package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SpreadsheetDao {
    @Query("SELECT * FROM tables ORDER BY position ASC, id ASC")
    fun observeTables(): Flow<List<TableEntity>>

    @Query("SELECT * FROM columns ORDER BY position ASC, id ASC")
    fun observeColumns(): Flow<List<ColumnEntity>>

    @Query("SELECT * FROM rows ORDER BY position ASC, id ASC")
    fun observeRows(): Flow<List<RowEntity>>

    @Query("SELECT COUNT(*) FROM tables")
    suspend fun getTableCount(): Int

    @Query("SELECT * FROM tables ORDER BY position ASC, id ASC")
    suspend fun getTablesSync(): List<TableEntity>

    @Query("SELECT * FROM columns WHERE tableId = :tableId ORDER BY position ASC, id ASC")
    suspend fun getColumnsForTableSync(tableId: Long): List<ColumnEntity>

    @Query("SELECT * FROM rows WHERE tableId = :tableId ORDER BY position ASC, id ASC")
    suspend fun getRowsForTableSync(tableId: Long): List<RowEntity>

    @Query("SELECT * FROM rows WHERE id = :rowId LIMIT 1")
    suspend fun getRowByIdSync(rowId: Long): RowEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTable(table: TableEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertColumn(column: ColumnEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertColumns(columns: List<ColumnEntity>): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRow(row: RowEntity): Long

    @Update
    suspend fun updateTable(table: TableEntity)

    @Update
    suspend fun updateColumn(column: ColumnEntity)

    @Update
    suspend fun updateRow(row: RowEntity)

    @Query("UPDATE tables SET name = :name WHERE id = :tableId")
    suspend fun renameTable(tableId: Long, name: String)

    @Query("UPDATE tables SET alignment = :alignment WHERE id = :tableId")
    suspend fun updateTableAlignment(tableId: Long, alignment: String)

    @Query("UPDATE tables SET wrapText = :wrapText WHERE id = :tableId")
    suspend fun updateTableWrapText(tableId: Long, wrapText: Boolean)

    @Query("DELETE FROM tables WHERE id = :tableId")
    suspend fun deleteTableById(tableId: Long)

    @Query("DELETE FROM columns WHERE id = :columnId")
    suspend fun deleteColumnById(columnId: Long)

    @Query("DELETE FROM columns WHERE tableId = :tableId")
    suspend fun deleteColumnsForTable(tableId: Long)

    @Query("DELETE FROM rows WHERE id = :rowId")
    suspend fun deleteRowById(rowId: Long)

    @Query("DELETE FROM rows WHERE tableId = :tableId")
    suspend fun deleteRowsForTable(tableId: Long)
}
