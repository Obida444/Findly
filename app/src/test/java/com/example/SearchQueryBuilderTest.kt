package com.example

import com.example.domain.BingTermEstimator
import com.example.domain.BingTermStatus
import com.example.domain.EngineCapabilityMatrix
import com.example.domain.FilterKey
import com.example.domain.InputValidators
import com.example.domain.OperatorSupport
import com.example.domain.SearchCriteria
import com.example.domain.SearchEngine
import com.example.domain.SearchQueryBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class SearchQueryBuilderTest {

    @Test
    fun `single file format generates clean filetype operator`() {
        val criteria = SearchCriteria(topic = "Android guide", selectedFormats = setOf("pdf"))
        val result = SearchQueryBuilder.build(criteria, SearchEngine.GOOGLE)

        assertEquals("Android guide filetype:pdf", result.effectiveQuery)
        assertTrue(result.omittedFilters.isEmpty())
    }

    @Test
    fun `prompt example produces exact expected Google query and marks OR and binary formats unverified`() {
        val criteria = SearchCriteria(
            topic = "MSI App Player",
            selectedFormats = setOf("pdf", "exe", "rar"),
            siteDomain = "msi.com",
            excludedTerms = "BlueStacks",
        )
        val result = SearchQueryBuilder.build(criteria, SearchEngine.GOOGLE)

        assertEquals(
            "MSI App Player (filetype:pdf OR filetype:exe OR filetype:rar) site:msi.com -BlueStacks",
            result.effectiveQuery,
        )
        assertEquals(OperatorSupport.UNVERIFIED, EngineCapabilityMatrix.supportFor(SearchEngine.GOOGLE, FilterKey.OR_GROUPING))
        assertTrue(result.notices.any { it.filterKey == FilterKey.OR_GROUPING && it.support == OperatorSupport.UNVERIFIED })
        assertTrue(result.notices.any { it.filterKey == FilterKey.FILETYPE_OTHER && it.support == OperatorSupport.UNVERIFIED })
    }

    @Test
    fun `google classifies OR, intitle, inurl, and intext as unverified with notices`() {
        val criteria = SearchCriteria(
            topic = "security",
            inTitle = "handbook",
            inUrl = "docs",
            inText = "setup",
            alternativeTerms = "guide, manual",
        )
        val result = SearchQueryBuilder.build(criteria, SearchEngine.GOOGLE)

        assertTrue(result.effectiveQuery.contains("(guide OR manual)"))
        assertTrue(result.effectiveQuery.contains("intitle:handbook"))
        assertTrue(result.effectiveQuery.contains("inurl:docs"))
        assertTrue(result.effectiveQuery.contains("intext:setup"))

        val unverifiedKeys = result.notices
            .filter { it.support == OperatorSupport.UNVERIFIED }
            .map { it.filterKey }
            .toSet()
        assertTrue(FilterKey.OR_GROUPING in unverifiedKeys)
        assertTrue(FilterKey.IN_TITLE in unverifiedKeys)
        assertTrue(FilterKey.IN_URL in unverifiedKeys)
        assertTrue(FilterKey.IN_TEXT in unverifiedKeys)
    }

    @Test
    fun `bing adapts intext to inbody and marks inurl unsupported without emitting url operator`() {
        val criteria = SearchCriteria(
            topic = "windows",
            inTitle = "release",
            inUrl = "downloads",
            inText = "notes",
        )
        val result = SearchQueryBuilder.build(criteria, SearchEngine.BING)

        assertTrue(result.effectiveQuery.contains("intitle:release"))
        assertTrue(result.effectiveQuery.contains("inbody:notes"))
        assertFalse(result.effectiveQuery.contains("inurl:"))
        assertFalse(result.effectiveQuery.contains("url:"))
        assertTrue(result.notices.any { it.filterKey == FilterKey.IN_TEXT && it.support == OperatorSupport.ADAPTABLE })
        assertTrue(result.omittedFilters.any { it.filterKey == FilterKey.IN_URL })
    }

    @Test
    fun `duckduckgo supports inurl and single core doc format but omits OR, intext, dates, and non-doc formats`() {
        val criteria = SearchCriteria(
            topic = "linux",
            selectedFormats = setOf("pdf", "exe", "rar"),
            customFormats = setOf("epub"),
            inTitle = "manual",
            inUrl = "docs",
            inText = "kernel",
            alternativeTerms = "ubuntu, debian",
            afterDate = LocalDate.of(2024, 1, 1),
            beforeDate = LocalDate.of(2025, 12, 31),
        )
        val result = SearchQueryBuilder.build(criteria, SearchEngine.DUCKDUCKGO)

        assertTrue(result.effectiveQuery.contains("filetype:pdf"))
        assertFalse(result.effectiveQuery.contains("filetype:exe"))
        assertFalse(result.effectiveQuery.contains("filetype:rar"))
        assertFalse(result.effectiveQuery.contains("filetype:epub"))
        assertTrue(result.effectiveQuery.contains("intitle:manual"))
        assertTrue(result.effectiveQuery.contains("inurl:docs"))
        assertFalse(result.effectiveQuery.contains("intext:"))
        assertFalse(result.effectiveQuery.contains("inbody:"))
        assertFalse(result.effectiveQuery.contains("OR"))
        assertFalse(result.effectiveQuery.contains("after:"))
        assertFalse(result.effectiveQuery.contains("before:"))
        assertFalse(result.searchUrl.contains("df="))

        val omittedKeys = result.omittedFilters.map { it.filterKey }.toSet()
        assertTrue(FilterKey.FILETYPE_OTHER in omittedKeys)
        assertTrue(FilterKey.OR_GROUPING in omittedKeys)
        assertTrue(FilterKey.IN_TEXT in omittedKeys)
        assertTrue(FilterKey.DATE_RANGE in omittedKeys)
    }

    @Test
    fun `duckduckgo omits multiple document formats rather than emitting unsupported OR`() {
        val criteria = SearchCriteria(
            topic = "report",
            selectedFormats = setOf("pdf", "docx"),
        )
        val result = SearchQueryBuilder.build(criteria, SearchEngine.DUCKDUCKGO)

        assertFalse(result.effectiveQuery.contains("OR"))
        assertFalse(result.effectiveQuery.contains("filetype:"))
        assertTrue(result.omittedFilters.any { it.filterKey == FilterKey.OR_GROUPING })
        assertEquals(setOf("pdf", "docx"), criteria.selectedFormats)
    }

    @Test
    fun `date filtering emits documented operators on Google and omits without df on Bing and DDG`() {
        val criteria = SearchCriteria(
            topic = "kotlin",
            afterDate = LocalDate.of(2024, 5, 1),
            beforeDate = LocalDate.of(2025, 10, 15),
        )

        val google = SearchQueryBuilder.build(criteria, SearchEngine.GOOGLE)
        assertTrue(google.effectiveQuery.contains("after:2024-05-01"))
        assertTrue(google.effectiveQuery.contains("before:2025-10-15"))
        assertNull(google.dateError)

        val bing = SearchQueryBuilder.build(criteria, SearchEngine.BING)
        assertFalse(bing.effectiveQuery.contains("after:"))
        assertFalse(bing.effectiveQuery.contains("before:"))
        assertTrue(bing.omittedFilters.any { it.filterKey == FilterKey.DATE_RANGE })

        val ddg = SearchQueryBuilder.build(criteria, SearchEngine.DUCKDUCKGO)
        assertFalse(ddg.effectiveQuery.contains("after:"))
        assertFalse(ddg.effectiveQuery.contains("before:"))
        assertFalse(ddg.searchUrl.contains("df="))
        assertTrue(ddg.omittedFilters.any { it.filterKey == FilterKey.DATE_RANGE })
    }

    @Test
    fun `inverted date range triggers validation error`() {
        val criteria = SearchCriteria(
            topic = "kotlin",
            afterDate = LocalDate.of(2026, 1, 1),
            beforeDate = LocalDate.of(2025, 1, 1),
        )
        val result = SearchQueryBuilder.build(criteria, SearchEngine.GOOGLE)
        assertNotNull(result.dateError)
        assertFalse(result.effectiveQuery.contains("after:"))
    }

    @Test
    fun `bing conservative 10-term estimator excludes bare parens and standalone boolean keywords`() {
        // 1 + 1 + 1 + 1 + 1 + 1 = 6 estimated terms (OR and parens excluded)
        val query = "MSI App Player (filetype:pdf OR filetype:exe OR filetype:rar)"
        val estimate = BingTermEstimator.estimate(query)
        assertEquals(6, estimate.estimatedTerms)
        assertEquals(BingTermStatus.OK, estimate.status)

        // Exact phrase counts as 1 phrase term, rawWordCount tracks inner words
        val phraseQuery = "\"one two three four five six seven eight nine eleven twelve\""
        val phraseEstimate = BingTermEstimator.estimate(phraseQuery)
        assertEquals(1, phraseEstimate.estimatedTerms)
        assertEquals(11, phraseEstimate.rawWordCount)
        assertEquals(BingTermStatus.CAUTION, phraseEstimate.status)

        // > 10 estimated terms triggers WARNING
        val overLimit = "w1 w2 w3 w4 w5 w6 w7 w8 w9 w10 site:example.com"
        val overEstimate = BingTermEstimator.estimate(overLimit)
        assertEquals(11, overEstimate.estimatedTerms)
        assertEquals(BingTermStatus.WARNING, overEstimate.status)

        val result = SearchQueryBuilder.build(
            SearchCriteria(topic = "w1 w2 w3 w4 w5 w6 w7 w8 w9 w10", siteDomain = "example.com"),
            SearchEngine.BING,
        )
        assertTrue(result.notices.any { it.isTermLimitWarning })
    }

    @Test
    fun `domain sanitization, exact phrase quoting, and exclusion deduplication work cleanly`() {
        val criteria = SearchCriteria(
            topic = "  compose   guide  ",
            siteDomain = "https://www.developer.android.com/jetpack",
            exactPhrase = "\"state hoisting\"",
            excludedTerms = "java, -JAVA, xml, --xml",
        )
        val result = SearchQueryBuilder.build(criteria, SearchEngine.GOOGLE)

        assertEquals(
            "compose guide \"state hoisting\" site:developer.android.com -java -xml",
            result.effectiveQuery,
        )
        assertNull(result.domainError)
    }

    @Test
    fun `invalid domain and custom extensions are rejected`() {
        val result = SearchQueryBuilder.build(
            SearchCriteria(topic = "docs", siteDomain = "not a domain"),
            SearchEngine.GOOGLE,
        )
        assertNotNull(result.domainError)
        assertNull(InputValidators.sanitizeExtension("pdf/exe"))
        assertEquals("epub", InputValidators.sanitizeExtension(".EPUB"))
    }

    @Test
    fun `URL encoding builds standard q parameter URLs for all three engines`() {
        val q = "MSI App Player \"user guide\" site:msi.com"
        val googleUrl = SearchQueryBuilder.buildSearchUrl(SearchEngine.GOOGLE, q)
        val bingUrl = SearchQueryBuilder.buildSearchUrl(SearchEngine.BING, q)
        val ddgUrl = SearchQueryBuilder.buildSearchUrl(SearchEngine.DUCKDUCKGO, q)

        assertTrue(googleUrl.startsWith("https://www.google.com/search?q="))
        assertTrue(bingUrl.startsWith("https://www.bing.com/search?q="))
        assertTrue(ddgUrl.startsWith("https://duckduckgo.com/?q="))
        assertTrue(googleUrl.contains("%22user+guide%22"))
        assertFalse(ddgUrl.contains("df="))
    }
}
