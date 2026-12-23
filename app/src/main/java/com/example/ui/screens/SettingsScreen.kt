package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.ConversionSettings
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.theme.AzureSecondary
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.VioletPrimary

@Composable
fun SettingsScreen(
    settings: ConversionSettings,
    hasFiles: Boolean,
    onUpdateSettings: ((ConversionSettings) -> ConversionSettings) -> Unit,
    onToggleReadablePreset: (Boolean) -> Unit,
    onToggleOptimizedPreset: (Boolean) -> Unit,
    onConvert: () -> Unit,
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
            item {
                Text(
                    text = "Advanced Bundler Settings",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Configure how HTML, CSS, JavaScript, images, and fonts are transformed into your single output file.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Output Profile Presets
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PresetCard(
                        title = "Readable HTML",
                        subtitle = "Clean structure & easy editing",
                        selected = settings.generateReadableHtml && !settings.generateOptimizedHtml,
                        accent = AzureSecondary,
                        onClick = { onToggleReadablePreset(true) },
                        modifier = Modifier.weight(1f),
                        testTag = "preset_readable_card"
                    )
                    PresetCard(
                        title = "Optimized HTML",
                        subtitle = "Smallest bundle & fastest load",
                        selected = settings.generateOptimizedHtml,
                        accent = VioletPrimary,
                        onClick = { onToggleOptimizedPreset(true) },
                        modifier = Modifier.weight(1f),
                        testTag = "preset_optimized_card"
                    )
                }
            }

            // Code & Minification Group
            item {
                SettingsGroupCard(
                    title = "Code & Minification",
                    icon = Icons.Rounded.Code,
                    accent = VioletPrimary
                ) {
                    SettingSwitchRow(
                        title = "Minify HTML",
                        description = "Collapse unnecessary whitespace outside code & pre tags",
                        checked = settings.minifyHtml,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(minifyHtml = v) } },
                        testTag = "setting_minify_html"
                    )
                    SettingDivider()
                    SettingSwitchRow(
                        title = "Minify CSS",
                        description = "Compact bundled stylesheet rules inside the single style tag",
                        checked = settings.minifyCss,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(minifyCss = v) } },
                        testTag = "setting_minify_css"
                    )
                    SettingDivider()
                    SettingSwitchRow(
                        title = "Minify JavaScript",
                        description = "Safely trim blank lines and indentation while preserving scripts",
                        checked = settings.minifyJs,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(minifyJs = v) } },
                        testTag = "setting_minify_js"
                    )
                    SettingDivider()
                    SettingSwitchRow(
                        title = "Remove comments",
                        description = "Strip HTML, CSS, and JS comments from the output bundle",
                        checked = settings.removeComments,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(removeComments = v) } },
                        testTag = "setting_remove_comments"
                    )
                    SettingDivider()
                    SettingSwitchRow(
                        title = "Preserve original code formatting",
                        description = "Keep existing indentation and line breaks without minifying",
                        checked = settings.preserveFormatting,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(preserveFormatting = v) } },
                        testTag = "setting_preserve_formatting"
                    )
                }
            }

            // Assets & Media Group
            item {
                SettingsGroupCard(
                    title = "Assets & Media Embedding",
                    icon = Icons.Rounded.Image,
                    accent = EmeraldSuccess
                ) {
                    SettingSwitchRow(
                        title = "Embed all images",
                        description = "Convert local PNG, JPG, WEBP, GIF images to Base64 & inline SVGs",
                        checked = settings.embedAllImages,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(embedAllImages = v) } },
                        testTag = "setting_embed_images"
                    )
                    SettingDivider()
                    SettingSwitchRow(
                        title = "Optimize images",
                        description = "Downscale oversized photos (>1600px) & recompress before Base64",
                        checked = settings.optimizeImages,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(optimizeImages = v) } },
                        testTag = "setting_optimize_images"
                    )
                    SettingDivider()
                    SettingSwitchRow(
                        title = "Embed fonts",
                        description = "Inline local WOFF2, WOFF, TTF, and OTF fonts as Base64 data URLs",
                        checked = settings.embedFonts,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(embedFonts = v) } },
                        testTag = "setting_embed_fonts"
                    )
                }
            }

            // Smart Output Group
            item {
                SettingsGroupCard(
                    title = "Output Mode & Cleanup",
                    icon = Icons.Rounded.AutoFixHigh,
                    accent = AzureSecondary
                ) {
                    SettingSwitchRow(
                        title = "Remove unused CSS",
                        description = "Prune top-level class/ID rules not referenced in HTML or JS",
                        checked = settings.removeUnusedCss,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(removeUnusedCss = v) } },
                        testTag = "setting_remove_unused_css"
                    )
                    SettingDivider()
                    SettingSwitchRow(
                        title = "Generate readable HTML",
                        description = "Produce clean, formatted standalone output for review & editing",
                        checked = settings.generateReadableHtml,
                        onCheckedChange = onToggleReadablePreset,
                        testTag = "setting_readable_html"
                    )
                    SettingDivider()
                    SettingSwitchRow(
                        title = "Generate optimized HTML",
                        description = "Enable aggressive minification & image optimization defaults",
                        checked = settings.generateOptimizedHtml,
                        onCheckedChange = onToggleOptimizedPreset,
                        testTag = "setting_optimized_html"
                    )
                }
            }

            item {
                GradientPrimaryButton(
                    text = "Convert with These Settings",
                    icon = Icons.Rounded.Bolt,
                    onClick = onConvert,
                    enabled = hasFiles,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "settings_convert_button"
                )
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun PresetCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(18.dp),
        color = if (selected) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accent else MaterialTheme.colorScheme.outline
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = null,
                    tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (selected) accent else MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SettingsGroupCard(
    title: String,
    icon: ImageVector,
    accent: Color,
    content: @Composable () -> Unit
) {
    GlassCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = accent)
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(Modifier.height(10.dp))
        content()
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = VioletPrimary
            )
        )
    }
}

@Composable
private fun SettingDivider() {
    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
}
