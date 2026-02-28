package com.csvviewer

import com.opencsv.CSVParserBuilder
import com.opencsv.CSVReaderBuilder
import java.io.StringReader
import javax.swing.table.AbstractTableModel

/**
 * TableModel backed by parsed CSV data.
 * First row is treated as column headers.
 */
class CsvTableModel(csvContent: String) : AbstractTableModel() {

    private val headers: Array<String?>
    private val rows: MutableList<Array<String?>>

    init {
        val parser = CSVParserBuilder().withSeparator(',').build()
        val reader = CSVReaderBuilder(StringReader(csvContent)).withCSVParser(parser).build()
        val allRows = reader.readAll()
        reader.close()

        if (allRows.isEmpty()) {
            headers = arrayOf("(empty)")
            rows = mutableListOf()
        } else {
            headers = allRows[0]
            rows = allRows.drop(1).map { row ->
                // Pad short rows to match header count
                if (row.size < headers.size) {
                    row.copyOf(headers.size)
                } else {
                    row
                }
            }.toMutableList()
        }
    }

    override fun getRowCount(): Int = rows.size
    override fun getColumnCount(): Int = headers.size
    override fun getColumnName(column: Int): String = headers.getOrElse(column) { "Column $column" } ?: "Column $column"
    override fun getValueAt(rowIndex: Int, columnIndex: Int): Any? = rows[rowIndex].getOrNull(columnIndex) ?: ""
    override fun isCellEditable(rowIndex: Int, columnIndex: Int): Boolean = true

    override fun setValueAt(value: Any?, rowIndex: Int, columnIndex: Int) {
        rows[rowIndex][columnIndex] = value?.toString() ?: ""

        fireTableCellUpdated(rowIndex, columnIndex)
    }

    fun addEmptyRow() {
        rows.add(arrayOfNulls(headers.size))
        fireTableRowsInserted(rows.size - 1, rows.size - 1)
    }

    fun removeRow(rowIndex: Int) {
        if (rowIndex in rows.indices) {
            rows.removeAt(rowIndex)
            fireTableRowsDeleted(rowIndex, rowIndex)
        }
    }

    /** Get unique non-blank values for a column, sorted alphabetically. */
    fun getUniqueValues(columnIndex: Int): List<String> {
        return rows.mapNotNull { it.getOrNull(columnIndex)?.takeIf { v -> v.isNotBlank() } }
            .distinct()
            .sorted()
    }

    fun getHeaders(): Array<String?> = headers
    fun getRows(): List<Array<String?>> = rows
}
