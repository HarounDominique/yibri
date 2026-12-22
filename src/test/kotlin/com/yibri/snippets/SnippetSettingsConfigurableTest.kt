package com.yibri.snippets

import com.intellij.testFramework.fixtures.BasePlatformTestCase
import com.intellij.ui.components.JBList
import com.intellij.util.ui.UIUtil
import javax.swing.DefaultListModel

class SnippetSettingsConfigurableTest : BasePlatformTestCase() {
    fun testApplyResetAndCancelDrafts() {
        val settings = SnippetSettings.getInstance()
        val original = settings.snippets()
        val configurable = SnippetSettingsConfigurable()
        try {
            settings.replaceAll(listOf(Snippet("first", "return;")))
            val unopened = SnippetSettingsConfigurable()
            assertFalse(unopened.isModified())
            unopened.apply()
            assertEquals(1, settings.snippets().size)
            val panel = configurable.createComponent()
            configurable.reset()
            @Suppress("UNCHECKED_CAST")
            val drafts = UIUtil.findComponentOfType(panel, JBList::class.java)!!.model as DefaultListModel<Snippet>
            assertFalse(configurable.isModified())
            drafts.addElement(Snippet("second", "System.out.println();"))
            assertTrue(configurable.isModified())
            assertEquals(1, settings.snippets().size)
            configurable.apply()
            assertEquals(2, settings.snippets().size)
            assertFalse(configurable.isModified())

            drafts.removeElementAt(0)
            configurable.reset()
            assertEquals(2, drafts.size())
            drafts.setElementAt(Snippet("first", "break;"), 0)
            configurable.disposeUIResources()
            assertEquals("return;", settings.find("first")?.code)
        } finally {
            configurable.disposeUIResources()
            settings.replaceAll(original)
        }
    }
}
