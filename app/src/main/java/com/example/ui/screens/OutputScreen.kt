package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Output
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ConversionIssue
import com.example.model.ConversionResult
import com.example.model.IssueSeverity
import com.example.model.formatFileSize
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.MetricTile
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AzureSecondary
import com.example.ui.theme.BadgeFont
import com.example.ui.theme.BadgeImage
import com.example.ui.theme.BadgeSvg
import com.example.ui.theme.CoralError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.VioletPrimary

@Composable
fun OutputScreen(
    result: ConversionResult?,
    onDownloadHtml: () -> Unit,
    onCopyHtml: () -> Unit,
    onViewSource: () -> Unit,
    onOpenPreview: () -> Unit,
    onConvertAgain: () -> Unit,
    onClearProject: () -> Unit,
    onGoToStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (result == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            EmptyStatePanel(
                icon = Icons.Rounded.Output,
                title = stringResource(R.string.empty_output_title),
                body = stringResource(R.string.empty_output_body),
                actionLabel = "Go to Studio",
                onAction = onGoToStudio
            )
        }
        return
    }

    val warningCount = result.issues.count { it.severity == IssueSeverity.WARNING }
    val statusColor = if (warningCount == 0) EmeraldSuccess else AmberWarning
    val sizeDiffBytes = result.finalSizeBytes - result.originalSizeBytes
    val sizeDeltaLabel = when {
        sizeDiffBytes < 0 -> "Saved ${formatFileSize(-sizeDiffBytes)}"
        sizeDiffBytes > 0 -> "+${formatFileSize(sizeDiffBytes)} (Base64)"
        else -> "Same size"
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Status Hero
            item {
                GlassCard(accentBorder = true) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(statusColor.copy(alpha = 0.16f))
                                .border(1.dp, statusColor.copy(alpha = 0.6f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (warningCount == 0) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = statusColor,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = result.outputFileName,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = result.statusMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = statusColor
                            )
                            Text(
                                text = "Completed in ${result.durationMs} ms • $sizeDeltaLabel",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    // Action 1: Download Single HTML
                    GradientPrimaryButton(
                        text = stringResource(R.string.action_download_html),
                        icon = Icons.Rounded.Download,
                        onClick = onDownloadHtml,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "output_download_button"
                    )

                    Spacer(Modifier.height(10.dp))

                    // Action 2 & 3: Copy HTML & View Source
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SecondaryActionBtn(
                            label = stringResource(R.string.action_copy_html),
                            icon = Icons.Rounded.ContentCopy,
                            accent = AzureSecondary,
                            onClick = onCopyHtml,
                            modifier = Modifier.weight(1f),
                            testTag = "output_copy_button"
                        )
                        SecondaryActionBtn(
                            label = stringResource(R.string.action_view_source),
                            icon = Icons.Rounded.Code,
                            accent = VioletPrimary,
                            onClick = onViewSource,
                            modifier = Modifier.weight(1f),
                            testTag = "output_source_button"
                        )
                    }

                    Spacer(Modifier.height(8.dp))

                    // Action 4 & 5: Live Preview & Convert Again
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SecondaryActionBtn(
                            label = stringResource(R.string.action_live_preview),
                            icon = Icons.Rounded.Visibility,
                            accent = EmeraldSuccess,
                            onClick = onOpenPreview,
                            modifier = Modifier.weight(1f),
                            testTag = "output_preview_button"
                        )
                        SecondaryActionBtn(
                            label = stringResource(R.string.action_convert_again),
                            icon = Icons.Rounded.Refresh,
                            accent = MaterialTheme.colorScheme.onSurface,
                            onClick = onConvertAgain,
                            modifier = Modifier.weight(1f),
                            testTag = "output_convert_again_button"
                        )
                    }

                    Spacer(Modifier.height(4.dp))

                    // Action 6: Clear Project
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        TextButton(
                            onClick = onClearProject,
                            modifier = Modifier.testTag("output_clear_project_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteSweep,
                                contentDescription = null,
                                tint = CoralError,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.action_clear_project), color = CoralError)
                        }
                    }
                }
            }

            // Metrics Grid
            item {
                Text(
                    text = "Bundle Telemetry",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricTile(
                            label = "Final HTML Size",
                            value = formatFileSize(result.finalSizeBytes),
                            accent = AzureSecondary,
                            modifier = Modifier.weight(1f)
                        )
                        MetricTile(
                            label = "Original Size",
                            value = formatFileSize(result.originalSizeBytes),
                            accent = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricTile(
                            label = "Files Merged",
                            value = result.filesMerged.toString(),
                            accent = VioletPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        MetricTile(
                            label = "Images Embedded",
                            value = result.imagesEmbedded.toString(),
                            accent = BadgeImage,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricTile(
                            label = "CSS Merged",
                            value = result.cssMerged.toString(),
                            accent = AzureSecondary,
                            modifier = Modifier.weight(1f)
                        )
                        MetricTile(
                            label = "JS Merged",
                            value = result.jsMerged.toString(),
                            accent = AmberWarning,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricTile(
                            label = "SVGs Inlined",
                            value = result.svgsInlined.toString(),
                            accent = BadgeSvg,
                            modifier = Modifier.weight(1f)
                        )
                        MetricTile(
                            label = "Fonts Embedded",
                            value = result.fontsEmbedded.toString(),
                            accent = BadgeFont,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Issues / Warnings / External Notices
            if (result.issues.isNotEmpty()) {
                item {
                    Text(
                        text = "Conversion Report (${result.issues.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                items(result.issues) { issue ->
                    IssueCard(issue)
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun SecondaryActionBtn(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = accent,
            containerColor = accent.copy(alpha = 0.08f)
        ),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun IssueCard(issue: ConversionIssue) {
    val (color, icon) = when (issue.severity) {
        IssueSeverity.ERROR -> CoralError to Icons.Rounded.WarningAmber
        IssueSeverity.WARNING -> AmberWarning to Icons.Rounded.WarningAmber
        IssueSeverity.INFO -> AzureSecondary to Icons.Rounded.Info
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = color.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = issue.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = color
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = issue.detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
