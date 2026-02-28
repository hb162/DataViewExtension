package com.csvviewer

import com.intellij.ui.components.JBScrollPane
import java.awt.*
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import javax.swing.*
import javax.swing.table.DefaultTableCellRenderer
import javax.swing.table.JTableHeader
import javax.swing.table.TableRowSorter

/**
 * Custom table header that adds a filter dropdown icon (▼) on each column.
 * Clicking the icon shows a popup with checkboxes for each unique value — Excel-style AutoFilter.
 */
class CsvFilterHeader(
    private val table: JTable,
    private val tableModel: CsvTableModel,
    private val sorter: TableRowSorter<CsvTableModel>,
    private val onFilterChanged: () -> Unit
) : JTableHeader(table.columnModel) {

    // Map of columnIndex -> set of selected (visible) values. Null means "all visible".
    private val columnFilters = mutableMapOf<Int, MutableSet<String>?>()

    init {
        // Custom renderer to show ▼ icon
        defaultRenderer = FilterHeaderRenderer(defaultRenderer)

        addMouseListener(object : MouseAdapter() {
            override fun mouseClicked(e: MouseEvent) {
                val colViewIndex = columnAtPoint(e.point)
                if (colViewIndex < 0) return
                val colModelIndex = table.convertColumnIndexToModel(colViewIndex)

                // Check if click is on the right side (filter icon area)
                val headerRect = getHeaderRect(colViewIndex)
                val iconAreaX = headerRect.x + headerRect.width - ICON_WIDTH
                if (e.x >= iconAreaX) {
                    showFilterPopup(colModelIndex, headerRect)
                }
            }
        })
    }

    private fun showFilterPopup(columnIndex: Int, headerRect: Rectangle) {
        val uniqueValues = tableModel.getUniqueValues(columnIndex)
        if (uniqueValues.isEmpty()) return

        val currentFilter = columnFilters[columnIndex]

        val popup = JPopupMenu()

        // "Select All" checkbox
        val selectAllBox = JCheckBoxMenuItem("(Select All)")
        selectAllBox.isSelected = currentFilter == null
        popup.add(selectAllBox)
        popup.addSeparator()

        // Scrollable panel for value checkboxes
        val checkboxes = mutableListOf<JCheckBoxMenuItem>()
        for (value in uniqueValues) {
            val cb = JCheckBoxMenuItem(value)
            cb.isSelected = currentFilter == null || currentFilter.contains(value)
            checkboxes.add(cb)
            popup.add(cb)
        }

        // "Select All" toggles all checkboxes
        selectAllBox.addActionListener {
            val selected = selectAllBox.isSelected
            checkboxes.forEach { it.isSelected = selected }
        }

        // Apply button
        popup.addSeparator()
        val applyItem = JMenuItem("Apply")
        applyItem.addActionListener {
            val selectedValues = checkboxes.filter { it.isSelected }.map { it.text }.toMutableSet()
            columnFilters[columnIndex] = if (selectedValues.size == uniqueValues.size) {
                null // all selected = no filter
            } else {
                selectedValues
            }
            applyAllFilters()
            popup.isVisible = false
        }
        popup.add(applyItem)

        // Show popup below the header
        val location = headerRect.location
        SwingUtilities.convertPointToScreen(location, this)
        popup.show(this, headerRect.x, headerRect.y + headerRect.height)
    }

    private fun applyAllFilters() {
        val activeFilters = columnFilters.filterValues { it != null }
        if (activeFilters.isEmpty()) {
            sorter.rowFilter = null
        } else {
            // Combine all column filters with AND logic
            val filters: List<RowFilter<CsvTableModel, Int>> = activeFilters.map { (colIndex, allowedValues) ->
                RowFilter.orFilter<CsvTableModel, Int>(
                    allowedValues!!.map { value ->
                        RowFilter.regexFilter<CsvTableModel, Int>("^${Regex.escape(value)}$", colIndex)
                    }
                )
            }
            sorter.rowFilter = RowFilter.andFilter<CsvTableModel, Int>(filters)
        }
        onFilterChanged()
    }

    /** Clear all column filters (called when global search is used). */
    fun clearAllFilters() {
        columnFilters.clear()
    }

    /** Check if any column filter is active. */
    fun hasActiveFilters(): Boolean = columnFilters.any { it.value != null }

    companion object {
        const val ICON_WIDTH = 16
    }

    /**
     * Renderer that draws the original header text + a small ▼ icon on the right.
     * Shows ▼ in blue if that column has an active filter.
     */
    private inner class FilterHeaderRenderer(
        private val delegate: javax.swing.table.TableCellRenderer
    ) : javax.swing.table.TableCellRenderer {

        override fun getTableCellRendererComponent(
            table: JTable, value: Any?, isSelected: Boolean,
            hasFocus: Boolean, row: Int, column: Int
        ): Component {
            val comp = delegate.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column)
            if (comp is JLabel) {
                comp.horizontalAlignment = SwingConstants.LEFT
                val colModelIndex = table.convertColumnIndexToModel(column)
                val hasFilter = columnFilters[colModelIndex] != null
                // Append filter indicator to text
                val originalText = comp.text ?: ""
                comp.text = if (hasFilter) "$originalText  ▼●" else "$originalText  ▼"
            }
            return comp
        }
    }
}
