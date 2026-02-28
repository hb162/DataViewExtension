package com.csvviewer

import com.opencsv.CSVWriter
import java.io.StringWriter

/**
 * Serialize CsvTableModel back to CSV string.
 */
object CsvWriter {

    fun toCsvString(model: CsvTableModel): String {
        val sw = StringWriter()
        val writer = CSVWriter(sw)

        // Write headers
        writer.writeNext(model.getHeaders(), false)

        // Write data rows
        for (row in model.getRows()) {
            writer.writeNext(row, false)
        }

        writer.close()
        return sw.toString()
    }
}
