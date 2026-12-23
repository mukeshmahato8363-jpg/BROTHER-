package com.example.ai

import android.util.Log
import com.example.model.AiAnalysisReport
import com.example.model.AssetType
import com.example.model.DependencySummary
import com.example.model.ProjectFile
import com.example.model.formatFileSize
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiWebsiteAnalyzer"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class AiWebsiteAnalyzer {

    private val reportSchema = Schema.obj(
        properties = mapOf(
            "architectureSummary" to Schema.string(
                description = "Concise 2-3 sentence summary of the uploaded website structure and bundling readiness."
            ),
            "healthScore" to Schema.integer(
                description = "Overall standalone conversion readiness score from 0 to 100."
            ),
            "dependencyInsights" to Schema.array(
                items = Schema.string(),
                description = "Key relationships between HTML, CSS, JS, images, SVGs, and fonts."
            ),
            "missingOrBrokenFiles" to Schema.array(
                items = Schema.string(),
                description = "Specific missing local references, broken paths, or external resources that need attention."
            ),
            "optimizationTips" to Schema.array(
                items = Schema.string(),
                description = "Actionable recommendations for bundling settings (minification, image optimization, unused CSS, fonts)."
            ),
            "compatibilityNotes" to Schema.array(
                items = Schema.string(),
                description = "Notes on mobile responsiveness, script execution order, animations, or offline compatibility."
            )
        )
    )

    private val systemPrompt = content {
        text(
            "You are an expert front-end build engineer and web bundler analyst. " +
                "Inspect the uploaded website manifest, dependency graph, and code snippets to evaluate " +
                "how cleanly the site can be compiled into ONE standalone offline HTML file. " +
                "Be accurate and concise. Never invent missing files that aren't in the prompt."
        )
    }

    private fun configFor(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = reportSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = configFor(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = configFor(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
        )
    }

    suspend fun analyze(
        files: List<ProjectFile>,
        dependencies: DependencySummary
    ): AiAnalysisReport {
        val promptText = buildPrompt(files, dependencies)

        val jsonString = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(promptText).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("AI analyzer returned an empty response.")
        }

        val json = JSONObject(jsonString)
        return AiAnalysisReport(
            architectureSummary = json.optString(
                "architectureSummary",
                "Analysis completed."
            ),
            healthScore = json.optInt("healthScore", 80).coerceIn(0, 100),
            dependencyInsights = json.readStringList("dependencyInsights"),
            missingOrBrokenFiles = json.readStringList("missingOrBrokenFiles"),
            optimizationTips = json.readStringList("optimizationTips"),
            compatibilityNotes = json.readStringList("compatibilityNotes")
        )
    }

    private fun buildPrompt(
        files: List<ProjectFile>,
        deps: DependencySummary
    ): String {
        val manifest = files.joinToString("\n") { file ->
            "- ${file.path} [${file.type.label}, ${formatFileSize(file.sizeBytes)}, ${file.mimeType}]"
        }

        val snippets = buildString {
            val codeFiles = files.filter {
                it.type == AssetType.HTML || it.type == AssetType.CSS || it.type == AssetType.JS
            }.take(6)

            for (file in codeFiles) {
                val excerpt = file.textContent().take(2400)
                append("\n--- FILE: ${file.path} ---\n")
                append(excerpt)
                if (file.textContent().length > 2400) {
                    append("\n... [truncated]")
                }
                append("\n")
            }
        }

        return """
Analyze this website project for single-file HTML conversion.

PROJECT MANIFEST (${files.size} files, total ${formatFileSize(files.sumOf { it.sizeBytes })}):
$manifest

STATIC DEPENDENCY SCAN:
- Entry HTML: ${deps.entryHtmlPath ?: "NONE"}
- Linked CSS: ${deps.cssFiles.ifEmpty { listOf("none") }.joinToString()}
- Linked JS: ${deps.jsFiles.ifEmpty { listOf("none") }.joinToString()}
- Image refs: ${deps.imageRefs.ifEmpty { listOf("none") }.joinToString()}
- SVG refs: ${deps.svgRefs.ifEmpty { listOf("none") }.joinToString()}
- Font refs: ${deps.fontRefs.ifEmpty { listOf("none") }.joinToString()}
- Missing local refs: ${deps.missingRefs.ifEmpty { listOf("none") }.joinToString()}
- External URLs: ${deps.externalUrls.ifEmpty { listOf("none") }.joinToString()}

SOURCE EXCERPTS:
$snippets
        """.trimIndent()
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private fun JSONObject.readStringList(key: String): List<String> {
        val arr = optJSONArray(key) ?: return emptyList()
        return buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val item = arr.optString(i).trim()
                if (item.isNotEmpty()) add(item)
            }
        }
    }
}
