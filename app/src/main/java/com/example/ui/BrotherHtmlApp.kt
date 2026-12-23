package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Output
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Output
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.model.AppDestination
import com.example.model.ConversionState
import com.example.model.formatFileSize
import com.example.ui.components.ConversionProgressOverlay
import com.example.ui.components.FloatingNoticeBanner
import com.example.ui.screens.OutputScreen
import com.example.ui.screens.PreviewScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SourceScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.theme.AzureSecondary
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.SurfaceObsidian
import com.example.ui.theme.VioletPrimary
import com.example.viewmodel.ConverterViewModel
import com.example.viewmodel.MainUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrotherHtmlApp(
    viewModel: ConverterViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(DrawerValue.Closed)

    // Auto-dismiss transient notifications after 3.6s
    LaunchedEffect(state.notice?.id) {
        if (state.notice != null) {
            delay(3600)
            viewModel.dismissNotice()
        }
    }

    // Return to Studio tab on system Back from any secondary tab
    BackHandler(enabled = state.activeTab != AppDestination.STUDIO) {
        viewModel.selectTab(AppDestination.STUDIO)
    }

    // Zero-permission SAF File Pickers
    val pickAllFilesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        viewModel.importFiles(context.contentResolver, uris)
    }
    val pickZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        viewModel.importFiles(context.contentResolver, uris)
    }
    val pickHtmlLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        viewModel.importFiles(context.contentResolver, uris)
    }
    val pickCssLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        viewModel.importFiles(context.contentResolver, uris, defaultFolder = "css")
    }
    val pickJsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        viewModel.importFiles(context.contentResolver, uris, defaultFolder = "js")
    }
    val pickImagesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        viewModel.importFiles(context.contentResolver, uris, defaultFolder = "images")
    }
    val pickFontsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        viewModel.importFiles(context.contentResolver, uris, defaultFolder = "fonts")
    }

    // SAF CreateDocument for genuine .html file download
    val createHtmlLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/html")
    ) { uri ->
        if (uri != null) {
            viewModel.exportHtmlToUri(context.contentResolver, uri)
        }
    }

    val copyHtmlAction: () -> Unit = {
        val html = state.latestResult?.htmlOutput
        if (html != null) {
            try {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val clip = ClipData.newPlainText("Brother HTML Standalone", html)
                cm.setPrimaryClip(clip)
                viewModel.notifyCopied()
            } catch (e: Exception) {
                viewModel.notifyCopyError("Clipboard limit reached — use Download Single HTML instead.")
            }
        }
    }

    val downloadHtmlAction: () -> Unit = {
        val fileName = state.latestResult?.outputFileName ?: "website_bundled.html"
        createHtmlLauncher.launch(fileName)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightBg)
            .drawBehind {
                // Subtle atmospheric violet & azure radial glows
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(VioletPrimary.copy(alpha = 0.16f), Color.Transparent),
                        center = Offset(size.width * 0.15f, size.height * 0.08f),
                        radius = size.maxDimension * 0.55f
                    ),
                    radius = size.maxDimension * 0.55f,
                    center = Offset(size.width * 0.15f, size.height * 0.08f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(AzureSecondary.copy(alpha = 0.12f), Color.Transparent),
                        center = Offset(size.width * 0.92f, size.height * 0.85f),
                        radius = size.maxDimension * 0.5f
                    ),
                    radius = size.maxDimension * 0.5f,
                    center = Offset(size.width * 0.92f, size.height * 0.85f)
                )
            }
    ) {
        val isWideLayout = maxWidth >= 720.dp

        val mainContent: @Composable (Modifier) -> Unit = { mod ->
            when (state.activeTab) {
                AppDestination.STUDIO -> StudioScreen(
                    state = state,
                    onPickAllFiles = { pickAllFilesLauncher.launch(arrayOf("*/*")) },
                    onPickZip = { pickZipLauncher.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream")) },
                    onPickHtml = { pickHtmlLauncher.launch(arrayOf("text/html", "text/plain")) },
                    onPickCss = { pickCssLauncher.launch(arrayOf("text/css", "text/plain")) },
                    onPickJs = { pickJsLauncher.launch(arrayOf("application/javascript", "text/javascript", "text/plain")) },
                    onPickImages = { pickImagesLauncher.launch(arrayOf("image/*")) },
                    onPickFonts = { pickFontsLauncher.launch(arrayOf("font/*", "application/octet-stream")) },
                    onLoadSample = { viewModel.loadSampleProject() },
                    onRemoveFile = { viewModel.removeFile(it) },
                    onClearAll = { viewModel.clearProject() },
                    onRunAiAnalysis = { viewModel.runAiAnalysis() },
                    onConvert = { viewModel.convertProject(navigateToOutput = true) },
                    onOpenSettings = { viewModel.selectTab(AppDestination.SETTINGS) },
                    modifier = mod
                )
                AppDestination.SETTINGS -> SettingsScreen(
                    settings = state.settings,
                    hasFiles = state.files.isNotEmpty(),
                    onUpdateSettings = { viewModel.updateSettings(it) },
                    onToggleReadablePreset = { viewModel.toggleReadablePreset(it) },
                    onToggleOptimizedPreset = { viewModel.toggleOptimizedPreset(it) },
                    onConvert = { viewModel.convertProject(navigateToOutput = true) },
                    modifier = mod
                )
                AppDestination.PREVIEW -> PreviewScreen(
                    conversionState = state.conversionState,
                    viewport = state.previewViewport,
                    refreshTick = state.previewRefreshTick,
                    onSelectViewport = { viewModel.selectViewport(it) },
                    onRefresh = { viewModel.refreshPreview() },
                    onGoToStudio = { viewModel.selectTab(AppDestination.STUDIO) },
                    modifier = mod
                )
                AppDestination.OUTPUT -> OutputScreen(
                    result = state.latestResult,
                    onDownloadHtml = downloadHtmlAction,
                    onCopyHtml = copyHtmlAction,
                    onViewSource = { viewModel.selectTab(AppDestination.SOURCE) },
                    onOpenPreview = { viewModel.selectTab(AppDestination.PREVIEW) },
                    onConvertAgain = { viewModel.convertProject(navigateToOutput = false) },
                    onClearProject = { viewModel.clearProject() },
                    onGoToStudio = { viewModel.selectTab(AppDestination.STUDIO) },
                    modifier = mod
                )
                AppDestination.SOURCE -> SourceScreen(
                    result = state.latestResult,
                    onCopyHtml = copyHtmlAction,
                    onDownloadHtml = downloadHtmlAction,
                    onGoToStudio = { viewModel.selectTab(AppDestination.STUDIO) },
                    modifier = mod
                )
            }
        }

        if (isWideLayout) {
            // Persistent SaaS Sidebar Navigation on Tablets / Foldables / Landscape
            Row(modifier = Modifier.fillMaxSize()) {
                SidebarContent(
                    state = state,
                    onSelectTab = { viewModel.selectTab(it) },
                    modifier = Modifier
                        .width(236.dp)
                        .fillMaxHeight()
                        .background(SurfaceObsidian.copy(alpha = 0.94f))
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                        )
                        .statusBarsPadding()
                        .padding(14.dp)
                )
                Scaffold(
                    modifier = Modifier.weight(1f),
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    topBar = {
                        BrotherTopBar(
                            activeTab = state.activeTab,
                            showMenuButton = false,
                            hasOutput = state.latestResult != null,
                            onMenuClick = {},
                            onOpenSource = { viewModel.selectTab(AppDestination.SOURCE) }
                        )
                    }
                ) { padding ->
                    Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                        mainContent(Modifier.fillMaxSize())
                        FloatingNoticeBanner(
                            notice = state.notice,
                            onDismiss = { viewModel.dismissNotice() },
                            modifier = Modifier.align(Alignment.TopCenter)
                        )
                    }
                }
            }
        } else {
            // Compact Phone Layout: Modal Sidebar Drawer + Material 3 Bottom NavigationBar
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(
                        drawerContainerColor = SurfaceObsidian,
                        modifier = Modifier.width(280.dp)
                    ) {
                        SidebarContent(
                            state = state,
                            onSelectTab = { tab ->
                                viewModel.selectTab(tab)
                                scope.launch { drawerState.close() }
                            },
                            modifier = Modifier
                                .fillMaxHeight()
                                .padding(16.dp)
                        )
                    }
                }
            ) {
                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    topBar = {
                        BrotherTopBar(
                            activeTab = state.activeTab,
                            showMenuButton = true,
                            hasOutput = state.latestResult != null,
                            onMenuClick = { scope.launch { drawerState.open() } },
                            onOpenSource = { viewModel.selectTab(AppDestination.SOURCE) }
                        )
                    },
                    bottomBar = {
                        NavigationBar(
                            containerColor = SurfaceObsidian.copy(alpha = 0.96f),
                            windowInsets = WindowInsets.navigationBars,
                            tonalElevation = 0.dp
                        ) {
                            val bottomTabs = listOf(
                                AppDestination.STUDIO,
                                AppDestination.SETTINGS,
                                AppDestination.PREVIEW,
                                AppDestination.OUTPUT
                            )
                            bottomTabs.forEach { tab ->
                                val selected = state.activeTab == tab ||
                                    (tab == AppDestination.OUTPUT && state.activeTab == AppDestination.SOURCE)
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = {
                                        Icon(
                                            imageVector = tabIcon(tab, selected),
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        selectedTextColor = MaterialTheme.colorScheme.secondary,
                                        indicatorColor = VioletPrimary.copy(alpha = 0.25f),
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }
                    }
                ) { padding ->
                    Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                        mainContent(Modifier.fillMaxSize())
                        FloatingNoticeBanner(
                            notice = state.notice,
                            onDismiss = { viewModel.dismissNotice() },
                            modifier = Modifier.align(Alignment.TopCenter)
                        )
                    }
                }
            }
        }

        // Animated Conversion Overlay
        val processing = state.conversionState as? ConversionState.Processing
        if (processing != null) {
            ConversionProgressOverlay(
                progress = processing.progress,
                stepLabel = processing.stepLabel
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BrotherTopBar(
    activeTab: AppDestination,
    showMenuButton: Boolean,
    hasOutput: Boolean,
    onMenuClick: () -> Unit,
    onOpenSource: () -> Unit
) {
    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent,
            titleContentColor = MaterialTheme.colorScheme.onSurface
        ),
        navigationIcon = {
            if (showMenuButton) {
                IconButton(
                    onClick = onMenuClick,
                    modifier = Modifier.testTag("open_sidebar_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Menu,
                        contentDescription = stringResource(R.string.action_open_menu)
                    )
                }
            }
        },
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.brother_html_icon_1798005908743),
                    contentDescription = stringResource(R.string.cd_app_logo),
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Crop
                )
                Column {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = activeTab.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = AzureSecondary
                    )
                }
            }
        },
        actions = {
            if (hasOutput && activeTab != AppDestination.SOURCE) {
                IconButton(
                    onClick = onOpenSource,
                    modifier = Modifier.testTag("topbar_source_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Code,
                        contentDescription = stringResource(R.string.action_view_source),
                        tint = VioletPrimary
                    )
                }
            }
        }
    )
}

