package com.example.engine

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import com.example.model.AssetType
import com.example.model.ProjectFile
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.Locale
import java.util.UUID
import java.util.zip.ZipInputStream

data class ImportOutcome(
    val files: List<ProjectFile>,
    val warnings: List<String> = emptyList(),
    val errors: List<String> = emptyList()
)

object FileImportEngine {
    const val MAX_SINGLE_FILE_BYTES = 15L * 1024L * 1024L // 15 MB per file
    const val MAX_TOTAL_PROJECT_BYTES = 35L * 1024L * 1024L // 35 MB total uncompressed
    const val MAX_ZIP_ENTRIES = 400

    fun classifyAssetType(fileName: String): AssetType {
        val ext = fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
        return when (ext) {
            "html", "htm" -> AssetType.HTML
            "css" -> AssetType.CSS
            "js", "mjs", "cjs" -> AssetType.JS
            "svg" -> AssetType.SVG
            "png", "jpg", "jpeg", "webp", "gif", "ico", "bmp", "avif" -> AssetType.IMAGE
            "woff", "woff2", "ttf", "otf", "eot" -> AssetType.FONT
            else -> AssetType.OTHER
        }
    }

    fun inferMimeType(fileName: String, fallback: String? = null): String {
        val ext = fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
        return when (ext) {
            "html", "htm" -> "text/html"
            "css" -> "text/css"
            "js", "mjs", "cjs" -> "application/javascript"
            "svg" -> "image/svg+xml"
            "png" -> "image/png"
            "jpg", "jpeg" -> "image/jpeg"
            "webp" -> "image/webp"
            "gif" -> "image/gif"
            "ico" -> "image/x-icon"
            "bmp" -> "image/bmp"
            "avif" -> "image/avif"
            "woff2" -> "font/woff2"
            "woff" -> "font/woff"
            "ttf" -> "font/ttf"
            "otf" -> "font/otf"
            "eot" -> "application/vnd.ms-fontobject"
            "json" -> "application/json"
            "xml" -> "application/xml"
            else -> fallback ?: "application/octet-stream"
        }
    }

    fun importUris(
        contentResolver: ContentResolver,
        uris: List<Uri>,
        existingFiles: List<ProjectFile>,
        defaultFolder: String? = null
    ): ImportOutcome {
        val imported = mutableListOf<ProjectFile>()
        val warnings = mutableListOf<String>()
        val errors = mutableListOf<String>()
        val usedPaths = existingFiles.mapTo(mutableSetOf()) { it.path.lowercase(Locale.ROOT) }
        var runningTotal = existingFiles.sumOf { it.sizeBytes }

        for (uri in uris) {
            try {
                val displayName = queryDisplayName(contentResolver, uri) ?: "file_${imported.size + 1}"
                val mime = contentResolver.getType(uri)
                val isZip = displayName.endsWith(".zip", ignoreCase = true) ||
                    mime == "application/zip" ||
                    mime == "application/x-zip-compressed"

                if (isZip) {
                    val zipOutcome = importZipUri(contentResolver, uri, usedPaths, runningTotal)
                    imported.addAll(zipOutcome.files)
                    runningTotal += zipOutcome.files.sumOf { it.sizeBytes }
                    warnings.addAll(zipOutcome.warnings)
                    errors.addAll(zipOutcome.errors)
                } else {
                    val bytes = contentResolver.openInputStream(uri)?.use { stream ->
                        readBytesBounded(stream, MAX_SINGLE_FILE_BYTES)
                    }
                    if (bytes == null) {
                        errors.add("Could not open '$displayName'.")
                        continue
                    }
                    if (bytes.size.toLong() > MAX_SINGLE_FILE_BYTES) {
                        errors.add("'$displayName' exceeds the 15 MB per-file limit.")
                        continue
                    }
                    if (runningTotal + bytes.size > MAX_TOTAL_PROJECT_BYTES) {
                        errors.add("Total project size exceeds the 35 MB limit. Skipping '$displayName'.")
                        continue
                    }
                    val rawPath = if (!defaultFolder.isNullOrBlank()) {
                        "$defaultFolder/$displayName"
                    } else {
                        displayName
                    }
                    val safePath = ensureUniquePath(rawPath, usedPaths)
                    if (safePath != rawPath) {
                        warnings.add("Duplicate filename '$displayName' saved safely as '$safePath'.")
                    }
                    val type = classifyAssetType(safePath)
                    imported.add(
                        ProjectFile(
                            id = UUID.randomUUID().toString(),
                            name = safePath.substringAfterLast('/'),
                            path = safePath,
                            bytes = bytes,
                            mimeType = inferMimeType(safePath, mime),
                            type = type
                        )
                    )
                    runningTotal += bytes.size
                }
            } catch (e: FileTooLargeException) {
                errors.add(e.message ?: "File is too large to import safely.")
            } catch (e: Exception) {
                errors.add("Failed to import file: ${e.localizedMessage ?: "Unknown error"}")
            }
        }
        return ImportOutcome(imported, warnings, errors)
    }

