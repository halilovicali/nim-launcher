package app.nim.launcher

import java.text.Normalizer
import java.util.Locale

object FuzzySearch {
    fun search(query: String, apps: List<AppEntry>, limit: Int = 12): List<AppEntry> {
        val needle = normalize(query)
        if (needle.isEmpty()) return emptyList()

        return apps
            .mapNotNull { app ->
                val originalScore = score(needle, normalize(app.label))
                val customScore = app.customName?.let { score(needle, normalize(it)) }
                val bestScore = customScore?.let { maxOf(it, originalScore ?: it) } ?: originalScore
                bestScore?.let { it to app }
            }
            .sortedWith(
                compareByDescending<Pair<Int, AppEntry>> { it.first }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.second.displayName },
            )
            .take(limit)
            .map { it.second }
    }

    internal fun score(normalizedQuery: String, normalizedCandidate: String): Int? {
        if (normalizedQuery.isEmpty()) return 0
        if (normalizedCandidate == normalizedQuery) return 10_000
        if (normalizedCandidate.startsWith(normalizedQuery)) {
            return 8_000 - (normalizedCandidate.length - normalizedQuery.length)
        }

        val containedAt = normalizedCandidate.indexOf(normalizedQuery)
        if (containedAt >= 0) return 6_000 - containedAt * 10

        var queryIndex = 0
        var firstMatch = -1
        var lastMatch = -1
        var gaps = 0
        for (candidateIndex in normalizedCandidate.indices) {
            if (normalizedCandidate[candidateIndex] == normalizedQuery[queryIndex]) {
                if (firstMatch < 0) firstMatch = candidateIndex
                if (lastMatch >= 0) gaps += candidateIndex - lastMatch - 1
                lastMatch = candidateIndex
                queryIndex++
                if (queryIndex == normalizedQuery.length) {
                    return 4_000 - firstMatch * 20 - gaps * 15 - normalizedCandidate.length
                }
            }
        }
        return null
    }

    private fun normalize(value: String): String = Normalizer
        .normalize(value, Normalizer.Form.NFD)
        .replace("\\p{Mn}+".toRegex(), "")
        .lowercase(Locale.ROOT)
        .filter(Char::isLetterOrDigit)
}
