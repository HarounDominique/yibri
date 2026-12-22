package com.yibri.editor

import com.intellij.codeInsight.inline.completion.DefaultInlineCompletionInsertHandler
import com.intellij.codeInsight.inline.completion.InlineCompletionEvent
import com.intellij.codeInsight.inline.completion.InlineCompletionInsertEnvironment
import com.intellij.codeInsight.inline.completion.InlineCompletionInsertHandler
import com.intellij.codeInsight.inline.completion.InlineCompletionProvider
import com.intellij.codeInsight.inline.completion.InlineCompletionProviderID
import com.intellij.codeInsight.inline.completion.InlineCompletionRequest
import com.intellij.codeInsight.inline.completion.elements.InlineCompletionElement
import com.intellij.codeInsight.inline.completion.elements.InlineCompletionGrayTextElement
import com.intellij.codeInsight.inline.completion.elements.InlineCompletionSkipTextElement
import com.intellij.codeInsight.inline.completion.suggestion.InlineCompletionSingleSuggestion
import com.intellij.codeInsight.inline.completion.suggestion.InlineCompletionSuggestion
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.application.ModalityState
import com.intellij.openapi.application.ReadConstraint
import com.intellij.openapi.application.constrainedReadAction
import com.intellij.openapi.command.CommandProcessor
import com.intellij.openapi.util.Key
import com.intellij.openapi.util.TextRange
import com.intellij.openapi.util.UserDataHolderBase
import com.intellij.psi.PsiJavaFile
import com.yibri.java.JavaPredictions
import kotlinx.coroutines.delay

internal class YibriInlineCompletionProvider : InlineCompletionProvider {
    override val id = InlineCompletionProviderID("Yibri")

    override fun isEnabled(event: InlineCompletionEvent): Boolean =
        event is InlineCompletionEvent.DocumentChange || event is InlineCompletionEvent.DirectCall

    // A custom trigger must match exactly even if the next typed character matches the preview.
    override fun restartOn(event: InlineCompletionEvent): Boolean = event is InlineCompletionEvent.DocumentChange

    override val insertHandler: InlineCompletionInsertHandler = object : DefaultInlineCompletionInsertHandler() {
        override fun afterInsertion(environment: InlineCompletionInsertEnvironment, elements: List<InlineCompletionElement>) {
            super.afterInsertion(environment, elements)
            val acceptance = environment.getUserData(SNIPPET_ACCEPTANCE) ?: return
            if (elements.joinToString("") { it.text } != acceptance.code) return
            val document = environment.editor.document
            val insertedRange = environment.insertedRange
            val triggerStart = insertedRange.startOffset - acceptance.trigger.length
            if (triggerStart < 0 || insertedRange.endOffset > document.textLength) return
            val triggerRange = TextRange(triggerStart, insertedRange.startOffset)
            if (document.getText(triggerRange) != acceptance.trigger || document.getText(insertedRange) != acceptance.code) return
            // The IDE still observes the original inserted range in its after-insert event.
            // Remove the trigger in the next UI operation, grouping both edits into one undo.
            val triggerMarker = document.createRangeMarker(triggerRange)
            val codeMarker = document.createRangeMarker(insertedRange)
            val project = environment.file.project
            val processor = CommandProcessor.getInstance()
            val group = Any()
            processor.setCurrentCommandGroupId(group)
            val name = processor.currentCommandName ?: "Expand Yibri snippet"
            val application = ApplicationManager.getApplication()
            application.invokeLater({
                try {
                    if (project.isDisposed || environment.editor.isDisposed || !triggerMarker.isValid || !codeMarker.isValid) return@invokeLater
                    processor.executeCommand(project, {
                        application.runWriteAction {
                            val trigger = TextRange(triggerMarker.startOffset, triggerMarker.endOffset)
                            val code = TextRange(codeMarker.startOffset, codeMarker.endOffset)
                            if (trigger.endOffset == code.startOffset && document.getText(trigger) == acceptance.trigger &&
                                document.getText(code) == acceptance.code) {
                                document.deleteString(trigger.startOffset, trigger.endOffset)
                            }
                        }
                    }, name, group)
                } finally {
                    triggerMarker.dispose()
                    codeMarker.dispose()
                }
            }, ModalityState.current())
        }
    }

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

        val data = UserDataHolderBase()
        prediction.triggerToReplace?.let { trigger ->
            data.putUserData(SNIPPET_ACCEPTANCE, SnippetAcceptance(trigger, prediction.insertedText))
        }
        return InlineCompletionSingleSuggestion.build(data) {
            if (prediction.beforeExisting.isNotEmpty()) emit(InlineCompletionGrayTextElement(prediction.beforeExisting))
            if (prediction.existing.isNotEmpty()) emit(InlineCompletionSkipTextElement(prediction.existing))
            if (prediction.afterExisting.isNotEmpty()) emit(InlineCompletionGrayTextElement(prediction.afterExisting))
        }
    }

    private data class SnippetAcceptance(val trigger: String, val code: String)

    private companion object {
        val SNIPPET_ACCEPTANCE = Key.create<SnippetAcceptance>("yibri.snippet.acceptance")
    }
}
