package com.example.data.media

import java.io.File

/**
 * Canonical containment for eclipse_media file names.
 *
 * `localFileName` values arrive from Firestore documents, so they are
 * treated as untrusted input even though rules only let the owner write
 * them (defense in depth; see docs/SECURITY_AND_RELEASE.md). Only a plain
 * basename may resolve inside [mediaDir]. Anything else — traversal
 * (`../`), absolute paths, embedded separators, blank or control-char
 * names — resolves to a fixed non-existent sentinel inside [mediaDir],
 * so existing UI callers keep their current behavior (`exists()` is
 * false, bitmap load returns null, share falls back to text, export
 * reports "not found") instead of crashing or escaping the sandbox.
 */
internal object MediaFileSafety {

    const val INVALID_NAME_SENTINEL = ".eclipse-invalid-media-name"

    fun isSafeBasename(fileName: String): Boolean {
        if (fileName.isBlank() || fileName.length > 255) return false
        if (fileName == "." || fileName == "..") return false
        if (fileName.any { it == '/' || it == '\\' || it.isISOControl() }) return false
        return File(fileName).name == fileName
    }

    fun containedFile(mediaDir: File, fileName: String): File {
        if (!isSafeBasename(fileName)) return File(mediaDir, INVALID_NAME_SENTINEL)
        val candidate = File(mediaDir, fileName)
        // Belt and braces: canonical parent must be the media dir itself
        // (also defeats a pre-planted symlink with a safe-looking name
        // only if it points outside — canonicalFile resolves the link
        // target's parent for existing files).
        val mediaCanonical = mediaDir.canonicalFile
        val parentCanonical = candidate.canonicalFile.parentFile
        return if (parentCanonical == mediaCanonical) candidate
        else File(mediaDir, INVALID_NAME_SENTINEL)
    }

    /** Sanitizes the app-generated prefix/extension used by newFile(). */
    fun safeGeneratedName(prefix: String, extension: String, timestampMs: Long): String {
        val safePrefix = prefix.filter { it.isLetterOrDigit() || it == '_' || it == '-' }
            .ifEmpty { "media" }
        val safeExt = extension.filter { it.isLetterOrDigit() }.ifEmpty { "bin" }
        return "${safePrefix}_$timestampMs.$safeExt"
    }
}
