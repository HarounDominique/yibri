package com.yibri.editor

import com.intellij.codeInsight.inline.completion.InlineCompletionEvent
import com.intellij.codeInsight.inline.completion.InlineCompletionProvider
import com.intellij.codeInsight.inline.completion.InlineCompletionProviderID
import com.intellij.codeInsight.inline.completion.InlineCompletionRequest
import com.intellij.codeInsight.inline.completion.elements.InlineCompletionGrayTextElement
import com.intellij.codeInsight.inline.completion.elements.InlineCompletionSkipTextElement
import com.intellij.codeInsight.inline.completion.suggestion.InlineCompletionSingleSuggestion
import com.intellij.codeInsight.inline.completion.suggestion.InlineCompletionSuggestion
import com.intellij.openapi.application.ReadConstraint
import com.intellij.openapi.application.constrainedReadAction
import com.intellij.psi.PsiJavaFile
import com.yibri.java.JavaPredictions
import kotlinx.coroutines.delay

internal class YibriInlineCompletionProvider : InlineCompletionProvider {
    override val id = InlineCompletionProviderID("Yibri")

    override fun isEnabled(event: InlineCompletionEvent): Boolean =
        event is InlineCompletionEvent.DocumentChange || event is InlineCompletionEvent.DirectCall

    override suspend fun getSuggestion(request: InlineCompletionRequest): InlineCompletionSuggestion {
        val file = request.file as? PsiJavaFile ?: return InlineCompletionSuggestion.Empty
        val project = file.project
        val stamp = request.document.modificationStamp
        // The native inline completion cancels the coroutine when the request becomes obsolete.
        delay(75)
        val prediction = constrainedReadAction(
            ReadConstraint.inSmartMode(project),
            ReadConstraint.withDocumentsCommitted(project),
        ) {
            if (project.isDisposed || !file.isValid || request.editor.isDisposed ||
                request.document.modificationStamp != stamp) null
            else project.getService(JavaPredictions::class.java).predict(file, request.document, request.endOffset)
        } ?: return InlineCompletionSuggestion.Empty
        if (request.document.modificationStamp != stamp) return InlineCompletionSuggestion.Empty

        return InlineCompletionSingleSuggestion.build {
            if (prediction.beforeExisting.isNotEmpty()) emit(InlineCompletionGrayTextElement(prediction.beforeExisting))
            if (prediction.existing.isNotEmpty()) emit(InlineCompletionSkipTextElement(prediction.existing))
            if (prediction.afterExisting.isNotEmpty()) emit(InlineCompletionGrayTextElement(prediction.afterExisting))
        }
    }
}
