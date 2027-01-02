package com.azeolxc.zwrap.data

import android.content.Context
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.os.Build
import java.io.File
import java.security.MessageDigest
import java.util.Locale

data class InfoRow(val label: String, val value: String)

private val SIZE_UNITS = arrayOf("KB", "MB", "GB", "TB")

fun formatSizeExact(bytes: Long): String {
    if (bytes < 0) return "-"
    if (bytes < 1024) return "$bytes B"
    var value = bytes.toDouble()
    var unit = -1
    while (value >= 1024 && unit < SIZE_UNITS.lastIndex) {
        value /= 1024
        unit++
    }
    return String.format(Locale.US, "%.2f%s (%dB)", value, SIZE_UNITS[unit], bytes)
}

fun md5Of(file: File, isCancelled: () -> Boolean = { false }): String? {
    val regular = try {
        android.system.OsConstants.S_ISREG(
            android.system.Os.stat(file.absolutePath).st_mode
        )
    } catch (error: android.system.ErrnoException) {
        false
    } catch (error: Throwable) {
        file.isFile
    }
    if (!regular) return null
    return runCatching {
        val digest = MessageDigest.getInstance("MD5")
        file.inputStream().use { input ->
            val buffer = ByteArray(128 * 1024)
            while (true) {
                if (isCancelled()) return@runCatching null
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        digest.digest().joinToString("") { "%02x".format(it) }
    }.getOrNull()
}

private val AUDIO_EXTENSIONS = setOf(
    "mp3", "m4a", "aac", "flac", "ogg", "opus", "wav", "wma", "amr"
)
private val IMAGE_EXTENSIONS = setOf(
    "png", "jpg", "jpeg", "webp", "gif", "bmp", "heic", "heif", "avif"
)

fun detailedInfo(
    context: Context,
    entry: FileEntry,
    isCancelled: () -> Boolean = { false }
): List<InfoRow> {
    val rows = mutableListOf<InfoRow>()
    val file = entry.file
    if (entry.isDirectory) {
        var count = 0L
        var size = 0L
        var incomplete = false
        val stack = ArrayDeque<File>()
        stack.addLast(file)
        while (stack.isNotEmpty() && !isCancelled()) {
            val dir = stack.removeLast()
            val children = dir.listFiles()
            if (children == null) {
                incomplete = true
                continue
            }
            children.forEach { child ->
                val stat = runCatching {
                    android.system.Os.lstat(child.absolutePath)
                }.getOrNull() ?: return@forEach
                when {
                    android.system.OsConstants.S_ISDIR(stat.st_mode) ->
                        stack.addLast(child)
                    android.system.OsConstants.S_ISREG(stat.st_mode) -> {
                        count++
                        size += stat.st_size
                    }
                    else -> count++
                }
            }
        }
        rows += InfoRow("File count", count.toString())
        rows += InfoRow("Size", formatSizeExact(size))
        if (incomplete) {
            rows += InfoRow("Note", "Some folders could not be read")
        }
        return rows
    }
    rows += InfoRow("Size", formatSizeExact(entry.size))
    md5Of(file, isCancelled)?.let { rows += InfoRow("MD5", it) }
    val ext = entry.extension.lowercase(java.util.Locale.ROOT)
    when {
        ext == "apk" -> apkInfo(context, file, rows)
        isArchive(file) -> archiveInfo(file, ext, rows)
        ext in AUDIO_EXTENSIONS -> audioInfo(file, rows)
        ext in IMAGE_EXTENSIONS -> imageInfo(file, rows)
    }
    return rows
}

private fun apkInfo(context: Context, file: File, rows: MutableList<InfoRow>) {
    val info = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageArchiveInfo(
                file.absolutePath,
                android.content.pm.PackageManager.PackageInfoFlags.of(0)
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageArchiveInfo(file.absolutePath, 0)
        }
    }.getOrNull() ?: return
    rows += InfoRow("Package", info.packageName)
    info.versionName?.let { rows += InfoRow("Version", it) }
    val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        info.longVersionCode
    } else {
        @Suppress("DEPRECATION")
        info.versionCode.toLong()
    }
    rows += InfoRow("Version code", code.toString())
    info.applicationInfo?.minSdkVersion?.takeIf { it > 0 }?.let {
        rows += InfoRow("SDK", "API $it+")
    }
}

private fun archiveInfo(file: File, ext: String, rows: MutableList<InfoRow>) {
    rows += InfoRow("Type", ext)
    val entries = ArchiveEngine.list(file, null).getOrNull() ?: return
    val files = entries.filter { !it.isDirectory }
    val contentSize = files.filter { it.size >= 0 }.sumOf { it.size }
    rows += InfoRow("File count", files.size.toString())
    rows += InfoRow("Content size", formatSizeExact(contentSize))
    if (contentSize > 0) {
        val ratio = file.length() * 100 / contentSize
        rows += InfoRow("Compression ratio", "$ratio%")
    }
}

private fun audioInfo(file: File, rows: MutableList<InfoRow>) {
    val retriever = runCatching { MediaMetadataRetriever() }.getOrNull()
        ?: return
    runCatching {
        retriever.setDataSource(file.absolutePath)
        retriever.extractMetadata(
            MediaMetadataRetriever.METADATA_KEY_DURATION
        )?.toLongOrNull()?.let { ms ->
            val totalSeconds = ms / 1000
            rows += InfoRow(
                "Duration",
                String.format(
                    Locale.US, "%02d:%02d",
                    totalSeconds / 60, totalSeconds % 60
                )
            )
        }
        retriever.extractMetadata(
            MediaMetadataRetriever.METADATA_KEY_TITLE
        )?.takeIf { it.isNotBlank() }?.let { rows += InfoRow("Title", it) }
        rows += InfoRow(
            "Artist",
            retriever.extractMetadata(
                MediaMetadataRetriever.METADATA_KEY_ARTIST
            )?.takeIf { it.isNotBlank() } ?: "None"
        )
        retriever.extractMetadata(
            MediaMetadataRetriever.METADATA_KEY_BITRATE
        )?.let { rows += InfoRow("Bitrate", it) }
    }
    runCatching { retriever.release() }
}

private fun imageInfo(file: File, rows: MutableList<InfoRow>) {
    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, options)
    if (options.outWidth > 0 && options.outHeight > 0) {
        rows += InfoRow(
            "Resolution", "${options.outWidth}x${options.outHeight}"
        )
    }
}
