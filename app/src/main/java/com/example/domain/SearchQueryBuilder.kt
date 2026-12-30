package com.example.domain

import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.time.format.DateTimeFormatter

/**
 * Deterministic, local, engine-aware search query builder implementing Findly's
 * 4-state capability matrix (SUPPORTED, ADAPTABLE, UNSUPPORTED, UNVERIFIED).
 */
object SearchQueryBuilder {

    private val isoDateFormatter: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun build(
        criteria: SearchCriteria,
        engine: SearchEngine,
        manualQueryOverride: String? = null,
    ): QueryBuildResult {
        val tokens = mutableListOf<QueryToken>()
        val notices = mutableListOf<CompatibilityNotice>()
        val omittedFilters = mutableListOf<OmittedFilter>()
        val emittedUnverifiedKeys = mutableSetOf<FilterKey>()

        fun addSpaceIfNeeded() {
            if (tokens.isNotEmpty() && tokens.last().text != "(" && tokens.last().text != " ") {
                tokens.add(QueryToken(" ", QueryTokenType.TEXT))
            }
        }

        fun addNoticeOnce(notice: CompatibilityNotice) {
            if (notices.none { it.filterKey == notice.filterKey && it.message == notice.message }) {
                notices.add(notice)
            }
        }

        // 1. Topic
        val topic = InputValidators.normalizeWhitespace(criteria.topic)
        if (topic.isNotEmpty()) {
            addSpaceIfNeeded()
            tokens.add(QueryToken(topic, QueryTokenType.TEXT))
        }

        // 2. Exact phrase
        val exactPhrase = InputValidators.sanitizePhrase(criteria.exactPhrase)
        if (exactPhrase.isNotEmpty()) {
            addSpaceIfNeeded()
            tokens.add(QueryToken("\"$exactPhrase\"", QueryTokenType.PHRASE))
        }

        // 3. File formats
        val requestedFormats = criteria.allFormats
        if (requestedFormats.isNotEmpty()) {
            handleFileFormats(
                engine = engine,
                requestedFormats = requestedFormats,
                tokens = tokens,
                notices = notices,
                omittedFilters = omittedFilters,
                emittedUnverifiedKeys = emittedUnverifiedKeys,
                addSpaceIfNeeded = ::addSpaceIfNeeded,
            )
        }

        // 4. Alternative terms (OR)
        val altTerms = InputValidators.parseTerms(criteria.alternativeTerms)
            .filter { it.lowercase() !in setOf("or", "and", "not") }
        if (altTerms.size >= 2) {
            when (EngineCapabilityMatrix.supportFor(engine, FilterKey.OR_GROUPING)) {
                OperatorSupport.SUPPORTED -> {
                    addSpaceIfNeeded()
                    tokens.add(QueryToken("(", QueryTokenType.BOOLEAN))
                    altTerms.forEachIndexed { index, term ->
                        if (index > 0) {
                            tokens.add(QueryToken(" OR ", QueryTokenType.BOOLEAN))
                        }
                        val formatted = if (term.contains(' ')) "\"$term\"" else term
                        tokens.add(
                            QueryToken(
                                formatted,
                                if (term.contains(' ')) QueryTokenType.PHRASE else QueryTokenType.TEXT,
                            )
                        )
                    }
                    tokens.add(QueryToken(")", QueryTokenType.BOOLEAN))
                }
                OperatorSupport.UNVERIFIED -> {
                    addSpaceIfNeeded()
                    tokens.add(QueryToken("(", QueryTokenType.BOOLEAN))
                    altTerms.forEachIndexed { index, term ->
                        if (index > 0) {
                            tokens.add(QueryToken(" OR ", QueryTokenType.BOOLEAN))
                        }
                        val formatted = if (term.contains(' ')) "\"$term\"" else term
                        tokens.add(
                            QueryToken(
                                formatted,
                                if (term.contains(' ')) QueryTokenType.PHRASE else QueryTokenType.TEXT,
                            )
                        )
                    }
                    tokens.add(QueryToken(")", QueryTokenType.BOOLEAN))
                    if (emittedUnverifiedKeys.add(FilterKey.OR_GROUPING)) {
                        addNoticeOnce(
                            CompatibilityNotice(
                                filterKey = FilterKey.OR_GROUPING,
                                support = OperatorSupport.UNVERIFIED,
                                message = "OR grouping is not listed in Google's current primary Refine web searches help page; strict boolean behavior is not guaranteed.",
                                code = NoticeCode.GOOGLE_OR_UNVERIFIED,
                            )
                        )
                    }
                }
                OperatorSupport.UNSUPPORTED -> {
                    omittedFilters.add(
                        OmittedFilter(
                            filterKey = FilterKey.OR_GROUPING,
                            label = "Alternative terms (OR)",
                            valueSummary = altTerms.joinToString(", "),
                            reason = "OR grouping is treated as unsupported on ${engine.displayName} because strict boolean behavior is not guaranteed across its sources.",
                            code = OmittedCode.OR_ALT,
                            reasonArg = engine.displayName,
                        )
                    )
                    addNoticeOnce(
                        CompatibilityNotice(
                            filterKey = FilterKey.OR_GROUPING,
                            support = OperatorSupport.UNSUPPORTED,
                            message = "Alternative OR terms (${altTerms.joinToString(", ")}) are saved but not applied on ${engine.displayName}.",
                            code = NoticeCode.DDG_OR_ALT_UNSUPPORTED,
                            args = listOf(altTerms.joinToString(", "), engine.displayName),
                        )
                    )
                }
                OperatorSupport.ADAPTABLE -> Unit
            }
        } else if (altTerms.size == 1) {
            val single = altTerms.first()
            addSpaceIfNeeded()
            val formatted = if (single.contains(' ')) "\"$single\"" else single
            tokens.add(
                QueryToken(
                    formatted,
                    if (single.contains(' ')) QueryTokenType.PHRASE else QueryTokenType.TEXT,
                )
            )
        }

        // 5. Website filter (site:)
        val domainError = when (val domainCheck = InputValidators.sanitizeAndValidateDomain(criteria.siteDomain)) {
            is DomainValidation.Valid -> {
                addSpaceIfNeeded()
                tokens.add(QueryToken("site:${domainCheck.domain}", QueryTokenType.OPERATOR))
                null
            }
            DomainValidation.Invalid -> "Enter a valid domain name, such as microsoft.com."
            DomainValidation.Empty -> null
        }

        // 6. intitle:
        val inTitle = InputValidators.normalizeWhitespace(criteria.inTitle)
        if (inTitle.isNotEmpty()) {
            val support = EngineCapabilityMatrix.supportFor(engine, FilterKey.IN_TITLE)
            val value = InputValidators.formatOperatorValue(inTitle)
            addSpaceIfNeeded()
            tokens.add(QueryToken("intitle:$value", QueryTokenType.OPERATOR))
            if (support == OperatorSupport.UNVERIFIED) {
                addNoticeOnce(
                    CompatibilityNotice(
                        filterKey = FilterKey.IN_TITLE,
                        support = OperatorSupport.UNVERIFIED,
                        message = "intitle: is not listed on Google's primary Refine web searches page; results may vary.",
                        code = NoticeCode.GOOGLE_INTITLE_UNVERIFIED,
                    )
                )
            } else if (engine == SearchEngine.BING && inTitle.contains(' ')) {
                addNoticeOnce(
                    CompatibilityNotice(
                        filterKey = FilterKey.IN_TITLE,
                        support = OperatorSupport.UNVERIFIED,
                        message = "Bing documents specifying a single term per intitle: operator; multi-word titles may match loosely.",
                        code = NoticeCode.BING_INTITLE_MULTI,
                    )
                )
            }
        }

        // 7. inurl:
        val inUrl = InputValidators.normalizeWhitespace(criteria.inUrl)
        if (inUrl.isNotEmpty()) {
            when (EngineCapabilityMatrix.supportFor(engine, FilterKey.IN_URL)) {
                OperatorSupport.SUPPORTED -> {
                    val value = InputValidators.formatOperatorValue(inUrl)
                    addSpaceIfNeeded()
                    tokens.add(QueryToken("inurl:$value", QueryTokenType.OPERATOR))
                }
                OperatorSupport.UNVERIFIED -> {
                    val value = InputValidators.formatOperatorValue(inUrl)
                    addSpaceIfNeeded()
                    tokens.add(QueryToken("inurl:$value", QueryTokenType.OPERATOR))
                    addNoticeOnce(
                        CompatibilityNotice(
                            filterKey = FilterKey.IN_URL,
                            support = OperatorSupport.UNVERIFIED,
                            message = "inurl: is not listed on Google's primary Refine web searches page; results may vary.",
                            code = NoticeCode.GOOGLE_INURL_UNVERIFIED,
                        )
                    )
                }
                OperatorSupport.UNSUPPORTED -> {
                    // Never map inurl: to Bing's url: — they are not equivalent.
                    omittedFilters.add(
                        OmittedFilter(
                            filterKey = FilterKey.IN_URL,
                            label = "Page URL filter (inurl:)",
                            valueSummary = inUrl,
                            reason = "${engine.displayName} does not have an equivalent substring-in-URL operator (Bing's url: is not equivalent to inurl:).",
                            code = OmittedCode.INURL,
                            reasonArg = engine.displayName,
                        )
                    )
                    addNoticeOnce(
                        CompatibilityNotice(
                            filterKey = FilterKey.IN_URL,
                            support = OperatorSupport.UNSUPPORTED,
                            message = "URL filter \"$inUrl\" is saved but not applied on ${engine.displayName} (inurl: is not equivalent to Bing's url:).",
                            code = NoticeCode.INURL_UNSUPPORTED,
                            args = listOf(inUrl, engine.displayName),
                        )
                    )
                }
                OperatorSupport.ADAPTABLE -> Unit
            }
        }

        // 8. intext: (ADAPTABLE -> inbody: on Bing, UNSUPPORTED on DuckDuckGo, UNVERIFIED on Google)
        val inText = InputValidators.normalizeWhitespace(criteria.inText)
        if (inText.isNotEmpty()) {
            when (EngineCapabilityMatrix.supportFor(engine, FilterKey.IN_TEXT)) {
                OperatorSupport.ADAPTABLE -> {
                    val value = InputValidators.formatOperatorValue(inText)
                    addSpaceIfNeeded()
                    tokens.add(QueryToken("inbody:$value", QueryTokenType.OPERATOR))
                    addNoticeOnce(
                        CompatibilityNotice(
                            filterKey = FilterKey.IN_TEXT,
                            support = OperatorSupport.ADAPTABLE,
                            message = "Converted intext: to Bing's documented equivalent inbody: operator.",
                            code = NoticeCode.BING_INTEXT_ADAPTED,
                        )
                    )
                }
                OperatorSupport.UNVERIFIED -> {
                    val value = InputValidators.formatOperatorValue(inText)
                    addSpaceIfNeeded()
                    tokens.add(QueryToken("intext:$value", QueryTokenType.OPERATOR))
                    addNoticeOnce(
                        CompatibilityNotice(
                            filterKey = FilterKey.IN_TEXT,
                            support = OperatorSupport.UNVERIFIED,
                            message = "intext: is not listed on Google's primary Refine web searches page; results may vary.",
                            code = NoticeCode.GOOGLE_INTEXT_UNVERIFIED,
                        )
                    )
                }
                OperatorSupport.UNSUPPORTED -> {
                    omittedFilters.add(
                        OmittedFilter(
                            filterKey = FilterKey.IN_TEXT,
                            label = "Page content filter (intext:)",
                            valueSummary = inText,
                            reason = "${engine.displayName} does not document an equivalent intext: or inbody: operator.",
                            code = OmittedCode.INTEXT,
                            reasonArg = engine.displayName,
                        )
                    )
                    addNoticeOnce(
                        CompatibilityNotice(
                            filterKey = FilterKey.IN_TEXT,
                            support = OperatorSupport.UNSUPPORTED,
                            message = "Page content filter \"$inText\" is saved but not applied on ${engine.displayName}.",
                            code = NoticeCode.INTEXT_UNSUPPORTED,
                            args = listOf(inText, engine.displayName),
                        )
                    )
                }
                OperatorSupport.SUPPORTED -> {
                    val value = InputValidators.formatOperatorValue(inText)
                    addSpaceIfNeeded()
                    tokens.add(QueryToken("intext:$value", QueryTokenType.OPERATOR))
                }
            }
        }

        // 9. Excluded words (prevent duplicates, never double-prefix '-')
        val excluded = InputValidators.parseTerms(criteria.excludedTerms, stripLeadingDash = true)
        excluded.forEach { term ->
            addSpaceIfNeeded()
            val formatted = if (term.contains(' ')) "-\"$term\"" else "-$term"
            tokens.add(QueryToken(formatted, QueryTokenType.EXCLUDE))
        }

        // 10. Dates (before: / after:)
        val dateError = if (criteria.afterDate != null && criteria.beforeDate != null && criteria.afterDate.isAfter(criteria.beforeDate)) {
            "After date must be on or before the Before date."
        } else {
            null
        }

        if (criteria.afterDate != null || criteria.beforeDate != null) {
            if (dateError == null) {
                when (EngineCapabilityMatrix.supportFor(engine, FilterKey.DATE_RANGE)) {
                    OperatorSupport.SUPPORTED -> {
                        criteria.afterDate?.let { date ->
                            addSpaceIfNeeded()
                            tokens.add(
                                QueryToken(
                                    "after:${date.format(isoDateFormatter)}",
                                    QueryTokenType.OPERATOR,
                                )
                            )
                        }
                        criteria.beforeDate?.let { date ->
                            addSpaceIfNeeded()
                            tokens.add(
                                QueryToken(
                                    "before:${date.format(isoDateFormatter)}",
                                    QueryTokenType.OPERATOR,
                                )
                            )
                        }
                    }
                    OperatorSupport.UNSUPPORTED -> {
                        val summary = buildList {
                            criteria.afterDate?.let { add("after ${it.format(isoDateFormatter)}") }
                            criteria.beforeDate?.let { add("before ${it.format(isoDateFormatter)}") }
                        }.joinToString(", ")

                        omittedFilters.add(
                            OmittedFilter(
                                filterKey = FilterKey.DATE_RANGE,
                                label = "Date range",
                                valueSummary = summary,
                                reason = "${engine.displayName} does not document inline before:/after: operators. Filter dates manually on the ${engine.displayName} results page.",
                                code = OmittedCode.DATE_RANGE,
                                reasonArg = engine.displayName,
                            )
                        )
                        addNoticeOnce(
                            CompatibilityNotice(
                                filterKey = FilterKey.DATE_RANGE,
                                support = OperatorSupport.UNSUPPORTED,
                                message = "Date filter ($summary) is saved but not applied on ${engine.displayName}. Apply date filtering manually on the results page.",
                                code = NoticeCode.DATE_UNSUPPORTED,
                                args = listOf(summary, engine.displayName),
                            )
                        )
                    }
                    OperatorSupport.ADAPTABLE, OperatorSupport.UNVERIFIED -> Unit
                }
            }
        }

        val autoQuery = tokens.joinToString(separator = "") { it.text }.trim()
        val isManual = manualQueryOverride != null
        val effectiveQuery = (manualQueryOverride ?: autoQuery).trim()

        val bingEstimate = if (engine == SearchEngine.BING && effectiveQuery.isNotEmpty()) {
            BingTermEstimator.estimate(effectiveQuery).also { estimate ->
                when (estimate.status) {
                    BingTermStatus.WARNING -> {
                        notices.add(
                            CompatibilityNotice(
                                filterKey = FilterKey.TOPIC,
                                support = OperatorSupport.UNVERIFIED,
                                message = "Estimated ~${estimate.estimatedTerms} terms — likely exceeds Bing's documented 10-term limit. Trailing terms or filters may be ignored. Exact Bing tokenization is not published.",
                                isTermLimitWarning = true,
                                code = NoticeCode.BING_TERM_WARNING,
                                args = listOf(estimate.estimatedTerms.toString()),
                            )
                        )
                    }
                    BingTermStatus.CAUTION -> {
                        notices.add(
                            CompatibilityNotice(
                                filterKey = FilterKey.TOPIC,
                                support = OperatorSupport.UNVERIFIED,
                                message = "Close to Bing's documented 10-term limit (~${estimate.estimatedTerms} est. terms, ${estimate.rawWordCount} words). Microsoft does not publish exact counting rules for phrases, operators, or OR.",
                                isTermLimitWarning = true,
                                code = NoticeCode.BING_TERM_CAUTION,
                                args = listOf(estimate.estimatedTerms.toString(), estimate.rawWordCount.toString()),
                            )
                        )
                    }
                    BingTermStatus.OK -> Unit
                }
            }
        } else {
            null
        }

        if (engine == SearchEngine.DUCKDUCKGO && autoQuery.isNotEmpty() && !isManual) {
            val hasOperators = tokens.any { it.type == QueryTokenType.OPERATOR }
            if (hasOperators) {
                addNoticeOnce(
                    CompatibilityNotice(
                        filterKey = FilterKey.TOPIC,
                        support = OperatorSupport.UNVERIFIED,
                        message = "DuckDuckGo notes that advanced syntax varies across sources and falls back to related results when strict queries return no matches.",
                        code = NoticeCode.DDG_SYNTAX_GENERAL,
                    )
                )
            }
        }

        return QueryBuildResult(
            engine = engine,
            autoGeneratedQuery = autoQuery,
            effectiveQuery = effectiveQuery,
            tokens = if (isManual) tokenizePlain(effectiveQuery) else tokens,
            searchUrl = buildSearchUrl(engine, effectiveQuery),
            notices = notices,
            omittedFilters = omittedFilters,
            bingTermEstimate = bingEstimate,
            domainError = domainError,
            dateError = dateError,
            isManualOverride = isManual,
            isEmpty = effectiveQuery.isEmpty(),
        )
    }

