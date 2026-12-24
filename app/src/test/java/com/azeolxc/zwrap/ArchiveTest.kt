package com.azeolxc.zwrap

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
            Listing archive: /tmp/a.7z
            ----------
            Path = folder
            Size = 0
            Folder = +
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
    fun detectsArchiveExtensions() {
        assertTrue(isArchive(File("a.7z")))
        assertTrue(isArchive(File("a.tar.gz")))
        assertTrue(isArchive(File("a.rar")))
        assertFalse(isArchive(File("a.txt")))
    }
}
