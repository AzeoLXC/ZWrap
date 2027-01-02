package com.azeolxc.zwrap.data

import com.azeolxc.zwrap.engine.SevenZip
import java.io.File
import java.util.Locale

data class ArchiveEntryInfo(
    val path: String,
    val size: Long,
    val isDirectory: Boolean,
    val modified: String,
    val link: String = ""
)

val ARCHIVE_EXTENSIONS = setOf(
    "7z", "zip", "rar", "tar", "gz", "tgz", "bz2", "xz", "zst", "lz4",
    "iso", "cab", "dmg", "wim", "deb", "rpm", "arj", "lzh", "lha",
    "xar", "chm", "cpio", "egg", "alz", "apk", "jar", "mtz", "epub"
)

fun isArchive(file: File): Boolean {
    val name = file.name.lowercase(Locale.ROOT)
    val base = if (name.endsWith(".001")) name.dropLast(4) else name
    if (base.endsWith(".tar.gz") || base.endsWith(".tar.bz2") ||
        base.endsWith(".tar.xz") || base.endsWith(".tar.zst")
    ) return true
    return base.substringAfterLast('.', "") in ARCHIVE_EXTENSIONS
}

fun parseArchiveListing(output: String): List<ArchiveEntryInfo> {
    val entries = mutableListOf<ArchiveEntryInfo>()
    var path: String? = null
    var size = 0L
    var folder = false
    var modified = ""
    var link = ""
    var invalid = false
    val seenFields = mutableSetOf<String>()

    fun flush() {
        val p = path
        if (p != null) {
            entries += ArchiveEntryInfo(
                p, if (invalid) -1L else size, folder, modified, link
            )
        }
        path = null; size = 0L; folder = false; modified = ""; link = ""
        invalid = false
        seenFields.clear()
    }

    fun field(name: String): Boolean {
        if (path == null) return false
        if (!seenFields.add(name)) {
            invalid = true
            return false
        }
        return true
    }

    for (rawLine in output.lineSequence()) {
        val line = rawLine.removeSuffix("\r")
        if (line.startsWith("----------")) continue
        when {
            line.startsWith("Path = ") -> {
                flush()
                path = line.removePrefix("Path = ")
            }
            line.startsWith("Size = ") -> if (field("Size")) {
                val parsed = line.removePrefix("Size = ").trim().toLongOrNull()
                if (parsed == null) invalid = true else size = parsed
            }
            line.startsWith("Folder = ") -> if (field("Folder")) {
                folder = line.removePrefix("Folder = ").trim() == "+"
            }
            line.startsWith("Directory = ") -> if (field("Directory")) {
                folder = line.removePrefix("Directory = ").trim() == "+"
            }
            line.startsWith("Attributes = ") -> if (field("Attributes")) {
                if (line.removePrefix("Attributes = ").trim().startsWith("D")) {
                    folder = true
                }
            }
            line.startsWith("Modified = ") -> if (field("Modified")) {
                modified = line.removePrefix("Modified = ").trim()
            }
            line.startsWith("Symbolic Link = ") -> if (field("Link")) {
                link = line.removePrefix("Symbolic Link = ")
            }
            line.startsWith("Hard Link = ") -> if (field("Link")) {
                link = line.removePrefix("Hard Link = ")
            }
            line.startsWith("Link = ") -> if (field("Link")) {
                link = line.removePrefix("Link = ")
            }
        }
    }
    flush()
    return entries
}

private val DRIVE_PREFIX = Regex("^[A-Za-z]:")
private val TEST_FILES = Regex("(?m)^Files:\\s*(\\d+)")
private val TEST_FOLDERS = Regex("(?m)^Folders:\\s*(\\d+)")
private val TEST_SIZE = Regex("(?m)^Size:\\s*(\\d+)")
private val TEST_COMPRESSED = Regex("(?m)^Compressed:\\s*(\\d+)")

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

private val PART_VOLUME = Regex("""^(.*)\.part\d+\.rar$""")
private val NUMBERED_VOLUME = Regex("""^(.*)\.(\d{3,})$""")
private val OLD_STYLE_VOLUME = Regex("""^(.*)\.([rz])(\d\d)$""")

