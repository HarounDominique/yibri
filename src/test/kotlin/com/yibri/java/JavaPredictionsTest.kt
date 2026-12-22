package com.yibri.java

import com.intellij.ide.highlighter.JavaFileType
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.openapi.fileTypes.PlainTextFileType
import com.intellij.psi.PsiDocumentManager
import com.intellij.testFramework.fixtures.LightJavaCodeInsightFixtureTestCase

class JavaPredictionsTest : LightJavaCodeInsightFixtureTestCase() {
    override fun getProjectDescriptor() = JAVA_21

    private fun predict(): String? = project.getService(JavaPredictions::class.java)
        .predict(myFixture.file, myFixture.editor.document, myFixture.caretOffset)?.insertedText

    fun testBuiltInLoopUsesVisibleArray() {
        myFixture.configureByText(JavaFileType.INSTANCE, """
            class Target {
                void run(String[] names) {
                    fo<caret>
                }
            }
        """.trimIndent())
        val result = predict()
        assertNotNull(result)
        assertTrue(result!!.startsWith("r ("))
        assertTrue(result.contains(": names) {"))
    }

    fun testAdaptsProjectFragmentToCompatibleVariable() {
        myFixture.addFileToProject("Source.java", """
            class Source {
                void run(String user) {
                    if (user == null) {
                        return;
                    }
                }
            }
        """.trimIndent())
        myFixture.configureByText(JavaFileType.INSTANCE, """
            class Target {
                void run(String selectedUser) {
                    if (<caret>
                }
            }
        """.trimIndent())
        assertEquals("selectedUser == null) {\n            return;\n        }", predict())
    }

    fun testRejectsAmbiguousProjectVariableAdaptation() {
        myFixture.addFileToProject("Source.java", """
            class Source {
                void run(String user) {
                    if (user == null) { return; }
                }
            }
        """.trimIndent())
        myFixture.configureByText(JavaFileType.INSTANCE, """
            class Target {
                void run(String first, String second) {
                    if (<caret>
                }
            }
        """.trimIndent())
        assertNull(predict())
    }

    fun testProjectFragmentUpdatesWhenSourceChanges() {
        val source = myFixture.addFileToProject("Source.java", """
            class Source {
                void run() {
                    System.out.println("alpha");
                }
            }
        """.trimIndent())
        myFixture.configureByText(JavaFileType.INSTANCE, """
            class Target {
                void run() {
                    System.out.pr<caret>
                }
            }
        """.trimIndent())
        assertEquals("intln(\"alpha\");", predict())
        val document = PsiDocumentManager.getInstance(project).getDocument(source)!!
        WriteCommandAction.runWriteCommandAction(project) {
            val start = document.text.indexOf("alpha")
            document.replaceString(start, start + 5, "beta")
            PsiDocumentManager.getInstance(project).commitDocument(document)
        }
        assertEquals("intln(\"beta\");", predict())
    }

    fun testRejectsUnavailableMethods() {
        myFixture.addFileToProject("Source.java", """
            class Source {
                void run() {
                    privateHelper();
                }
                void privateHelper() {}
            }
        """.trimIndent())
        myFixture.configureByText(JavaFileType.INSTANCE, """
            class Target {
                void run() {
                    privateH<caret>
                }
            }
        """.trimIndent())
        assertNull(predict())
    }

    fun testRejectsJumpOutsideLoop() {
        myFixture.addFileToProject("Source.java", """
            class Source {
                void run() { while (true) { break; } }
            }
        """.trimIndent())
        myFixture.configureByText(JavaFileType.INSTANCE, """
            class Target {
                void run() {
                    br<caret>
                }
            }
        """.trimIndent())
        assertNull(predict())
    }

    fun testRejectsDuplicateLocalDeclaration() {
        myFixture.addFileToProject("Source.java", """
            class Source {
                void run() { int value = 1; }
            }
        """.trimIndent())
        myFixture.configureByText(JavaFileType.INSTANCE, """
            class Target {
                void run(int value) {
                    int va<caret>
                }
            }
        """.trimIndent())
        assertNull(predict())
    }

