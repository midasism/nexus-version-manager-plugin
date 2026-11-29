package com.distinct.nexus.ui

import com.distinct.nexus.models.MavenModule
import com.distinct.nexus.models.MavenVersion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import javax.swing.JLabel
import javax.swing.SwingUtilities

class VersionTablePanelTest {
    private val appointment = MavenModule("com.example", "distinct-appointment-api", "1", "Appointments", "")
    private val other = appointment.copy(artifactId = "other-api")
    private val snapshot = MavenVersion.from("1.2.3-feature-SNAPSHOT", appointment.groupId, appointment.artifactId)
    private val compactColumns = listOf("版本号", "类型", "上传时间")
    private val fullColumns = listOf("模块名") + compactColumns

    @Test
    fun singleModuleShowsArtifactIdAboveThreeColumns() = SwingUtilities.invokeAndWait {
        val model = VersionTableModel()
        val panel = VersionTablePanel(model)
        panel.setApiModules(listOf(appointment))
        model.setVersions(listOf(snapshot))

        assertEquals(compactColumns, panel.columnNames())
        assertEquals(appointment.artifactId, panel.visibleTitle()?.text)
        assertEquals(appointment.artifactId, panel.visibleTitle()?.toolTipText)
        assertEquals(appointment.artifactId, panel.visibleTitle()?.accessibleContext?.accessibleName)
        assertEquals(snapshot.version, panel.table.getValueAt(0, 0))
        assertEquals("快照", panel.table.getValueAt(0, 1))
        assertSame(snapshot, model.getVersion(0))
    }

    @Test
    fun refreshSwitchesFromOneToManyToZeroWithoutDuplicateColumns() = SwingUtilities.invokeAndWait {
        val panel = VersionTablePanel(VersionTableModel())
        panel.setApiModules(listOf(appointment))
        panel.setApiModules(listOf(appointment, other))
        assertEquals(fullColumns, panel.columnNames())
        assertEquals(null, panel.visibleTitle())

        panel.setApiModules(emptyList())
        assertEquals(fullColumns, panel.columnNames())
        assertEquals(null, panel.visibleTitle())

        repeat(2) { panel.setApiModules(listOf(other)) }
        assertEquals(compactColumns, panel.columnNames())
        assertEquals(other.artifactId, panel.visibleTitle()?.text)
    }

    @Test
    fun emptyFilteredRowsDoNotChangeSingleModuleLayout() = SwingUtilities.invokeAndWait {
        val model = VersionTableModel()
        val panel = VersionTablePanel(model)
        panel.setApiModules(listOf(appointment))
        model.setVersions(listOf(snapshot))
        model.setVersions(emptyList())

        assertEquals(0, panel.table.rowCount)
        assertEquals(compactColumns, panel.columnNames())
        assertEquals(appointment.artifactId, panel.visibleTitle()?.text)
    }

    @Test
    fun longTitleDoesNotIncreaseMinimumOrPreferredPanelWidth() = SwingUtilities.invokeAndWait {
        val panel = VersionTablePanel(VersionTableModel())
        panel.setApiModules(listOf(appointment))
        val minimumWidth = panel.minimumSize.width
        val preferredWidth = panel.preferredSize.width
        val longArtifact = "long-module-name-".repeat(20) + "api"
        panel.setApiModules(listOf(appointment.copy(artifactId = longArtifact)))

        assertEquals(minimumWidth, panel.minimumSize.width)
        assertEquals(preferredWidth, panel.preferredSize.width)
        assertEquals(longArtifact, panel.visibleTitle()?.toolTipText)
    }

    @Test
    fun compactSidebarFitsLongVersionAndUploadTimeAt460Points() = SwingUtilities.invokeAndWait {
        val model = VersionTableModel()
        val panel = VersionTablePanel(model)
        panel.setApiModules(listOf(appointment))
        model.setVersions(listOf(snapshot.copy(version = "2.123.456-orca-abcdef-SNAPSHOT", uploadDate = 1_700_000_000_000)))
        val table = panel.table
        table.setSize(460, 100)
        table.doLayout()

        for (column in listOf(0, 2)) {
            val cell = table.prepareRenderer(table.getCellRenderer(0, column), 0, column)
            assertTrue("${table.getColumnName(column)} should fit at 460 points",
                cell.preferredSize.width <= table.getCellRect(0, column, false).width)
        }
    }

    @Test
    fun singleModuleDoesNotUseCachedVersionsOfAnotherCoordinate() = SwingUtilities.invokeAndWait {
        val panel = VersionTablePanel(VersionTableModel())
        val cached = listOf(snapshot, snapshot.copy(groupId = "com.other"), snapshot.copy(artifactId = other.artifactId))
        panel.setApiModules(listOf(appointment))
        assertEquals(listOf(snapshot), panel.versionsForLayout(cached))

        panel.setApiModules(listOf(appointment, other))
        assertEquals(cached, panel.versionsForLayout(cached))
    }

    private fun VersionTablePanel.columnNames() = (0 until table.columnCount).map(table::getColumnName)

    private fun VersionTablePanel.visibleTitle() = components.filterIsInstance<JLabel>().singleOrNull { it.isVisible }
}
