package com.example.data.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class MediaFileSafetyTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private fun mediaDir(): File = File(tmp.root, "eclipse_media").apply { mkdirs() }

    @Test
    fun plainBasenameResolvesInsideMediaDir() {
        val dir = mediaDir()
        val file = MediaFileSafety.containedFile(dir, "img_1735000000000.png")
        assertEquals(dir.canonicalFile, file.canonicalFile.parentFile)
        assertEquals("img_1735000000000.png", file.name)
    }

    @Test
    fun traversalAndAbsolutePathsCannotEscape() {
        val dir = mediaDir()
        for (evil in listOf(
            "../shared_prefs/secret.xml",
            "../../etc/passwd",
            "/data/data/com.example/shared_prefs/x.xml",
            "sub/dir/file.png",
            "..\\windows\\file.png",
            "..",
            ".",
            "",
            "   ",
            "file\u0000.png",
        )) {
            val file = MediaFileSafety.containedFile(dir, evil)
            assertEquals(evil, dir.canonicalFile, file.canonicalFile.parentFile)
            assertEquals(evil, MediaFileSafety.INVALID_NAME_SENTINEL, file.name)
            assertFalse(evil, file.exists())
        }
    }

    @Test
    fun symlinkPointingOutsideIsNotFollowed() {
        val dir = mediaDir()
        val outside = File(tmp.root, "outside.txt").apply { writeText("secret") }
        val link = File(dir, "innocent.png")
        try {
            java.nio.file.Files.createSymbolicLink(link.toPath(), outside.toPath())
        } catch (_: Exception) {
            return // filesystem without symlinks: nothing to prove here
        }
        val resolved = MediaFileSafety.containedFile(dir, "innocent.png")
        assertEquals(MediaFileSafety.INVALID_NAME_SENTINEL, resolved.name)
    }

    @Test
    fun safeBasenameCheck() {
        assertTrue(MediaFileSafety.isSafeBasename("reel_123.mp4"))
        assertFalse(MediaFileSafety.isSafeBasename("../reel.mp4"))
        assertFalse(MediaFileSafety.isSafeBasename("a/b.mp4"))
        assertFalse(MediaFileSafety.isSafeBasename(""))
    }

    @Test
    fun generatedNamesAreSanitized() {
        assertEquals("img_42.png", MediaFileSafety.safeGeneratedName("img", "png", 42))
        assertEquals("etcpasswd_42.png", MediaFileSafety.safeGeneratedName("../../etc/passwd", "png", 42))
        assertTrue(MediaFileSafety.isSafeBasename(MediaFileSafety.safeGeneratedName("../x", "../png", 42)))
    }
}
