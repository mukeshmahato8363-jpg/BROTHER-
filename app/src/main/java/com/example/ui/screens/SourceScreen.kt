package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ConversionResult
import com.example.model.formatFileSize
import com.example.ui.components.EmptyStatePanel
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AzureSecondary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SurfaceObsidian
import com.example.ui.theme.VioletPrimary

private const val MAX_DISPLAY_CHARS = 220_000

@Composable
fun SourceScreen(
    result: ConversionResult?,
    onCopyHtml: () -> Unit,
    onDownloadHtml: () -> Unit,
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
                icon = Icons.Rounded.Code,
                title = "No source code yet",
                body = "Convert your website project to inspect the bundled single HTML file with line numbers and search.",
                actionLabel = "Go to Studio",
                onAction = onGoToStudio
            )
        }
        return
    }

    var searchQuery by remember { mutableStateOf("") }
    val isTruncated = result.htmlOutput.length > MAX_DISPLAY_CHARS

    val displayLines = remember(result.htmlOutput, searchQuery) {
        val slice = if (isTruncated) result.htmlOutput.take(MAX_DISPLAY_CHARS) else result.htmlOutput
        val all = slice.lines()
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            all.mapIndexed { idx, line -> (idx + 1) to line }
        } else {
            all.mapIndexedNotNull { idx, line ->
                if (line.contains(q, ignoreCase = true)) (idx + 1) to line else null
            }
        }
    }

    val totalLineCount = remember(result.htmlOutput) { result.htmlOutput.count { it == '\n' } + 1 }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header stats & actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = result.outputFileName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$totalLineCount lines • ${formatFileSize(result.finalSizeBytes)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = AzureSecondary
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onCopyHtml,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("source_copy_button"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp)
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Copy")
                }
                OutlinedButton(
                    onClick = onDownloadHtml,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("source_download_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, VioletPrimary.copy(alpha = 0.6f)),
                    contentPadding = PaddingValues(horizontal = 12.dp)
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Save")
                }
            }
        }

        // Search input
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("source_search_input"),
            placeholder = { Text("Filter lines (e.g. <style, data:image, function)") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_close))
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp)
        )

        if (isTruncated) {
            Text(
                text = "Showing first 220 KB for smooth scrolling. Copy & Download always include the complete file.",
                style = MaterialTheme.typography.labelSmall,
                color = AmberWarning
            )
        }

        // Code block surface
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(16.dp),
            color = SurfaceObsidian,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            val hScroll = rememberScrollState()
            if (displayLines.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "No matching lines found.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .horizontalScroll(hScroll),
                    contentPadding = PaddingValues(vertical = 10.dp)
                ) {
                    itemsIndexed(displayLines) { _, (lineNum, content) ->
                        val displayLine = if (content.length > 600) {
                            content.take(600) + " ... [truncated line]"
                        } else content
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 1.5.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = lineNum.toString().padStart(4, ' '),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.width(38.dp)
                            )
                            Text(
                                text = displayLine,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = colorForHtmlLine(displayLine),
                                modifier = Modifier.background(Color.Transparent)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun colorForHtmlLine(line: String) = when {
    line.trimStart().startsWith("<!--") || line.trimStart().startsWith("/*") ->
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
    line.contains("<style", ignoreCase = true) || line.contains("</style", ignoreCase = true) ->
        AzureSecondary
    line.contains("<script", ignoreCase = true) || line.contains("</script", ignoreCase = true) ->
        AmberWarning
    line.trimStart().startsWith("<") ->
        MaterialTheme.colorScheme.onPrimaryContainer
    else ->
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f)
}
