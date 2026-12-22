package com.yibri.snippets

import com.intellij.util.xmlb.XmlSerializer
import org.junit.Assert.*
import org.junit.Test

class SnippetSettingsTest {
    @Test
    fun roundTripsMultilineCodeThroughIntelliJPersistence() {
        val settings = SnippetSettings()
        val snippets = listOf(
            Snippet("ejercicio1", "int count = 3;\nSystem.out.println(count);"),
            Snippet("bucle", "for (int i = 0; i < 10; i++) {\n    System.out.println(i);\n}"),
        )
        settings.replaceAll(snippets)
        val serialized = XmlSerializer.serialize(settings.getState())
        val restored = SnippetSettings()
        restored.loadState(XmlSerializer.deserialize(serialized, SnippetSettings.StoredState::class.java))
        assertEquals(snippets, restored.snippets())
    }

    @Test
    fun replacesAndDeletesEntries() {
        val settings = SnippetSettings()
        settings.replaceAll(listOf(Snippet("validacion", "return;")))
        settings.replaceAll(listOf(Snippet("validacion", "return true;")))
        assertEquals("return true;", settings.snippets().single().code)
        settings.replaceAll(emptyList())
        assertTrue(settings.snippets().isEmpty())
    }

    @Test
    fun rejectsBlankCodeInvalidIdentifiersAndDuplicateTriggers() {
        val settings = SnippetSettings()
        assertThrows(IllegalArgumentException::class.java) { settings.replaceAll(listOf(Snippet("", "return;"))) }
        assertThrows(IllegalArgumentException::class.java) { settings.replaceAll(listOf(Snippet("dos palabras", "return;"))) }
        assertThrows(IllegalArgumentException::class.java) { settings.replaceAll(listOf(Snippet("ejercicio", "  "))) }
        assertThrows(IllegalArgumentException::class.java) {
            settings.replaceAll(listOf(Snippet("ejercicio", "return;"), Snippet("ejercicio", "break;")))
        }
        assertTrue(settings.snippets().isEmpty())
    }

    @Test
    fun callersCannotMutateSavedSnippetsWithoutApplying() {
        val settings = SnippetSettings()
        val snippet = Snippet("ejercicio", "return;")
        settings.replaceAll(listOf(snippet))
        snippet.code = "break;"
        settings.snippets().single().code = "continue;"
        assertEquals("return;", settings.snippets().single().code)
    }
}
