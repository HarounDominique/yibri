package com.yibri.editor

import com.intellij.codeInsight.inline.completion.testInlineCompletion
import com.intellij.ide.highlighter.JavaFileType
import com.intellij.openapi.fileTypes.PlainTextFileType
import com.intellij.testFramework.fixtures.LightJavaCodeInsightFixtureTestCase
import kotlin.time.Duration.Companion.seconds

class YibriInlineCompletionTest : LightJavaCodeInsightFixtureTestCase() {
    override fun getProjectDescriptor() = JAVA_21
    override fun runInDispatchThread() = false

    fun testTypingDisplaysSuggestionAndTabInsertsIt() = myFixture.testInlineCompletion(15.seconds) {
        init(JavaFileType.INSTANCE, """
            class Target {
                void run() {
                    System.out.p<caret>
                }
            }
        """.trimIndent())
        typeChar('r')
        delay(1500)
        assertInlineRender("intln();")
        insertWithTab()
        assertFileContent("""
            class Target {
                void run() {
                    System.out.println();<caret>
                }
            }
        """.trimIndent())
    }

    fun testEscapeDiscardsSuggestion() = myFixture.testInlineCompletion(15.seconds) {
        val input = """
            class Target {
                void run() {
                    System.out.pr<caret>
                }
            }
        """.trimIndent()
        init(JavaFileType.INSTANCE, input)
        callInlineCompletion()
        delay(1500)
        assertInlineRender("intln();")
        escape()
        assertInlineHidden()
        assertFileContent(input)
    }

    fun testInlineCompletionPreservesAutoInsertedParenthesis() = myFixture.testInlineCompletion(15.seconds) {
        init(JavaFileType.INSTANCE, """
            class Target {
                void run(boolean ready) {
                    if (<caret>)
                }
            }
        """.trimIndent())
        callInlineCompletion()
        delay(1500)
        assertInlineElements {
            gray("ready")
            skip(")")
            gray(" {\n        }")
        }
        insertWithTab()
        assertFileContent("""
            class Target {
                void run(boolean ready) {
                    if (ready) {
                    }<caret>
                }
            }
        """.trimIndent())
    }

    fun testNoInlineSuggestionForPlainText() = myFixture.testInlineCompletion(15.seconds) {
        init(PlainTextFileType.INSTANCE, "f<caret>")
        typeChar('o')
        delay(1500)
        assertInlineHidden()
        assertFileContent("fo<caret>")
    }
}
