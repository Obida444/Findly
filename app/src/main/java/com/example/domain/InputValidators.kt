package com.example.domain

/**
 * Pure local sanitizers and validators for domains, file extensions,
 * exact phrases, and term lists.
 */
object InputValidators {

    private val extensionRegex = Regex("^[a-z0-9]{1,10}$")
    private val domainRegex = Regex(
        "^(?:[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\\.)+[a-z]{2,24}$"
    )
    private val quotedOrWordRegex = Regex("\"([^\"]+)\"|([^\\s,]+)")

    fun normalizeWhitespace(input: String): String =
        input.trim().replace(Regex("\\s+"), " ")

    fun sanitizeExtension(raw: String): String? {
        val cleaned = raw.trim()
            .removePrefix(".")
            .removePrefix("*.")
            .lowercase()
        return cleaned.takeIf { extensionRegex.matches(it) }
    }

    /**
     * Strips schemes (http/https), optional leading www., paths, ports, query strings,
     * and validates the resulting domain name.
     * Returns null if input is blank.
     */
    fun sanitizeAndValidateDomain(raw: String): DomainValidation {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return DomainValidation.Empty

        var host = trimmed.lowercase()
            .removePrefix("https://")
            .removePrefix("http://")
            .removePrefix("site:")
            .substringBefore("/")
            .substringBefore("?")
            .substringBefore("#")
            .substringBefore(":")
            .removePrefix("www.")
            .trim()
            .trimEnd('.')

        return if (domainRegex.matches(host)) {
            DomainValidation.Valid(host)
        } else {
            DomainValidation.Invalid
        }
    }

    /**
     * Strips accidental outer quotes and collapses internal whitespace.
     */
    fun sanitizePhrase(raw: String): String {
        val collapsed = normalizeWhitespace(raw)
        if (collapsed.isEmpty()) return ""
        return collapsed
            .removeSurrounding("\"")
            .trim()
            .replace("\"", "")
    }

    /**
     * Splits terms by commas or whitespace while preserving quoted phrases,
     * removes leading dashes, and deduplicates case-insensitively while preserving order.
     */
    fun parseTerms(raw: String, stripLeadingDash: Boolean = false): List<String> {
        val seen = LinkedHashSet<String>()
        val result = mutableListOf<String>()

        for (match in quotedOrWordRegex.findAll(raw)) {
            val quoted = match.groups[1]?.value?.let { normalizeWhitespace(it) }
            val plain = match.groups[2]?.value?.trim()
            var candidate = quoted ?: plain ?: continue

            if (stripLeadingDash) {
                candidate = candidate.trimStart('-')
            }
            candidate = candidate.trim()
            if (candidate.isEmpty()) continue

            val dedupeKey = candidate.lowercase()
            if (seen.add(dedupeKey)) {
                result.add(candidate)
            }
        }
        return result
    }

    fun formatOperatorValue(value: String): String {
        val cleaned = normalizeWhitespace(value).replace("\"", "")
        return if (cleaned.contains(' ')) "\"$cleaned\"" else cleaned
    }
}

sealed interface DomainValidation {
    data object Empty : DomainValidation
    data class Valid(val domain: String) : DomainValidation
    data object Invalid : DomainValidation
}
