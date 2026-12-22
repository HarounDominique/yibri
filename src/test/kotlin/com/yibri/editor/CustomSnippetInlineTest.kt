package com.yibri.editor

import com.intellij.codeInsight.inline.completion.testInlineCompletion
import com.intellij.ide.highlighter.JavaFileType
import com.intellij.openapi.actionSystem.IdeActions
import com.intellij.openapi.fileTypes.PlainTextFileType
import com.intellij.testFramework.fixtures.LightJavaCodeInsightFixtureTestCase
import com.yibri.snippets.Snippet
import com.yibri.snippets.SnippetSettings
import kotlin.time.Duration.Companion.seconds

class CustomSnippetInlineTest : LightJavaCodeInsightFixtureTestCase() {
    private var original: List<Snippet> = emptyList()
    private val code = """
        int total = 0;
        for (int i = 0; i < 10; i++) {
            total += i;
        }
        System.out.println(total);
        System.out.println("Done");
        System.out.println("End");
    """.trimIndent()

    override fun getProjectDescriptor() = JAVA_21
    override fun runInDispatchThread() = false

    override fun setUp() {
        super.setUp()
        original = SnippetSettings.getInstance().snippets()
        SnippetSettings.getInstance().replaceAll(listOf(Snippet("ejercicio1", code), Snippet("metodo", "void run() {\n    return;\n}"), Snippet("x", "return;")))
    }

    override fun tearDown() {
        try {
            SnippetSettings.getInstance().replaceAll(original)
        } finally {
            super.tearDown()
        }
    }

    fun testTypingCustomTriggerShowsWholeBlockAndTabReplacesAlias() = myFixture.testInlineCompletion(20.seconds) {
        init(JavaFileType.INSTANCE, """
            class Target {
                void solve() {
                    ejercicio<caret>
                }
            }
        """.trimIndent())
        typeChar('1')
        delay(1500)
        assertInlineRender(code.replace("\n", "\n        "))
        insertWithTab()
        delay(150)
        assertFileContent("""
            class Target {
                void solve() {
                    int total = 0;
                    for (int i = 0; i < 10; i++) {
                        total += i;
                    }
                    System.out.println(total);
                    System.out.println("Done");
                    System.out.println("End");<caret>
                }
            }
        """.trimIndent())
        callAction(IdeActions.ACTION_UNDO)
        assertFileContent("""
            class Target {
                void solve() {
                    ejercicio1<caret>
                }
            }
        """.trimIndent())
    }

    fun testEscKeepsTheTriggerAndUnrelatedTypingCancelsPreview() = myFixture.testInlineCompletion(20.seconds) {
        val input = """
            class Target {
                void solve() {
                    ejercicio1<caret>
                }
            }
        """.trimIndent()
        init(JavaFileType.INSTANCE, input)
        callInlineCompletion()
        delay(1500)
        assertInlineRender(code.replace("\n", "\n        "))
        escape()
        assertInlineHidden()
        assertFileContent(input)
        callInlineCompletion()
        delay(1500)
        typeChar('i')
        delay(1500)
        assertInlineHidden()
        assertFileContent(input.replace("ejercicio1<caret>", "ejercicio1i<caret>"))
    }

    fun testSnippetCanInsertMemberOutsideMethod() = myFixture.testInlineCompletion(15.seconds) {
        init(JavaFileType.INSTANCE, """
            class Target {
                metodo<caret>
            }
        """.trimIndent())
        callInlineCompletion()
        delay(1500)
        assertInlineRender("void run() {\n        return;\n    }")
        insertWithTab()
        delay(150)
        assertFileContent("""
            class Target {
                void run() {
                    return;
                }<caret>
            }
        """.trimIndent())
    }

    fun testSingleCharacterTrigger() = myFixture.testInlineCompletion(15.seconds) {
        init(JavaFileType.INSTANCE, """
            class Target {
                void solve() {
                    x<caret>
                }
            }
        """.trimIndent())
        callInlineCompletion()
        delay(1500)
        assertInlineRender("return;")
        insertWithTab()
        delay(150)
        assertFileContent("""
            class Target {
                void solve() {
                    return;<caret>
                }
            }
        """.trimIndent())
    }

    fun testDoesNotExpandInBlockComment() = myFixture.testInlineCompletion(15.seconds) {
        val input = """
            class Target {
                /*
                ejercicio1<caret>
                */
            }
        """.trimIndent()
        init(JavaFileType.INSTANCE, input)
        callInlineCompletion()
        delay(1500)
        assertInlineHidden()
        assertFileContent(input)
    }

    fun testDoesNotExpandInTextBlock() = myFixture.testInlineCompletion(15.seconds) {
        val delimiter = "\"\"\""
        val input = """
            class Target {
                String value = $delimiter
                ejercicio1<caret>
                $delimiter;
            }
        """.trimIndent()
        init(JavaFileType.INSTANCE, input)
        callInlineCompletion()
        delay(1500)
        assertInlineHidden()
        assertFileContent(input)
    }

    fun testDoesNotExpandInPlainText() = myFixture.testInlineCompletion(15.seconds) {
        init(PlainTextFileType.INSTANCE, "ejercicio1<caret>")
        callInlineCompletion()
        delay(1500)
        assertInlineHidden()
        assertFileContent("ejercicio1<caret>")
    }

    fun testDoesNotExpandBeforeExistingCode() = myFixture.testInlineCompletion(15.seconds) {
        val input = """
            class Target {
                void solve() {
                    ejercicio1<caret> + 10;
                }
            }
        """.trimIndent()
        init(JavaFileType.INSTANCE, input)
        callInlineCompletion()
        delay(1500)
        assertInlineHidden()
        assertFileContent(input)
    }
}