    private fun importZipUri(
        contentResolver: ContentResolver,
        uri: Uri,
        usedPaths: MutableSet<String>,
        initialTotalBytes: Long
    ): ImportOutcome {
        val rawEntries = mutableListOf<Pair<String, ByteArray>>()
        val warnings = mutableListOf<String>()
        val errors = mutableListOf<String>()
        var runningTotal = initialTotalBytes
        var entryCount = 0

        contentResolver.openInputStream(uri)?.use { stream ->
            ZipInputStream(stream).use { zis ->
                while (true) {
                    val entry = zis.nextEntry ?: break
                    entryCount++
                    if (entryCount > MAX_ZIP_ENTRIES) {
                        warnings.add("ZIP contains more than $MAX_ZIP_ENTRIES files; remaining entries were skipped.")
                        break
                    }
                    val name = entry.name.replace('\\', '/').trimStart('/')
                    if (entry.isDirectory || shouldIgnoreZipEntry(name)) {
                        zis.closeEntry()
                        continue
                    }
                    if (!isSafeZipPath(name)) {
                        warnings.add("Skipped unsafe ZIP path: '$name'.")
                        zis.closeEntry()
                        continue
                    }
                    val remainingBudget = MAX_TOTAL_PROJECT_BYTES - runningTotal
                    if (remainingBudget <= 0) {
                        errors.add("ZIP extraction stopped: 35 MB project limit reached.")
                        zis.closeEntry()
                        break
                    }
                    val bytes = try {
                        readBytesBounded(zis, minOf(MAX_SINGLE_FILE_BYTES, remainingBudget))
                    } catch (e: FileTooLargeException) {
                        warnings.add("Skipped oversized entry '$name': exceeds size limit.")
                        zis.closeEntry()
                        continue
                    }
                    runningTotal += bytes.size
                    rawEntries.add(name to bytes)
                    zis.closeEntry()
                }
            }
        } ?: run {
            errors.add("Could not open the selected ZIP archive.")
            return ImportOutcome(emptyList(), warnings, errors)
        }

        if (rawEntries.isEmpty()) {
            warnings.add("The ZIP archive contained no supported website files.")
            return ImportOutcome(emptyList(), warnings, errors)
        }

        // Strip single common root wrapper directory (e.g. my-website/index.html -> index.html)
        val normalized = stripCommonRootDirectory(rawEntries)
        val imported = normalized.map { (path, bytes) ->
            val uniquePath = ensureUniquePath(path, usedPaths)
            if (uniquePath != path) {
                warnings.add("Duplicate ZIP path '$path' renamed safely to '$uniquePath'.")
            }
            ProjectFile(
                id = UUID.randomUUID().toString(),
                name = uniquePath.substringAfterLast('/'),
                path = uniquePath,
                bytes = bytes,
                mimeType = inferMimeType(uniquePath),
                type = classifyAssetType(uniquePath)
            )
        }
        return ImportOutcome(imported, warnings, errors)
    }

