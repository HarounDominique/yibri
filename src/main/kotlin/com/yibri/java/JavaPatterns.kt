package com.yibri.java

import com.intellij.application.options.CodeStyle
import com.intellij.codeInsight.ExceptionUtil
import com.intellij.pom.java.LanguageLevel
import com.intellij.psi.*
import com.intellij.psi.util.InheritanceUtil
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.psi.util.PsiUtil
import com.yibri.predict.PredictionCandidate

/**
 * Built-in keyword catalog. Each keyword expands to the blocks most commonly written with it; the block is only
 * offered where the surrounding Java PSI makes it valid, and `frequency` ranks the usual form above rarer ones.
 * Templates are written with four-space indentation and converted to the file's indent unit.
 */
internal object JavaPatterns {
    /** Clauses that only exist after an `if` or `try` and are validated against that statement. */
    val CLAUSE_KEYWORDS = listOf("else", "catch", "finally")

    fun candidates(context: PsiElement, variables: List<PsiVariable>, method: PsiMethod?): List<PredictionCandidate> {
        val scope = Scope(context, variables, method)
        val result = mutableListOf<PredictionCandidate>()
        fun add(text: String, frequency: Int) {
            result.add(PredictionCandidate(scope.indent(text), frequency))
        }

        loops(scope, ::add)
        conditionals(scope, ::add)
        exceptions(scope, ::add)
        jumps(scope, ::add)
        add("System.out.println(${variables.singleOrNull()?.name.orEmpty()});", 1)
        return result
    }

    private fun loops(scope: Scope, add: (String, Int) -> Unit) {
        val iterable = scope.single { it is PsiArrayType || InheritanceUtil.isInheritor(it, "java.lang.Iterable") }
        val index = scope.freeName("i")
        if (iterable != null) {
            val type = iterable.type
            val component = (type as? PsiArrayType)?.componentType ?: PsiUtil.extractIterableTypeParameter(type, false)
            val elementType = if (scope.atLeast(LanguageLevel.JDK_10)) "var" else component?.canonicalText ?: "Object"
            add("for ($elementType ${scope.freeName("item")} : ${iterable.name}) {\n}", 3)
            val bound = when {
                type is PsiArrayType -> "${iterable.name}.length"
                InheritanceUtil.isInheritor(type, "java.util.List") -> "${iterable.name}.size()"
                else -> null
            }
            if (bound != null) add("for (int $index = 0; $index < $bound; $index++) {\n}", 2)
        } else {
            val limit = scope.single { it == PsiTypes.intType() }?.name ?: "10"
            add("for (int $index = 0; $index < $limit; $index++) {\n}", 2)
        }

        val iterator = scope.single { InheritanceUtil.isInheritor(it, "java.util.Iterator") }
        val queue = scope.single { InheritanceUtil.isInheritor(it, "java.util.Queue") }
        val flag = scope.single { it == PsiTypes.booleanType() }
        iterator?.let { add("while (${it.name}.hasNext()) {\n}", 3) }
        queue?.let { add("while (!${it.name}.isEmpty()) {\n}", 3) }
        flag?.let { add("while (${it.name}) {\n}", 2) }
        add("while (true) {\n}", 1)

        val condition = iterator?.let { "${it.name}.hasNext()" } ?: flag?.name ?: "true"
        add("do {\n} while ($condition);", 1)
    }

    private fun conditionals(scope: Scope, add: (String, Int) -> Unit) {
        val flag = scope.single { it == PsiTypes.booleanType() }
        val reference = scope.single { it !is PsiPrimitiveType }
        val emptiable = scope.single {
            InheritanceUtil.isInheritor(it, "java.util.Collection") || it.equalsToText("java.lang.String")
        }
        val number = scope.single { it == PsiTypes.intType() || it == PsiTypes.longType() }
        flag?.let { add("if (${it.name}) {\n}", 3) }
        reference?.let {
            add("if (${it.name} != null) {\n}", 2)
            if (scope.method?.returnType == PsiTypes.voidType()) add("if (${it.name} == null) {\n    return;\n}", 1)
        }
        emptiable?.let { add("if (${it.name}.isEmpty()) {\n}", 1) }
        number?.let { add("if (${it.name} > 0) {\n}", 1) }

        val previous = scope.previousStatement()
        if (previous is PsiIfStatement && previous.elseBranch == null) {
            add("else {\n}", 3)
            reference?.let { add("else if (${it.name} != null) {\n}", 1) }
        }

        switch(scope, add)
    }

