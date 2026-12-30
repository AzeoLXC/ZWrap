package com.azeolxc.zwrap

import com.azeolxc.zwrap.data.ArchiveEngine
import com.azeolxc.zwrap.data.ArchiveEntryInfo
import com.azeolxc.zwrap.data.isArchive
import com.azeolxc.zwrap.data.parseArchiveListing
import com.azeolxc.zwrap.data.validateExtraction
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ArchiveTest {

    @Test
    fun parsesTechnicalListing() {
        val output = """
            Path = folder
            Size = 0
            Directory = +
            Modified = 2026-12-24 12:00:00

            Path = folder/hello.txt
            Size = 17
            Folder = -
            Modified = 2026-12-24 12:00:00
        """.trimIndent()
        val entries = parseArchiveListing(output)
        assertEquals(2, entries.size)
        assertEquals("folder/hello.txt", entries[1].path)
        assertEquals(17L, entries[1].size)
        assertTrue(entries[0].isDirectory)
    }

    @Test
    fun rejectsTraversalAndAbsolutePaths() {
        assertTrue(
            validateExtraction(
                listOf(ArchiveEntryInfo("../evil.sh", 1, false, ""))
            ).isFailure
        )
        assertTrue(
            validateExtraction(
                listOf(ArchiveEntryInfo("/etc/passwd", 1, false, ""))
            ).isFailure
        )
        assertTrue(
            validateExtraction(
                listOf(ArchiveEntryInfo("ok/file.txt", 1, false, ""))
            ).isSuccess
        )
    }

    @Test
    fun rejectsUnsafeLinkTargetsAndNegativeSizes() {
        assertTrue(
            validateExtraction(
                listOf(ArchiveEntryInfo("a", 0, false, "", "/etc"))
            ).isFailure
        )
        assertTrue(
            validateExtraction(
                listOf(ArchiveEntryInfo("a", 0, false, "", "../outside"))
            ).isFailure
        )
        assertTrue(
            validateExtraction(
                listOf(ArchiveEntryInfo("a", -1, false, ""))
            ).isFailure
        )
        // A relative link staying inside the destination is fine.
        assertTrue(
            validateExtraction(
                listOf(ArchiveEntryInfo("a", 0, false, "", "sub/target"))
            ).isSuccess
        )
    }

    @Test
    fun parsesLinkTarget() {
        val output = """
            Path = link
            Size = 0
            Link = ../outside
        """.trimIndent()
        val entries = parseArchiveListing(output)
        assertEquals(1, entries.size)
        assertEquals("../outside", entries[0].link)
    }

    @Test
    fun splitCreateRejectsAnyExistingVolume() {
        val root = java.nio.file.Files.createTempDirectory("zwrap-test").toFile()
        try {
            val source = File(root, "a.txt").apply { writeText("x") }
            // A leftover .002 without .001 must still block creation
            // and must survive the rejected attempt untouched.
            val leftover = File(root, "out.7z.002").apply { writeText("old") }
            val result = ArchiveEngine.create(
                sources = listOf(source),
                output = File(root, "out.7z"),
                format = "7z",
                level = 5,
                password = null,
                encryptHeaders = false,
                splitMegabytes = 10,
                deleteSources = false
            )
            assertTrue(result.isFailure)
            assertEquals("old", leftover.readText())
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun detectsArchiveExtensions() {
        assertTrue(isArchive(File("a.7z")))
        assertTrue(isArchive(File("a.tar.gz")))
        assertTrue(isArchive(File("a.rar")))
        assertFalse(isArchive(File("a.txt")))
    }
}