private fun isSiblingVolume(archiveName: String, siblingName: String): Boolean {
    val archive = archiveName.lowercase(Locale.ROOT)
    val sibling = siblingName.lowercase(Locale.ROOT)
    if (archive == sibling) return false
    val archivePart = PART_VOLUME.matchEntire(archive)?.groupValues?.get(1)
    if (archivePart != null) {
        return PART_VOLUME.matchEntire(sibling)?.groupValues?.get(1) ==
            archivePart
    }
    val archiveNumbered =
        NUMBERED_VOLUME.matchEntire(archive)?.groupValues?.get(1)
    if (archiveNumbered != null) {
        return NUMBERED_VOLUME.matchEntire(sibling)?.groupValues?.get(1) ==
            archiveNumbered
    }
    val oldStyle = OLD_STYLE_VOLUME
    val archiveOld = oldStyle.matchEntire(archive)
    if (archiveOld != null) {
        val base = archiveOld.groupValues[1]
        val kind = archiveOld.groupValues[2]
        if (sibling == base + if (kind == "r") ".rar" else ".zip") {
            return true
        }
        val siblingOld = oldStyle.matchEntire(sibling)
        return siblingOld != null &&
            siblingOld.groupValues[1] == base &&
            siblingOld.groupValues[2] == kind
    }
    if (archive.endsWith(".rar") || archive.endsWith(".zip")) {
        val base = archive.dropLast(4)
        val kind = if (archive.endsWith(".rar")) "r" else "z"
        val siblingOld = oldStyle.matchEntire(sibling)
        return siblingOld != null &&
            siblingOld.groupValues[1] == base &&
            siblingOld.groupValues[2] == kind
    }
    return false
}

fun archiveOverwriteEntry(
    entries: List<ArchiveEntryInfo>,
    destination: File,
    archive: File
): ArchiveEntryInfo? {
    val protected = mutableSetOf(canonicalPath(archive).lowercase(Locale.ROOT))
    val parent = archive.parentFile
    if (parent != null) {
        parent.list()?.forEach { name ->
            if (isSiblingVolume(archive.name, name)) {
                protected += canonicalPath(File(parent, name))
                    .lowercase(Locale.ROOT)
            }
        }
    }
    val protectedNames = protected
        .mapTo(mutableSetOf()) { it.substringAfterLast('/') }
    return entries.firstOrNull { entry ->
        val normalized = entry.path.replace('\\', '/')
            .split('/')
            .filter { it.isNotEmpty() && it != "." }
            .joinToString("/")
        if (normalized.isEmpty()) return@firstOrNull false
        val baseName = normalized.substringAfterLast('/')
            .lowercase(Locale.ROOT)
        val target = File(destination, normalized)
        (baseName in protectedNames ||
            FileRepository.existsOrSymlink(target)) &&
            canonicalPath(target).lowercase(Locale.ROOT) in protected
    }
}

