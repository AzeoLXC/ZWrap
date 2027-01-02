package com.azeolxc.zwrap

import com.azeolxc.zwrap.data.FileEntry
import com.azeolxc.zwrap.data.FileRepository
import com.azeolxc.zwrap.data.SortMode
import com.azeolxc.zwrap.data.StorageVolumeInfo
import com.azeolxc.zwrap.data.breadcrumbSegments
import com.azeolxc.zwrap.data.dedupeVolumes
import com.azeolxc.zwrap.data.formatSizeExact
import com.azeolxc.zwrap.data.sortEntries
import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FileModelsTest {

    private fun entry(name: String, dir: Boolean, size: Long = 0, modified: Long = 0) =
        FileEntry(File("/storage/emulated/0/$name"), dir, size, modified, null)

    @Test
    fun foldersStayOnTopWhenSortingByName() {
        val sorted = sortEntries(
            listOf(entry("b.txt", false), entry("zfolder", true), entry("a.txt", false)),
            SortMode.NAME,
            descending = false
        )
        assertEquals(listOf("zfolder", "a.txt", "b.txt"), sorted.map { it.name })
    }

    @Test
    fun descendingReversesWithinGroups() {
        val sorted = sortEntries(
            listOf(entry("a.txt", false), entry("b.txt", false), entry("folder", true)),
            SortMode.NAME,
            descending = true
        )
        assertEquals(listOf("folder", "b.txt", "a.txt"), sorted.map { it.name })
    }

    @Test
    fun breadcrumbBuildsCumulativePaths() {
        assertEquals(
            listOf(
                "/" to "/",
                "storage" to "/storage",
                "emulated" to "/storage/emulated",
                "0" to "/storage/emulated/0",
                "Download" to "/storage/emulated/0/Download"
            ),
            breadcrumbSegments("/storage/emulated/0/Download")
        )
    }

    @Test
    fun sdCardAndUsbDriveBothStayListed() {
        val volumes = dedupeVolumes(
            listOf(
                StorageVolumeInfo("Device storage", "/storage/emulated/0", false, true, 1, 2),
                StorageVolumeInfo("SD card", "/storage/1234-ABCD", true, false, 1, 2),
                StorageVolumeInfo("SD card", "/storage/5678-EFGH", true, false, 1, 2),
                StorageVolumeInfo("USB drive", "/storage/9ABC-DEF0", true, false, 1, 2),
                StorageVolumeInfo("Duplicate", "/storage/1234-ABCD/", true, false, 1, 2)
            )
        )
        assertEquals(
            listOf(
                "/storage/emulated/0",
                "/storage/1234-ABCD",
                "/storage/5678-EFGH",
                "/storage/9ABC-DEF0"
            ),
            volumes.map { it.path }
        )
    }

    @Test
    fun rootStatLinesParse() {
        val dir = FileRepository.parseRootStatLine(
            File("/system"), "directory|4096|1735689600|/system/app"
        )
        assertEquals(true, dir?.isDirectory)
        assertEquals("app", dir?.name)
        val file = FileRepository.parseRootStatLine(
            File("/data/local/tmp"),
            "regular file|12345|1735689600|/data/local/tmp/a b.txt"
        )
        assertEquals(false, file?.isDirectory)
        assertEquals(12345L, file?.size)
        assertEquals(1735689600000L, file?.modified)
        assertEquals(
            null,
            FileRepository.parseRootStatLine(File("/system"), "garbage")
        )
        assertEquals(
            null,
            FileRepository.parseRootStatLine(
                File("/system"),
                "regular file|1|0|/storage/emulated/0/DCIM/foto.jpg"
            )
        )
        assertEquals(
            null,
            FileRepository.parseRootStatLine(
                File("/system"),
                "regular file|1|0|/system/app/nested.txt"
            )
        )
    }

    @Test
    fun pasteFolderIntoItselfIsRejected() {
        val root = Files.createTempDirectory("zwrap-test").toFile()
        try {
            val folder = File(root, "folder").apply { mkdirs() }
            File(folder, "a.txt").writeText("x")
            val entry = FileEntry(folder, true, 0, 0, null)
            assertTrue(
                FileRepository.transfer(listOf(entry), folder, move = false)
                    .isFailure
            )
            assertFalse(File(folder, "folder").exists())
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun renameToSameNameIsNoOp() {
        val root = Files.createTempDirectory("zwrap-test").toFile()
        try {
            val file = File(root, "a.txt").apply { writeText("x") }
            val entry = FileEntry(file, false, 1, 0, null)
            val result = FileRepository.rename(entry, "a.txt")
            assertTrue(result.isSuccess)
            assertTrue(file.exists())
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun transferValidatesBatchBeforeMoving() {
        val root = Files.createTempDirectory("zwrap-test").toFile()
        try {
            val source = File(root, "src").apply { mkdirs() }
            val dest = File(root, "dst").apply { mkdirs() }
            val first = File(source, "first.txt").apply { writeText("1") }
            val second = File(source, "second.txt").apply { writeText("2") }
            File(dest, "second.txt").writeText("old")
            val entries = listOf(first, second).map {
                FileEntry(it, false, 1, 0, null)
            }
            val result = FileRepository.transfer(entries, dest, move = true)
            assertTrue(result.isFailure)
            assertTrue(first.exists())
            assertFalse(File(dest, "first.txt").exists())
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun childCountRespectsHiddenSetting() {
        val root = Files.createTempDirectory("zwrap-test").toFile()
        try {
            val folder = File(root, "folder").apply { mkdirs() }
            File(folder, "visible.txt").writeText("x")
            File(folder, ".hidden").writeText("x")
            val shown = FileRepository.list(root, showHidden = false)
                .single { it.name == "folder" }
            assertEquals(1, shown.childCount)
            val all = FileRepository.list(root, showHidden = true)
                .single { it.name == "folder" }
            assertEquals(2, all.childCount)
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun rootStatLinesRejectDotEntries() {
        assertEquals(
            null,
            FileRepository.parseRootStatLine(
                File("/system"), "directory|4096|1735689600|/system/.."
            )
        )
        assertEquals(
            null,
            FileRepository.parseRootStatLine(
                File("/system"), "directory|4096|1735689600|/system/."
            )
        )
    }

    @Test
    fun deleteBatchWithAncestorAndDescendant() {
        val root = Files.createTempDirectory("zwrap-test").toFile()
        try {
            val folder = File(root, "a").apply { mkdirs() }
            val inner = File(folder, "b.txt").apply { writeText("x") }
            val entries = listOf(inner, folder).map {
                FileEntry(it, it.isDirectory, 0, 0, null)
            }
            assertTrue(FileRepository.delete(entries).isSuccess)
            assertFalse(folder.exists())
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun transferBatchWithAncestorAndDescendant() {
        val root = Files.createTempDirectory("zwrap-test").toFile()
        try {
            val folder = File(root, "a").apply { mkdirs() }
            val inner = File(folder, "b.txt").apply { writeText("x") }
            val dest = File(root, "dst").apply { mkdirs() }
            val entries = listOf(folder, inner).map {
                FileEntry(it, it.isDirectory, 0, 0, null)
            }
            assertTrue(
                FileRepository.transfer(entries, dest, move = true).isSuccess
            )
            assertTrue(File(dest, "a/b.txt").exists())
            assertFalse(folder.exists())
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun pasteThroughSymlinkAliasIsRejected() {
        val root = Files.createTempDirectory("zwrap-test").toFile()
        try {
            val real = File(root, "real").apply { mkdirs() }
            File(real, "a.txt").writeText("x")
            val link = File(root, "link")
            val linked = runCatching {
                Files.createSymbolicLink(link.toPath(), real.toPath())
            }.isSuccess
            if (!linked) return
            val entry = FileEntry(real, true, 0, 0, null)
            assertTrue(
                FileRepository.transfer(listOf(entry), link, move = false)
                    .isFailure
            )
            assertFalse(File(real, "real").exists())
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun copySpecialFileIsRejected() {
        val root = Files.createTempDirectory("zwrap-test").toFile()
        try {
            val fifo = File(root, "pipe")
            val made = runCatching {
                ProcessBuilder("mkfifo", fifo.absolutePath)
                    .start().waitFor() == 0
            }.getOrDefault(false)
            if (!made) return
            val dest = File(root, "dst").apply { mkdirs() }
            val entry = FileEntry(fifo, false, 0, 0, null)
            assertTrue(
                FileRepository.transfer(listOf(entry), dest, move = false)
                    .isFailure
            )
            assertFalse(File(dest, "pipe").exists())
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun withoutDescendantsKeepsAncestorsOnly() {
        val kept = FileRepository.withoutDescendants(
            listOf(
                File("/a/b/c.txt"),
                File("/a/bc"),
                File("/a/b"),
                File("/a/b"),
                File("/x")
            )
        ).map { it.absolutePath }
        assertEquals(listOf("/x", "/a/b", "/a/bc"), kept)
        val rootKept = FileRepository.withoutDescendants(
            listOf(File("/a"), File("/"))
        ).map { it.absolutePath }
        assertEquals(listOf("/"), rootKept)
        val interleaved = FileRepository.withoutDescendants(
            listOf(
                File("/Photos/img.jpg"),
                File("/Photos-2024"),
                File("/Photos"),
                File("/a/b"),
                File("/a.txt"),
                File("/a")
            )
        ).map { it.absolutePath }.toSet()
        assertEquals(
            setOf("/Photos", "/Photos-2024", "/a", "/a.txt"),
            interleaved
        )
    }

    @Test
    fun transferRejectsCaseInsensitiveDuplicateTargets() {
        val root = Files.createTempDirectory("zwrap-test").toFile()
        try {
            val first = File(root, "a").apply { mkdirs() }
            val second = File(root, "b").apply { mkdirs() }
            val dest = File(root, "dest").apply { mkdirs() }
            File(first, "FOO.txt").writeText("x")
            File(second, "foo.txt").writeText("y")
            val entries = listOf(
                FileEntry(File(first, "FOO.txt"), false, 1, 0, null),
                FileEntry(File(second, "foo.txt"), false, 1, 0, null)
            )
            assertTrue(
                FileRepository.transfer(entries, dest, move = true).isFailure
            )
            assertTrue(File(first, "FOO.txt").exists())
            assertTrue(File(second, "foo.txt").exists())
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun searchFilterAppliesBeforeLimitAndCancellationStops() {
        val root = Files.createTempDirectory("zwrap-test").toFile()
        try {
            File(root, "match-a.txt").writeText("x")
            File(root, "match-b.txt").writeText("x")
            val folder = File(root, "match-folder").apply { mkdirs() }
            File(folder, "match-c.txt").writeText("x")
            val foldersOnly = FileRepository.search(
                root, "match", showHidden = false, limit = 1,
                filter = { _, isDirectory -> isDirectory }
            )
            assertEquals(1, foldersOnly.size)
            assertEquals("match-folder", foldersOnly[0].name)
            val cancelled = FileRepository.search(
                root, "match", showHidden = false,
                isCancelled = { true }
            )
            assertTrue(cancelled.isEmpty())
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun copyKeepsCaseVariantSiblingsAndRejectsNegativeSize() {
        val root = Files.createTempDirectory("zwrap-test").toFile()
        try {
            val folder = File(root, "src").apply { mkdirs() }
            File(folder, "A.txt").writeText("upper")
            File(folder, "a.txt").writeText("lower")
            val dest = File(root, "dst").apply { mkdirs() }
            val entry = FileEntry(folder, true, 0, 0, null)
            assertTrue(
                FileRepository.transfer(listOf(entry), dest, move = false)
                    .isSuccess
            )
            assertEquals("upper", File(dest, "src/A.txt").readText())
            assertEquals("lower", File(dest, "src/a.txt").readText())
            assertEquals("-", formatSizeExact(-1))
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun deleteTreeRemovesNestedContents() {
        val root = Files.createTempDirectory("zwrap-test").toFile()
        try {
            val nested = File(root, "a/b").apply { mkdirs() }
            File(nested, "c.txt").writeText("x")
            assertTrue(FileRepository.deleteTree(File(root, "a")))
            assertFalse(File(root, "a").exists())
        } finally {
            root.deleteRecursively()
        }
    }
}
