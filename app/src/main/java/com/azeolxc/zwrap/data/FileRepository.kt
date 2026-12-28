package com.azeolxc.zwrap.data

import java.io.File
import android.system.Os
import android.system.OsConstants

object FileRepository {

    // java.nio.file needs API 26; Os.lstat works from API 21.
    private fun isSymlink(file: File): Boolean = runCatching {
        OsConstants.S_ISLNK(Os.lstat(file.absolutePath).st_mode)
    }.getOrDefault(false)

    fun list(directory: File, showHidden: Boolean): List<FileEntry> {
        val children = directory.listFiles() ?: return emptyList()
        return children
            .filter { showHidden || !it.name.startsWith(".") }
            .map { child ->
                FileEntry(
                    file = child,
                    isDirectory = child.isDirectory,
                    size = if (child.isDirectory) 0L else child.length(),
                    modified = child.lastModified(),
                    childCount = if (child.isDirectory) {
                        child.list()?.size
                    } else {
                        null
                    }
                )
            }
    }

    // Root browsing cannot use File.listFiles() outside shared storage:
    // the app process has no permission there even after su grants root,
    // because the grant belongs to the su child, not to this process.
    // Listing therefore runs stat inside su and parses its output.
    fun listRoot(directory: File, showHidden: Boolean): List<FileEntry> {
        val quoted = "'" + directory.absolutePath.replace("'", "'\\''") + "'"
        val globs = if (showHidden) "$quoted/* $quoted/.[!.]*" else "$quoted/*"
        val script = "for f in $globs; do " +
            "[ -e \"\$f\" ] || [ -L \"\$f\" ] || continue; " +
            "stat -c '%F|%s|%Y|%n' \"\$f\"; done"
        val process = runCatching {
            ProcessBuilder("su", "-c", script).redirectErrorStream(true).start()
        }.getOrNull() ?: return emptyList()
        val output = process.inputStream.bufferedReader().readText()
        process.waitFor()
        return output.lineSequence()
            .mapNotNull { parseRootStatLine(it) }
            .toList()
    }

    fun parseRootStatLine(line: String): FileEntry? {
        val parts = line.split("|", limit = 4)
        if (parts.size < 4) return null
        val (type, size, modified, path) = parts
        if (path.isBlank()) return null
        val isDirectory = type.contains("directory")
        return FileEntry(
            file = File(path),
            isDirectory = isDirectory,
            size = if (isDirectory) 0L else size.toLongOrNull() ?: 0L,
            modified = (modified.toLongOrNull() ?: 0L) * 1000L,
            childCount = null
        )
    }

    fun search(root: File, query: String, showHidden: Boolean, limit: Int = 500): List<FileEntry> {
        if (query.isBlank()) return emptyList()
        val needle = query.lowercase()
        val results = mutableListOf<FileEntry>()
        val stack = ArrayDeque<File>()
        stack.add(root)
        while (stack.isNotEmpty() && results.size < limit) {
            val dir = stack.removeLast()
            val children = dir.listFiles() ?: continue
            for (child in children) {
                if (!showHidden && child.name.startsWith(".")) continue
                if (child.name.lowercase().contains(needle)) {
                    results += FileEntry(
                        file = child,
                        isDirectory = child.isDirectory,
                        size = if (child.isDirectory) 0L else child.length(),
                        modified = child.lastModified(),
                        childCount = if (child.isDirectory) child.list()?.size else null
                    )
                    if (results.size >= limit) break
                }
                if (child.isDirectory && !isSymlink(child)) {
                    stack.add(child)
                }
            }
        }
        return results
    }

    private fun checkedName(name: String): String {
        val clean = name.trim()
        check(clean.isNotEmpty() && clean != "." && clean != ".." &&
            !clean.contains('/') && !clean.contains('\\')) {
            "Invalid name: $name"
        }
        return clean
    }

    fun createFolder(parent: File, name: String): Result<File> = runCatching {
        val name = checkedName(name)
        val target = File(parent, name)
        check(!target.exists()) { "Already exists: $name" }
        check(target.mkdirs()) { "Could not create folder" }
        target
    }

    fun createFile(parent: File, name: String): Result<File> = runCatching {
        val name = checkedName(name)
        val target = File(parent, name)
        check(!target.exists()) { "Already exists: $name" }
        check(target.createNewFile()) { "Could not create file" }
        target
    }

    fun rename(entry: FileEntry, newName: String): Result<File> = runCatching {
        val newName = checkedName(newName)
        val target = File(entry.file.parentFile, newName)
        check(!target.exists()) { "Already exists: $newName" }
        check(entry.file.renameTo(target)) { "Rename failed" }
        target
    }

    fun delete(entries: Collection<FileEntry>): Result<Int> = runCatching {
        var deleted = 0
        for (entry in entries) {
            if (entry.file.deleteRecursively()) deleted++
        }
        check(deleted == entries.size) { "Deleted $deleted of ${entries.size}" }
        deleted
    }

    /**
     * Copies or moves [entries] into [destination]. Existing files are
     * never overwritten silently; the caller gets the conflict back.
     */
    fun transfer(
        entries: Collection<FileEntry>,
        destination: File,
        move: Boolean
    ): Result<Int> = runCatching {
        var done = 0
        for (entry in entries) {
            val target = File(destination, entry.name)
            check(!target.exists()) { "Already exists: ${entry.name}" }
            check(
                !destination.absolutePath.startsWith(entry.file.absolutePath + "/")
            ) { "Cannot move a folder into itself" }
            if (move && entry.file.renameTo(target)) {
                done++
                continue
            }
            try {
                copyRecursively(entry.file, target)
            } catch (error: Throwable) {
                target.deleteRecursively()
                throw error
            }
            if (move) entry.file.deleteRecursively()
            done++
        }
        done
    }

    private fun copyRecursively(source: File, target: File) {
        check(!isSymlink(source)) {
            "Symbolic links are not copied: ${source.name}"
        }
        if (source.isDirectory) {
            check(target.mkdirs() || target.isDirectory) { "Could not create ${target.name}" }
            source.listFiles()?.forEach { child ->
                copyRecursively(child, File(target, child.name))
            }
        } else {
            source.inputStream().use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
            }
            target.setLastModified(source.lastModified())
        }
    }

    fun folderSize(file: File): Long {
        if (!file.isDirectory) return file.length()
        var total = 0L
        val stack = ArrayDeque<File>()
        stack.add(file)
        while (stack.isNotEmpty()) {
            val current = stack.removeLast()
            current.listFiles()?.forEach { child ->
                if (child.isDirectory &&
                    !isSymlink(child)
                ) {
                    stack.add(child)
                } else if (!child.isDirectory) {
                    total += child.length()
                }
            }
        }
        return total
    }
}
