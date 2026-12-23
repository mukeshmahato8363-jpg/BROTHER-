package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Css
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Javascript
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AiAnalysisReport
import com.example.model.AiAnalysisState
import com.example.model.AssetType
import com.example.model.DependencySummary
import com.example.model.ProjectFile
import com.example.model.formatFileSize
import com.example.ui.components.AssetTypeBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AzureSecondary
import com.example.ui.theme.BadgeCss
import com.example.ui.theme.BadgeFont
import com.example.ui.theme.BadgeHtml
import com.example.ui.theme.BadgeImage
import com.example.ui.theme.BadgeJs
import com.example.ui.theme.CoralError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.VioletPrimary
import com.example.viewmodel.MainUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudioScreen(
    state: MainUiState,
    onPickAllFiles: () -> Unit,
    onPickZip: () -> Unit,
    onPickHtml: () -> Unit,
    onPickCss: () -> Unit,
    onPickJs: () -> Unit,
    onPickImages: () -> Unit,
    onPickFonts: () -> Unit,
    onLoadSample: () -> Unit,
    onRemoveFile: (String) -> Unit,
    onClearAll: () -> Unit,
    onRunAiAnalysis: () -> Unit,
    onConvert: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Banner
            item {
                GlassCard(accentBorder = true) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(VioletPrimary.copy(alpha = 0.2f))
                                .border(1.dp, VioletPrimary.copy(alpha = 0.5f), RoundedCornerShape(999.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "AI SINGLE-FILE BUNDLER",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        if (state.files.isNotEmpty()) {
                            Text(
                                text = "${state.files.size} files • ${formatFileSize(state.totalSizeBytes)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = AzureSecondary
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Turn any multi-file site into one standalone HTML file",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Bundle HTML, CSS, JavaScript, Base64 images, inline SVGs, and fonts with live responsive preview and AI dependency analysis.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GradientPrimaryButton(
                            text = if (state.files.isEmpty()) "Upload Website" else "Convert Now",
                            icon = if (state.files.isEmpty()) Icons.Rounded.UploadFile else Icons.Rounded.Bolt,
                            onClick = if (state.files.isEmpty()) onPickAllFiles else onConvert,
                            modifier = Modifier.weight(1f),
                            testTag = "hero_primary_button"
                        )
                        OutlinedButton(
                            onClick = onLoadSample,
                            modifier = Modifier
                                .heightIn(min = 52.dp)
                                .testTag("load_sample_button"),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, AzureSecondary.copy(alpha = 0.5f))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Science,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = AzureSecondary
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Sample",
                                color = AzureSecondary,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            // Upload Dropzone Grid
            item {
                GlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Upload Project Files",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (state.isImporting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = AzureSecondary
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))

                    // Two primary upload cards: All files & ZIP archive
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        UploadActionTile(
                            title = stringResource(R.string.action_upload_files),
                            subtitle = "HTML, CSS, JS, IMG",
                            icon = Icons.Rounded.UploadFile,
                            accent = VioletPrimary,
                            onClick = onPickAllFiles,
                            modifier = Modifier.weight(1f),
                            testTag = "upload_all_files_card"
                        )
                        UploadActionTile(
                            title = stringResource(R.string.action_upload_zip),
                            subtitle = "Auto-extract site",
                            icon = Icons.Rounded.FolderZip,
                            accent = AzureSecondary,
                            onClick = onPickZip,
                            modifier = Modifier.weight(1f),
                            testTag = "upload_zip_card"
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Quick Add by Type",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TypeUploadChip("HTML", Icons.Rounded.Code, BadgeHtml, onPickHtml, "pick_html_chip")
                        TypeUploadChip("CSS", Icons.Rounded.Css, BadgeCss, onPickCss, "pick_css_chip")
                        TypeUploadChip("JS", Icons.Rounded.Javascript, BadgeJs, onPickJs, "pick_js_chip")
                        TypeUploadChip("Images", Icons.Rounded.Image, BadgeImage, onPickImages, "pick_images_chip")
                        TypeUploadChip("Fonts", Icons.Rounded.FontDownload, BadgeFont, onPickFonts, "pick_fonts_chip")
                    }
                }
            }

            // Static Dependency Snapshot
            if (state.files.isNotEmpty()) {
                item {
                    DependencySummaryCard(
                        dependencies = state.dependencies,
                        files = state.files
                    )
                }
            }

            // AI Website Analyzer Card
            item {
                AiAnalyzerCard(
                    hasFiles = state.files.isNotEmpty(),
                    state = state.aiAnalysisState,
                    onAnalyze = onRunAiAnalysis
                )
            }

            // Uploaded Files List
            if (state.files.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Uploaded Files (${state.files.size})",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Total ${formatFileSize(state.totalSizeBytes)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(
                            onClick = onClearAll,
                            modifier = Modifier.testTag("clear_all_files_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteSweep,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = CoralError
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.action_clear_all), color = CoralError)
                        }
                    }
                }

                items(state.files, key = { it.id }) { file ->
                    UploadedFileRow(
                        file = file,
                        isEntry = file.path == state.dependencies.entryHtmlPath,
                        onRemove = { onRemoveFile(file.id) }
                    )
                }

                // Bottom Conversion Bar inside list
                item {
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .heightIn(min = 52.dp)
                                .testTag("open_settings_button"),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text("Settings")
                        }
                        GradientPrimaryButton(
                            text = stringResource(R.string.action_convert),
                            icon = Icons.Rounded.Bolt,
                            onClick = onConvert,
                            modifier = Modifier.weight(1f),
                            testTag = "studio_convert_button"
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                }
            } else {
                item {
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun UploadActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(16.dp),
        color = accent.copy(alpha = 0.09f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TypeUploadChip(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.38f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DependencySummaryCard(
    dependencies: DependencySummary,
    files: List<ProjectFile>
) {
    val counts = mapOf(
        "HTML" to files.count { it.type == AssetType.HTML },
        "CSS" to files.count { it.type == AssetType.CSS },
        "JS" to files.count { it.type == AssetType.JS },
        "IMG" to files.count { it.type == AssetType.IMAGE },
        "SVG" to files.count { it.type == AssetType.SVG },
        "FONT" to files.count { it.type == AssetType.FONT }
    )
    GlassCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Dependency Graph",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            dependencies.entryHtmlPath?.let {
                Text(
                    text = "Entry: $it",
                    style = MaterialTheme.typography.labelSmall,
                    color = AzureSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            counts.filterValues { it > 0 }.forEach { (label, count) ->
                MiniCountPill(label = label, count = count, color = MaterialTheme.colorScheme.onSurface)
            }
            if (dependencies.missingRefs.isNotEmpty()) {
                MiniCountPill(label = "Missing", count = dependencies.missingRefs.size, color = AmberWarning)
            }
            if (dependencies.externalUrls.isNotEmpty()) {
                MiniCountPill(label = "External", count = dependencies.externalUrls.size, color = AzureSecondary)
            }
        }
        if (dependencies.missingRefs.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = AmberWarning,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Missing refs: ${dependencies.missingRefs.take(4).joinToString()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = AmberWarning
                )
            }
        }
    }
}

@Composable
private fun MiniCountPill(label: String, count: Int, color: Color) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = color.copy(alpha = 0.1f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.25f))
    ) {
        Text(
            text = "$label $count",
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            style = MaterialTheme.typography.labelMedium,
            color = color
        )
    }
}

