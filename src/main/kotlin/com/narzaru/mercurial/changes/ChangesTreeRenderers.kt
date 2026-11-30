package com.narzaru.mercurial.changes

import com.narzaru.mercurial.model.HgFileItem
import com.narzaru.mercurial.model.HgFileStatus
import com.narzaru.mercurial.model.HgTodoItem
import com.intellij.icons.AllIcons
import com.intellij.openapi.fileTypes.FileTypeManager
import com.intellij.ui.ColoredTreeCellRenderer
import com.intellij.ui.JBColor
import com.intellij.ui.SimpleColoredComponent
import com.intellij.ui.SimpleTextAttributes
import com.intellij.ui.components.JBLabel
import java.awt.BorderLayout
import java.awt.Color
import java.awt.Component
import javax.swing.BorderFactory
import javax.swing.JPanel
import javax.swing.JTable
import javax.swing.JTree
import javax.swing.SwingConstants
import javax.swing.table.TableCellRenderer
import javax.swing.tree.DefaultMutableTreeNode

class StatsCellRenderer(private val nodeAt: (Int) -> DefaultMutableTreeNode?) : TableCellRenderer {

    private val label = SimpleColoredComponent().apply { isOpaque = true }

    private val holder = JPanel(BorderLayout()).apply {
        isOpaque = true
        add(label, BorderLayout.EAST)
    }

    override fun getTableCellRendererComponent(
        table: JTable, value: Any?, isSelected: Boolean,
        hasFocus: Boolean, row: Int, column: Int
    ): Component {
        label.clear()
        val background = if (isSelected) table.selectionBackground else table.background
        label.background = background
        holder.background = background
        val (added, removed, fromContent) = when (val payload = nodeAt(row)?.userObject) {
            is FileNode -> Triple(payload.item.added, payload.item.removed, payload.item.isCountedFromContent)
            is DirNode -> Triple(payload.added, payload.removed, payload.isAddedFromContent)
            else -> Triple(0, 0, false)
        }
        if (added > 0) {
            val color = if (fromContent) CONTENT_LINES_COLOR else ADDED_COLOR
            label.append("+$added ", SimpleTextAttributes(SimpleTextAttributes.STYLE_PLAIN, color))
        }
        if (removed > 0) {
            label.append("−$removed", SimpleTextAttributes(SimpleTextAttributes.STYLE_PLAIN, REMOVED_COLOR))
        }
        return holder
    }

    private companion object {
        val ADDED_COLOR = JBColor(Color(40, 130, 70), Color(98, 181, 118))
        val REMOVED_COLOR = JBColor(Color(180, 70, 70), Color(220, 110, 110))
        val CONTENT_LINES_COLOR = JBColor(Color(0xC2185B), Color(0xF48FB1))
    }
}

class ReviewCellRenderer(
    private val nodeAt: (Int) -> DefaultMutableTreeNode?,
    private val allReviewed: (DefaultMutableTreeNode) -> Boolean
) : TableCellRenderer {

    private val label = JBLabel().apply {
        isOpaque = true
        horizontalAlignment = SwingConstants.CENTER
        border = BorderFactory.createEmptyBorder()
        toolTipText = TOOLTIP
    }

    override fun getTableCellRendererComponent(
        table: JTable, value: Any?, isSelected: Boolean,
        hasFocus: Boolean, row: Int, column: Int
    ): Component {
        label.background = if (isSelected) table.selectionBackground else table.background
        val node = nodeAt(row)
        label.icon = when {
            node == null -> null
            allReviewed(node) -> HgIcons.DOT_FILLED
            else -> HgIcons.DOT_EMPTY
        }
        return label
    }

    companion object {
        const val TOOLTIP = "Mark as reviewed (click or Space)"
    }
}

class ChangesNodeRenderer(
    private val isReviewed: (HgFileItem) -> Boolean,
    private val markTruncated: (DefaultMutableTreeNode, Boolean) -> Unit
) : ColoredTreeCellRenderer() {

    override fun customizeCellRenderer(
        tree: JTree, value: Any?, selected: Boolean,
        expanded: Boolean, leaf: Boolean, row: Int, hasFocus: Boolean
    ) {
        val node = value as? DefaultMutableTreeNode ?: return
        when (val payload = node.userObject) {
            is DirNode -> {
                icon = AllIcons.Nodes.Folder
                val suffix = if (payload.reviewedCount == payload.fileCount) {
                    " · ${payload.fileCount}"
                } else {
                    " · ${payload.reviewedCount}/${payload.fileCount}"
                }
                append(
                    fit(payload.name, tree, node, suffix),
                    when {
                        payload.allReviewed -> SimpleTextAttributes.GRAYED_ATTRIBUTES
                        else -> SimpleTextAttributes.REGULAR_BOLD_ATTRIBUTES
                    }
                )
                append(suffix, SimpleTextAttributes.GRAYED_ATTRIBUTES)
            }
            is FileNode -> {
                val row = payload.row
                val item = row.file
                icon = FileTypeManager.getInstance().getFileTypeByFileName(item.name).icon
                val status = "${item.status.letter} "
                append(status, SimpleTextAttributes(SimpleTextAttributes.STYLE_BOLD, statusColor(item.status)))
                val text = when (row) {
                    is HgFileItem -> row.name
                    is HgTodoItem -> row.displayPath
                }
                append(
                    fit(text, tree, node, status),
                    when {
                        item.isUnchanged || isReviewed(item) -> SimpleTextAttributes.GRAYED_ATTRIBUTES
                        else -> SimpleTextAttributes.REGULAR_BOLD_ATTRIBUTES
                    }
                )
                when (row) {
                    is HgFileItem -> if (row.copiedFrom.isNotEmpty()) {
                        val from = row.copiedFrom.substringAfterLast('/')
                        append("  ← $from", SimpleTextAttributes.GRAYED_ATTRIBUTES)
                    }
                    is HgTodoItem -> append("  ${row.text}", SimpleTextAttributes.GRAYED_ATTRIBUTES)
                }
            }
        }
    }

    private fun fit(text: String, tree: JTree, node: DefaultMutableTreeNode, companionText: String): String {
        val depth = (node.level - 1).coerceAtLeast(0)
        val available = tree.width - depth * LEVEL_INDENT - ICON_AND_PADDING
        if (available <= 0) {
            markTruncated(node, false)
            return text
        }
        val metrics = getFontMetrics(font)
        val budget = available - metrics.stringWidth(companionText)
        val fitted = TextFitter.fit(text, budget) { metrics.stringWidth(it) }
        markTruncated(node, fitted.truncated)
        return fitted.text
    }

    private companion object {

        const val ICON_AND_PADDING = 26

        const val LEVEL_INDENT = 20
    }
}

private fun statusColor(status: HgFileStatus): Color = when (status) {
    HgFileStatus.ADDED -> JBColor(Color(60, 140, 80), Color(98, 181, 118))
    HgFileStatus.MODIFIED -> JBColor(Color(60, 100, 190), Color(110, 160, 240))
    HgFileStatus.REMOVED, HgFileStatus.MISSING ->
        JBColor(Color(180, 70, 70), Color(220, 110, 110))
    HgFileStatus.UNTRACKED -> JBColor(Color(150, 70, 190), Color(190, 130, 220))
    HgFileStatus.RENAMED -> JBColor(Color(160, 110, 30), Color(210, 165, 80))
    HgFileStatus.CLEAN, HgFileStatus.IGNORED, HgFileStatus.UNCHANGED -> JBColor.GRAY
}
