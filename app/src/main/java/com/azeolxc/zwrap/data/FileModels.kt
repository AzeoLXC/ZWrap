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
    // Sort keys are computed once per entry, not per comparison;
    // the extension getter allocates an uppercase copy per call.
    val keyed = entries.map {
        Triple(it, it.name.lowercase(Locale.ROOT), it.extension)
    }
    val comparator = when (mode) {
        SortMode.NAME -> compareBy<Triple<FileEntry, String, String>> { it.second }
        SortMode.SIZE -> compareBy<Triple<FileEntry, String, String>> { it.first.size }
            .thenBy { it.second }
        SortMode.DATE -> compareBy<Triple<FileEntry, String, String>> { it.first.modified }
            .thenBy { it.second }
        SortMode.TYPE -> compareBy<Triple<FileEntry, String, String>> { it.third }
            .thenBy { it.second }
    }
    // Folders always stay on top, like the reference layout, whichever
    // direction the files themselves are sorted in.
    val folders = keyed.filter { it.first.isDirectory }.sortedWith(comparator)
    val files = keyed.filterNot { it.first.isDirectory }.sortedWith(comparator)
    val ordered = if (descending) {
        folders.reversed() + files.reversed()
    } else {
        folders + files
    }
    return ordered.map { it.first }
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

// SimpleDateFormat is not thread-safe and java.time needs API 26,
// so format under a lock to stay safe on minSdk 24.
private val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())

fun formatDate(millis: Long): String =
    if (millis <= 0) {
        "-"
    } else {
        synchronized(dateFormat) { dateFormat.format(Date(millis)) }
    }
