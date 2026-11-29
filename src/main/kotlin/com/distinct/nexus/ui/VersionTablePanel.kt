package com.distinct.nexus.ui

import com.distinct.nexus.models.MavenModule
import com.distinct.nexus.models.MavenVersion
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBScrollPane
import com.intellij.ui.table.JBTable
import com.intellij.util.ui.JBUI
import java.awt.BorderLayout
import java.util.Collections
import javax.swing.JPanel
import javax.swing.JTable

internal class VersionTablePanel(tableModel: VersionTableModel) : JPanel(BorderLayout()) {
    val table = JBTable(tableModel).apply {
        setShowGrid(true)
        autoResizeMode = JTable.AUTO_RESIZE_ALL_COLUMNS
    }
    private val columns = Collections.list(table.columnModel.columns)
    private val moduleColumn = columns.first()
    private val moduleTitle = object : JBLabel() {
        // Let the table determine the panel width; Swing elides the label if needed.
        override fun getPreferredSize() = super.getPreferredSize().apply { width = 0 }
        override fun getMinimumSize() = super.getMinimumSize().apply { width = 0 }
    }.apply {
        border = JBUI.Borders.empty(2, 8, 4, 8)
        isVisible = false
    }
    private var singleModule: MavenModule? = null

    init {
        setColumnWidths(compact = false)
        add(moduleTitle, BorderLayout.NORTH)
        add(JBScrollPane(table), BorderLayout.CENTER)
    }

    fun setApiModules(modules: List<MavenModule>) {
        val module = modules.singleOrNull()
        moduleTitle.text = module?.artifactId.orEmpty()
        moduleTitle.toolTipText = module?.artifactId
        moduleTitle.accessibleContext.accessibleName = module?.artifactId
        moduleTitle.isVisible = module != null

        if (singleModule == null && module != null) {
            table.removeColumn(moduleColumn)
            setColumnWidths(compact = true)
        } else if (singleModule != null && module == null) {
            table.addColumn(moduleColumn)
            table.moveColumn(table.columnCount - 1, 0)
            setColumnWidths(compact = false)
        }
        singleModule = module
    }

    private fun setColumnWidths(compact: Boolean) {
        val widths = if (compact) listOf(200, 230, 60, 170) else listOf(200, 150, 80, 150)
        columns.zip(widths).forEach { (column, width) -> column.preferredWidth = width }
    }

    fun versionsForLayout(versions: List<MavenVersion>): List<MavenVersion> {
        val module = singleModule ?: return versions
        // A failed refresh can leave rows cached from a different module.
        return versions.filter { it.groupId == module.groupId && it.artifactId == module.artifactId }
    }
}