internal fun extractionEscapeEntry(
    entries: List<ArchiveEntryInfo>,
    destination: File,
    checkTarget: Boolean
): ArchiveEntryInfo? {
    val destinationCanon = canonicalPath(destination).lowercase(Locale.ROOT)
    val destinationPrefix = destinationCanon.trimEnd('/') + "/"
    val ancestorCanon = mutableMapOf<String, String>()
    fun escapes(file: File): Boolean {
        val canon = ancestorCanon.getOrPut(file.absolutePath) {
            canonicalPath(file).lowercase(Locale.ROOT)
        }
        return canon != destinationCanon &&
            !canon.startsWith(destinationPrefix)
    }
    for (entry in entries) {
        val normalized = entry.path.replace('\\', '/')
        if (normalized.split('/').all { it.isEmpty() || it == "." }) continue
        val target = File(destination, normalized)
        var ancestor = target.parentFile
        while (ancestor != null &&
            ancestor.absolutePath.length > destination.absolutePath.length
        ) {
            if (FileRepository.existsOrSymlink(ancestor) &&
                escapes(ancestor)
            ) {
                return entry
            }
            ancestor = ancestor.parentFile
        }
        if (checkTarget && FileRepository.existsOrSymlink(target) &&
            escapes(target)
        ) {
            return entry
        }
    }
    return null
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
        fun stat(pattern: Regex): Long? =
            pattern.findAll(result.output)
                .lastOrNull()?.groupValues?.get(1)?.toLongOrNull()
        val files = stat(TEST_FILES)
        val listing = if (files == null) {
            list(archive, password).getOrNull()
        } else {
            null
        }
        val detailLines = ArrayDeque<String>()
        for (line in result.output.lineSequence()) {
            if (line.isBlank()) continue
            if (detailLines.size == 12) detailLines.removeFirst()
            detailLines.addLast(line)
        }
        return TestReport(
            success = result.isSuccess,
            files = files
                ?: listing?.count { !it.isDirectory }?.toLong(),
            folders = stat(TEST_FOLDERS)
                ?: listing?.count { it.isDirectory }?.toLong(),
            size = stat(TEST_SIZE)
                ?: listing?.filter { !it.isDirectory && it.size >= 0 }
                    ?.sumOf { it.size },
            compressed = stat(TEST_COMPRESSED) ?: archive.length(),
            detail = detailLines.joinToString("\n")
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
        extractionEscapeEntry(
            listing, destination, overwrite == Overwrite.OVERWRITE
        )?.let { entry ->
            return Result.failure(
                IllegalStateException(
                    "Extraction would write outside the destination: " +
                        entry.path
                )
            )
        }
        if (overwrite == Overwrite.OVERWRITE) {
            archiveOverwriteEntry(listing, destination, archive)?.let { entry ->
                return Result.failure(
                    IllegalStateException(
                        "Extraction would overwrite the archive itself: " +
                            entry.path
                    )
                )
            }
        }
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
        val deduped = FileRepository.withoutDescendants(sources)
        if (format !in streamFormats &&
            FileRepository.existsOrSymlink(output)
        ) {
            return Result.failure(
                IllegalStateException("${output.name} already exists")
            )
        }
        if (format !in streamFormats &&
            splitMegabytes != null && splitMegabytes > 0
        ) {
            existingSplitVolume(output)?.let { volume ->
                return Result.failure(
                    IllegalStateException("${volume.name} already exists")
                )
            }
        }
        val outputPath = canonicalPath(output)
        if (deduped.any { source ->
                val sourcePath = canonicalPath(source)
                outputPath == sourcePath ||
                    outputPath.startsWith(sourcePath.trimEnd('/') + "/")
            }
        ) {
            return Result.failure(
                IllegalStateException("Archive would contain itself")
            )
        }
        if (format in streamFormats) {
            return createStream(
                deduped, output, format, level, password,
                splitMegabytes, deleteSources
            )
        }
        if (format == "tar" && !password.isNullOrEmpty()) {
            return Result.failure(
                IllegalStateException("tar does not support passwords")
            )
        }
        val result = runCreate(
            deduped, output, format, level, password,
            encryptHeaders, splitMegabytes
        )
        if (result.isSuccess ||
            (result.exitCode == 1 && outputWasWritten(output))
        ) {
            if (deleteSources && result.isSuccess) {
                deleteSourcesOrReport(deduped)?.let { return it }
            }
            return Result.success(firstVolume(output, splitMegabytes))
        }
        removePartialOutput(
            output, splitMegabytes != null && splitMegabytes > 0
        )
        return Result.failure(
            IllegalStateException(
                result.output.lineSequence().lastOrNull { it.isNotBlank() }
                    ?: "Archive creation failed"
            )
        )
    }

    private fun deleteSourcesOrReport(sources: List<File>): Result<File>? {
        val undeleted = FileRepository.withoutDescendants(sources)
            .filter { !FileRepository.deleteTree(it) }
        if (undeleted.isEmpty()) return null
        return Result.failure(
            IllegalStateException(
                "Archive created, but could not delete source: " +
                    undeleted.first().name
            )
        )
    }

    private fun firstVolume(output: File, splitMegabytes: Int?): File =
        if (splitMegabytes != null && splitMegabytes > 0) {
            File(output.absolutePath + ".001")
        } else {
            output
        }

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
            sources, tarFile, "tar", 0, null, false, null
        )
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
                false, splitMegabytes
            )
        }
        if (format != "zstd" && result.exitCode == 1) warned = true
        val written = result.isSuccess ||
            (format != "zstd" && result.exitCode == 1 &&
                outputWasWritten(finalOutput))
        if (!written) {
            tarFile.delete()
            removePartialOutput(
                finalOutput, splitMegabytes != null && splitMegabytes > 0
            )
            return Result.failure(
                IllegalStateException(
                    result.output.lineSequence().lastOrNull { it.isNotBlank() }
                        ?: "Archive creation failed"
                )
            )
        }
        tarFile.delete()
        if (deleteSources && !warned) {
            deleteSourcesOrReport(sources)?.let { return it }
        }
        return Result.success(firstVolume(finalOutput, splitMegabytes))
    }

    private fun existingSplitVolume(output: File): File? {
        val parent = output.parentFile ?: return null
        val prefix = output.name + "."
        return parent.list()?.firstOrNull { name ->
            name.startsWith(prefix) &&
                name.removePrefix(prefix).let { suffix ->
                    suffix.isNotEmpty() && suffix.all { it.isDigit() }
                }
        }?.let { File(parent, it) }
    }

    private fun outputWasWritten(output: File): Boolean =
        output.exists() || File(output.absolutePath + ".001").exists()

    internal fun removePartialOutput(output: File, splitRequested: Boolean) {
        output.delete()
        if (!splitRequested) return
        val parent = output.parentFile ?: return
        val prefix = output.name + "."
        parent.list()?.forEach { name ->
            val suffix = name.removePrefix(prefix)
            if (name.startsWith(prefix) &&
                suffix.isNotEmpty() && suffix.all { it.isDigit() }
            ) {
                File(parent, name).delete()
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
        splitMegabytes: Int?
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
        args += output.absolutePath
        sources.forEach { args += it.absolutePath }
        return SevenZip.run(args)
    }
}
