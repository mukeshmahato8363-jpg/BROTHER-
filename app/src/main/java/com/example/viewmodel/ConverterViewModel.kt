package com.example.viewmodel

import android.content.ContentResolver
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiWebsiteAnalyzer
import com.example.engine.AndroidImageOptimizer
import com.example.engine.FileImportEngine
import com.example.engine.SampleWebsiteFactory
import com.example.engine.WebsiteBundler
import com.example.model.AiAnalysisState
import com.example.model.AppDestination
import com.example.model.ConversionResult
import com.example.model.ConversionSettings
import com.example.model.ConversionState
import com.example.model.DependencySummary
import com.example.model.PreviewViewport
import com.example.model.ProjectFile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class NoticeType {
    SUCCESS,
    WARNING,
    ERROR,
    INFO
}

data class UiNotice(
    val id: Long = System.nanoTime(),
    val message: String,
    val type: NoticeType = NoticeType.INFO
)

data class MainUiState(
    val activeTab: AppDestination = AppDestination.STUDIO,
    val files: List<ProjectFile> = emptyList(),
    val settings: ConversionSettings = ConversionSettings(),
    val dependencies: DependencySummary = DependencySummary(),
    val conversionState: ConversionState = ConversionState.Idle,
    val aiAnalysisState: AiAnalysisState = AiAnalysisState.Idle,
    val previewViewport: PreviewViewport = PreviewViewport.MOBILE,
    val previewRefreshTick: Int = 0,
    val isImporting: Boolean = false,
    val notice: UiNotice? = null
) {
    val totalSizeBytes: Long get() = files.sumOf { it.sizeBytes }
    val latestResult: ConversionResult?
        get() = (conversionState as? ConversionState.Success)?.result
}

private const val TAG = "ConverterViewModel"

class ConverterViewModel : ViewModel() {

    private val bundler = WebsiteBundler(
        imageOptimizer = { bytes, mime -> AndroidImageOptimizer.optimize(bytes, mime) }
    )
    private val aiAnalyzer = AiWebsiteAnalyzer()

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    fun selectTab(tab: AppDestination) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun selectViewport(viewport: PreviewViewport) {
        _uiState.update { it.copy(previewViewport = viewport) }
    }

    fun refreshPreview() {
        _uiState.update { it.copy(previewRefreshTick = it.previewRefreshTick + 1) }
        postNotice("Preview refreshed", NoticeType.INFO)
    }

    fun dismissNotice() {
        _uiState.update { it.copy(notice = null) }
    }

    private fun postNotice(message: String, type: NoticeType) {
        _uiState.update { it.copy(notice = UiNotice(message = message, type = type)) }
    }

