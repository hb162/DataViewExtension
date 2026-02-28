package com.csvviewer

import com.intellij.openapi.command.WriteCommandAction
import com.intellij.openapi.fileEditor.FileDocumentManager
import com.intellij.openapi.fileEditor.FileEditor
import com.intellij.openapi.fileEditor.FileEditorState
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.Key
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.ui.SearchTextField
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBScrollPane
import com.intellij.ui.table.JBTable
import java.awt.BorderLayout
import java.beans.PropertyChangeListener
import javax.swing.*
import javax.swing.event.DocumentEvent
import javax.swing.event.DocumentListener
import javax.swing.event.TableModelEvent
import javax.swing.event.TableModelListener
import javax.swing.table.TableRowSorter

/**
 * The "Data" tab editor for CSV files.
 * Toolbar: search + column dropdown + add/remove row buttons.
 * Table: JBTable with sort, Excel-style column filter header, inline edit.
 */
class CsvDataEditor(
    private val project: Project,
    private val file: VirtualFile
) : FileEditor {

    private val mainPanel = JPanel(BorderLayout())
    private lateinit var table: JBTable
    private lateinit var tableModel: CsvTableModel
    private lateinit var sorter: TableRowSorter<CsvTableModel>
    private lateinit var filterHeader: CsvFilterHeader
    private lateinit var columnComboBox: JComboBox<String>
    private lateinit var statusLabel: JBLabel
    private lateinit var searchField: SearchTextField
    private var isSaving = false // Guard against recursive save from stopCellEditing → setValueAt → tableModelListener → saveToFile

    init {
        buildUI()
    }

    private fun buildUI() {
        val csvContent = String(file.contentsToByteArray(), Charsets.UTF_8)
        tableModel = CsvTableModel(csvContent)

        // Table
        table = JBTable(tableModel)
        table.autoResizeMode = JTable.AUTO_RESIZE_OFF
        table.fillsViewportHeight = true
        sorter = TableRowSorter(tableModel)
        table.rowSorter = sorter

        // Excel-style filter header (▼ icon on each column)
        filterHeader = CsvFilterHeader(table, tableModel, sorter) { updateStatus() }
        table.tableHeader = filterHeader

        // Auto-save: write to file whenever table data changes
        tableModel.addTableModelListener { e ->
            if (e.type == TableModelEvent.UPDATE || e.type == TableModelEvent.INSERT || e.type == TableModelEvent.DELETE) {
                saveToFile()
            }
        }

        // Toolbar
        mainPanel.add(buildToolbar(), BorderLayout.NORTH)
        mainPanel.add(JBScrollPane(table), BorderLayout.CENTER)

        // Status bar
        statusLabel = JBLabel(buildStatusText())
        val statusPanel = JPanel(BorderLayout())
        statusPanel.border = BorderFactory.createEmptyBorder(2, 8, 2, 8)
        statusPanel.add(statusLabel, BorderLayout.WEST)
        mainPanel.add(statusPanel, BorderLayout.SOUTH)
    }

    private fun buildToolbar(): JPanel {
        val toolbar = JPanel()
        toolbar.layout = BoxLayout(toolbar, BoxLayout.X_AXIS)
        toolbar.border = BorderFactory.createEmptyBorder(4, 8, 4, 8)

        // Add row button
        val addButton = JButton("+")
        addButton.toolTipText = "Add row"
        addButton.addActionListener {
            tableModel.addEmptyRow()
            // Scroll to the new row
            val lastRow = table.convertRowIndexToView(tableModel.rowCount - 1)
            table.scrollRectToVisible(table.getCellRect(lastRow, 0, true))
            table.setRowSelectionInterval(lastRow, lastRow)
            updateStatus()
        }

        // Remove row button
        val removeButton = JButton("−")
        removeButton.toolTipText = "Remove selected row"
        removeButton.addActionListener {
            val viewRow = table.selectedRow
            if (viewRow >= 0) {
                val modelRow = table.convertRowIndexToModel(viewRow)
                tableModel.removeRow(modelRow)
                updateStatus()
            }
        }

        // Column filter dropdown for global search
        val columnOptions = arrayOf("All Columns") + tableModel.getHeaders().map { it ?: "" }
        columnComboBox = JComboBox(columnOptions)
        columnComboBox.maximumSize = columnComboBox.preferredSize

        // Search field
        searchField = SearchTextField(false)
        searchField.textEditor.document.addDocumentListener(object : DocumentListener {
            override fun insertUpdate(e: DocumentEvent?) = applyGlobalSearch()
            override fun removeUpdate(e: DocumentEvent?) = applyGlobalSearch()
            override fun changedUpdate(e: DocumentEvent?) = applyGlobalSearch()
        })
        columnComboBox.addActionListener { applyGlobalSearch() }

        toolbar.add(addButton)
        toolbar.add(Box.createHorizontalStrut(4))
        toolbar.add(removeButton)
        toolbar.add(Box.createHorizontalStrut(12))
        toolbar.add(JBLabel("Search: "))
        toolbar.add(searchField)
        toolbar.add(Box.createHorizontalStrut(12))
        toolbar.add(JBLabel("Column: "))
        toolbar.add(columnComboBox)

        return toolbar
    }

    /**
     * Global search overrides Excel-style column filters.
     * When search text is cleared, column filters are restored.
     */
    private fun applyGlobalSearch() {
        val text = searchField.text
        if (text.isBlank()) {
            // No search text — let column filters take over (if any)
            filterHeader.clearAllFilters()
            sorter.rowFilter = null
        } else {
            // Global search active — clear column filters, apply text search
            filterHeader.clearAllFilters()
            val selectedIndex = columnComboBox.selectedIndex
            val regex = "(?i)" + Regex.escape(text)
            sorter.rowFilter = if (selectedIndex == 0) {
                RowFilter.regexFilter(regex)
            } else {
                RowFilter.regexFilter(regex, selectedIndex - 1)
            }
        }
        updateStatus()
    }

    private fun updateStatus() {
        statusLabel.text = buildStatusText()
    }

    private fun buildStatusText(): String {
        val total = tableModel.rowCount
        val visible = table.rowCount
        return if (visible == total) "$total rows" else "$visible / $total rows (filtered)"
    }

    private fun saveToFile() {
        if (isSaving) return
        isSaving = true
        try {
            table.cellEditor?.stopCellEditing()
            val csvString = CsvWriter.toCsvString(tableModel)
            val document = FileDocumentManager.getInstance().getDocument(file)
            if (document != null) {
                WriteCommandAction.runWriteCommandAction(project) {
                    document.setText(csvString)
                }
            }
        } finally {
            isSaving = false
        }
    }

    // --- FileEditor interface ---
    override fun getComponent(): JComponent = mainPanel
    override fun getPreferredFocusedComponent(): JComponent = table
    override fun getName(): String = "Data"
    override fun isModified(): Boolean = false
    override fun isValid(): Boolean = file.isValid
    override fun addPropertyChangeListener(listener: PropertyChangeListener) {}
    override fun removePropertyChangeListener(listener: PropertyChangeListener) {}
    override fun dispose() {}
    override fun setState(state: FileEditorState) {}
    override fun <T : Any?> getUserData(key: Key<T>): T? = null
    override fun <T : Any?> putUserData(key: Key<T>, value: T?) {}
    override fun getFile(): VirtualFile = file
}