    private fun handleFileFormats(
        engine: SearchEngine,
        requestedFormats: List<String>,
        tokens: MutableList<QueryToken>,
        notices: MutableList<CompatibilityNotice>,
        omittedFilters: MutableList<OmittedFilter>,
        emittedUnverifiedKeys: MutableSet<FilterKey>,
        addSpaceIfNeeded: () -> Unit,
    ) {
        if (engine == SearchEngine.DUCKDUCKGO) {
            val supportedDocs = requestedFormats.filter {
                EngineCapabilityMatrix.isDocumentExtensionSupported(SearchEngine.DUCKDUCKGO, it)
            }
            val unsupported = requestedFormats.filterNot {
                EngineCapabilityMatrix.isDocumentExtensionSupported(SearchEngine.DUCKDUCKGO, it)
            }

            if (unsupported.isNotEmpty()) {
                val summary = unsupported.joinToString(", ") { it.uppercase() }
                omittedFilters.add(
                    OmittedFilter(
                        filterKey = FilterKey.FILETYPE_OTHER,
                        label = "Unsupported file formats",
                        valueSummary = summary,
                        reason = "DuckDuckGo only documents filetype: for core document formats (pdf, doc, docx, xls, xlsx, ppt, pptx, html).",
                        code = OmittedCode.FILETYPE_OTHER,
                    )
                )
                notices.add(
                    CompatibilityNotice(
                        filterKey = FilterKey.FILETYPE_OTHER,
                        support = OperatorSupport.UNSUPPORTED,
                        message = "File format(s) $summary are saved but not applied on DuckDuckGo.",
                        code = NoticeCode.DDG_EXT_UNSUPPORTED,
                        args = listOf(summary),
                    )
                )
            }

            when {
                supportedDocs.size == 1 -> {
                    addSpaceIfNeeded()
                    tokens.add(QueryToken("filetype:${supportedDocs.first()}", QueryTokenType.OPERATOR))
                }
                supportedDocs.size > 1 -> {
                    val summary = supportedDocs.joinToString(", ") { it.uppercase() }
                    omittedFilters.add(
                        OmittedFilter(
                            filterKey = FilterKey.OR_GROUPING,
                            label = "Multiple file formats (OR)",
                            valueSummary = summary,
                            reason = "DuckDuckGo does not guarantee OR grouping for multiple filetype: filters. Select one document format or switch to Google/Bing.",
                            code = OmittedCode.MULTI_DOC,
                        )
                    )
                    notices.add(
                        CompatibilityNotice(
                            filterKey = FilterKey.OR_GROUPING,
                            support = OperatorSupport.UNSUPPORTED,
                            message = "Multiple document formats ($summary) are saved but not applied on DuckDuckGo because OR grouping is unsupported here.",
                            code = NoticeCode.DDG_MULTI_DOC_UNSUPPORTED,
                            args = listOf(summary),
                        )
                    )
                }
            }
            return
        }

        // Google & Bing: emit single filetype: or grouped (filetype:a OR filetype:b)
        val nonDocFormats = requestedFormats.filterNot {
            EngineCapabilityMatrix.isDocumentExtensionSupported(engine, it)
        }

        addSpaceIfNeeded()
        if (requestedFormats.size == 1) {
            tokens.add(QueryToken("filetype:${requestedFormats.first()}", QueryTokenType.OPERATOR))
        } else {
            tokens.add(QueryToken("(", QueryTokenType.BOOLEAN))
            requestedFormats.forEachIndexed { index, ext ->
                if (index > 0) {
                    tokens.add(QueryToken(" OR ", QueryTokenType.BOOLEAN))
                }
                tokens.add(QueryToken("filetype:$ext", QueryTokenType.OPERATOR))
            }
            tokens.add(QueryToken(")", QueryTokenType.BOOLEAN))

            if (engine == SearchEngine.GOOGLE && emittedUnverifiedKeys.add(FilterKey.OR_GROUPING)) {
                notices.add(
                    CompatibilityNotice(
                        filterKey = FilterKey.OR_GROUPING,
                        support = OperatorSupport.UNVERIFIED,
                        message = "OR grouping is not listed in Google's current primary Refine web searches help page; strict boolean behavior is not guaranteed.",
                        code = NoticeCode.GOOGLE_OR_UNVERIFIED,
                    )
                )
            }
        }

        if (nonDocFormats.isNotEmpty() && emittedUnverifiedKeys.add(FilterKey.FILETYPE_OTHER)) {
            val summary = nonDocFormats.joinToString(", ") { it.uppercase() }
            notices.add(
                CompatibilityNotice(
                    filterKey = FilterKey.FILETYPE_OTHER,
                    support = OperatorSupport.UNVERIFIED,
                    message = "Non-document format(s) ($summary) may be indexed inconsistently on ${engine.displayName}.",
                    code = NoticeCode.NON_DOC_UNVERIFIED,
                    args = listOf(summary, engine.displayName),
                )
            )
        }
    }

    /**
     * Builds the documented standard search URL for each engine with UTF-8 encoding.
     * No undocumented URL parameters (such as df=) are appended.
     */
    fun buildSearchUrl(engine: SearchEngine, query: String): String {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return ""
        val encoded = URLEncoder.encode(trimmed, StandardCharsets.UTF_8.name())
        return "${engine.baseSearchUrl}$encoded"
    }

    private fun tokenizePlain(query: String): List<QueryToken> =
        if (query.isEmpty()) emptyList() else listOf(QueryToken(query, QueryTokenType.TEXT))
}
