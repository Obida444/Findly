package com.example.domain

/**
 * Curated catalog of the 15 built-in file formats grouped by type,
 * plus safe, legitimate quick-start presets.
 */
object PresetCatalog {

    val allFormats: List<FileFormatOption> = listOf(
        // Documents
        FileFormatOption("pdf", "PDF", FileFormatCategory.DOCUMENTS, isCoreDocument = true),
        FileFormatOption("doc", "DOC", FileFormatCategory.DOCUMENTS, isCoreDocument = true),
        FileFormatOption("docx", "DOCX", FileFormatCategory.DOCUMENTS, isCoreDocument = true),
        FileFormatOption("txt", "TXT", FileFormatCategory.DOCUMENTS, isCoreDocument = false),

        // Data & Slides
        FileFormatOption("xls", "XLS", FileFormatCategory.DATA_SLIDES, isCoreDocument = true),
        FileFormatOption("xlsx", "XLSX", FileFormatCategory.DATA_SLIDES, isCoreDocument = true),
        FileFormatOption("csv", "CSV", FileFormatCategory.DATA_SLIDES, isCoreDocument = false),
        FileFormatOption("ppt", "PPT", FileFormatCategory.DATA_SLIDES, isCoreDocument = true),
        FileFormatOption("pptx", "PPTX", FileFormatCategory.DATA_SLIDES, isCoreDocument = true),

        // Apps & Archives
        FileFormatOption("zip", "ZIP", FileFormatCategory.APPS_ARCHIVES, isCoreDocument = false),
        FileFormatOption("rar", "RAR", FileFormatCategory.APPS_ARCHIVES, isCoreDocument = false),
        FileFormatOption("exe", "EXE", FileFormatCategory.APPS_ARCHIVES, isCoreDocument = false),
        FileFormatOption("msi", "MSI", FileFormatCategory.APPS_ARCHIVES, isCoreDocument = false),

        // Media
        FileFormatOption("jpg", "JPG", FileFormatCategory.MEDIA, isCoreDocument = false),
        FileFormatOption("png", "PNG", FileFormatCategory.MEDIA, isCoreDocument = false),
    )

    val formatsByCategory: Map<FileFormatCategory, List<FileFormatOption>> =
        allFormats.groupBy { it.category }

    /**
     * Core document formats widely documented for filetype: across Google, Bing, and DuckDuckGo.
     * Note: html is also allowed as a documented custom format on DuckDuckGo.
     */
    val duckDuckGoDocumentExtensions: Set<String> = setOf(
        "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "html",
    )

    val coreDocumentExtensions: Set<String> = setOf(
        "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx",
    )

    val presets: List<SearchPreset> = listOf(
        SearchPreset(
            id = "pdf_guides",
            label = "PDF Guides",
            formats = setOf("pdf"),
            description = "Find PDF manuals, papers, and guides",
        ),
        SearchPreset(
            id = "office_docs",
            label = "Office Docs",
            formats = setOf("pdf", "doc", "docx"),
            description = "Documents in PDF, DOC, and DOCX",
        ),
        SearchPreset(
            id = "data_sheets",
            label = "Data & Sheets",
            formats = setOf("xls", "xlsx", "csv"),
            description = "Spreadsheets and CSV datasets",
        ),
        SearchPreset(
            id = "slides",
            label = "Slides",
            formats = setOf("ppt", "pptx", "pdf"),
            description = "Presentations and slide decks",
        ),
        SearchPreset(
            id = "installers",
            label = "Installers",
            formats = setOf("exe", "msi"),
            description = "Windows software installers",
        ),
        SearchPreset(
            id = "archives",
            label = "Archives",
            formats = setOf("zip", "rar"),
            description = "Compressed download packages",
        ),
    )
}
