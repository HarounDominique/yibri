package com.yibri.java

import com.intellij.openapi.components.Service
import com.intellij.openapi.editor.Document
import com.intellij.openapi.progress.ProgressManager
import com.intellij.openapi.project.Project
import com.intellij.psi.*
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.util.IncorrectOperationException
import com.yibri.predict.Prediction
import com.yibri.predict.PredictionCandidate
import com.yibri.predict.PredictionEngine

@Service(Service.Level.PROJECT)
internal class JavaPredictions(private val project: Project) {
    private val fragments = ProjectFragments(project)

    /** Called under a read action with the current document committed. */
    fun predict(file: PsiFile, document: Document, offset: Int): Prediction? {
        if (file !is PsiJavaFile || !file.isWritable || offset !in 1..document.textLength) return null
        val line = document.getLineNumber(offset)
        val start = document.getLineStartOffset(line)
        val linePrefix = document.charsSequence.subSequence(start, offset).toString()
        val indent = linePrefix.takeWhile { it == ' ' || it == '\t' }
        val prefix = linePrefix.removePrefix(indent)
        if (prefix.trim().length < 2) return null
        val trailing = document.charsSequence.subSequence(offset, document.getLineEndOffset(line)).toString()
        val context = file.findElementAt(offset - 1) ?: return null
        if (PsiTreeUtil.getParentOfType(context, PsiCodeBlock::class.java, false) == null) return null
        if (PsiTreeUtil.getParentOfType(context, PsiComment::class.java, false) != null) return null
        val literal = PsiTreeUtil.getParentOfType(context, PsiLiteralExpression::class.java, false)
        if (literal?.type?.equalsToText("java.lang.String") == true || literal?.type == PsiTypes.charType()) return null

        val method = PsiTreeUtil.getParentOfType(context, PsiMethod::class.java)
        val variables = visibleVariables(context, method)
        val factory = JavaPsiFacade.getElementFactory(project)
        val sources = fragments.current(file).asSequence()
            .filterNot { offset in it.offset..(it.offset + it.text.length) }
            .map { it to 2 } + fragments.others(file).map { it to 1 }

        val candidateCounts = LinkedHashMap<Pair<String, Int>, Int>()
        for ((fragment, proximity) in sources) {
            ProgressManager.checkCanceled()
            if (!possiblyMatches(fragment, prefix)) continue
            val text = adapt(fragment, context, variables, factory) ?: continue
            if (!text.startsWith(prefix)) continue
            val key = text to proximity
            candidateCounts[key] = (candidateCounts[key] ?: 0) + 1
            if (candidateCounts.size >= MAX_CANDIDATES) break
        }
        val candidates = candidateCounts.mapNotNull { (key, frequency) ->
            val (text, proximity) = key
            if (validStatement(text, context, method, variables, factory)) PredictionCandidate(text, frequency, proximity) else null
        } + JavaPatterns.candidates(context, variables, method).filter {
            it.text.startsWith(prefix) && validStatement(it.text, context, method, variables, factory)
        }
        return PredictionEngine.predict(prefix, indent, trailing, candidates)
    }

    private fun visibleVariables(context: PsiElement, method: PsiMethod?): List<PsiVariable> {
        val scope = method ?: PsiTreeUtil.getParentOfType(context, PsiCodeBlock::class.java) ?: return emptyList()
        val names = PsiTreeUtil.findChildrenOfType(scope, PsiVariable::class.java).mapNotNull { it.name }.toMutableSet()
        PsiTreeUtil.getParentOfType(context, PsiClass::class.java)?.allFields?.mapNotNullTo(names) { it.name }
        val helper = JavaPsiFacade.getInstance(project).resolveHelper
        return names.sorted().mapNotNull { helper.resolveAccessibleReferencedVariable(it, context) }
    }

    private fun possiblyMatches(fragment: CodeFragment, prefix: String): Boolean {
        val raw = fragment.text
        return raw.startsWith(prefix) || fragment.variables.any { use ->
            use.start < prefix.length && raw.take(use.start) == prefix.take(use.start)
        }
    }

    private fun adapt(
        fragment: CodeFragment,
        context: PsiElement,
        variables: List<PsiVariable>,
        factory: PsiElementFactory,
    ): String? {
        val substitutions = mutableMapOf<Pair<String, String>, String>()
        val used = mutableSetOf<String>()
        for (use in fragment.variables) {
            val key = use.name to use.type
            if (key in substitutions) continue
            val expected = try {
                factory.createTypeFromText(use.type, context)
            } catch (_: IncorrectOperationException) {
                return null
            }
            val compatible = variables.filter { expected.isAssignableFrom(it.type) && it.name !in used }
            val target = compatible.firstOrNull { it.name == use.name } ?: compatible.singleOrNull() ?: return null
            val name = target.name ?: return null
            substitutions[key] = name
            used.add(name)
        }
        val result = StringBuilder(fragment.text)
        for (use in fragment.variables.sortedByDescending { it.start }) {
            result.replace(use.start, use.end, substitutions.getValue(use.name to use.type))
        }
        return fragment.normalized(result.toString())
    }

    private fun validStatement(
        text: String,
        context: PsiElement,
        method: PsiMethod?,
        variables: List<PsiVariable>,
        factory: PsiElementFactory,
    ): Boolean {
        if (!PredictionEngine.withinLimits(text)) return false
        val statement = try {
            factory.createStatementFromText(text, context)
        } catch (_: IncorrectOperationException) {
            return false
        }
        if (PsiTreeUtil.hasErrorElements(statement)) return false
        if (PsiTreeUtil.findChildrenOfType(statement, PsiJavaCodeReferenceElement::class.java).any { it.resolve() == null }) return false
        val localNames = variables.filterNot { it is PsiField }.mapTo(HashSet()) { it.name }
        if (PsiTreeUtil.findChildrenOfType(statement, PsiLocalVariable::class.java).any { it.name in localNames }) return false
        if (statement is PsiBreakStatement && statement.findExitedStatement() == null) return false
        if (statement is PsiContinueStatement && statement.findContinuedStatement() == null) return false
        if (PsiTreeUtil.findChildrenOfType(statement, PsiBreakStatement::class.java).any { it.findExitedStatement() == null }) return false
        if (PsiTreeUtil.findChildrenOfType(statement, PsiContinueStatement::class.java).any { it.findContinuedStatement() == null }) return false
        val returns = PsiTreeUtil.findChildrenOfType(statement, PsiReturnStatement::class.java).toMutableList()
        if (statement is PsiReturnStatement && statement !in returns) returns.add(statement)
        for (returnStatement in returns) {
            val returnType = method?.returnType ?: return false
            val value = returnStatement.returnValue
            if (value == null && returnType != PsiTypes.voidType()) return false
            if (value != null && (value.type?.let { returnType.isAssignableFrom(it) } != true)) return false
        }
        return true
    }

    private companion object {
        const val MAX_CANDIDATES = 80
    }
}
