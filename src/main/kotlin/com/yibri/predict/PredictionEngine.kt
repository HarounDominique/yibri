package com.yibri.predict

internal data class PredictionCandidate(
    val text: String,
    val frequency: Int = 1,
    val proximity: Int = 0,
)

/** Existing editor text is represented separately so accepting a suggestion never duplicates it. */
internal data class Prediction(
    val beforeExisting: String,
    val existing: String = "",
    val afterExisting: String = "",
    val triggerToReplace: String? = null,
) {
    val insertedText: String get() = beforeExisting + afterExisting
}

internal object PredictionEngine {
    const val MAX_LINES = 6
    const val MAX_LENGTH = 400

    fun predict(
        prefix: String,
        indentation: String,
        trailingText: String,
        candidates: Collection<PredictionCandidate>,
    ): Prediction? {
        if (prefix.trim().length < 2) return null
        val trailing = trailingText.trimEnd()
        val ranked = candidates
            .filter { it.text.startsWith(prefix) && withinLimits(it.text) }
            .groupBy { it.text }
            .map { (text, matches) ->
                PredictionCandidate(text, matches.sumOf { it.frequency }, matches.maxOf { it.proximity })
            }
            .sortedWith(compareByDescending<PredictionCandidate> { it.proximity }
                .thenByDescending { it.frequency }
                .thenBy { it.text.length }
                .thenBy { it.text })

        for (candidate in ranked) {
            val continuation = candidate.text.removePrefix(prefix)
            if (trailing.isEmpty()) {
                val rendered = continuation.replace("\n", "\n$indentation")
                if (rendered.isNotBlank() && withinLimits(prefix + rendered)) return Prediction(rendered)
                continue
            }
            // Preserve a matching suffix or a closing token that IntelliJ has already inserted.
            val firstLine = continuation.substringBefore('\n')
            val existingAt = when {
                '\n' !in continuation && continuation.endsWith(trailing) -> continuation.length - trailing.length
                trailing.all { it in ")]};" } -> firstLine.indexOf(trailing)
                else -> -1
            }
            if (existingAt < 0) continue
            val before = continuation.substring(0, existingAt)
            val after = continuation.substring(existingAt + trailing.length).replace("\n", "\n$indentation")
            if ((before + after).isNotBlank() && withinLimits(prefix + before + trailing + after)) {
                return Prediction(before, trailing, after)
            }
        }
        return null
    }

    fun withinLimits(text: String): Boolean =
        text.length <= MAX_LENGTH && text.count { it == '\n' } < MAX_LINES
}
