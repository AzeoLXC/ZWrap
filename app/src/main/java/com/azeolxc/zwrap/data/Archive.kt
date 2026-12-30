package com.azeolxc.zwrap.data

import com.azeolxc.zwrap.engine.SevenZip
import java.io.File

data class ArchiveEntryInfo(
    val path: String,
    val size: Long,
    val isDirectory: Boolean,
    val modified: String,
    // Symlink/hardlink target as listed by 7-Zip, empty for plain entries.
    val link: String = ""
)

val ARCHIVE_EXTENSIONS = setOf(
    "7z", "zip", "rar", "tar", "gz", "tgz", "bz2", "xz", "zst", "lz4",
    "iso", "cab", "dmg", "wim", "deb", "rpm", "arj", "lzh", "lha",
    "xar", "chm", "cpio", "egg", "alz", "apk", "jar", "mtz", "epub"
)

fun isArchive(file: File): Boolean {
    val name = file.name.lowercase()
    if (name.endsWith(".tar.gz") || name.endsWith(".tar.bz2") ||
        name.endsWith(".tar.xz") || name.endsWith(".tar.zst")
    ) return true
    return file.extension.lowercase() in ARCHIVE_EXTENSIONS
}

fun parseArchiveListing(output: String): List<ArchiveEntryInfo> {
    val entries = mutableListOf<ArchiveEntryInfo>()
    var path: String? = null
    var size = 0L
    var folder = false
    var modified = ""
    var link = ""

    fun flush() {
        val p = path
        if (p != null) {
            entries += ArchiveEntryInfo(p, size, folder, modified, link)
        }
        path = null; size = 0L; folder = false; modified = ""; link = ""
    }

    for (rawLine in output.lineSequence()) {
        val line = rawLine.trim()
        // With -ba the listing has no header block or separator;
        // entries start directly with Path lines.
        if (line.startsWith("----------")) continue
        when {
            line.startsWith("Path = ") -> {
                flush()
                path = line.removePrefix("Path = ").trim()
            }
            line.startsWith("Size = ") ->
                size = line.removePrefix("Size = ").trim().toLongOrNull() ?: 0L
            line.startsWith("Folder = ") ->
                folder = line.removePrefix("Folder = ").trim() == "+"
            line.startsWith("Directory = ") ->
                folder = line.removePrefix("Directory = ").trim() == "+"
            line.startsWith("Attributes = ") ->
                if (line.removePrefix("Attributes = ").trim().startsWith("D")) {
                    folder = true
                }
            line.startsWith("Modified = ") ->
                modified = line.removePrefix("Modified = ").trim()
            line.startsWith("Link = ") ->
                link = line.removePrefix("Link = ").trim()
            line.isEmpty() -> flush()
        }
    }
    flush()
    return entries
}

/**
 * Extraction safety gate. Entries that would escape the destination
 * (absolute paths or parent traversal) reject the whole extraction,
 * and absurd totals are refused before anything is written.
 */
private val DRIVE_PREFIX = Regex("^[A-Za-z]:")

fun validateExtraction(entries: List<ArchiveEntryInfo>): Result<Unit> {
    for (entry in entries) {
        val normalized = entry.path.replace('\\', '/')
        if (normalized.startsWith("/") ||
            normalized.split('/').any { it == ".." } ||
            DRIVE_PREFIX.containsMatchIn(normalized)
        ) {
            return Result.failure(
                IllegalStateException("Unsafe entry path: ${entry.path}")
            )
        }
        // A link entry pointing outside would let a later entry
        // write through it, escaping the destination despite a
        // clean entry path.
        val link = entry.link.replace('\\', '/')
        if (link.isNotEmpty() && (link.startsWith("/") ||
                link.split('/').any { it == ".." } ||
                DRIVE_PREFIX.containsMatchIn(link))
        ) {
            return Result.failure(
                IllegalStateException("Unsafe link target: ${entry.path}")
            )
        }
        if (entry.size < 0) {
            return Result.failure(
                IllegalStateException("Invalid entry size: ${entry.path}")
            )
        }
    }
    var total = 0L
    for (entry in entries) {
        total = if (Long.MAX_VALUE - total < entry.size) {
            Long.MAX_VALUE
        } else {
            total + entry.size
        }
    }
    if (entries.size > 100_000) {
        return Result.failure(
            IllegalStateException("Archive has too many entries: ${entries.size}")
        )
    }
    if (total > 64L * 1024 * 1024 * 1024) {
        return Result.failure(
            IllegalStateException("Archive expands beyond 64 GB")
        )
    }
    return Result.success(Unit)
}

object ArchiveEngine {

    fun list(archive: File, password: String?): Result<List<ArchiveEntryInfo>> {
        val args = mutableListOf("l", "-slt", "-ba")
        if (!password.isNullOrEmpty()) args += "-p$password"
        args += archive.absolutePath
        val result = SevenZip.run(args)
        if (!result.isSuccess) {
            return Result.failure(
                IllegalStateException(
                    result.output.lineSequence().lastOrNull { it.isNotBlank() }
                        ?: "Could not open archive"
                )
            )
        }
        return Result.success(parseArchiveListing(result.output))
    }