@Composable
private fun UploadedFileRow(
    file: ProjectFile,
    isEntry: Boolean,
    onRemove: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            1.dp,
            if (isEntry) VioletPrimary.copy(alpha = 0.55f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AssetTypeBadge(type = file.type)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = file.path,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isEntry) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(VioletPrimary.copy(alpha = 0.22f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "ENTRY",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
                Text(
                    text = "${formatFileSize(file.sizeBytes)} • ${file.mimeType}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onRemove,
                modifier = Modifier.testTag("remove_file_${file.name}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.action_remove_file),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun AiAnalyzerCard(
    hasFiles: Boolean,
    state: AiAnalysisState,
    onAnalyze: () -> Unit
) {
    GlassCard(accentBorder = state is AiAnalysisState.Success) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(VioletPrimary.copy(alpha = 0.3f), AzureSecondary.copy(alpha = 0.3f))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = stringResource(R.string.cd_ai_icon),
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Text(
                        text = "AI Website Analyzer",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Inspect dependencies, risks & tips",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            OutlinedButton(
                onClick = onAnalyze,
                enabled = hasFiles && state !is AiAnalysisState.Loading,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("ai_analyze_button"),
                border = BorderStroke(
                    1.dp,
                    if (hasFiles) VioletPrimary.copy(alpha = 0.7f)
                    else MaterialTheme.colorScheme.outline
                )
            ) {
                if (state is AiAnalysisState.Loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = VioletPrimary
                    )
                } else {
                    Text(
                        text = if (state is AiAnalysisState.Success) "Re-scan" else stringResource(R.string.action_ai_analyze),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }

        AnimatedVisibility(visible = state !is AiAnalysisState.Idle) {
            Column(modifier = Modifier.padding(top = 14.dp)) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                Spacer(Modifier.height(12.dp))
                when (state) {
                    is AiAnalysisState.Loading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = AzureSecondary
                            )
                            Text(
                                text = state.statusText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    is AiAnalysisState.Error -> {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = CoralError,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = CoralError
                            )
                        }
                    }
                    is AiAnalysisState.Success -> {
                        AiReportBody(report = state.report)
                    }
                    AiAnalysisState.Idle -> Unit
                }
            }
        }
    }
}

@Composable
private fun AiReportBody(report: AiAnalysisReport) {
    val scoreColor = when {
        report.healthScore >= 85 -> EmeraldSuccess
        report.healthScore >= 60 -> AmberWarning
        else -> CoralError
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(scoreColor.copy(alpha = 0.14f))
                    .border(2.dp, scoreColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${report.healthScore}",
                    style = MaterialTheme.typography.titleLarge,
                    color = scoreColor
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Bundle Readiness Score",
                    style = MaterialTheme.typography.labelLarge,
                    color = scoreColor
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = report.architectureSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        if (report.dependencyInsights.isNotEmpty()) {
            ReportSection("Dependency Insights", report.dependencyInsights, AzureSecondary, Icons.Rounded.CheckCircleOutline)
        }
        if (report.missingOrBrokenFiles.isNotEmpty()) {
            ReportSection("Warnings & External Refs", report.missingOrBrokenFiles, AmberWarning, Icons.Rounded.WarningAmber)
        }
        if (report.optimizationTips.isNotEmpty()) {
            ReportSection("Optimization Tips", report.optimizationTips, VioletPrimary, Icons.Rounded.AutoAwesome)
        }
        if (report.compatibilityNotes.isNotEmpty()) {
            ReportSection("Compatibility Notes", report.compatibilityNotes, EmeraldSuccess, Icons.Rounded.CheckCircleOutline)
        }
    }
}

@Composable
private fun ReportSection(
    title: String,
    items: List<String>,
    color: Color,
    icon: ImageVector
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = color
        )
        items.forEach { line ->
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color.copy(alpha = 0.85f),
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(14.dp)
                )
                Text(
                    text = line,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
