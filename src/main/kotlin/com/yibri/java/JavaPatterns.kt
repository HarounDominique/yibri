package com.yibri.java

import com.intellij.pom.java.LanguageLevel
import com.intellij.psi.*
import com.intellij.psi.util.InheritanceUtil
import com.intellij.psi.util.PsiUtil
import com.yibri.predict.PredictionCandidate

internal object JavaPatterns {
    fun candidates(context: PsiElement, variables: List<PsiVariable>, method: PsiMethod?): List<PredictionCandidate> {
        val result = mutableListOf<PredictionCandidate>()
        val iterable = variables.singleOrNull { it.type is PsiArrayType || InheritanceUtil.isInheritor(it.type, "java.lang.Iterable") }
        if (iterable != null) {
            val type = iterable.type
            val component = (type as? PsiArrayType)?.componentType ?: PsiUtil.extractIterableTypeParameter(type, false)
            val elementType = if (PsiUtil.getLanguageLevel(context).isAtLeast(LanguageLevel.JDK_10)) "var"
                else component?.canonicalText ?: "Object"
            val name = freeName("item", variables)
            result.add(PredictionCandidate("for ($elementType $name : ${iterable.name}) {\n}"))
        } else {
            val indexName = freeName("i", variables)
            result.add(PredictionCandidate("for (int $indexName = 0; $indexName < 10; $indexName++) {\n}"))
        }

        val boolean = variables.singleOrNull { it.type == PsiTypes.booleanType() }
        val reference = variables.singleOrNull { it.type !is PsiPrimitiveType }
        if (boolean != null) {
            result.add(PredictionCandidate("if (${boolean.name}) {\n}"))
        } else if (reference != null) {
            result.add(PredictionCandidate("if (${reference.name} != null) {\n}"))
        }

        val returnType = method?.returnType
        if (returnType == PsiTypes.voidType()) {
            result.add(PredictionCandidate("return;"))
        } else if (returnType != null) {
            variables.singleOrNull { returnType.isAssignableFrom(it.type) }?.let {
                result.add(PredictionCandidate("return ${it.name};"))
            }
        }
        val printable = variables.singleOrNull()?.name.orEmpty()
        result.add(PredictionCandidate("System.out.println($printable);"))
        return result
    }

    private fun freeName(base: String, variables: List<PsiVariable>): String {
        val names = variables.mapTo(HashSet()) { it.name }
        return generateSequence(base) { previous ->
            if (previous == base) "${base}2" else base + (previous.removePrefix(base).toInt() + 1)
        }.first { it !in names }
    }
}
