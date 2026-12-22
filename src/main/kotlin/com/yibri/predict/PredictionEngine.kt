package com.yibri.predict

internal data class PredictionCandidate(
    val text: String,
    val frequency: Int = 1,
    val proximity: Int = 0,
)

internal object PredictionEngine {
    const val MAX_LINES = 6
    const val MAX_LENGTH = 400

    fun predict(
        prefix: String,
        indentation: String,
        trailingText: String,
        candidates: Collection<PredictionCandidate>,
    ): String? {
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
            var continuation = candidate.text.removePrefix(prefix)
            if (trailing.isNotEmpty()) {
                // A completion can fill the gap before existing text, but cannot overwrite it.
                if ('\n' in continuation || !continuation.endsWith(trailing)) continue
                continuation = continuation.removeSuffix(trailing)
            }
            if (continuation.isNotBlank()) {
                val rendered = continuation.replace("\n", "\n$indentation")
                if (withinLimits(prefix + rendered)) return rendered
            }
        }
        return null
    }

    fun withinLimits(text: String): Boolean =
        text.length <= MAX_LENGTH && text.count { it == '\n' } < MAX_LINES
}
