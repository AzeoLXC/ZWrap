package com.azeolxc.zwrap

import com.azeolxc.zwrap.data.ArchiveEngine
import com.azeolxc.zwrap.data.ArchiveEntryInfo
import com.azeolxc.zwrap.data.archiveOverwriteEntry
import com.azeolxc.zwrap.data.extractionEscapeEntry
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
        assertTrue(isArchive(File("a.zip.001")))
        assertTrue(isArchive(File("a.tar.gz.001")))
        assertFalse(isArchive(File("a.txt")))
        assertFalse(isArchive(File("a.zip.002")))
        assertFalse(isArchive(File("a.001")))
    }

    @Test
    fun newlineInEntryNameKeepsLinkAttached() {
        val output = "Path = a\n\nb\nSize = 5\nLink = /etc\n"
        val entries = parseArchiveListing(output)
        assertEquals(1, entries.size)
        assertEquals("/etc", entries[0].link)
        assertTrue(validateExtraction(entries).isFailure)
    }

    @Test
    fun listingPathsKeepLeadingAndTrailingSpaces() {
        val output = "Path =  spaced/name .txt \nSize = 5\n" +
            "Symbolic Link =  target \n"
        val entries = parseArchiveListing(output)
        assertEquals(1, entries.size)
        assertEquals(" spaced/name .txt ", entries[0].path)
        assertEquals(" target ", entries[0].link)
    }

    @Test
    fun extractOverwriteOfSiblingVolumesIsDetected() {
        val root = java.nio.file.Files.createTempDirectory("zwrap-test").toFile()
        try {
            val part = File(root, "x.part1.rar").apply { writeText("x") }
            File(root, "x.part2.rar").writeText("y")
            assertTrue(
                archiveOverwriteEntry(
                    listOf(ArchiveEntryInfo("x.part2.rar", 1, false, "")),
                    root, part
                ) != null
            )
            val zip = File(root, "y.zip").apply { writeText("x") }
            File(root, "y.z01").writeText("y")
            assertTrue(
                archiveOverwriteEntry(
                    listOf(ArchiveEntryInfo("y.z01", 1, false, "")),
                    root, zip
                ) != null
            )
            val rar = File(root, "z.rar").apply { writeText("x") }
            File(root, "z.r00").writeText("y")
            assertTrue(
                archiveOverwriteEntry(
                    listOf(ArchiveEntryInfo("z.r00", 1, false, "")),
                    root, rar
                ) != null
            )
            assertTrue(
                archiveOverwriteEntry(
                    listOf(ArchiveEntryInfo("other.rar", 1, false, "")),
                    root, rar
                ) == null
            )
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun extractOverwriteOfArchiveItselfIsDetected() {
        val root = java.nio.file.Files.createTempDirectory("zwrap-test").toFile()
        try {
            val archive = File(root, "backup.zip").apply { writeText("x") }
            val clash = listOf(ArchiveEntryInfo("backup.zip", 1, false, ""))
            assertTrue(
                archiveOverwriteEntry(clash, root, archive) != null
            )
            val clean = listOf(ArchiveEntryInfo("other.txt", 1, false, ""))
            assertTrue(
                archiveOverwriteEntry(clean, root, archive) == null
            )
            val first = File(root, "a.zip.001").apply { writeText("x") }
            File(root, "a.zip.002").writeText("y")
            val volumeClash =
                listOf(ArchiveEntryInfo("a.zip.002", 1, false, ""))
            assertTrue(
                archiveOverwriteEntry(volumeClash, root, first) != null
            )
            val caseClash =
                listOf(ArchiveEntryInfo("BACKUP.ZIP", 1, false, ""))
            assertTrue(
                archiveOverwriteEntry(caseClash, root, archive) != null
            )
            val nestedSameName =
                listOf(ArchiveEntryInfo("sub/backup.zip", 1, false, ""))
            assertTrue(
                archiveOverwriteEntry(nestedSameName, root, archive) == null
            )
            val dotSegment =
                listOf(ArchiveEntryInfo("backup.zip/.", 1, false, ""))
            assertTrue(
                archiveOverwriteEntry(dotSegment, root, archive) != null
            )
            val alias = File(root, "alias.zip")
            val linked = runCatching {
                java.nio.file.Files.createSymbolicLink(
                    alias.toPath(), archive.toPath()
                )
            }.isSuccess
            if (linked) {
                val aliasEntry =
                    listOf(ArchiveEntryInfo("alias.zip", 1, false, ""))
                assertTrue(
                    archiveOverwriteEntry(aliasEntry, root, archive) != null
                )
                assertTrue(
                    archiveOverwriteEntry(clash, root, alias) != null
                )
            }
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun symbolicAndHardLinkFieldsAreParsed() {
        val output = "Path = a\nSize = 0\nSymbolic Link = /etc\n\n" +
            "Path = b\nSize = 3\nHard Link = ../outside\n"
        val entries = parseArchiveListing(output)
        assertEquals("/etc", entries[0].link)
        assertEquals("../outside", entries[1].link)
        assertTrue(validateExtraction(entries).isFailure)
    }

    @Test
    fun duplicateListingFieldMarksEntryInvalid() {
        val output = "Path = a\nModified = x/../../evil\n" +
            "Size = 5\nModified = 2026-01-01 00:00:00\n"
        val entries = parseArchiveListing(output)
        assertEquals(1, entries.size)
        assertTrue(entries[0].size < 0)
        assertTrue(validateExtraction(entries).isFailure)
    }

    @Test
    fun failedCreateCleanupKeepsUnrelatedVolumes() {
        val root = java.nio.file.Files.createTempDirectory("zwrap-test").toFile()
        try {
            val output = File(root, "backup.7z").apply { writeText("x") }
            val oldVolume = File(root, "backup.7z.002").apply { writeText("y") }
            ArchiveEngine.removePartialOutput(output, splitRequested = false)
            assertFalse(output.exists())
            assertTrue(oldVolume.exists())
            output.writeText("x")
            ArchiveEngine.removePartialOutput(output, splitRequested = true)
            assertFalse(output.exists())
            assertFalse(oldVolume.exists())
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun overflowingEntrySizeMarksEntryInvalid() {
        val output = "Path = a\nSize = 99999999999999999999\n"
        val entries = parseArchiveListing(output)
        assertEquals(1, entries.size)
        assertTrue(entries[0].size < 0)
        assertTrue(validateExtraction(entries).isFailure)
    }

    @Test
    fun extractionThroughExistingSymlinkIsDetected() {
        val root = java.nio.file.Files.createTempDirectory("zwrap-test").toFile()
        try {
            val destination = File(root, "dest").apply { mkdirs() }
            val outside = File(root, "outside").apply { mkdirs() }
            val inside = File(destination, "real").apply { mkdirs() }
            java.nio.file.Files.createSymbolicLink(
                File(destination, "escape").toPath(), outside.toPath()
            )
            java.nio.file.Files.createSymbolicLink(
                File(destination, "alias").toPath(), inside.toPath()
            )
            val escaping = listOf(
                ArchiveEntryInfo("escape/evil.txt", 1, false, "")
            )
            assertTrue(
                extractionEscapeEntry(escaping, destination, false) != null
            )
            val nested = listOf(
                ArchiveEntryInfo("escape/deep/evil.txt", 1, false, "")
            )
            assertTrue(
                extractionEscapeEntry(nested, destination, false) != null
            )
            val contained = listOf(
                ArchiveEntryInfo("alias/ok.txt", 1, false, ""),
                ArchiveEntryInfo("plain/ok.txt", 1, false, ""),
                ArchiveEntryInfo(".", 0, true, "")
            )
            assertTrue(
                extractionEscapeEntry(contained, destination, false) == null
            )
            val victim = File(outside, "victim.txt").apply { writeText("x") }
            java.nio.file.Files.createSymbolicLink(
                File(destination, "target.txt").toPath(), victim.toPath()
            )
            val overwrite = listOf(
                ArchiveEntryInfo("target.txt", 1, false, "")
            )
            assertTrue(
                extractionEscapeEntry(overwrite, destination, true) != null
            )
            assertTrue(
                extractionEscapeEntry(overwrite, destination, false) == null
            )
        } finally {
            root.deleteRecursively()
        }
    }
}
