package com.yibri.java

import com.intellij.ide.highlighter.JavaFileType
import com.intellij.openapi.fileEditor.FileDocumentManager
import com.intellij.openapi.progress.ProgressManager
import com.intellij.openapi.project.Project
import com.intellij.openapi.roots.GeneratedSourcesFilter
import com.intellij.openapi.roots.ProjectFileIndex
import com.intellij.openapi.roots.ProjectRootModificationTracker
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.openapi.vfs.VirtualFileManager
import com.intellij.psi.*
import com.intellij.psi.search.FileTypeIndex
import com.intellij.psi.search.GlobalSearchScope
import com.intellij.psi.util.PsiTreeUtil
import com.yibri.predict.PredictionEngine
import java.util.concurrent.ConcurrentHashMap

internal data class VariableUse(val name: String, val type: String, val start: Int, val end: Int)

internal data class CodeFragment(
    val text: String,
    val sourceIndent: String,
    val offset: Int,
    val variables: List<VariableUse>,
) {
    fun normalized(text: String = this.text): String = text.lines().mapIndexed { index, line ->
        if (index == 0) line else line.removePrefix(sourceIndent)
    }.joinToString("\n")
}

/** A bounded, project-local cache. Only files whose content stamp changes are parsed again. */
internal class ProjectFragments(private val project: Project) {
    private data class CachedFile(val stamp: Long, val fragments: List<CodeFragment>)
    private data class FileList(
        val refreshedAt: Long,
        val vfsStamp: Long,
        val rootsStamp: Long,
        val files: List<VirtualFile>,
    )

    private val cache = ConcurrentHashMap<VirtualFile, CachedFile>()
    @Volatile private var fileList: FileList? = null

    fun current(file: PsiJavaFile): List<CodeFragment> {
        val virtualFile = file.virtualFile ?: return emptyList()
        if (!ProjectFileIndex.getInstance(project).isInSourceContent(virtualFile) ||
            GeneratedSourcesFilter.isGeneratedSourceByAnyFilter(virtualFile, project)) return emptyList()
        return extractCached(file)
    }

    fun others(currentFile: PsiJavaFile): Sequence<CodeFragment> = sequence {
        val files = projectFiles()
        val deadline = System.nanoTime() + SCAN_BUDGET_NANOS
        for (virtualFile in files) {
            ProgressManager.checkCanceled()
            if (System.nanoTime() >= deadline) break
            if (!virtualFile.isValid || virtualFile == currentFile.virtualFile) continue
            val document = FileDocumentManager.getInstance().getCachedDocument(virtualFile)
            if (document != null && !PsiDocumentManager.getInstance(project).isCommitted(document)) continue
            val stamp = document?.modificationStamp ?: virtualFile.modificationStamp
            val previous = cache[virtualFile]
            val fragments = if (previous != null && previous.stamp == stamp) {
                previous.fragments
            } else {
                val file = PsiManager.getInstance(project).findFile(virtualFile) as? PsiJavaFile ?: continue
                if (file.textLength > MAX_FILE_LENGTH) continue
                extractCached(file)
            }
            yieldAll(fragments)
        }
    }

    private fun projectFiles(): List<VirtualFile> {
        val now = System.nanoTime()
        val vfsStamp = VirtualFileManager.getInstance().structureModificationCount
        val rootsStamp = ProjectRootModificationTracker.getInstance(project).modificationCount
        val previous = fileList
        if (previous != null && previous.vfsStamp == vfsStamp && previous.rootsStamp == rootsStamp &&
            now - previous.refreshedAt < FILE_LIST_TTL_NANOS) return previous.files
        val index = ProjectFileIndex.getInstance(project)
        val files = FileTypeIndex.getFiles(JavaFileType.INSTANCE, GlobalSearchScope.projectScope(project))
            .asSequence()
            .filter { it.isValid && it.length <= MAX_FILE_LENGTH && index.isInSourceContent(it) }
            .filterNot { GeneratedSourcesFilter.isGeneratedSourceByAnyFilter(it, project) }
            .sortedBy { it.path }
            .take(MAX_FILES)
            .toList()
        fileList = FileList(now, vfsStamp, rootsStamp, files)
        // Current files are extracted separately; remove cached entries no longer in scope.
        cache.keys.retainAll(files.toSet())
        return files
    }

    private fun extractCached(file: PsiJavaFile): List<CodeFragment> {
        if (file.textLength > MAX_FILE_LENGTH) return emptyList()
        val virtualFile = file.virtualFile ?: return extract(file)
        val stamp = FileDocumentManager.getInstance().getCachedDocument(virtualFile)?.modificationStamp
            ?: virtualFile.modificationStamp
        cache[virtualFile]?.takeIf { it.stamp == stamp }?.let { return it.fragments }
        val fragments = extract(file)
        cache[virtualFile] = CachedFile(stamp, fragments)
        return fragments
    }

    private fun extract(file: PsiJavaFile): List<CodeFragment> {
        val fileText = file.text
        val result = ArrayList<CodeFragment>()
        for (statement in PsiTreeUtil.findChildrenOfType(file, PsiStatement::class.java)) {
            ProgressManager.checkCanceled()
            if (result.size >= MAX_STATEMENTS) break
            if (statement.parent !is PsiCodeBlock || statement is PsiBlockStatement || statement is PsiEmptyStatement) continue
            val start = statement.textRange.startOffset
            val lineStart = fileText.lastIndexOf('\n', start - 1) + 1
            val indentation = fileText.substring(lineStart, start).takeWhile { it == ' ' || it == '\t' }
            val text = statement.text
            val fragment = CodeFragment(text, indentation, start, emptyList())
            if (!PredictionEngine.withinLimits(fragment.normalized()) || PsiTreeUtil.hasErrorElements(statement)) continue
            val variables = PsiTreeUtil.findChildrenOfType(statement, PsiReferenceExpression::class.java)
                .mapNotNull { reference ->
                    if (reference.qualifierExpression != null) return@mapNotNull null
                    val variable = reference.resolve() as? PsiVariable ?: return@mapNotNull null
                    if (PsiTreeUtil.isAncestor(statement, variable, false)) return@mapNotNull null
                    val range = reference.textRange
                    VariableUse(variable.name ?: return@mapNotNull null, variable.type.canonicalText,
                        range.startOffset - start, range.endOffset - start)
                }
            result.add(fragment.copy(variables = variables))
        }
        return result
    }

    private companion object {
        const val MAX_FILES = 150
        const val MAX_STATEMENTS = 500
        const val MAX_FILE_LENGTH = 200_000
        const val FILE_LIST_TTL_NANOS = 2_000_000_000L
        const val SCAN_BUDGET_NANOS = 150_000_000L
    }
}
