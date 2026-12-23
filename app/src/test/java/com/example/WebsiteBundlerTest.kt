package com.example

import com.example.engine.FileImportEngine
import com.example.engine.SampleWebsiteFactory
import com.example.engine.WebsiteBundler
import com.example.model.AssetType
import com.example.model.ConversionSettings
import com.example.model.IssueSeverity
import com.example.model.ProjectFile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class WebsiteBundlerTest {

    private val bundler = WebsiteBundler()

    @Test
    fun sampleProjectBundlesIntoStandaloneHtml() {
        val sample = SampleWebsiteFactory.createSampleProject()
        assertTrue("Sample should include valid PNG header",
            sample.first { it.name == "pixel-banner.png" }.bytes.let {
                it.size > 8 && it[0] == 0x89.toByte() && it[1] == 0x50.toByte() &&
                    it[2] == 0x4E.toByte() && it[3] == 0x47.toByte()
            }
        )

        val settings = ConversionSettings(
            minifyCss = true,
            removeComments = true,
            embedAllImages = true,
            embedFonts = true,
            removeUnusedCss = true,
            generateReadableHtml = true
        )
        val result = bundler.bundle(sample, settings)
        val html = result.htmlOutput

        // Single consolidated style tag
        assertTrue(html.contains("<style id=\"brother-bundled-styles\">"))
        assertFalse("Local stylesheet link must be removed", html.contains("href=\"css/styles.css\""))
        assertFalse("Local @import must be resolved", html.contains("@import url(\"theme.css\")"))
        assertTrue("Imported theme CSS must be merged", html.contains("--violet:#8b5cf6"))
        assertFalse("Unused CSS class should be pruned", html.contains("unused-legacy-widget"))

        // Local SVG inlined and PNG base64 embedded
        assertTrue("SVG should be inlined", html.contains("<svg"))
        assertTrue("PNG should be embedded as Base64 data URL", html.contains("data:image/png;base64,"))
        assertFalse("Local img src must be replaced", html.contains("src=\"images/pixel-banner.png\""))

        // JS bundled inline with original interactivity preserved
        assertFalse("Local script src must be replaced", html.contains("src=\"js/app.js\""))
        assertTrue("Interactive JS handler must survive", html.contains("addEventListener(\"submit\""))

        assertEquals(2, result.cssMerged)
        assertEquals(1, result.jsMerged)
        assertEquals(1, result.imagesEmbedded)
        assertEquals(1, result.svgsInlined)
        assertEquals(0, result.issues.count { it.severity == IssueSeverity.WARNING })
    }

    @Test
    fun externalResourcesAndMissingFilesEmitWarnings() {
        val html = """
            <!DOCTYPE html>
            <html>
            <head>
              <link rel="stylesheet" href="https://cdn.example.com/theme.css">
              <link rel="stylesheet" href="missing.css">
            </head>
            <body>
              <img src="missing-logo.png" alt="Missing" />
              <script src="https://cdn.example.com/lib.js"></script>
              <script src="app.js"></script>
            </body>
            </html>
        """.trimIndent()
        val js = "const url = 'https://api.example.com/data'; // trailing comment\nconsole.log(url);"
        val files = listOf(
            ProjectFile("1", "index.html", "index.html", html.toByteArray(), "text/html", AssetType.HTML),
            ProjectFile("2", "app.js", "app.js", js.toByteArray(), "application/javascript", AssetType.JS)
        )

        val result = bundler.bundle(files, ConversionSettings(removeComments = true))
        val out = result.htmlOutput

        assertTrue("External CSS must stay", out.contains("https://cdn.example.com/theme.css"))
        assertTrue("External JS must stay", out.contains("https://cdn.example.com/lib.js"))
        assertTrue("URL protocol inside JS must not be stripped as comment", out.contains("https://api.example.com/data"))
        assertFalse("JS line comment should be removed", out.contains("trailing comment"))

        val warnings = result.issues.filter { it.severity == IssueSeverity.WARNING }
        assertTrue("Should warn about missing CSS", warnings.any { it.detail.contains("missing.css") })
        assertTrue("Should warn about missing image", warnings.any { it.detail.contains("missing-logo.png") })
        assertTrue("Should warn about external script", warnings.any { it.detail.contains("cdn.example.com/lib.js") })
    }

    @Test
    fun zipExtractionStripsRootFolderAndBlocksZipSlip() {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            zos.putNextEntry(ZipEntry("my-site/index.html"))
            zos.write("<h1>Hi</h1>".toByteArray())
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("my-site/css/app.css"))
            zos.write("body { color: white; }".toByteArray())
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("__MACOSX/._index.html"))
            zos.write("junk".toByteArray())
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("../evil.sh"))
            zos.write("echo nope".toByteArray())
            zos.closeEntry()
        }

        val outcome = FileImportEngine.extractZipStream(ByteArrayInputStream(baos.toByteArray()))
        val paths = outcome.files.map { it.path }.toSet()

        assertTrue(paths.contains("index.html"))
        assertTrue(paths.contains("css/app.css"))
        assertFalse(paths.any { it.contains("MACOSX") })
        assertFalse(paths.any { it.contains("evil.sh") })
        assertTrue(outcome.warnings.any { it.contains("unsafe ZIP path") })
    }

    @Test
    fun duplicateFilenamesAreRenamedSafely() {
        val used = mutableSetOf<String>()
        assertEquals("logo.png", FileImportEngine.ensureUniquePath("logo.png", used))
        assertEquals("logo_1.png", FileImportEngine.ensureUniquePath("logo.png", used))
        assertEquals("LOGO_2.PNG", FileImportEngine.ensureUniquePath("LOGO.PNG", used))
    }

    @Test
    fun optimizedModeMinifiesHtmlAndPreservesPreBlock() {
        val html = """
            <!DOCTYPE html>
            <html>
            <body>
              <div>   Hello   </div>
              <pre>  keep   spaces  </pre>
            </body>
            </html>
        """.trimIndent()
        val files = listOf(
            ProjectFile("1", "index.html", "index.html", html.toByteArray(), "text/html", AssetType.HTML)
        )
        val result = bundler.bundle(
            files,
            ConversionSettings(generateOptimizedHtml = true, minifyHtml = true, removeComments = true)
        )
        assertTrue(result.htmlOutput.contains("<pre>  keep   spaces  </pre>"))
        assertTrue(result.htmlOutput.contains("<div> Hello </div>"))
    }
}
