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
    val keyed = entries.map {
        Triple(
            it,
            it.name.lowercase(Locale.ROOT),
            if (mode == SortMode.TYPE) it.extension else ""
        )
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
    val (folderKeyed, fileKeyed) = keyed.partition { it.first.isDirectory }
    val folders = folderKeyed.sortedWith(comparator)
    val files = fileKeyed.sortedWith(comparator)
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

private val FORMAT_UNITS = arrayOf("KB", "MB", "GB", "TB")

fun formatSize(bytes: Long): String {
    if (bytes < 0) return "-"
    if (bytes < 1024) return "$bytes B"
    var value = bytes.toDouble()
    var unit = -1
    while (value >= 1024 && unit < FORMAT_UNITS.lastIndex) {
        value /= 1024
        unit++
    }
    return String.format(Locale.US, "%.1f %s", value, FORMAT_UNITS[unit])
}

private val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())

fun formatDate(millis: Long): String =
    if (millis <= 0) {
        "-"
    } else {
        synchronized(dateFormat) { dateFormat.format(Date(millis)) }
    }
