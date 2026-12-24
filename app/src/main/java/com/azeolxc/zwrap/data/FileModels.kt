package com.azeolxc.zwrap.data

import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class FileEntry(
    val file: File,
    val isDirectory: Boolean,
    val size: Long,
    val modified: Long,
    val childCount: Int?
) {
    val name: String get() = file.name
    val extension: String
        get() = if (isDirectory) "" else file.extension.uppercase(Locale.ROOT)
}

enum class SortMode { NAME, SIZE, DATE, TYPE }

enum class ViewMode { DETAILED, COMPACT, GRID }

fun sortEntries(
    entries: List<FileEntry>,
    mode: SortMode,
    descending: Boolean
): List<FileEntry> {
    val comparator = when (mode) {
        SortMode.NAME -> compareBy<FileEntry> { it.name.lowercase(Locale.ROOT) }
        SortMode.SIZE -> compareBy<FileEntry> { it.size }
            .thenBy { it.name.lowercase(Locale.ROOT) }
        SortMode.DATE -> compareBy<FileEntry> { it.modified }
            .thenBy { it.name.lowercase(Locale.ROOT) }
        SortMode.TYPE -> compareBy<FileEntry> { it.extension }
            .thenBy { it.name.lowercase(Locale.ROOT) }
    }
    // Folders always stay on top, like the reference layout, whichever
    // direction the files themselves are sorted in.
    val folders = entries.filter { it.isDirectory }
    val files = entries.filterNot { it.isDirectory }
    val sortedFolders = folders.sortedWith(comparator)
    val sortedFiles = files.sortedWith(comparator)
    return if (descending) {
        sortedFolders.reversed() + sortedFiles.reversed()
    } else {
        sortedFolders + sortedFiles
    }
}

fun breadcrumbSegments(path: String): List<Pair<String, String>> {
    val clean = path.trimEnd('/')
    if (clean.isEmpty()) return listOf("/" to "/")
    val parts = clean.split('/').filter { it.isNotEmpty() }
    val segments = mutableListOf("/" to "/")
    var current = ""
    for (part in parts) {
        current += "/$part"
        segments += part to current
    }
    return segments
}

fun formatSize(bytes: Long): String {
    if (bytes < 0) return "-"
    if (bytes < 1024) return "$bytes B"
    val units = arrayOf("KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var unit = -1
    while (value >= 1024 && unit < units.lastIndex) {
        value /= 1024
        unit++
    }
    return String.format(Locale.US, "%.1f %s", value, units[unit])
}

private val dateFormat = SimpleDateFormat("dd MMM yyyy HH:mm", Locale.getDefault())

fun formatDate(millis: Long): String =
    if (millis <= 0) "-" else dateFormat.format(Date(millis))