    fun testNewFileInvalidatesProjectFileList() {
        myFixture.configureByText(JavaFileType.INSTANCE, """
            class Target {
                void run() {
                    System.out.pr<caret>
                }
            }
        """.trimIndent())
        assertEquals("intln();", predict())
        myFixture.addFileToProject("Source.java", """
            class Source {
                void run() { System.out.println("new"); }
            }
        """.trimIndent())
        assertEquals("intln(\"new\");", predict())
    }

    fun testSuppressesNonJavaAndComments() {
        myFixture.configureByText(PlainTextFileType.INSTANCE, "fo<caret>")
        assertNull(predict())
        myFixture.configureByText(JavaFileType.INSTANCE, """
            class Target {
                void run() {
                    // fo<caret>
                }
            }
        """.trimIndent())
        assertNull(predict())
    }

    private fun predictIn(body: String, signature: String = "void run()", members: String = ""): String? {
        myFixture.configureByText(JavaFileType.INSTANCE,
            "import java.util.*;\nimport java.io.*;\nclass Target {\n$members    $signature {\n$body\n    }\n}")
        return predict()
    }

    fun testIndexedLoopUsesListSizeWhenForEachIsNotPreferred() {
        assertEquals("r (var item : names) {\n        }", predictIn("        fo<caret>", "void run(List<String> names)"))
        assertEquals("r (int i = 0; i < total; i++) {\n        }", predictIn("        fo<caret>", "void run(int total)"))
    }

    fun testWhileUsesIteratorOrQueue() {
        assertEquals("ile (it.hasNext()) {\n        }", predictIn("        wh<caret>", "void run(Iterator<String> it)"))
        assertEquals("ile (!pending.isEmpty()) {\n        }", predictIn("        wh<caret>", "void run(Deque<String> pending)"))
        assertEquals("ile (true) {\n        }", predictIn("        wh<caret>"))
    }

    fun testDoWhile() {
        assertEquals(" {\n        } while (running);", predictIn("        do<caret>", "void run(boolean running)"))
    }

    fun testElseOnlyAfterIfWithoutElse() {
        assertEquals("se {\n        }", predictIn("        if (ready) {\n        }\n        el<caret>", "void run(boolean ready)"))
        assertEquals(" {\n        }", predictIn("        if (ready) {\n        }\n        else<caret>", "void run(boolean ready)"))
        assertNull(predictIn("        el<caret>", "void run(boolean ready)"))
    }

    fun testTryCatchAndCheckedExceptionClause() {
        assertEquals("y {\n        } catch (Exception e) {\n        }", predictIn("        tr<caret>"))
        assertEquals("tch (FileNotFoundException e) {\n        }",
            predictIn("        try {\n            new FileReader(\"a\");\n        }\n        ca<caret>"))
        assertEquals("nally {\n        }",
            predictIn("        try {\n        } catch (Exception e) {\n        }\n        fi<caret>"))
    }

    fun testThrowPrefersArgumentCheckWithParameters() {
        assertEquals("row new IllegalArgumentException();", predictIn("        th<caret>", "void run(String name)"))
        assertEquals("row new IllegalStateException();", predictIn("        th<caret>"))
    }

    fun testSwitchListsEnumConstants() {
        assertEquals("itch (mode) {\n            case ON -> {}\n            case OFF -> {}\n        }",
            predictIn("        sw<caret>", "void run(Mode mode)", "    enum Mode { ON, OFF }\n"))
        assertEquals("itch (code) {\n            default -> {}\n        }", predictIn("        sw<caret>", "void run(int code)"))
    }

    fun testReturnDefaultsAndJumpsInsideLoops() {
        assertEquals("turn false;", predictIn("        re<caret>", "boolean run()"))
        assertEquals("eak;", predictIn("        while (true) {\n            br<caret>\n        }"))
        assertEquals("ntinue;", predictIn("        for (;;) {\n            co<caret>\n        }"))
        assertNull(predictIn("        co<caret>"))
    }
}
