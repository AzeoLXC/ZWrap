package com.azeolxc.zwrap.data

import java.io.File
import android.system.Os
import android.system.OsConstants

object FileRepository {

    // java.nio.file needs API 26; Os.lstat works from API 21.
    private fun isSymlink(file: File): Boolean = runCatching {
        OsConstants.S_ISLNK(Os.lstat(file.absolutePath).st_mode)
    }.getOrDefault(false)

    /**
     * File.exists() follows links, so a broken symlink looks absent
     * and rename/copy/create would silently write through it.
     */
    fun existsOrSymlink(file: File): Boolean = file.exists() || isSymlink(file)

    private fun visibleChildCount(directory: File, showHidden: Boolean): Int? =
        directory.list()?.count { showHidden || !it.startsWith(".") }

    fun list(directory: File, showHidden: Boolean): List<FileEntry> {
        val children = directory.listFiles() ?: return emptyList()
        return children
            .filter { showHidden || !it.name.startsWith(".") }
            .map { child ->
                // Each File call stats again; ask once per child.
                val directory = child.isDirectory
                FileEntry(
                    file = child,
                    isDirectory = directory,
                    size = if (directory) 0L else child.length(),
                    modified = child.lastModified(),
                    childCount = if (directory) {
                        visibleChildCount(child, showHidden)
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
        // The hidden-files glob can surface "." and ".." on some
        // shells; never offer them as deletable entries.
        val name = path.trimEnd('/').substringAfterLast('/')
        if (name == "." || name == "..") return null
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
                val directory = child.isDirectory
                if (child.name.lowercase().contains(needle)) {
                    results += FileEntry(
                        file = child,
                        isDirectory = directory,
                        size = if (directory) 0L else child.length(),
                        modified = child.lastModified(),
                        childCount = if (directory) {
                            visibleChildCount(child, showHidden)
                        } else {
                            null
                        }
                    )
                    if (results.size >= limit) break
                }
                if (directory && !isSymlink(child)) {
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
        check(!existsOrSymlink(target)) { "Already exists: $name" }
        check(target.mkdirs()) { "Could not create folder" }
        target
    }

    fun createFile(parent: File, name: String): Result<File> = runCatching {
        val name = checkedName(name)
        val target = File(parent, name)
        check(!existsOrSymlink(target)) { "Already exists: $name" }
        check(target.createNewFile()) { "Could not create file" }
        target
    }

    fun rename(entry: FileEntry, newName: String): Result<File> = runCatching {
        val newName = checkedName(newName)
        // Renaming to the same name is a no-op, not a conflict with
        // the file itself.
        if (newName == entry.name) return@runCatching entry.file
        val target = File(entry.file.parentFile, newName)
        if (existsOrSymlink(target)) {
            // A case-only rename on a case-insensitive filesystem
            // (FAT/exFAT SD cards) resolves to the same file; allow
            // it only when the target really is the source, never
            // when a distinct file or link holds the name.
            val sameFile = newName.equals(entry.name, ignoreCase = true) &&
                !isSymlink(target) &&
                runCatching {
                    target.canonicalFile == entry.file.canonicalFile
                }.getOrDefault(false)
            check(sameFile) { "Already exists: $newName" }
        }
        check(entry.file.renameTo(target)) { "Rename failed" }
        target
    }

    /**
     * Deletes [file] and, for a real directory, its contents.
     * A symlink is deleted as a link only: following it would erase
     * the target folder, which the user never selected.
     */
    fun deleteTree(file: File): Boolean {
        if (!isSymlink(file) && file.isDirectory) {
            val children = file.listFiles() ?: return false
            var ok = true
            for (child in children) {
                if (!deleteTree(child)) ok = false
            }
            if (!ok) return false
        }
        return file.delete()
    }

    fun delete(entries: Collection<FileEntry>): Result<Int> = runCatching {
        var deleted = 0
        for (entry in entries) {
            if (deleteTree(entry.file)) deleted++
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
        // Validate the whole batch before mutating anything, so a
        // conflict on a later item cannot leave earlier items
        // already moved with the operation reported as failed.
        val targets = mutableSetOf<String>()
        for (entry in entries) {
            val target = File(destination, entry.name)
            check(targets.add(target.absolutePath)) {
                "Duplicate name: ${entry.name}"
            }
            check(!existsOrSymlink(target)) { "Already exists: ${entry.name}" }
            check(
                destination.absolutePath != entry.file.absolutePath &&
                    !destination.absolutePath.startsWith(entry.file.absolutePath + "/")
            ) { "Cannot move a folder into itself" }
        }
        var done = 0
        for (entry in entries) {
            val target = File(destination, entry.name)
            if (move && entry.file.renameTo(target)) {
                done++
                continue
            }
            try {
                copyRecursively(entry.file, target)
            } catch (error: Throwable) {
                deleteTree(target)
                throw error
            }
            if (move) {
                check(deleteTree(entry.file)) {
                    "Copied but could not remove source: ${entry.name}"
                }
            }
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
            // A null listing means unreadable, not empty. Treating it
            // as empty would let a move delete the real contents.
            val children = source.listFiles()
            check(children != null) { "Could not read folder: ${source.name}" }
            children.forEach { child ->
                copyRecursively(child, File(target, child.name))
            }
        } else {
            source.inputStream().use { input ->
                target.outputStream().use { output ->
                    input.copyTo(output, bufferSize = 128 * 1024)
                }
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
                val directory = child.isDirectory
                if (directory && !isSymlink(child)) {
                    stack.add(child)
                } else if (!directory) {
                    total += child.length()
                }
            }
        }
        return total
    }
}
