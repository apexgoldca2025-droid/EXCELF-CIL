package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.CellsSerializer
import com.example.data.SpreadsheetRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("EXCELFACIL", appName)
  }

  @Test
  fun `cellsSerializer round trips values`() {
    val original = mapOf(1L to "María", 2L to "González", 3L to "150.50")
    val encoded = CellsSerializer.encode(original)
    val decoded = CellsSerializer.decode(encoded)
    assertEquals(original, decoded)
  }

  @Test
  fun `repository scales to 10 columns and ignores blank fields on row creation`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      val repo = SpreadsheetRepository(db.spreadsheetDao())
      repo.ensureInitialData()

      repo.setTableCount(2)
      var tables = repo.tablesFlow.first()
      assertEquals(2, tables.size)

      val firstTable = tables[0]
      repo.setColumnCount(firstTable.id, 10)
      tables = repo.tablesFlow.first()
      assertEquals(10, tables[0].columns.size)

      val cols = tables[0].columns
      val nonEmpty = mapOf(cols[0].id to "Carlos", cols[3].id to "Dato 4")
      repo.createRow(firstTable.id, nonEmpty)

      tables = repo.tablesFlow.first()
      val row = tables[0].rows[0]
      assertEquals("Carlos", row.cells[cols[0].id])
      assertNull(row.cells[cols[1].id])
      assertEquals("Dato 4", row.cells[cols[3].id])
    } finally {
      db.close()
    }
  }
}