    internal fun extractZipStream(inputStream: InputStream): ImportOutcome {
        val rawEntries = mutableListOf<Pair<String, ByteArray>>()
        val warnings = mutableListOf<String>()
        val errors = mutableListOf<String>()
        var runningTotal = 0L
        var entryCount = 0
        val usedPaths = mutableSetOf<String>()

        ZipInputStream(inputStream).use { zis ->
            while (true) {
                val entry = zis.nextEntry ?: break
                entryCount++
                if (entryCount > MAX_ZIP_ENTRIES) {
                    warnings.add("ZIP contains more than $MAX_ZIP_ENTRIES files; remaining entries were skipped.")
                    break
                }
                val name = entry.name.replace('\\', '/').trimStart('/')
                if (entry.isDirectory || shouldIgnoreZipEntry(name)) {
                    zis.closeEntry()
                    continue
                }
                if (!isSafeZipPath(name)) {
                    warnings.add("Skipped unsafe ZIP path: '$name'.")
                    zis.closeEntry()
                    continue
                }
                val bytes = readBytesBounded(zis, MAX_SINGLE_FILE_BYTES)
                runningTotal += bytes.size
                if (runningTotal > MAX_TOTAL_PROJECT_BYTES) {
                    errors.add("ZIP extraction stopped: 35 MB project limit reached.")
                    zis.closeEntry()
                    break
                }
                rawEntries.add(name to bytes)
                zis.closeEntry()
            }
        }
        val normalized = stripCommonRootDirectory(rawEntries)
        val files = normalized.map { (path, bytes) ->
            val safe = ensureUniquePath(path, usedPaths)
            ProjectFile(
                id = UUID.randomUUID().toString(),
                name = safe.substringAfterLast('/'),
                path = safe,
                bytes = bytes,
                mimeType = inferMimeType(safe),
                type = classifyAssetType(safe)
            )
        }
        return ImportOutcome(files, warnings, errors)
    }

    private fun shouldIgnoreZipEntry(path: String): Boolean {
        return path.isBlank() ||
            path.startsWith("__MACOSX/") ||
            path.endsWith(".DS_Store") ||
            path.contains("/.git/") ||
            path.startsWith(".git/") ||
            path.endsWith("Thumbs.db")
    }

    internal fun isSafeZipPath(path: String): Boolean {
        if (path.startsWith("/") || path.contains('\u0000')) return false
        val segments = path.split('/')
        return segments.none { it == ".." }
    }

    internal fun stripCommonRootDirectory(entries: List<Pair<String, ByteArray>>): List<Pair<String, ByteArray>> {
        if (entries.isEmpty()) return entries
        val firstSegments = entries.map { it.first.substringBefore('/', "") }.toSet()
        if (firstSegments.size == 1) {
            val prefix = firstSegments.first()
            if (prefix.isNotEmpty() && entries.all { it.first.startsWith("$prefix/") }) {
                return entries.map { (path, bytes) -> path.removePrefix("$prefix/") to bytes }
            }
        }
        return entries
    }

    internal fun ensureUniquePath(candidate: String, usedLowerPaths: MutableSet<String>): String {
        val clean = candidate.replace('\\', '/').trimStart('/').ifBlank { "asset" }
        if (usedLowerPaths.add(clean.lowercase(Locale.ROOT))) {
            return clean
        }
        val dir = if (clean.contains('/')) clean.substringBeforeLast('/') + "/" else ""
        val fileName = clean.substringAfterLast('/')
        val dotIndex = fileName.lastIndexOf('.')
        val base = if (dotIndex > 0) fileName.substring(0, dotIndex) else fileName
        val ext = if (dotIndex > 0) fileName.substring(dotIndex) else ""

        var counter = 1
        while (true) {
            val next = "$dir${base}_$counter$ext"
            if (usedLowerPaths.add(next.lowercase(Locale.ROOT))) {
                return next
            }
            counter++
        }
    }

    private fun readBytesBounded(inputStream: InputStream, maxBytes: Long): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var total = 0L
        while (true) {
            val read = inputStream.read(buffer)
            if (read == -1) break
            total += read
            if (total > maxBytes) {
                throw FileTooLargeException("File exceeds maximum allowed size (${maxBytes / (1024 * 1024)} MB).")
            }
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    private fun queryDisplayName(contentResolver: ContentResolver, uri: Uri): String? {
        if (uri.scheme == "content") {
            contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) return cursor.getString(idx)
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')
    }

    private class FileTooLargeException(message: String) : Exception(message)
}
