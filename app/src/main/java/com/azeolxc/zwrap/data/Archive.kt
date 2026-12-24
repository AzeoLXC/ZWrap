package com.azeolxc.zwrap.data

import com.azeolxc.zwrap.engine.SevenZip
import java.io.File

data class ArchiveEntryInfo(
    val path: String,
    val size: Long,
    val isDirectory: Boolean,
    val modified: String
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
    var inEntries = false

    fun flush() {
        val p = path
        if (p != null) {
            entries += ArchiveEntryInfo(p, size, folder, modified)
        }
        path = null; size = 0L; folder = false; modified = ""
    }

    for (rawLine in output.lineSequence()) {
        val line = rawLine.trim()
        if (line.startsWith("----------")) {
            inEntries = true
            continue
        }
        if (!inEntries) continue
        when {
            line.startsWith("Path = ") -> {
                flush()
                path = line.removePrefix("Path = ").trim()
            }
            line.startsWith("Size = ") ->
                size = line.removePrefix("Size = ").trim().toLongOrNull() ?: 0L
            line.startsWith("Folder = ") ->
                folder = line.removePrefix("Folder = ").trim() == "+"
            line.startsWith("Modified = ") ->
                modified = line.removePrefix("Modified = ").trim()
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
fun validateExtraction(entries: List<ArchiveEntryInfo>): Result<Unit> {
    for (entry in entries) {
        val normalized = entry.path.replace('\\', '/')
        if (normalized.startsWith("/") ||
            normalized.split('/').any { it == ".." } ||
            Regex("^[A-Za-z]:").containsMatchIn(normalized)
        ) {
            return Result.failure(
                IllegalStateException("Unsafe entry path: ${entry.path}")
            )
        }
    }
    val total = entries.sumOf { it.size }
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

    fun test(archive: File, password: String?): Result<Unit> {
        val args = mutableListOf("t")
        if (!password.isNullOrEmpty()) args += "-p$password"
        args += archive.absolutePath
        val result = SevenZip.run(args)
        return if (result.isSuccess) {
            Result.success(Unit)
        } else {
            Result.failure(
                IllegalStateException(
                    result.output.lineSequence().lastOrNull { it.isNotBlank() }
                        ?: "Integrity test failed"
                )
            )
        }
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
        return if (result.isSuccess) {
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
        val result = SevenZip.run(args)
        return if (result.isSuccess) {
            Result.success(output)
        } else {
            Result.failure(
                IllegalStateException(
                    result.output.lineSequence().lastOrNull { it.isNotBlank() }
                        ?: "Archive creation failed"
                )
            )
        }
    }
}
