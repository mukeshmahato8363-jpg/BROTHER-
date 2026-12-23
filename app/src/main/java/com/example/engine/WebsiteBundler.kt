package com.example.engine

import com.example.model.AssetType
import com.example.model.ConversionIssue
import com.example.model.ConversionResult
import com.example.model.ConversionSettings
import com.example.model.DependencySummary
import com.example.model.IssueSeverity
import com.example.model.ProjectFile
import java.net.URLDecoder
import java.util.Base64
import java.util.Locale

typealias ImageOptimizer = (bytes: ByteArray, mimeType: String) -> ByteArray

/**
 * Pure Kotlin HTML/CSS/JS/Asset bundler that converts a multi-file website project
 * into a single standalone HTML file with inlined CSS, JS, images, SVGs, and fonts.
 */
class WebsiteBundler(
    private val imageOptimizer: ImageOptimizer = { bytes, _ -> bytes }
) {
    private val linkTagRegex = Regex("""<link\b([^>]*?)>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val styleBlockRegex = Regex("""<style\b([^>]*)>([\s\S]*?)</style>""", RegexOption.IGNORE_CASE)
    private val scriptTagRegex = Regex("""<script\b([^>]*)>([\s\S]*?)</script>""", RegexOption.IGNORE_CASE)
    private val imgTagRegex = Regex("""<img\b([^>]*?)/?>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val sourceTagRegex = Regex("""<source\b([^>]*?)/?>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val videoPosterRegex = Regex("""(<video\b[^>]*?\bposter\s*=\s*)(["'])([^"']+)\2""", RegexOption.IGNORE_CASE)
    private val inlineStyleAttrRegex = Regex("""(\bstyle\s*=\s*)(["'])([\s\S]*?)\2""", RegexOption.IGNORE_CASE)
    private val cssImportRegex = Regex("""@import\s+(?:url\(\s*(['"]?)([^'")]+)\1\s*\)|(['"])([^'"]+)\3)\s*([^;]*);""", RegexOption.IGNORE_CASE)
    private val cssUrlRegex = Regex("""url\(\s*(['"]?)([^'")]+)\1\s*\)""", RegexOption.IGNORE_CASE)
    private val attrRegex = Regex("""([a-zA-Z_:][a-zA-Z0-9_.:-]*)\s*=\s*(?:"([^"]*)"|'([^']*)'|([^\s"'=<>`]+))""")
    private val htmlCommentRegex = Regex("""<!--(?!\[if)[\s\S]*?-->""")
    private val svgTagRegex = Regex("""<svg\b([^>]*)>([\s\S]*?)</svg>""", RegexOption.IGNORE_CASE)

    fun analyzeDependencies(files: List<ProjectFile>): DependencySummary {
        val htmlFiles = files.filter { it.type == AssetType.HTML }.map { it.path }.sorted()
        val entry = selectEntryHtml(files) ?: return DependencySummary(htmlFiles = htmlFiles)
        val entryDir = directoryOf(entry.path)
        val html = entry.textContent()

        val cssFound = linkedSetOf<String>()
        val jsFound = linkedSetOf<String>()
        val imageRefs = linkedSetOf<String>()
        val svgRefs = linkedSetOf<String>()
        val fontRefs = linkedSetOf<String>()
        val missing = linkedSetOf<String>()
        val externals = linkedSetOf<String>()

        linkTagRegex.findAll(html).forEach { match ->
            val attrs = parseAttributes(match.groupValues[1])
            val rel = attrs["rel"]?.lowercase(Locale.ROOT).orEmpty()
            val href = attrs["href"] ?: return@forEach
            if (isExternalOrDataUrl(href)) {
                if (href.startsWith("http") || href.startsWith("//")) externals.add(href)
            } else {
                val resolved = findFile(files, entryDir, href)
                if (rel.contains("stylesheet")) {
                    if (resolved != null) cssFound.add(resolved.path) else missing.add(href)
                } else if (rel.contains("icon")) {
                    if (resolved != null) {
                        if (resolved.type == AssetType.SVG) svgRefs.add(resolved.path) else imageRefs.add(resolved.path)
                    } else missing.add(href)
                }
            }
        }

        scriptTagRegex.findAll(html).forEach { match ->
            val attrs = parseAttributes(match.groupValues[1])
            val src = attrs["src"] ?: return@forEach
            if (isExternalOrDataUrl(src)) {
                if (src.startsWith("http") || src.startsWith("//")) externals.add(src)
            } else {
                val resolved = findFile(files, entryDir, src)
                if (resolved != null) jsFound.add(resolved.path) else missing.add(src)
            }
        }

        imgTagRegex.findAll(html).forEach { match ->
            val attrs = parseAttributes(match.groupValues[1])
            val src = attrs["src"] ?: return@forEach
            if (isExternalOrDataUrl(src)) {
                if (src.startsWith("http") || src.startsWith("//")) externals.add(src)
            } else {
                val resolved = findFile(files, entryDir, src)
                if (resolved != null) {
                    if (resolved.type == AssetType.SVG) svgRefs.add(resolved.path) else imageRefs.add(resolved.path)
                } else missing.add(src)
            }
        }

        // Scan CSS files for url() and @import references
        val cssToScan = files.filter { it.type == AssetType.CSS }
        cssToScan.forEach { cssFile ->
            val cssDir = directoryOf(cssFile.path)
            val cssText = cssFile.textContent()
            cssImportRegex.findAll(cssText).forEach { match ->
                val ref = match.groupValues[2].ifEmpty { match.groupValues[4] }
                if (isExternalOrDataUrl(ref)) {
                    if (ref.startsWith("http") || ref.startsWith("//")) externals.add(ref)
                } else {
                    val resolved = findFile(files, cssDir, ref)
                    if (resolved != null) cssFound.add(resolved.path) else missing.add(ref)
                }
            }
            cssUrlRegex.findAll(cssText).forEach { match ->
                val ref = match.groupValues[2].trim()
                if (isExternalOrDataUrl(ref)) {
                    if (ref.startsWith("http") || ref.startsWith("//")) externals.add(ref)
                } else {
                    val resolved = findFile(files, cssDir, ref)
                    if (resolved != null) {
                        when (resolved.type) {
                            AssetType.FONT -> fontRefs.add(resolved.path)
                            AssetType.SVG -> svgRefs.add(resolved.path)
                            AssetType.IMAGE -> imageRefs.add(resolved.path)
                            else -> Unit
                        }
                    } else missing.add(ref)
                }
            }
        }

        return DependencySummary(
            entryHtmlPath = entry.path,
            htmlFiles = htmlFiles,
            cssFiles = cssFound.toList(),
            jsFiles = jsFound.toList(),
            imageRefs = imageRefs.toList(),
            svgRefs = svgRefs.toList(),
            fontRefs = fontRefs.toList(),
            missingRefs = missing.toList(),
            externalUrls = externals.toList()
        )
    }

    fun bundle(
        files: List<ProjectFile>,
        settings: ConversionSettings,
        onProgress: (Float, String) -> Unit = { _, _ -> }
    ): ConversionResult {
        val startMs = System.currentTimeMillis()
        val issues = mutableListOf<ConversionIssue>()

        if (files.isEmpty()) {
            throw IllegalArgumentException("Please upload website files before converting.")
        }

        onProgress(0.1f, "Selecting entry HTML...")
        val entryHtml = selectEntryHtml(files)
            ?: throw IllegalArgumentException("No HTML file found. Upload at least one .html file (e.g., index.html).")

        val originalSize = files.sumOf { it.sizeBytes }
        val entryDir = directoryOf(entryHtml.path)
        val mergedPaths = linkedSetOf(entryHtml.path)
        val embeddedImagesSet = linkedSetOf<String>()
        val inlinedSvgsSet = linkedSetOf<String>()
        val embeddedFontsSet = linkedSetOf<String>()
        val mergedCssSet = linkedSetOf<String>()
        val mergedJsSet = linkedSetOf<String>()
        val externalUrlsSet = linkedSetOf<String>()
        val missingRefsSet = linkedSetOf<String>()

        var html = entryHtml.textContent()
        val dependencies = analyzeDependencies(files)

        // Warn if multiple HTML pages exist
        val otherHtml = files.filter { it.type == AssetType.HTML && it.path != entryHtml.path }
        if (otherHtml.isNotEmpty()) {
            issues.add(
                ConversionIssue(
                    IssueSeverity.INFO,
                    "Entry HTML selected",
                    "Using '${entryHtml.path}' as the primary page. ${otherHtml.size} additional HTML file(s) detected: ${otherHtml.joinToString { it.path }}."
                )
            )
        }

        onProgress(0.28f, "Collecting and resolving stylesheets...")
        val cssParts = mutableListOf<String>()
        val processedCssPaths = mutableSetOf<String>()

        // Replace stylesheet <link> tags and collect local CSS content in order
        html = linkTagRegex.replace(html) { match ->
            val attrsRaw = match.groupValues[1]
            val attrs = parseAttributes(attrsRaw)
            val rel = attrs["rel"]?.lowercase(Locale.ROOT).orEmpty()
            val href = attrs["href"] ?: return@replace match.value

            when {
                rel.contains("stylesheet") -> {
                    if (isExternalOrDataUrl(href)) {
                        if (href.startsWith("http") || href.startsWith("//")) {
                            externalUrlsSet.add(href)
                            issues.add(
                                ConversionIssue(
                                    IssueSeverity.WARNING,
                                    "External stylesheet preserved",
                                    "Kept online stylesheet '$href' so remote styles continue working.",
                                    entryHtml.path
                                )
                            )
                        }
                        match.value
                    } else {
                        val cssFile = findFile(files, entryDir, href)
                        if (cssFile != null) {
                            mergedCssSet.add(cssFile.path)
                            mergedPaths.add(cssFile.path)
                            val media = attrs["media"]?.takeIf { it.isNotBlank() && it != "all" }
                            val resolvedCss = resolveCssFile(
                                cssFile = cssFile,
                                allFiles = files,
                                settings = settings,
                                visitedCss = processedCssPaths,
                                mergedCssSet = mergedCssSet,
                                mergedPaths = mergedPaths,
                                embeddedImages = embeddedImagesSet,
                                embeddedSvgs = inlinedSvgsSet,
                                embeddedFonts = embeddedFontsSet,
                                externalUrls = externalUrlsSet,
                                missingRefs = missingRefsSet,
                                issues = issues
                            )
                            if (resolvedCss.isNotBlank()) {
                                val wrapped = if (media != null) "@media $media {\n$resolvedCss\n}" else resolvedCss
                                cssParts.add("/* ${cssFile.path} */\n$wrapped")
                            }
                            ""
                        } else {
                            missingRefsSet.add(href)
                            issues.add(
                                ConversionIssue(
                                    IssueSeverity.WARNING,
                                    "Missing stylesheet",
                                    "Referenced CSS file '$href' was not uploaded.",
                                    entryHtml.path
                                )
                            )
                            match.value
                        }
                    }
                }
                rel.contains("icon") -> {
                    if (isExternalOrDataUrl(href)) {
                        if (href.startsWith("http") || href.startsWith("//")) externalUrlsSet.add(href)
                        match.value
                    } else {
                        val iconFile = findFile(files, entryDir, href)
                        if (iconFile != null && settings.embedAllImages) {
                            val dataUrl = toDataUrl(iconFile, settings.optimizeImages)
                            mergedPaths.add(iconFile.path)
                            if (iconFile.type == AssetType.SVG) inlinedSvgsSet.add(iconFile.path) else embeddedImagesSet.add(iconFile.path)
                            replaceAttributeValue(match.value, "href", dataUrl)
                        } else {
                            if (iconFile == null) {
                                missingRefsSet.add(href)
                                issues.add(
                                    ConversionIssue(
                                        IssueSeverity.WARNING,
                                        "Missing favicon/icon",
                                        "Icon '$href' was not found in uploaded files.",
                                        entryHtml.path
                                    )
                                )
                            }
                            match.value
                        }
                    }
                }
                rel.contains("preload") || rel.contains("prefetch") -> {
                    // Remove unnecessary local preload links since assets will be embedded
                    if (!isExternalOrDataUrl(href) && findFile(files, entryDir, href) != null) "" else match.value
                }
                else -> match.value
            }
        }

        // Collect existing inline <style> blocks into the single consolidated stylesheet
        html = styleBlockRegex.replace(html) { match ->
            val attrs = parseAttributes(match.groupValues[1])
            val media = attrs["media"]?.takeIf { it.isNotBlank() && it != "all" }
            val body = match.groupValues[2]
            val resolved = rewriteCssUrls(
                css = body,
                baseDir = entryDir,
                allFiles = files,
                settings = settings,
                embeddedImages = embeddedImagesSet,
                embeddedSvgs = inlinedSvgsSet,
                embeddedFonts = embeddedFontsSet,
                externalUrls = externalUrlsSet,
                missingRefs = missingRefsSet,
                issues = issues,
                mergedPaths = mergedPaths,
                sourceFile = entryHtml.path
            )
            if (resolved.isNotBlank()) {
                val wrapped = if (media != null) "@media $media {\n$resolved\n}" else resolved
                cssParts.add("/* inline <style> */\n$wrapped")
            }
            ""
        }

        // Auto-include uploaded CSS files that weren't explicitly linked so nothing is lost
        val unlinkedCss = files.filter { it.type == AssetType.CSS && it.path !in mergedCssSet }
        if (unlinkedCss.isNotEmpty()) {
            unlinkedCss.forEach { cssFile ->
                mergedCssSet.add(cssFile.path)
                mergedPaths.add(cssFile.path)
                val resolved = resolveCssFile(
                    cssFile = cssFile,
                    allFiles = files,
                    settings = settings,
                    visitedCss = processedCssPaths,
                    mergedCssSet = mergedCssSet,
                    mergedPaths = mergedPaths,
                    embeddedImages = embeddedImagesSet,
                    embeddedSvgs = inlinedSvgsSet,
                    embeddedFonts = embeddedFontsSet,
                    externalUrls = externalUrlsSet,
                    missingRefs = missingRefsSet,
                    issues = issues
                )
                cssParts.add("/* ${cssFile.path} (auto-included) */\n$resolved")
            }
            issues.add(
                ConversionIssue(
                    IssueSeverity.INFO,
                    "Unlinked CSS included",
                    "Merged ${unlinkedCss.size} uploaded stylesheet(s) not directly linked in HTML: ${unlinkedCss.joinToString { it.path }}."
                )
            )
        }

        onProgress(0.55f, "Embedding images, SVGs, and inline styles...")
        // Rewrite inline style="background-image: url(...)"
        html = inlineStyleAttrRegex.replace(html) { match ->
            val prefix = match.groupValues[1]
            val quote = match.groupValues[2]
            val styleBody = match.groupValues[3]
            val rewritten = rewriteCssUrls(
                css = styleBody,
                baseDir = entryDir,
                allFiles = files,
                settings = settings,
                embeddedImages = embeddedImagesSet,
                embeddedSvgs = inlinedSvgsSet,
                embeddedFonts = embeddedFontsSet,
                externalUrls = externalUrlsSet,
                missingRefs = missingRefsSet,
                issues = issues,
                mergedPaths = mergedPaths,
                sourceFile = entryHtml.path
            )
            "$prefix$quote$rewritten$quote"
        }

        // Embed <img> assets and inline local SVGs directly
        html = imgTagRegex.replace(html) { match ->
            var tag = match.value
            val attrs = parseAttributes(match.groupValues[1])
            val src = attrs["src"]

            if (src != null) {
                if (isExternalOrDataUrl(src)) {
                    if (src.startsWith("http") || src.startsWith("//")) {
                        externalUrlsSet.add(src)
                        issues.add(
                            ConversionIssue(
                                IssueSeverity.WARNING,
                                "External image preserved",
                                "Remote image '$src' cannot be bundled offline and was left unchanged.",
                                entryHtml.path
                            )
                        )
                    }
                } else {
                    val imgFile = findFile(files, entryDir, src)
                    if (imgFile != null) {
                        mergedPaths.add(imgFile.path)
                        if (imgFile.type == AssetType.SVG) {
                            val inlinedSvg = inlineSvgElement(imgFile.textContent(), attrs)
                            if (inlinedSvg != null) {
                                inlinedSvgsSet.add(imgFile.path)
                                return@replace inlinedSvg
                            } else if (settings.embedAllImages) {
                                inlinedSvgsSet.add(imgFile.path)
                                tag = replaceAttributeValue(tag, "src", toDataUrl(imgFile, false))
                            }
                        } else if (settings.embedAllImages) {
                            embeddedImagesSet.add(imgFile.path)
                            tag = replaceAttributeValue(tag, "src", toDataUrl(imgFile, settings.optimizeImages))
                        }
                    } else {
                        missingRefsSet.add(src)
                        issues.add(
                            ConversionIssue(
                                IssueSeverity.WARNING,
                                "Missing image",
                                "Referenced image '$src' was not found in uploaded files.",
                                entryHtml.path
                            )
                        )
                    }
                }
            }

            val srcset = attrs["srcset"]
            if (srcset != null && settings.embedAllImages) {
                val rewrittenSrcset = rewriteSrcset(
                    srcset = srcset,
                    baseDir = entryDir,
                    files = files,
                    optimizeImages = settings.optimizeImages,
                    mergedPaths = mergedPaths,
                    embeddedImages = embeddedImagesSet,
                    embeddedSvgs = inlinedSvgsSet,
                    missingRefs = missingRefsSet,
                    externalUrls = externalUrlsSet
                )
                tag = replaceAttributeValue(tag, "srcset", rewrittenSrcset)
            }
            tag
        }

        // Rewrite <source srcset="..."> tags
        html = sourceTagRegex.replace(html) { match ->
            var tag = match.value
            val attrs = parseAttributes(match.groupValues[1])
            val srcset = attrs["srcset"]
            if (srcset != null && settings.embedAllImages) {
                val rewritten = rewriteSrcset(
                    srcset = srcset,
                    baseDir = entryDir,
                    files = files,
                    optimizeImages = settings.optimizeImages,
                    mergedPaths = mergedPaths,
                    embeddedImages = embeddedImagesSet,
                    embeddedSvgs = inlinedSvgsSet,
                    missingRefs = missingRefsSet,
                    externalUrls = externalUrlsSet
                )
                tag = replaceAttributeValue(tag, "srcset", rewritten)
            }
            tag
        }

        // Rewrite <video poster="...">
        html = videoPosterRegex.replace(html) { match ->
            val ref = match.groupValues[3]
            if (!isExternalOrDataUrl(ref) && settings.embedAllImages) {
                val posterFile = findFile(files, entryDir, ref)
                if (posterFile != null) {
                    mergedPaths.add(posterFile.path)
                    embeddedImagesSet.add(posterFile.path)
                    "${match.groupValues[1]}${match.groupValues[2]}${toDataUrl(posterFile, settings.optimizeImages)}${match.groupValues[2]}"
                } else match.value
            } else match.value
        }

        onProgress(0.75f, "Bundling JavaScript dependencies...")
        val deferredScripts = mutableListOf<String>()
        val referencedJsPaths = mutableSetOf<String>()

        html = scriptTagRegex.replace(html) { match ->
            val attrsRaw = match.groupValues[1]
            val inlineCode = match.groupValues[2]
            val attrs = parseAttributes(attrsRaw)
            val src = attrs["src"]
            val scriptType = attrs["type"]?.lowercase(Locale.ROOT)
            val isJsType = scriptType == null || scriptType.isBlank() ||
                scriptType.contains("javascript") || scriptType == "module"

            if (src != null) {
                if (isExternalOrDataUrl(src)) {
                    if (src.startsWith("http") || src.startsWith("//")) {
                        externalUrlsSet.add(src)
                        issues.add(
                            ConversionIssue(
                                IssueSeverity.WARNING,
                                "External script preserved",
                                "Online script '$src' was preserved so external functionality stays intact.",
                                entryHtml.path
                            )
                        )
                    }
                    match.value
                } else {
                    val jsFile = findFile(files, entryDir, src)
                    if (jsFile != null) {
                        referencedJsPaths.add(jsFile.path)
                        mergedJsSet.add(jsFile.path)
                        mergedPaths.add(jsFile.path)
                        var jsContent = jsFile.textContent()
                        // Also rewrite obvious static asset string paths inside JS if referenced locally
                        jsContent = rewriteJsAssetStrings(
                            js = jsContent,
                            files = files,
                            baseDir = directoryOf(jsFile.path),
                            settings = settings,
                            mergedPaths = mergedPaths,
                            embeddedImages = embeddedImagesSet,
                            embeddedSvgs = inlinedSvgsSet
                        )
                        if (settings.removeComments || settings.generateOptimizedHtml) {
                            jsContent = stripJsComments(jsContent)
                        }
                        if (settings.minifyJs && !settings.preserveFormatting) {
                            jsContent = minifyJs(jsContent)
                        }
                        val safeJs = escapeInlineScript(jsContent)
                        val typeAttr = if (scriptType == "module") " type=\"module\"" else ""
                        if (attrs.containsKey("defer")) {
                            deferredScripts.add("<script$typeAttr data-source=\"${escapeHtmlAttr(jsFile.path)}\">\n$safeJs\n</script>")
                            ""
                        } else {
                            "<script$typeAttr data-source=\"${escapeHtmlAttr(jsFile.path)}\">\n$safeJs\n</script>"
                        }
                    } else {
                        missingRefsSet.add(src)
                        issues.add(
                            ConversionIssue(
                                IssueSeverity.WARNING,
                                "Missing script",
                                "Referenced JavaScript file '$src' was not found in uploaded files.",
                                entryHtml.path
                            )
                        )
                        match.value
                    }
                }
            } else if (isJsType && inlineCode.isNotBlank()) {
                var jsContent = inlineCode
                if (settings.removeComments || settings.generateOptimizedHtml) {
                    jsContent = stripJsComments(jsContent)
                }
                if (settings.minifyJs && !settings.preserveFormatting) {
                    jsContent = minifyJs(jsContent)
                }
                val typeAttr = if (scriptType == "module") " type=\"module\"" else ""
                "<script$typeAttr>\n${escapeInlineScript(jsContent)}\n</script>"
            } else {
                match.value
            }
        }

        // Auto-include unreferenced uploaded JS files so features are not lost
        val unlinkedJs = files.filter { it.type == AssetType.JS && it.path !in referencedJsPaths }
        if (unlinkedJs.isNotEmpty()) {
            unlinkedJs.forEach { jsFile ->
                mergedJsSet.add(jsFile.path)
                mergedPaths.add(jsFile.path)
                var jsContent = jsFile.textContent()
                if (settings.removeComments || settings.generateOptimizedHtml) {
                    jsContent = stripJsComments(jsContent)
                }
                if (settings.minifyJs && !settings.preserveFormatting) {
                    jsContent = minifyJs(jsContent)
                }
                deferredScripts.add(
                    "<script data-source=\"${escapeHtmlAttr(jsFile.path)}\">\n${escapeInlineScript(jsContent)}\n</script>"
                )
            }
            issues.add(
                ConversionIssue(
                    IssueSeverity.INFO,
                    "Unlinked JS included",
                    "Appended ${unlinkedJs.size} uploaded script(s) not referenced via <script src>: ${unlinkedJs.joinToString { it.path }}."
                )
            )
        }

        onProgress(0.88f, "Optimizing and assembling single HTML...")
        var combinedCss = cssParts.joinToString("\n\n")
        if (settings.removeUnusedCss && combinedCss.isNotBlank()) {
            // Strip comments first so comment headers above selectors don't bypass unused-rule pruning.
            val commentFreeCss = stripCssComments(combinedCss)
            combinedCss = pruneUnusedCss(commentFreeCss, html + "\n" + deferredScripts.joinToString("\n"))
        }
        if (settings.removeComments || settings.generateOptimizedHtml) {
            combinedCss = stripCssComments(combinedCss)
        }
        if ((settings.minifyCss || settings.generateOptimizedHtml) && !settings.preserveFormatting) {
            combinedCss = minifyCss(combinedCss)
        }

        // Ensure responsive meta viewport & charset exist
        html = ensureDocumentHeadTags(html, combinedCss)

        // Inject deferred scripts before </body>
        if (deferredScripts.isNotEmpty()) {
            val joinedScripts = deferredScripts.joinToString("\n")
            val bodyCloseIdx = html.lowercase(Locale.ROOT).lastIndexOf("</body>")
            html = if (bodyCloseIdx >= 0) {
                html.substring(0, bodyCloseIdx) + "\n$joinedScripts\n" + html.substring(bodyCloseIdx)
            } else {
                html + "\n$joinedScripts\n"
            }
        }

        if (settings.removeComments || settings.generateOptimizedHtml) {
            html = htmlCommentRegex.replace(html, "")
        }

        if ((settings.minifyHtml || settings.generateOptimizedHtml) && !settings.preserveFormatting) {
            html = minifyHtml(html)
        } else if (settings.generateReadableHtml) {
            val banner = if (!settings.removeComments) {
                "<!-- Bundled into a standalone single HTML file by Brother HTML -->\n"
            } else ""
            html = banner + cleanBlankLines(html).trim() + "\n"
        }

        onProgress(1.0f, "Bundle complete!")

        val finalBytes = html.toByteArray(Charsets.UTF_8).size.toLong()
        val durationMs = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
        val baseName = entryHtml.name.substringBeforeLast('.').ifBlank { "website" }
        val outputFileName = "${baseName}_bundled.html"

        val warningCount = issues.count { it.severity == IssueSeverity.WARNING }
        val statusMsg = if (warningCount == 0) {
            "Converted cleanly with zero warnings"
        } else {
            "Converted with $warningCount warning${if (warningCount == 1) "" else "s"} — check details below"
        }

        return ConversionResult(
            htmlOutput = html,
            outputFileName = outputFileName,
            originalSizeBytes = originalSize,
            finalSizeBytes = finalBytes,
            filesMerged = mergedPaths.size,
            imagesEmbedded = embeddedImagesSet.size,
            svgsInlined = inlinedSvgsSet.size,
            fontsEmbedded = embeddedFontsSet.size,
            cssMerged = mergedCssSet.size,
            jsMerged = mergedJsSet.size,
            issues = issues,
            durationMs = durationMs,
            statusMessage = statusMsg,
            dependencies = dependencies.copy(
                missingRefs = missingRefsSet.toList(),
                externalUrls = externalUrlsSet.toList()
            )
        )
    }

    private fun resolveCssFile(
        cssFile: ProjectFile,
        allFiles: List<ProjectFile>,
        settings: ConversionSettings,
        visitedCss: MutableSet<String>,
        mergedCssSet: MutableSet<String>,
        mergedPaths: MutableSet<String>,
        embeddedImages: MutableSet<String>,
        embeddedSvgs: MutableSet<String>,
        embeddedFonts: MutableSet<String>,
        externalUrls: MutableSet<String>,
        missingRefs: MutableSet<String>,
        issues: MutableList<ConversionIssue>
    ): String {
        if (!visitedCss.add(cssFile.path)) return ""
        val cssDir = directoryOf(cssFile.path)
        var css = cssFile.textContent()

        // Recursively resolve @import rules
        css = cssImportRegex.replace(css) { match ->
            val ref = match.groupValues[2].ifEmpty { match.groupValues[4] }.trim()
            val media = match.groupValues[5].trim()
            if (isExternalOrDataUrl(ref)) {
                if (ref.startsWith("http") || ref.startsWith("//")) {
                    externalUrls.add(ref)
                    issues.add(
                        ConversionIssue(
                            IssueSeverity.WARNING,
                            "External @import preserved",
                            "Kept remote CSS @import '$ref' untouched.",
                            cssFile.path
                        )
                    )
                }
                match.value
            } else {
                val importedFile = findFile(allFiles, cssDir, ref)
                if (importedFile != null) {
                    mergedCssSet.add(importedFile.path)
                    mergedPaths.add(importedFile.path)
                    val content = resolveCssFile(
                        cssFile = importedFile,
                        allFiles = allFiles,
                        settings = settings,
                        visitedCss = visitedCss,
                        mergedCssSet = mergedCssSet,
                        mergedPaths = mergedPaths,
                        embeddedImages = embeddedImages,
                        embeddedSvgs = embeddedSvgs,
                        embeddedFonts = embeddedFonts,
                        externalUrls = externalUrls,
                        missingRefs = missingRefs,
                        issues = issues
                    )
                    if (media.isNotEmpty()) "@media $media {\n$content\n}" else content
                } else {
                    missingRefs.add(ref)
                    issues.add(
                        ConversionIssue(
                            IssueSeverity.WARNING,
                            "Missing @import CSS",
                            "Imported stylesheet '$ref' referenced in '${cssFile.path}' was not uploaded.",
                            cssFile.path
                        )
                    )
                    ""
                }
            }
        }

        // Rewrite url(...) references for images, SVGs, and fonts
        return rewriteCssUrls(
            css = css,
            baseDir = cssDir,
            allFiles = allFiles,
            settings = settings,
            embeddedImages = embeddedImages,
            embeddedSvgs = embeddedSvgs,
            embeddedFonts = embeddedFonts,
            externalUrls = externalUrls,
            missingRefs = missingRefs,
            issues = issues,
            mergedPaths = mergedPaths,
            sourceFile = cssFile.path
        )
    }

    private fun rewriteCssUrls(
        css: String,
        baseDir: String,
        allFiles: List<ProjectFile>,
        settings: ConversionSettings,
        embeddedImages: MutableSet<String>,
        embeddedSvgs: MutableSet<String>,
        embeddedFonts: MutableSet<String>,
        externalUrls: MutableSet<String>,
        missingRefs: MutableSet<String>,
        issues: MutableList<ConversionIssue>,
        mergedPaths: MutableSet<String>,
        sourceFile: String
    ): String {
        return cssUrlRegex.replace(css) { match ->
            val rawRef = match.groupValues[2].trim()
            if (rawRef.isEmpty() || rawRef.startsWith("#") || isExternalOrDataUrl(rawRef)) {
                if (rawRef.startsWith("http") || rawRef.startsWith("//")) {
                    externalUrls.add(rawRef)
                }
                return@replace match.value
            }
            val asset = findFile(allFiles, baseDir, rawRef)
            if (asset == null) {
                missingRefs.add(rawRef)
                issues.add(
                    ConversionIssue(
                        IssueSeverity.WARNING,
                        "Missing CSS asset",
                        "Asset '$rawRef' referenced in '$sourceFile' was not uploaded.",
                        sourceFile
                    )
                )
                return@replace match.value
            }

            when (asset.type) {
                AssetType.FONT -> {
                    if (settings.embedFonts) {
                        mergedPaths.add(asset.path)
                        embeddedFonts.add(asset.path)
                        "url('${toDataUrl(asset, false)}')"
                    } else match.value
                }
                AssetType.SVG -> {
                    if (settings.embedAllImages) {
                        mergedPaths.add(asset.path)
                        embeddedSvgs.add(asset.path)
                        "url('${toDataUrl(asset, false)}')"
                    } else match.value
                }
                AssetType.IMAGE -> {
                    if (settings.embedAllImages) {
                        mergedPaths.add(asset.path)
                        embeddedImages.add(asset.path)
                        "url('${toDataUrl(asset, settings.optimizeImages)}')"
                    } else match.value
                }
                else -> match.value
            }
        }
    }

    private fun rewriteSrcset(
        srcset: String,
        baseDir: String,
        files: List<ProjectFile>,
        optimizeImages: Boolean,
        mergedPaths: MutableSet<String>,
        embeddedImages: MutableSet<String>,
        embeddedSvgs: MutableSet<String>,
        missingRefs: MutableSet<String>,
        externalUrls: MutableSet<String>
    ): String {
        return srcset.split(',').joinToString(", ") { entry ->
            val trimmed = entry.trim()
            if (trimmed.isEmpty()) return@joinToString trimmed
            val parts = trimmed.split(Regex("\\s+"), limit = 2)
            val url = parts[0]
            val descriptor = if (parts.size > 1) " ${parts[1]}" else ""
            if (isExternalOrDataUrl(url)) {
                if (url.startsWith("http") || url.startsWith("//")) externalUrls.add(url)
                trimmed
            } else {
                val asset = findFile(files, baseDir, url)
                if (asset != null) {
                    mergedPaths.add(asset.path)
                    if (asset.type == AssetType.SVG) embeddedSvgs.add(asset.path) else embeddedImages.add(asset.path)
                    "${toDataUrl(asset, optimizeImages)}$descriptor"
                } else {
                    missingRefs.add(url)
                    trimmed
                }
            }
        }
    }

    private fun rewriteJsAssetStrings(
        js: String,
        files: List<ProjectFile>,
        baseDir: String,
        settings: ConversionSettings,
        mergedPaths: MutableSet<String>,
        embeddedImages: MutableSet<String>,
        embeddedSvgs: MutableSet<String>
    ): String {
        if (!settings.embedAllImages) return js
        val assetStringRegex = Regex("""(["'])([^"'\n]+\.(?:png|jpe?g|webp|gif|svg|ico))\1""", RegexOption.IGNORE_CASE)
        return assetStringRegex.replace(js) { match ->
            val quote = match.groupValues[1]
            val ref = match.groupValues[2]
            if (isExternalOrDataUrl(ref)) return@replace match.value
            val asset = findFile(files, baseDir, ref) ?: return@replace match.value
            mergedPaths.add(asset.path)
            if (asset.type == AssetType.SVG) embeddedSvgs.add(asset.path) else embeddedImages.add(asset.path)
            "$quote${toDataUrl(asset, settings.optimizeImages)}$quote"
        }
    }

    private fun inlineSvgElement(svgContent: String, imgAttrs: Map<String, String>): String? {
        val match = svgTagRegex.find(svgContent) ?: return null
        val svgAttrsRaw = match.groupValues[1]
        val svgInner = match.groupValues[2]
        val mergedAttrs = linkedMapOf<String, String>()
        mergedAttrs.putAll(parseAttributes(svgAttrsRaw))
        imgAttrs["class"]?.let { mergedAttrs["class"] = it }
        imgAttrs["id"]?.let { mergedAttrs["id"] = it }
        imgAttrs["style"]?.let { mergedAttrs["style"] = it }
        imgAttrs["width"]?.let { mergedAttrs["width"] = it }
        imgAttrs["height"]?.let { mergedAttrs["height"] = it }
        imgAttrs["alt"]?.takeIf { it.isNotBlank() }?.let {
            mergedAttrs["role"] = "img"
            mergedAttrs["aria-label"] = it
        }
        val attrsStr = mergedAttrs.entries.joinToString(" ") { (k, v) -> "$k=\"${escapeHtmlAttr(v)}\"" }
        return "<svg $attrsStr>$svgInner</svg>"
    }

    private fun ensureDocumentHeadTags(html: String, combinedCss: String): String {
        var result = html
        val lower = result.lowercase(Locale.ROOT)
        val styleBlock = if (combinedCss.isNotBlank()) {
            "<style id=\"brother-bundled-styles\">\n$combinedCss\n</style>"
        } else ""

        if (lower.contains("</head>")) {
            val extraMeta = buildString {
                if (!lower.contains("charset=")) {
                    append("<meta charset=\"UTF-8\">\n")
                }
                if (!lower.contains("name=\"viewport\"") && !lower.contains("name='viewport'")) {
                    append("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">\n")
                }
            }
            val headClose = result.lowercase(Locale.ROOT).indexOf("</head>")
            result = result.substring(0, headClose) + extraMeta + styleBlock + "\n" + result.substring(headClose)
        } else if (lower.contains("<html")) {
            val headSection = "<head>\n<meta charset=\"UTF-8\">\n<meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">\n$styleBlock\n</head>\n"
            val htmlTagEnd = result.indexOf('>', startIndex = lower.indexOf("<html"))
            result = if (htmlTagEnd >= 0) {
                result.substring(0, htmlTagEnd + 1) + "\n" + headSection + result.substring(htmlTagEnd + 1)
            } else {
                headSection + result
            }
        } else {
            result = """<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1.0">
$styleBlock
</head>
<body>
$result
</body>
</html>"""
        }
        return result
    }

    private fun selectEntryHtml(files: List<ProjectFile>): ProjectFile? {
        val htmlFiles = files.filter { it.type == AssetType.HTML }
        if (htmlFiles.isEmpty()) return null
        return htmlFiles.firstOrNull { it.path.equals("index.html", ignoreCase = true) }
            ?: htmlFiles.firstOrNull { it.name.equals("index.html", ignoreCase = true) }
            ?: htmlFiles.minByOrNull { it.path.count { ch -> ch == '/' } * 100 + it.path.length }
    }

    private fun findFile(files: List<ProjectFile>, baseDir: String, rawRef: String): ProjectFile? {
        val cleaned = rawRef
            .substringBefore('#')
            .substringBefore('?')
            .trim()
        if (cleaned.isEmpty()) return null
        val decoded = try {
            URLDecoder.decode(cleaned, "UTF-8")
        } catch (_: Exception) {
            cleaned
        }
        val normalizedRef = normalizePath(
            if (decoded.startsWith("/")) decoded.trimStart('/')
            else if (baseDir.isEmpty()) decoded
            else "$baseDir/$decoded"
        )

        // 1. Exact relative resolved path match
        files.firstOrNull { normalizePath(it.path).equals(normalizedRef, ignoreCase = true) }?.let { return it }

        // 2. Direct path match ignoring leading slashes
        val stripped = normalizePath(decoded.trimStart('/'))
        files.firstOrNull { normalizePath(it.path).equals(stripped, ignoreCase = true) }?.let { return it }

        // 3. Fallback filename match when uniquely present
        val targetName = stripped.substringAfterLast('/')
        val nameMatches = files.filter { it.name.equals(targetName, ignoreCase = true) }
        if (nameMatches.size == 1) return nameMatches.first()

        return null
    }

    private fun normalizePath(path: String): String {
        val parts = path.replace('\\', '/').split('/')
        val stack = ArrayDeque<String>()
        for (segment in parts) {
            when (segment) {
                "", "." -> Unit
                ".." -> if (stack.isNotEmpty()) stack.removeLast()
                else -> stack.addLast(segment)
            }
        }
        return stack.joinToString("/")
    }

    private fun directoryOf(path: String): String {
        val normalized = path.replace('\\', '/')
        return if (normalized.contains('/')) normalized.substringBeforeLast('/') else ""
    }

    private fun toDataUrl(file: ProjectFile, optimize: Boolean): String {
        val payload = if (optimize && file.type == AssetType.IMAGE) {
            imageOptimizer(file.bytes, file.mimeType)
        } else {
            file.bytes
        }
        val encoded = Base64.getEncoder().encodeToString(payload)
        return "data:${file.mimeType};base64,$encoded"
    }

    private fun isExternalOrDataUrl(url: String): Boolean {
        val lower = url.trim().lowercase(Locale.ROOT)
        return lower.startsWith("http://") ||
            lower.startsWith("https://") ||
            lower.startsWith("//") ||
            lower.startsWith("data:") ||
            lower.startsWith("blob:") ||
            lower.startsWith("mailto:") ||
            lower.startsWith("tel:") ||
            lower.startsWith("javascript:") ||
            lower.startsWith("#")
    }

    private fun parseAttributes(raw: String): Map<String, String> {
        val map = linkedMapOf<String, String>()
        attrRegex.findAll(raw).forEach { m ->
            val key = m.groupValues[1].lowercase(Locale.ROOT)
            val value = m.groupValues[2].ifEmpty { m.groupValues[3].ifEmpty { m.groupValues[4] } }
            map[key] = value
        }
        // Boolean attributes like defer/async
        if (Regex("""\bdefer\b""", RegexOption.IGNORE_CASE).containsMatchIn(raw) && !map.containsKey("defer")) {
            map["defer"] = ""
        }
        if (Regex("""\basync\b""", RegexOption.IGNORE_CASE).containsMatchIn(raw) && !map.containsKey("async")) {
            map["async"] = ""
        }
        return map
    }

    private fun replaceAttributeValue(tag: String, attrName: String, newValue: String): String {
        val regex = Regex("""(\b$attrName\s*=\s*)(["'])[\s\S]*?\2""", RegexOption.IGNORE_CASE)
        return if (regex.containsMatchIn(tag)) {
            regex.replace(tag) { "${it.groupValues[1]}\"$newValue\"" }
        } else {
            val insertAt = tag.lastIndexOf('>').let { if (it > 0 && tag[it - 1] == '/') it - 1 else it }
            if (insertAt > 0) tag.substring(0, insertAt) + " $attrName=\"$newValue\"" + tag.substring(insertAt) else tag
        }
    }

    private fun escapeInlineScript(js: String): String {
        return js.replace(Regex("""</script""", RegexOption.IGNORE_CASE), "<\\/script")
    }

    private fun escapeHtmlAttr(value: String): String {
        return value.replace("&", "&amp;")
            .replace("\"", "&quot;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
    }

    internal fun stripCssComments(css: String): String {
        val out = StringBuilder(css.length)
        var i = 0
        var inQuote: Char? = null
        while (i < css.length) {
            val c = css[i]
            if (inQuote != null) {
                out.append(c)
                if (c == '\\' && i + 1 < css.length) {
                    out.append(css[i + 1])
                    i += 2
                    continue
                }
                if (c == inQuote) inQuote = null
                i++
            } else if (c == '"' || c == '\'') {
                inQuote = c
                out.append(c)
                i++
            } else if (c == '/' && i + 1 < css.length && css[i + 1] == '*') {
                i += 2
                while (i + 1 < css.length && !(css[i] == '*' && css[i + 1] == '/')) i++
                i += 2
            } else {
                out.append(c)
                i++
            }
        }
        return out.toString()
    }

    internal fun minifyCss(css: String): String {
        val out = StringBuilder(css.length)
        var i = 0
        var inQuote: Char? = null
        while (i < css.length) {
            val c = css[i]
            if (inQuote != null) {
                out.append(c)
                if (c == '\\' && i + 1 < css.length) {
                    out.append(css[i + 1])
                    i += 2
                    continue
                }
                if (c == inQuote) inQuote = null
                i++
            } else if (c == '"' || c == '\'') {
                inQuote = c
                out.append(c)
                i++
            } else if (c.isWhitespace()) {
                while (i < css.length && css[i].isWhitespace()) i++
                val prev = if (out.isNotEmpty()) out[out.length - 1] else '\u0000'
                val next = if (i < css.length) css[i] else '\u0000'
                if (prev !in charArrayOf('\u0000', '{', '}', ';', ':', ',', '>') &&
                    next !in charArrayOf('\u0000', '{', '}', ';', ':', ',', '>')
                ) {
                    out.append(' ')
                }
            } else if (c == ';' && i + 1 < css.length && css[i + 1] == '}') {
                i++
            } else {
                out.append(c)
                i++
            }
        }
        return out.toString().replace(";}", "}").trim()
    }

    internal fun stripJsComments(js: String): String {
        val out = StringBuilder(js.length)
        var i = 0
        var inQuote: Char? = null
        while (i < js.length) {
            val c = js[i]
            if (inQuote != null) {
                out.append(c)
                if (c == '\\' && i + 1 < js.length) {
                    out.append(js[i + 1])
                    i += 2
                    continue
                }
                if (c == inQuote) inQuote = null
                i++
            } else if (c == '"' || c == '\'' || c == '`') {
                inQuote = c
                out.append(c)
                i++
            } else if (c == '/' && i + 1 < js.length && js[i + 1] == '*') {
                i += 2
                while (i + 1 < js.length && !(js[i] == '*' && js[i + 1] == '/')) i++
                i += 2
            } else if (c == '/' && i + 1 < js.length && js[i + 1] == '/') {
                val prev = if (out.isNotEmpty()) out[out.length - 1] else '\n'
                if (prev == ':') {
                    // Keep URL protocol like https://
                    out.append("//")
                    i += 2
                } else {
                    while (i < js.length && js[i] != '\n') i++
                }
            } else {
                out.append(c)
                i++
            }
        }
        return out.toString()
    }

    internal fun minifyJs(js: String): String {
        // Safe line-trimming minifier that preserves template literals, strings, and ASI newlines
        val out = StringBuilder(js.length)
        var inBacktick = false
        val lines = js.lines()
        for (line in lines) {
            if (inBacktick) {
                out.append('\n').append(line)
            } else {
                val trimmed = line.trim()
                if (trimmed.isNotEmpty()) {
                    if (out.isNotEmpty()) out.append('\n')
                    out.append(trimmed)
                }
            }
            var escaped = false
            for (ch in line) {
                if (escaped) {
                    escaped = false
                    continue
                }
                if (ch == '\\') escaped = true
                else if (ch == '`') inBacktick = !inBacktick
            }
        }
        return out.toString()
    }

    internal fun minifyHtml(html: String): String {
        // Preserve <pre>, <code>, <textarea>, <script>, and <style> blocks verbatim
        val preserved = mutableListOf<String>()
        val preserveRegex = Regex("""<(pre|code|textarea|script|style)\b[^>]*>[\s\S]*?</\1>""", RegexOption.IGNORE_CASE)
        var temp = preserveRegex.replace(html) { m ->
            val token = "__BROTHER_PRESERVE_${preserved.size}__"
            preserved.add(m.value)
            token
        }
        temp = temp.replace(Regex(""">\s+<"""), "><")
            .replace(Regex("""\s{2,}"""), " ")
            .trim()
        preserved.forEachIndexed { idx, original ->
            temp = temp.replace("__BROTHER_PRESERVE_${idx}__", original)
        }
        return temp
    }

    private fun pruneUnusedCss(css: String, markupAndScript: String): String {
        // Conservative unused selector pruner: checks class & id tokens only at top-level rules
        val classTokens = Regex("""\.[a-zA-Z_-][a-zA-Z0-9_-]*""").findAll(css).map { it.value.drop(1) }.toSet()
        val idTokens = Regex("""#[a-zA-Z_-][a-zA-Z0-9_-]*""").findAll(css).map { it.value.drop(1) }.toSet()
        val usedWords = Regex("""[a-zA-Z0-9_-]+""").findAll(markupAndScript).map { it.value }.toSet()

        val result = StringBuilder()
        var i = 0
        while (i < css.length) {
            val openBrace = css.indexOf('{', i)
            if (openBrace == -1) {
                result.append(css.substring(i))
                break
            }
            val selector = css.substring(i, openBrace).trim()
            var depth = 1
            var j = openBrace + 1
            while (j < css.length && depth > 0) {
                if (css[j] == '{') depth++
                else if (css[j] == '}') depth--
                j++
            }
            val block = css.substring(openBrace, j)
            val shouldKeep = if (selector.startsWith("@") || selector.startsWith("/*") ||
                selector == "*" || selector.contains(":root") || selector.contains("[")
            ) {
                true
            } else {
                val selectorClasses = Regex("""\.([a-zA-Z_-][a-zA-Z0-9_-]*)""").findAll(selector).map { it.groupValues[1] }.toList()
                val selectorIds = Regex("""#([a-zA-Z_-][a-zA-Z0-9_-]*)""").findAll(selector).map { it.groupValues[1] }.toList()
                val isOnlyClassOrId = selectorClasses.isNotEmpty() || selectorIds.isNotEmpty()
                if (!isOnlyClassOrId) true
                else {
                    val hasUsedClass = selectorClasses.any { it in usedWords && it in classTokens }
                    val hasUsedId = selectorIds.any { it in usedWords && it in idTokens }
                    hasUsedClass || hasUsedId
                }
            }
            if (shouldKeep) {
                result.append(css.substring(i, j))
            }
            i = j
        }
        return result.toString()
    }

    private fun cleanBlankLines(input: String): String {
        return input.replace(Regex("""\n{3,}"""), "\n\n")
    }
}