    data class TestReport(
        val success: Boolean,
        val files: Long?,
        val folders: Long?,
        val size: Long?,
        val compressed: Long?,
        val detail: String
    )

    fun test(archive: File, password: String?): TestReport {
        val args = mutableListOf("t")
        if (!password.isNullOrEmpty()) args += "-p$password"
        args += archive.absolutePath
        val result = SevenZip.run(args)
        fun stat(label: String): Long? =
            Regex("(?m)^$label:\\s*(\\d+)").findAll(result.output)
                .lastOrNull()?.groupValues?.get(1)?.toLongOrNull()
        // Some formats print no summary block on test; fall back to
        // the listing so the report always carries real numbers.
        val listing = if (stat("Files") == null) {
            list(archive, password).getOrNull()
        } else {
            null
        }
        return TestReport(
            success = result.isSuccess,
            files = stat("Files")
                ?: listing?.count { !it.isDirectory }?.toLong(),
            folders = stat("Folders")
                ?: listing?.count { it.isDirectory }?.toLong(),
            size = stat("Size")
                ?: listing?.filter { !it.isDirectory }?.sumOf { it.size },
            compressed = stat("Compressed") ?: archive.length(),
            detail = result.output.lineSequence()
                .filter { it.isNotBlank() }
                .toList().takeLast(12)
                .joinToString("\n")
        )
    }

    enum class Overwrite { SKIP, OVERWRITE, RENAME }

    fun extract(
        archive: File,
        destination: File,
        password: String?,
        overwrite: Overwrite
    ): Result<Unit> {
        val listing = list(archive, password).getOrElse {
            return Result.failure(it)
        }
        validateExtraction(listing).getOrElse { return Result.failure(it) }
        destination.mkdirs()
        val args = mutableListOf("x", "-y")
        args += when (overwrite) {
            Overwrite.SKIP -> "-aos"
            Overwrite.OVERWRITE -> "-aoa"
            Overwrite.RENAME -> "-aou"
        }
        if (!password.isNullOrEmpty()) args += "-p$password"
        args += "-o${destination.absolutePath}"
        args += archive.absolutePath
        val result = SevenZip.run(args)
        // Exit 1 is a non-fatal 7-Zip warning (for example one
        // unreadable entry); the rest was still extracted, so
        // reporting total failure would misstate what happened.
        return if (result.isSuccess || result.exitCode == 1) {
            Result.success(Unit)
        } else {
            Result.failure(
                IllegalStateException(
                    result.output.lineSequence().lastOrNull { it.isNotBlank() }
                        ?: "Extraction failed"
                )
            )
        }
    }

    private val streamFormats = setOf("gzip", "bzip2", "xz", "zstd")

    fun create(
        sources: List<File>,
        output: File,
        format: String,
        level: Int,
        password: String?,
        encryptHeaders: Boolean,
        splitMegabytes: Int?,
        deleteSources: Boolean
    ): Result<File> {
        if (FileRepository.existsOrSymlink(output)) {
            return Result.failure(
                IllegalStateException("${output.name} already exists")
            )
        }
        if (splitMegabytes != null && splitMegabytes > 0) {
            existingSplitVolume(output)?.let { volume ->
                return Result.failure(
                    IllegalStateException("${volume.name} already exists")
                )
            }
        }
        val outputPath = output.absolutePath
        if (sources.any {
                outputPath == it.absolutePath ||
                    outputPath.startsWith(it.absolutePath + "/")
            }
        ) {
            return Result.failure(
                IllegalStateException("Archive would contain itself")
            )
        }
        if (format in streamFormats) {
            return createStream(
                sources, output, format, level, password,
                splitMegabytes, deleteSources
            )
        }
        if (format == "tar" && !password.isNullOrEmpty()) {
            return Result.failure(
                IllegalStateException("tar does not support passwords")
            )
        }
        val result = runCreate(
            sources, output, format, level, password,
            encryptHeaders, splitMegabytes, deleteSources
        )
        // Exit 1 is a non-fatal warning: the archive was written.
        // With deleteSources, 7-Zip already removed the archived
        // sources, so treating the warning as failure and deleting
        // the archive would lose both copies.
        if (result.isSuccess ||
            (result.exitCode == 1 && outputWasWritten(output))
        ) {
            return Result.success(output)
        }
        // The output did not exist before this call, so anything
        // left behind is a partial archive that would block retry.
        removePartialOutput(output)
        return Result.failure(
            IllegalStateException(
                result.output.lineSequence().lastOrNull { it.isNotBlank() }
                    ?: "Archive creation failed"
            )
        )
    }

