package com.example.ui.screens

import android.annotation.SuppressLint
import android.webkit.ConsoleMessage
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TabletAndroid
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.model.ConversionResult
import com.example.model.ConversionState
import com.example.model.IssueSeverity
import com.example.model.PreviewViewport
import com.example.ui.components.EmptyStatePanel
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AzureSecondary
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.CoralError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.SurfaceObsidian
import com.example.ui.theme.VioletPrimary

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun PreviewScreen(
    conversionState: ConversionState,
    viewport: PreviewViewport,
    refreshTick: Int,
    onSelectViewport: (PreviewViewport) -> Unit,
    onRefresh: () -> Unit,
    onGoToStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    val result: ConversionResult? = (conversionState as? ConversionState.Success)?.result
    val errorState: ConversionState.Error? = conversionState as? ConversionState.Error

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (errorState != null) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = CoralContainer,
                border = BorderStroke(1.dp, CoralError.copy(alpha = 0.55f))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = CoralError)
                    Text(
                        text = "Conversion error: ${errorState.message}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }

        if (result == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyStatePanel(
                    icon = Icons.Rounded.Language,
                    title = stringResource(R.string.empty_preview_title),
                    body = stringResource(R.string.empty_preview_body),
                    actionLabel = "Go to Studio",
                    onAction = onGoToStudio
                )
            }
            return@Column
        }

        // Viewport Controls Toolbar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    ViewportButton(
                        label = stringResource(R.string.preview_desktop),
                        icon = Icons.Rounded.Computer,
                        selected = viewport == PreviewViewport.DESKTOP,
                        onClick = { onSelectViewport(PreviewViewport.DESKTOP) },
                        testTag = "preview_desktop_button"
                    )
                    ViewportButton(
                        label = stringResource(R.string.preview_tablet),
                        icon = Icons.Rounded.TabletAndroid,
                        selected = viewport == PreviewViewport.TABLET,
                        onClick = { onSelectViewport(PreviewViewport.TABLET) },
                        testTag = "preview_tablet_button"
                    )
                    ViewportButton(
                        label = stringResource(R.string.preview_mobile),
                        icon = Icons.Rounded.PhoneAndroid,
                        selected = viewport == PreviewViewport.MOBILE,
                        onClick = { onSelectViewport(PreviewViewport.MOBILE) },
                        testTag = "preview_mobile_button"
                    )
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("preview_refresh_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.action_refresh),
                        tint = AzureSecondary
                    )
                }
            }
        }

        val consoleErrors = remember { mutableStateListOf<String>() }
        val warningCount = result.issues.count { it.severity == IssueSeverity.WARNING }

        // Optional compact warning/error summary bar
        if (warningCount > 0 || consoleErrors.isNotEmpty()) {
            val isError = consoleErrors.isNotEmpty()
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = if (isError) CoralContainer else AmberContainer,
                border = BorderStroke(1.dp, (if (isError) CoralError else AmberWarning).copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (isError) Icons.Rounded.ErrorOutline else Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = if (isError) CoralError else AmberWarning,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (isError) {
                            "JS error: ${consoleErrors.last()}"
                        } else {
                            "$warningCount bundling warning(s) — open Output tab for details."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isError) CoralError else AmberWarning,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Framed Live Preview Browser
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.TopCenter
        ) {
            val targetWidth = when (viewport) {
                PreviewViewport.DESKTOP -> maxWidth
                PreviewViewport.TABLET -> minOf(maxWidth, 620.dp)
                PreviewViewport.MOBILE -> minOf(maxWidth, 390.dp)
            }
            val viewportBadge = when (viewport) {
                PreviewViewport.DESKTOP -> "1280px"
                PreviewViewport.TABLET -> "768px"
                PreviewViewport.MOBILE -> "390px"
            }

            Column(
                modifier = Modifier
                    .width(targetWidth)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(18.dp))
                    .background(SurfaceObsidian)
                    .border(
                        1.dp,
                        VioletPrimary.copy(alpha = 0.45f),
                        RoundedCornerShape(18.dp)
                    )
            ) {
                // Browser Chrome Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(CoralError.copy(alpha = 0.85f)))
                        Box(Modifier.size(8.dp).clip(CircleShape).background(AmberWarning.copy(alpha = 0.85f)))
                        Box(Modifier.size(8.dp).clip(CircleShape).background(EmeraldSuccess.copy(alpha = 0.85f)))
                    }
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest
                    ) {
                        Text(
                            text = "standalone://${result.outputFileName}",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = viewportBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = AzureSecondary
                    )
                }

                // Live WebView rendering the exact bundled standalone HTML
                val context = LocalContext.current
                var webViewRef by remember { mutableStateOf<WebView?>(null) }

                val previewHtml = remember(result.htmlOutput, viewport) {
                    // Inject a desktop/tablet width hint only for preview simulation without mutating exported file
                    when (viewport) {
                        PreviewViewport.DESKTOP -> result.htmlOutput.replace(
                            Regex("""<meta\b[^>]*name=["']viewport["'][^>]*>""", RegexOption.IGNORE_CASE),
                            """<meta name="viewport" content="width=1280, initial-scale=0.35, user-scalable=yes">"""
                        )
                        PreviewViewport.TABLET -> result.htmlOutput.replace(
                            Regex("""<meta\b[^>]*name=["']viewport["'][^>]*>""", RegexOption.IGNORE_CASE),
                            """<meta name="viewport" content="width=768, initial-scale=0.55, user-scalable=yes">"""
                        )
                        PreviewViewport.MOBILE -> result.htmlOutput
                    }
                }

                AndroidView(
                    factory = {
                        WebView(context).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.databaseEnabled = false
                            settings.allowFileAccess = false
                            settings.allowContentAccess = false
                            settings.useWideViewPort = true
                            settings.loadWithOverviewMode = true
                            settings.builtInZoomControls = true
                            settings.displayZoomControls = false
                            settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                            webViewClient = WebViewClient()
                            webChromeClient = object : WebChromeClient() {
                                override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                                    if (consoleMessage?.messageLevel() == ConsoleMessage.MessageLevel.ERROR) {
                                        consoleErrors.add(consoleMessage.message() ?: "Console error")
                                    }
                                    return true
                                }
                            }
                            webViewRef = this
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .testTag("live_preview_webview")
                )

                LaunchedEffect(previewHtml, refreshTick, webViewRef) {
                    webViewRef?.let { wv ->
                        consoleErrors.clear()
                        wv.loadDataWithBaseURL(null, previewHtml, "text/html", "UTF-8", null)
                    }
                }

                DisposableEffect(Unit) {
                    onDispose {
                        webViewRef?.stopLoading()
                        webViewRef?.destroy()
                        webViewRef = null
                    }
                }
            }
        }
    }
}

@Composable
private fun ViewportButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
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
        color = if (selected) VioletPrimary.copy(alpha = 0.24f) else Color.Transparent,
        border = if (selected) BorderStroke(1.dp, VioletPrimary.copy(alpha = 0.65f)) else null
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