    fun importFiles(
        contentResolver: ContentResolver,
        uris: List<Uri>,
        defaultFolder: String? = null
    ) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isImporting = true) }
            val outcome = withContext(Dispatchers.IO) {
                FileImportEngine.importUris(
                    contentResolver = contentResolver,
                    uris = uris,
                    existingFiles = _uiState.value.files,
                    defaultFolder = defaultFolder
                )
            }
            val merged = _uiState.value.files + outcome.files
            val deps = withContext(Dispatchers.Default) {
                bundler.analyzeDependencies(merged)
            }
            _uiState.update {
                it.copy(
                    files = merged,
                    dependencies = deps,
                    isImporting = false,
                    aiAnalysisState = if (outcome.files.isNotEmpty()) AiAnalysisState.Idle else it.aiAnalysisState
                )
            }
            when {
                outcome.errors.isNotEmpty() && outcome.files.isEmpty() -> {
                    postNotice(outcome.errors.first(), NoticeType.ERROR)
                }
                outcome.warnings.isNotEmpty() -> {
                    postNotice("Added ${outcome.files.size} file(s). ${outcome.warnings.first()}", NoticeType.WARNING)
                }
                outcome.files.isNotEmpty() -> {
                    postNotice("Imported ${outcome.files.size} file(s) ready to bundle.", NoticeType.SUCCESS)
                }
            }
        }
    }

    fun loadSampleProject() {
        viewModelScope.launch {
            val sample = withContext(Dispatchers.Default) {
                SampleWebsiteFactory.createSampleProject()
            }
            val deps = withContext(Dispatchers.Default) {
                bundler.analyzeDependencies(sample)
            }
            _uiState.update {
                it.copy(
                    files = sample,
                    dependencies = deps,
                    conversionState = ConversionState.Idle,
                    aiAnalysisState = AiAnalysisState.Idle
                )
            }
            postNotice("Sample website loaded (${sample.size} files). Tap Convert or AI Analyze!", NoticeType.SUCCESS)
        }
    }

    fun removeFile(fileId: String) {
        viewModelScope.launch {
            val updated = _uiState.value.files.filterNot { it.id == fileId }
            val deps = withContext(Dispatchers.Default) {
                bundler.analyzeDependencies(updated)
            }
            _uiState.update {
                it.copy(
                    files = updated,
                    dependencies = deps,
                    aiAnalysisState = AiAnalysisState.Idle
                )
            }
        }
    }

    fun clearProject() {
        _uiState.update {
            MainUiState(
                activeTab = AppDestination.STUDIO,
                settings = it.settings
            )
        }
        postNotice("Project cleared.", NoticeType.INFO)
    }

    fun updateSettings(transform: (ConversionSettings) -> ConversionSettings) {
        _uiState.update { state ->
            state.copy(settings = transform(state.settings))
        }
    }

    fun toggleReadablePreset(enabled: Boolean) {
        _uiState.update { state ->
            state.copy(
                settings = if (enabled) {
                    state.settings.copy(
                        generateReadableHtml = true,
                        generateOptimizedHtml = false,
                        minifyHtml = false,
                        preserveFormatting = true
                    )
                } else {
                    state.settings.copy(generateReadableHtml = false)
                }
            )
        }
    }

    fun toggleOptimizedPreset(enabled: Boolean) {
        _uiState.update { state ->
            state.copy(
                settings = if (enabled) {
                    state.settings.copy(
                        generateOptimizedHtml = true,
                        generateReadableHtml = false,
                        minifyHtml = true,
                        minifyCss = true,
                        minifyJs = true,
                        removeComments = true,
                        preserveFormatting = false,
                        optimizeImages = true
                    )
                } else {
                    state.settings.copy(generateOptimizedHtml = false)
                }
            )
        }
    }

    fun runAiAnalysis() {
        val currentFiles = _uiState.value.files
        if (currentFiles.isEmpty()) {
            postNotice("Upload files or load the sample project first.", NoticeType.WARNING)
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(aiAnalysisState = AiAnalysisState.Loading("Scanning files & dependencies with AI..."))
            }
            try {
                val deps = withContext(Dispatchers.Default) {
                    bundler.analyzeDependencies(currentFiles)
                }
                val report = aiAnalyzer.analyze(currentFiles, deps)
                _uiState.update {
                    it.copy(
                        dependencies = deps,
                        aiAnalysisState = AiAnalysisState.Success(report)
                    )
                }
                postNotice("AI Website Analysis complete — score ${report.healthScore}/100.", NoticeType.SUCCESS)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI analysis timed out", e)
                _uiState.update {
                    it.copy(aiAnalysisState = AiAnalysisState.Error("AI analysis timed out. Please try again."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI analysis failed", e)
                _uiState.update {
                    it.copy(
                        aiAnalysisState = AiAnalysisState.Error(
                            e.localizedMessage ?: "AI analysis failed. Check connection and try again."
                        )
                    )
                }
            }
        }
    }

    fun convertProject(navigateToOutput: Boolean = true) {
        val currentFiles = _uiState.value.files
        val currentSettings = _uiState.value.settings
        if (currentFiles.isEmpty()) {
            postNotice("Please upload website files before converting.", NoticeType.WARNING)
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(conversionState = ConversionState.Processing(0.08f, "Preparing workspace..."))
            }
            try {
                delay(120)
                val result = withContext(Dispatchers.Default) {
                    bundler.bundle(currentFiles, currentSettings) { progress, label ->
                        _uiState.update {
                            it.copy(conversionState = ConversionState.Processing(progress, label))
                        }
                    }
                }
                delay(140)
                _uiState.update {
                    it.copy(
                        conversionState = ConversionState.Success(result),
                        dependencies = result.dependencies,
                        previewRefreshTick = it.previewRefreshTick + 1,
                        activeTab = if (navigateToOutput) AppDestination.OUTPUT else it.activeTab
                    )
                }
                postNotice(
                    "Converted ${result.filesMerged} files into ${result.outputFileName}!",
                    NoticeType.SUCCESS
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Conversion failed", e)
                _uiState.update {
                    it.copy(
                        conversionState = ConversionState.Error(
                            e.localizedMessage ?: "Conversion failed."
                        )
                    )
                }
                postNotice(e.localizedMessage ?: "Conversion failed.", NoticeType.ERROR)
            }
        }
    }

    fun exportHtmlToUri(contentResolver: ContentResolver, uri: Uri) {
        val result = _uiState.value.latestResult ?: run {
            postNotice("Convert the project before downloading.", NoticeType.WARNING)
            return
        }
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(result.htmlOutput.toByteArray(Charsets.UTF_8))
                        stream.flush()
                    } ?: throw IllegalStateException("Unable to open output destination.")
                }
                postNotice("Saved standalone file '${result.outputFileName}' successfully!", NoticeType.SUCCESS)
            } catch (e: Exception) {
                Log.e(TAG, "Export failed", e)
                postNotice("Download failed: ${e.localizedMessage ?: "Unknown error"}", NoticeType.ERROR)
            }
        }
    }

    fun notifyCopied() {
        postNotice("Standalone HTML code copied to clipboard!", NoticeType.SUCCESS)
    }

    fun notifyCopyError(message: String) {
        postNotice(message, NoticeType.ERROR)
    }
}
