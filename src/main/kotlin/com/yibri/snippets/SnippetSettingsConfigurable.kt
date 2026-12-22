package com.yibri.snippets

import com.intellij.ide.highlighter.JavaFileType
import com.intellij.openapi.options.SearchableConfigurable
import com.intellij.openapi.ui.DialogWrapper
import com.intellij.openapi.ui.ValidationInfo
import com.intellij.ui.EditorTextField
import com.intellij.ui.ColoredListCellRenderer
import com.intellij.ui.SimpleTextAttributes
import com.intellij.ui.ToolbarDecorator
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBList
import com.intellij.ui.components.JBTextField
import com.intellij.util.ui.JBUI
import java.awt.BorderLayout
import javax.swing.DefaultListModel
import javax.swing.JComponent
import javax.swing.JList
import javax.swing.JPanel
import javax.swing.ListSelectionModel

internal class SnippetSettingsConfigurable : SearchableConfigurable {
    private val drafts = DefaultListModel<Snippet>()
    private var list: JBList<Snippet>? = null

    override fun getId(): String = "com.yibri.java.predictive.snippets"
    override fun getDisplayName(): String = "Yibri Snippets"

    override fun createComponent(): JComponent {
        val snippetList = JBList(drafts).apply {
            selectionMode = ListSelectionModel.SINGLE_SELECTION
            emptyText.text = "No custom snippets. Use + to add one."
            cellRenderer = object : ColoredListCellRenderer<Snippet>() {
                override fun customizeCellRenderer(list: JList<out Snippet>, value: Snippet?, index: Int, selected: Boolean, hasFocus: Boolean) {
                    if (value == null) return
                    append(value.trigger, SimpleTextAttributes.REGULAR_BOLD_ATTRIBUTES)
                    append("   " + value.code.lineSequence().firstOrNull().orEmpty().take(80), SimpleTextAttributes.GRAYED_ATTRIBUTES)
                }
            }
        }
        list = snippetList
        reset()
        val toolbar = ToolbarDecorator.createDecorator(snippetList)
            .disableUpDownActions()
            .setAddAction {
                val dialog = SnippetEditDialog(Snippet(), currentDrafts().mapTo(HashSet()) { it.trigger })
                if (dialog.showAndGet()) {
                    drafts.addElement(dialog.snippet())
                    snippetList.selectedIndex = drafts.size() - 1
                }
            }
            .setEditAction {
                val index = snippetList.selectedIndex
                if (index >= 0) {
                    val existing = currentDrafts().filterIndexed { i, _ -> i != index }.mapTo(HashSet()) { it.trigger }
                    val dialog = SnippetEditDialog(drafts.getElementAt(index), existing)
                    if (dialog.showAndGet()) drafts.setElementAt(dialog.snippet(), index)
                }
            }
            .setRemoveAction {
                val index = snippetList.selectedIndex
                if (index >= 0) drafts.removeElementAt(index)
            }
            .createPanel()
        return JPanel(BorderLayout(JBUI.scale(8), JBUI.scale(8))).apply {
            add(JBLabel("Type a trigger on its own line in Java and press Tab to insert its snippet."), BorderLayout.NORTH)
            add(toolbar, BorderLayout.CENTER)
        }
    }

    override fun getPreferredFocusedComponent(): JComponent? = list

    override fun isModified(): Boolean = list != null && currentDrafts() != SnippetSettings.getInstance().snippets()

    override fun apply() {
        if (list != null) SnippetSettings.getInstance().replaceAll(currentDrafts())
    }

    override fun reset() {
        drafts.clear()
        SnippetSettings.getInstance().snippets().forEach(drafts::addElement)
    }

    override fun disposeUIResources() {
        list = null
        drafts.clear()
    }

    private fun currentDrafts(): List<Snippet> = (0 until drafts.size()).map(drafts::getElementAt)
}

private class SnippetEditDialog(initial: Snippet, private val existingTriggers: Set<String>) : DialogWrapper(true) {
    private val triggerField = JBTextField(initial.trigger)
    private val codeField = EditorTextField(initial.code, null, JavaFileType.INSTANCE).apply {
        setOneLineMode(false)
        preferredSize = JBUI.size(540, 300)
    }

    init {
        title = if (initial.trigger.isEmpty()) "Add Yibri Snippet" else "Edit Yibri Snippet"
        init()
    }

    override fun createCenterPanel(): JComponent = JPanel(BorderLayout(JBUI.scale(8), JBUI.scale(8))).apply {
        add(JPanel(BorderLayout(JBUI.scale(6), JBUI.scale(6))).apply {
            add(JBLabel("Trigger").apply { labelFor = triggerField }, BorderLayout.WEST)
            add(triggerField, BorderLayout.CENTER)
        }, BorderLayout.NORTH)
        add(JPanel(BorderLayout(JBUI.scale(6), JBUI.scale(6))).apply {
            add(JBLabel("Java code").apply { labelFor = codeField }, BorderLayout.NORTH)
            add(codeField, BorderLayout.CENTER)
        }, BorderLayout.CENTER)
    }

    override fun getPreferredFocusedComponent(): JComponent = triggerField

    override fun doValidate(): ValidationInfo? {
        val error = snippetValidationError(triggerField.text, codeField.text, existingTriggers) ?: return null
        return ValidationInfo(error, if (error == "Enter the Java code to insert.") codeField else triggerField)
    }

    fun snippet(): Snippet = Snippet(triggerField.text, codeField.text)
}
