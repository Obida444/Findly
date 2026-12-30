package com.example.domain

/**
 * Official-documentation-grounded 4-state capability matrix across
 * Google, Microsoft Bing, and DuckDuckGo.
 */
object EngineCapabilityMatrix {

    fun supportFor(engine: SearchEngine, key: FilterKey): OperatorSupport = when (engine) {
        SearchEngine.GOOGLE -> when (key) {
            FilterKey.TOPIC,
            FilterKey.EXACT_PHRASE,
            FilterKey.SITE,
            FilterKey.EXCLUDE,
            FilterKey.FILETYPE_DOCUMENT,
            FilterKey.DATE_RANGE,
            -> OperatorSupport.SUPPORTED

            // Google's primary Refine web searches page (support.google.com/websearch/answer/2466433)
            // does not list OR, intitle:, inurl:, or intext: among primary documented operators.
            FilterKey.OR_GROUPING,
            FilterKey.IN_TITLE,
            FilterKey.IN_URL,
            FilterKey.IN_TEXT,
            FilterKey.FILETYPE_OTHER,
            -> OperatorSupport.UNVERIFIED
        }

        SearchEngine.BING -> when (key) {
            FilterKey.TOPIC,
            FilterKey.EXACT_PHRASE,
            FilterKey.SITE,
            FilterKey.EXCLUDE,
            FilterKey.FILETYPE_DOCUMENT,
            FilterKey.OR_GROUPING,
            FilterKey.IN_TITLE,
            -> OperatorSupport.SUPPORTED

            // Verified equivalent documented by Microsoft Support: inbody:
            FilterKey.IN_TEXT -> OperatorSupport.ADAPTABLE

            FilterKey.FILETYPE_OTHER -> OperatorSupport.UNVERIFIED

            // Bing's url: is NOT equivalent to substring-in-URL inurl:.
            // Bing does not document inline before:/after: date operators.
            FilterKey.IN_URL,
            FilterKey.DATE_RANGE,
            -> OperatorSupport.UNSUPPORTED
        }

        SearchEngine.DUCKDUCKGO -> when (key) {
            FilterKey.TOPIC,
            FilterKey.EXACT_PHRASE,
            FilterKey.SITE,
            FilterKey.EXCLUDE,
            FilterKey.FILETYPE_DOCUMENT,
            FilterKey.IN_TITLE,
            FilterKey.IN_URL,
            -> OperatorSupport.SUPPORTED

            // Conservative posture per verified plan: do not assume OR, inbody:,
            // before:/after:, undocumented df=, or arbitrary file extensions work on DuckDuckGo.
            FilterKey.FILETYPE_OTHER,
            FilterKey.OR_GROUPING,
            FilterKey.IN_TEXT,
            FilterKey.DATE_RANGE,
            -> OperatorSupport.UNSUPPORTED
        }
    }

    fun isDocumentExtensionSupported(engine: SearchEngine, extension: String): Boolean {
        val normalized = extension.lowercase().trim()
        return when (engine) {
            SearchEngine.DUCKDUCKGO -> normalized in PresetCatalog.duckDuckGoDocumentExtensions
            SearchEngine.GOOGLE, SearchEngine.BING -> normalized in PresetCatalog.coreDocumentExtensions
        }
    }
}