    /**
     * gzip/bzip2/xz/zstd compress a single stream, so the selection goes
     * through a temporary tar first and lands as name.tar.<ext>, matching
     * how archive managers present these formats.
     */
    private fun createStream(
        sources: List<File>,
        output: File,
        format: String,
        level: Int,
        password: String?,
        splitMegabytes: Int?,
        deleteSources: Boolean
    ): Result<File> {
        if (!password.isNullOrEmpty()) {
            return Result.failure(
                IllegalStateException("$format does not support passwords")
            )
        }
        val streamLevel = level.coerceIn(1, 9)
        if (format == "zstd" && splitMegabytes != null && splitMegabytes > 0) {
            return Result.failure(
                IllegalStateException("zstd does not support split volumes")
            )
        }
        val parent = output.parentFile ?: File(".")
        val base = output.name.substringBeforeLast('.')
        val tarFile = File(parent, "$base.tar")
        if (FileRepository.existsOrSymlink(tarFile)) {
            return Result.failure(
                IllegalStateException("${tarFile.name} already exists")
            )
        }
        val finalCheck = File(parent, "$base.tar.${output.extension}")
        if (FileRepository.existsOrSymlink(finalCheck)) {
            return Result.failure(
                IllegalStateException("${finalCheck.name} already exists")
            )
        }
        if (splitMegabytes != null && splitMegabytes > 0) {
            existingSplitVolume(finalCheck)?.let { volume ->
                return Result.failure(
                    IllegalStateException("${volume.name} already exists")
                )
            }
        }
        val tarResult = runCreate(
            sources, tarFile, "tar", 0, null, false, null, false
        )
        // A warning may mean a source was skipped, so sources are
        // only deleted after a fully clean run (see below).
        var warned = tarResult.exitCode == 1
        if (!tarResult.isSuccess && !(warned && tarFile.exists())) {
            tarFile.delete()
            return Result.failure(
                IllegalStateException(
                    tarResult.output.lineSequence().lastOrNull { it.isNotBlank() }
                        ?: "Archive creation failed"
                )
            )
        }
        val finalOutput = File(parent, "${tarFile.name}.${output.extension}")
        val result = if (format == "zstd") {
            val compressed = SevenZip.compressZstd(tarFile, finalOutput, level)
            if (compressed.isSuccess) tarFile.delete()
            compressed
        } else {
            runCreate(
                listOf(tarFile), finalOutput, format, streamLevel, null,
                false, splitMegabytes, true
            )
        }
        if (format != "zstd" && result.exitCode == 1) warned = true
        val written = result.isSuccess ||
            (format != "zstd" && result.exitCode == 1 &&
                outputWasWritten(finalOutput))
        if (!written) {
            tarFile.delete()
            removePartialOutput(finalOutput)
            return Result.failure(
                IllegalStateException(
                    result.output.lineSequence().lastOrNull { it.isNotBlank() }
                        ?: "Archive creation failed"
                )
            )
        }
        if (deleteSources && !warned) {
            sources.forEach { FileRepository.deleteTree(it) }
        }
        return Result.success(finalOutput)
    }

    /**
     * Any pre-existing split volume (name.001, name.002, ...) blocks
     * creation: a new set would overwrite the old volumes, and the
     * failure cleanup would delete volumes this run never made.
     */
    private fun existingSplitVolume(output: File): File? {
        val parent = output.parentFile ?: return null
        val prefix = output.name + "."
        return parent.listFiles()?.firstOrNull { file ->
            file.name.startsWith(prefix) &&
                file.name.removePrefix(prefix).let { suffix ->
                    suffix.isNotEmpty() && suffix.all { it.isDigit() }
                }
        }
    }

    private fun outputWasWritten(output: File): Boolean =
        output.exists() || File(output.absolutePath + ".001").exists()

    private fun removePartialOutput(output: File) {
        output.delete()
        // Split volumes land beside the base name as name.001, .002...
        val parent = output.parentFile ?: return
        val prefix = output.name + "."
        parent.listFiles()?.forEach { file ->
            if (file.name.startsWith(prefix) &&
                file.name.removePrefix(prefix).all { it.isDigit() }
            ) {
                file.delete()
            }
        }
    }

    private fun runCreate(
        sources: List<File>,
        output: File,
        format: String,
        level: Int,
        password: String?,
        encryptHeaders: Boolean,
        splitMegabytes: Int?,
        deleteSources: Boolean
    ): SevenZip.Result {
        val args = mutableListOf("a", "-t$format", "-mx=$level", "-y")
        if (!password.isNullOrEmpty()) {
            args += "-p$password"
            if (format == "7z" && encryptHeaders) args += "-mhe=on"
            if (format == "zip") args += "-mem=AES256"
        }
        if (splitMegabytes != null && splitMegabytes > 0) {
            args += "-v${splitMegabytes}m"
        }
        if (deleteSources) args += "-sdel"
        args += output.absolutePath
        sources.forEach { args += it.absolutePath }
        return SevenZip.run(args)
    }
}
