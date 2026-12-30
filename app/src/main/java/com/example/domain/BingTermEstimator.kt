package com.example.domain

/**
 * Defensible conservative estimator for Microsoft Bing's documented 10-term limit.
 *
 * Microsoft Support states: "Only the first 10 terms are used to get search results"
 * without publishing exact tokenizer rules for boolean connectors, parentheses,
 * quoted phrases, or operator prefixes.
 *
 * Counting policy:
 * - Bare parentheses '(' ')' and standalone uppercase OR / AND / NOT are NOT counted as terms.
 * - Each quoted exact phrase counts as 1 phrase term (its inner words still contribute to rawWordCount).
 * - Each plain keyword word (including -excluded terms) counts as 1 term.
 * - Each operator:value clause (e.g., site:msi.com, filetype:pdf, intitle:"user guide") counts as 1 term.
 */
object BingTermEstimator {

    const val BING_TERM_LIMIT = 10
    const val CAUTION_THRESHOLD = 9

    private val booleanOperators = setOf("OR", "AND", "NOT")

    // Matches operator:"multi word", "quoted phrase", or non-whitespace chunk
    private val chunkRegex = Regex(
        """-?[a-zA-Z]+:"[^"]+"|"[^"]+"|[^\s()]+"""
    )

    fun estimate(query: String): BingTermEstimate {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            return BingTermEstimate(
                estimatedTerms = 0,
                rawWordCount = 0,
                status = BingTermStatus.OK,
            )
        }

        var estimatedTerms = 0
        var rawWordCount = 0

        for (match in chunkRegex.findAll(trimmed)) {
            val token = match.value.trim()
            if (token.isEmpty() || token in booleanOperators) continue

            estimatedTerms += 1

            rawWordCount += when {
                token.startsWith("\"") && token.endsWith("\"") && token.length >= 2 -> {
                    countWords(token.substring(1, token.length - 1))
                }
                token.contains(":\"") && token.endsWith("\"") -> {
                    val valuePart = token.substringAfter(":\"").removeSuffix("\"")
                    countWords(valuePart).coerceAtLeast(1)
                }
                else -> 1
            }
        }

        val status = when {
            estimatedTerms > BING_TERM_LIMIT -> BingTermStatus.WARNING
            estimatedTerms >= CAUTION_THRESHOLD || rawWordCount > BING_TERM_LIMIT -> BingTermStatus.CAUTION
            else -> BingTermStatus.OK
        }

        return BingTermEstimate(
            estimatedTerms = estimatedTerms,
            rawWordCount = rawWordCount,
            status = status,
        )
    }

    private fun countWords(text: String): Int =
        text.trim().split(Regex("\\s+")).count { it.isNotBlank() }
}
