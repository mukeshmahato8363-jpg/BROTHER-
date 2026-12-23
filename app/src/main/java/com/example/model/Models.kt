package com.example.model

enum class AssetType(val label: String, val extensionHint: String) {
    HTML("HTML", "html"),
    CSS("CSS", "css"),
    JS("JS", "js"),
    IMAGE("IMG", "png"),
    SVG("SVG", "svg"),
    FONT("FONT", "woff2"),
    OTHER("FILE", "bin")
}

data class ProjectFile(
    val id: String,
    val name: String,
    val path: String,
    val bytes: ByteArray,
    val mimeType: String,
    val type: AssetType,
) {
    val sizeBytes: Long get() = bytes.size.toLong()

    val isText: Boolean
        get() = type == AssetType.HTML || type == AssetType.CSS ||
            type == AssetType.JS || type == AssetType.SVG

    fun textContent(): String = bytes.toString(Charsets.UTF_8)

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ProjectFile) return false
        return id == other.id && path == other.path && bytes.size == other.bytes.size
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + path.hashCode()
        result = 31 * result + bytes.size
        return result
    }
}

data class ConversionSettings(
    val minifyHtml: Boolean = false,
    val minifyCss: Boolean = true,
    val minifyJs: Boolean = false,
    val optimizeImages: Boolean = false,
    val preserveFormatting: Boolean = false,
    val embedAllImages: Boolean = true,
    val embedFonts: Boolean = true,
    val removeUnusedCss: Boolean = false,
    val removeComments: Boolean = true,
    val generateReadableHtml: Boolean = true,
    val generateOptimizedHtml: Boolean = false,
)

enum class IssueSeverity {
    INFO,
    WARNING,
    ERROR
}

data class ConversionIssue(
    val severity: IssueSeverity,
    val title: String,
    val detail: String,
    val filePath: String? = null
)

data class DependencySummary(
    val entryHtmlPath: String? = null,
    val htmlFiles: List<String> = emptyList(),
    val cssFiles: List<String> = emptyList(),
    val jsFiles: List<String> = emptyList(),
    val imageRefs: List<String> = emptyList(),
    val svgRefs: List<String> = emptyList(),
    val fontRefs: List<String> = emptyList(),
    val missingRefs: List<String> = emptyList(),
    val externalUrls: List<String> = emptyList()
)

data class ConversionResult(
    val htmlOutput: String,
    val outputFileName: String,
    val originalSizeBytes: Long,
    val finalSizeBytes: Long,
    val filesMerged: Int,
    val imagesEmbedded: Int,
    val svgsInlined: Int,
    val fontsEmbedded: Int,
    val cssMerged: Int,
    val jsMerged: Int,
    val issues: List<ConversionIssue>,
    val durationMs: Long,
    val statusMessage: String,
    val dependencies: DependencySummary
)

data class AiAnalysisReport(
    val architectureSummary: String,
    val healthScore: Int,
    val dependencyInsights: List<String>,
    val missingOrBrokenFiles: List<String>,
    val optimizationTips: List<String>,
    val compatibilityNotes: List<String>
)

sealed interface AiAnalysisState {
    data object Idle : AiAnalysisState
    data class Loading(val statusText: String = "Analyzing website structure...") : AiAnalysisState
    data class Success(val report: AiAnalysisReport) : AiAnalysisState
    data class Error(val message: String) : AiAnalysisState
}

sealed interface ConversionState {
    data object Idle : ConversionState
    data class Processing(val progress: Float, val stepLabel: String) : ConversionState
    data class Success(val result: ConversionResult) : ConversionState
    data class Error(val message: String) : ConversionState
}

enum class PreviewViewport(val label: String) {
    DESKTOP("Desktop"),
    TABLET("Tablet"),
    MOBILE("Mobile")
}

enum class AppDestination(val label: String) {
    STUDIO("Studio"),
    SETTINGS("Settings"),
    PREVIEW("Preview"),
    OUTPUT("Output"),
    SOURCE("Source")
}

fun formatFileSize(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(java.util.Locale.US, "%.1f KB", kb)
    val mb = kb / 1024.0
    return String.format(java.util.Locale.US, "%.2f MB", mb)
}