    private fun switch(scope: Scope, add: (String, Int) -> Unit) {
        val arrows = scope.atLeast(LanguageLevel.JDK_14)
        val enum = scope.single { (it as? PsiClassType)?.resolve()?.isEnum == true }
        if (enum != null) {
            val constants = PsiTreeUtil.getChildrenOfTypeAsList((enum.type as PsiClassType).resolve(), PsiEnumConstant::class.java)
                .mapNotNull { it.name }
            if (constants.isNotEmpty() && constants.size <= MAX_ENUM_CASES) {
                val cases = if (arrows) constants.joinToString("") { "    case $it -> {}\n" }
                    else constants.joinToString("") { "    case $it:\n" } + "        break;\n"
                add("switch (${enum.name}) {\n$cases}", 3)
            }
        }
        val switchable = enum ?: scope.single {
            it == PsiTypes.intType() || it == PsiTypes.charType() || it.equalsToText("java.lang.String")
        } ?: return
        val default = if (arrows) "    default -> {}\n" else "    default:\n        break;\n"
        add("switch (${switchable.name}) {\n$default}", 2)
    }

    private fun exceptions(scope: Scope, add: (String, Int) -> Unit) {
        val exception = scope.freeName("e")
        add("try {\n} catch (Exception $exception) {\n}", 3)
        add("try {\n} finally {\n}", 1)

        val hasParameters = scope.method?.parameterList?.isEmpty == false
        add("throw new IllegalArgumentException();", if (hasParameters) 3 else 1)
        add("throw new IllegalStateException();", 2)
        add("throw new UnsupportedOperationException();", 1)

        val tryStatement = scope.previousStatement() as? PsiTryStatement ?: return
        if (tryStatement.finallyBlock != null) return
        val caught = tryStatement.catchBlockParameters.map { it.type }
        val uncaught = tryStatement.tryBlock?.let { ExceptionUtil.collectUnhandledExceptions(it, it) }.orEmpty()
            .filter { thrown -> caught.none { it.isAssignableFrom(thrown) } }
            .sortedBy { it.canonicalText }
        uncaught.firstOrNull()?.let {
            // The short name wins when it resolves (imported); otherwise only the qualified one validates.
            add("catch (${it.presentableText} $exception) {\n}", 3)
            add("catch (${it.canonicalText} $exception) {\n}", 3)
        }
        if (caught.none { it.equalsToText("java.lang.Exception") || it.equalsToText("java.lang.Throwable") }) {
            add("catch (Exception $exception) {\n}", 2)
        }
        add("finally {\n}", 1)
    }

    private fun jumps(scope: Scope, add: (String, Int) -> Unit) {
        val returnType = scope.method?.returnType
        when {
            returnType == PsiTypes.voidType() -> add("return;", 2)
            returnType != null -> {
                val value = scope.variables.singleOrNull { returnType.isAssignableFrom(it.type) }
                if (value != null) add("return ${value.name};", 3)
                add("return ${defaultValue(returnType)};", 1)
            }
        }
        add("break;", 2)
        add("continue;", 1)
    }

    private fun defaultValue(type: PsiType): String = when (type) {
        PsiTypes.booleanType() -> "false"
        PsiTypes.charType() -> "'\\0'"
        PsiTypes.longType() -> "0L"
        PsiTypes.floatType() -> "0f"
        PsiTypes.doubleType() -> "0.0"
        is PsiPrimitiveType -> "0"
        else -> "null"
    }

    private class Scope(val context: PsiElement, val variables: List<PsiVariable>, val method: PsiMethod?) {
        private val unit = CodeStyle.getIndentOptions(context.containingFile).let {
            if (it.USE_TAB_CHARACTER) "\t" else " ".repeat(it.INDENT_SIZE)
        }

        fun single(predicate: (PsiType) -> Boolean): PsiVariable? = variables.singleOrNull { predicate(it.type) }

        fun atLeast(level: LanguageLevel) = PsiUtil.getLanguageLevel(context).isAtLeast(level)

        fun freeName(base: String): String {
            val names = variables.mapTo(HashSet()) { it.name }
            return generateSequence(base) { previous ->
                if (previous == base) "${base}2" else base + (previous.removePrefix(base).toInt() + 1)
            }.first { it !in names }
        }

        fun indent(text: String): String = text.lines().joinToString("\n") { line ->
            val depth = line.takeWhile { it == ' ' }.length / 4
            unit.repeat(depth) + line.substring(depth * 4)
        }

        /** The statement a clause such as `else` or `catch` would attach to, if the caret line starts one. */
        fun previousStatement(): PsiStatement? {
            if (context is PsiKeyword && context.text in CLAUSE_KEYWORDS) {
                // A complete clause keyword is already parsed into its if/try statement.
                return PsiTreeUtil.getParentOfType(context, PsiIfStatement::class.java, PsiTryStatement::class.java)
            }
            val current = PsiTreeUtil.getParentOfType(context, PsiStatement::class.java, false) ?: return null
            return PsiTreeUtil.skipWhitespacesAndCommentsBackward(current) as? PsiStatement
        }
    }

    private const val MAX_ENUM_CASES = 4
}