@Composable
private fun SidebarContent(
    state: MainUiState,
    onSelectTab: (AppDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(vertical = 8.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.brother_html_icon_1798005908743),
                contentDescription = stringResource(R.string.cd_app_logo),
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp)),
                contentScale = ContentScale.Crop
            )
            Column {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.app_tagline),
                    style = MaterialTheme.typography.labelSmall,
                    color = AzureSecondary
                )
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
        Spacer(Modifier.height(4.dp))

        AppDestination.entries.forEach { tab ->
            val selected = state.activeTab == tab
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelectTab(tab) }
                    .testTag("sidebar_item_${tab.name.lowercase()}"),
                shape = RoundedCornerShape(14.dp),
                color = if (selected) VioletPrimary.copy(alpha = 0.22f) else Color.Transparent,
                border = if (selected) BorderStroke(1.dp, VioletPrimary.copy(alpha = 0.55f)) else null
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = tabIcon(tab, selected),
                        contentDescription = tab.label,
                        tint = if (selected) AzureSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(Modifier.weight(1f))

        // Live Project Status Card at bottom of Sidebar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "PROJECT STATUS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (state.files.isEmpty()) "No files uploaded"
                    else "${state.files.size} files • ${formatFileSize(state.totalSizeBytes)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (state.files.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else AzureSecondary
                )
                state.latestResult?.let { res ->
                    Text(
                        text = "Output: ${formatFileSize(res.finalSizeBytes)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldSuccess
                    )
                }
            }
        }
    }
}

private fun tabIcon(tab: AppDestination, selected: Boolean): ImageVector = when (tab) {
    AppDestination.STUDIO -> if (selected) Icons.Rounded.Dashboard else Icons.Outlined.Dashboard
    AppDestination.SETTINGS -> if (selected) Icons.Rounded.Tune else Icons.Outlined.Tune
    AppDestination.PREVIEW -> if (selected) Icons.Rounded.Visibility else Icons.Outlined.Visibility
    AppDestination.OUTPUT -> if (selected) Icons.Rounded.Output else Icons.Outlined.Output
    AppDestination.SOURCE -> if (selected) Icons.Rounded.Code else Icons.Outlined.Code
}
