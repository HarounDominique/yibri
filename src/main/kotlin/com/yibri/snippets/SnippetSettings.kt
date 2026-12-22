package com.yibri.snippets

import com.intellij.openapi.components.PersistentStateComponent
import com.intellij.openapi.components.RoamingType
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage
import com.intellij.openapi.components.service

internal data class Snippet(var trigger: String = "", var code: String = "")

@Service(Service.Level.APP)
@State(name = "YibriSnippets", storages = [Storage("yibri-snippets.xml", roamingType = RoamingType.DISABLED)])
internal class SnippetSettings : PersistentStateComponent<SnippetSettings.StoredState> {
    class StoredState {
        var snippets: MutableList<Snippet> = mutableListOf()
    }

    @Volatile private var stored = StoredState()

    override fun getState(): StoredState = copyState(stored.snippets)

    override fun loadState(state: StoredState) {
        stored = copyState(state.snippets)
    }

    fun snippets(): List<Snippet> = stored.snippets.map(Snippet::copy)

    fun find(trigger: String): Snippet? = stored.snippets.firstOrNull { it.trigger == trigger }?.copy()

    fun replaceAll(snippets: List<Snippet>) {
        val validated = HashSet<String>()
        for (snippet in snippets) {
            val error = snippetValidationError(snippet.trigger, snippet.code, validated)
            require(error == null) { error.orEmpty() }
            validated.add(snippet.trigger)
        }
        stored = copyState(snippets)
    }

    private fun copyState(snippets: List<Snippet>): StoredState = StoredState().apply {
        this.snippets = snippets.map(Snippet::copy).toMutableList()
    }

    companion object {
        fun getInstance(): SnippetSettings = service()
    }
}

internal fun snippetValidationError(trigger: String, code: String, existing: Set<String>): String? = when {
    trigger.isEmpty() || !trigger.first().isJavaIdentifierStart() || trigger.any { !it.isJavaIdentifierPart() } ->
        "Enter a single Java identifier as the trigger."
    trigger in existing -> "This trigger is already assigned to a snippet."
    code.isBlank() -> "Enter the Java code to insert."
    else -> null
}
