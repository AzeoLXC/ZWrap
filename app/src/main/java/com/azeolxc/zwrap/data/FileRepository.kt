package com.azeolxc.zwrap.data

import android.os.Build
import android.system.ErrnoException
import android.system.Os
import android.system.OsConstants
import android.system.StructStat
import java.io.File
import java.util.Locale

internal fun canonicalPath(file: File): String =
    runCatching { file.canonicalPath }.getOrDefault(file.absolutePath)

object FileRepository {

    private fun isSymlink(file: File): Boolean = runCatching {
        OsConstants.S_ISLNK(Os.lstat(file.absolutePath).st_mode)
    }.getOrDefault(false)

    fun existsOrSymlink(file: File): Boolean = try {
        Os.lstat(file.absolutePath)
        true
    } catch (error: ErrnoException) {
        false
    } catch (error: Throwable) {
        file.exists() || isSymlink(file)
    }

    fun withoutDescendants(files: List<File>): List<File> {
        val paths = files.map { it.absolutePath }
        val keptPaths = mutableSetOf<String>()
        val ancestors = ArrayDeque<Pair<String, String>>()
        val ordered = paths
            .map { it to it.replace('/', '\u0000') }
            .sortedBy { it.second }
        for ((path, _) in ordered) {
            while (ancestors.isNotEmpty()) {
                val (ancestor, prefix) = ancestors.last()
                if (path == ancestor || path.startsWith(prefix)) {
                    break
                }
                ancestors.removeLast()
            }
            if (ancestors.isEmpty()) {
                keptPaths += path
                ancestors.addLast(path to path.trimEnd('/') + "/")
            }
        }
        val emitted = mutableSetOf<String>()
        return files.indices
            .sortedBy { paths[it].length }
            .filter { paths[it] in keptPaths && emitted.add(paths[it]) }
            .map { files[it] }
    }

    private fun visibleChildCount(directory: File, showHidden: Boolean): Int? =
        directory.list()?.count { showHidden || !it.startsWith(".") }

    private fun statModifiedMillis(stat: StructStat): Long =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            stat.st_mtim.tv_sec * 1000L + stat.st_mtim.tv_nsec / 1_000_000L
        } else {
            stat.st_mtime * 1000L
        }

    private fun entryFor(child: File, showHidden: Boolean): FileEntry {
        try {
            val stat = Os.stat(child.absolutePath)
            val directory = OsConstants.S_ISDIR(stat.st_mode)
            return FileEntry(
                file = child,
                isDirectory = directory,
                size = if (directory) 0L else stat.st_size,
                modified = statModifiedMillis(stat),
                childCount = if (directory) {
                    visibleChildCount(child, showHidden)
                } else {
                    null
                }
            )
        } catch (error: ErrnoException) {
            return FileEntry(child, false, 0L, 0L, null)
        } catch (error: Throwable) {
            val directory = child.isDirectory
            return FileEntry(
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

    fun list(directory: File, showHidden: Boolean): List<FileEntry> {
        val children = directory.listFiles() ?: return emptyList()
        return children
            .filter { showHidden || !it.name.startsWith(".") }
            .map { child -> entryFor(child, showHidden) }
    }

    fun listRoot(directory: File, showHidden: Boolean): List<FileEntry> {
        val quoted = "'" + directory.absolutePath.replace("'", "'\\''") + "'"
        val globs = if (showHidden) {
            "$quoted/* $quoted/.[!.]* $quoted/..?*"
        } else {
            "$quoted/*"
        }
        val script = "for f in $globs; do " +
            "[ -e \"\$f\" ] || [ -L \"\$f\" ] || continue; " +
            "stat -c '%F|%s|%Y|%n' \"\$f\"; done"
        val process = runCatching {
            ProcessBuilder("su", "-c", script).redirectErrorStream(true).start()
        }.getOrNull() ?: return emptyList()
        val output = process.inputStream.bufferedReader().use { it.readText() }
        process.waitFor()
        return output.lineSequence()
            .mapNotNull { parseRootStatLine(directory, it) }
            .toList()
    }

    fun parseRootStatLine(directory: File, line: String): FileEntry? {
        val parts = line.split("|", limit = 4)
        if (parts.size < 4) return null
        val (type, size, modified, path) = parts
        if (path.isBlank()) return null
        if (File(path).parent != directory.absolutePath) return null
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

    fun search(
        root: File,
        query: String,
        showHidden: Boolean,
        limit: Int = 500,
        filter: (File, Boolean) -> Boolean = { _, _ -> true },
        isCancelled: () -> Boolean = { false }
    ): List<FileEntry> {
        if (query.isBlank()) return emptyList()
        val results = mutableListOf<FileEntry>()
        val stack = ArrayDeque<File>()
        stack.add(root)
        while (stack.isNotEmpty() && results.size < limit && !isCancelled()) {
            val dir = stack.removeLast()
            val children = dir.listFiles() ?: continue
            for (child in children) {
                if (!showHidden && child.name.startsWith(".")) continue
                var directory = false
                var size = 0L
                var modified = 0L
                var symlink = false
                try {
                    val lstat = Os.lstat(child.absolutePath)
                    if (OsConstants.S_ISLNK(lstat.st_mode)) {
                        symlink = true
                        try {
                            val stat = Os.stat(child.absolutePath)
                            directory = OsConstants.S_ISDIR(stat.st_mode)
                            size = stat.st_size
                            modified = statModifiedMillis(stat)
                        } catch (error: ErrnoException) {
                            size = 0L
                        }
                    } else {
                        directory = OsConstants.S_ISDIR(lstat.st_mode)
                        size = lstat.st_size
                        modified = statModifiedMillis(lstat)
                    }
                } catch (error: ErrnoException) {
                    size = 0L
                } catch (error: Throwable) {
                    directory = child.isDirectory
                    size = child.length()
                    modified = child.lastModified()
                    symlink = isSymlink(child)
                }
                if (child.name.contains(query, ignoreCase = true) &&
                    filter(child, directory)
                ) {
                    results += FileEntry(
                        file = child,
                        isDirectory = directory,
                        size = if (directory) 0L else size,
                        modified = modified,
                        childCount = if (directory) {
                            visibleChildCount(child, showHidden)
                        } else {
                            null
                        }
                    )
                    if (results.size >= limit) break
                }
                if (directory && !symlink) {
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
        if (newName == entry.name) return@runCatching entry.file
        val newName = checkedName(newName)
        val target = File(entry.file.parentFile, newName)
        if (existsOrSymlink(target)) {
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

    fun deleteTree(file: File): Boolean {
        val directory = try {
            OsConstants.S_ISDIR(Os.lstat(file.absolutePath).st_mode)
        } catch (error: ErrnoException) {
            return file.delete()
        } catch (error: Throwable) {
            !isSymlink(file) && file.isDirectory
        }
        if (directory) {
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
        val targets = withoutDescendants(entries.map { it.file })
        var deleted = 0
        for (target in targets) {
            if (deleteTree(target)) deleted++
        }
        check(deleted == targets.size) { "Deleted $deleted of ${targets.size}" }
        deleted
    }

    fun transfer(
        entries: Collection<FileEntry>,
        destination: File,
        move: Boolean
    ): Result<Int> = runCatching {
        val keptPaths = withoutDescendants(entries.map { it.file })
            .map { it.absolutePath }
            .toSet()
        val batch = entries
            .filter { it.file.absolutePath in keptPaths }
            .distinctBy { it.file.absolutePath }
        val destinationPath = canonicalPath(destination)
        val targets = mutableSetOf<String>()
        for (entry in batch) {
            val target = File(destination, entry.name)
            check(targets.add(target.absolutePath.lowercase(Locale.ROOT))) {
                "Duplicate name: ${entry.name}"
            }
            check(!existsOrSymlink(target)) { "Already exists: ${entry.name}" }
            val sourcePath = canonicalPath(entry.file)
            check(
                destinationPath != sourcePath &&
                    !destinationPath.startsWith(sourcePath.trimEnd('/') + "/")
            ) { "Cannot move a folder into itself" }
        }
        val buffer = ByteArray(128 * 1024)
        var done = 0
        for (entry in batch) {
            val target = File(destination, entry.name)
            if (move && entry.file.renameTo(target)) {
                done++
                continue
            }
            try {
                copyRecursively(entry.file, target, buffer)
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

    private fun copyRecursively(source: File, target: File, buffer: ByteArray) {
        check(!existsOrSymlink(target)) { "Already exists: ${target.name}" }
        val stat = try {
            Os.lstat(source.absolutePath)
        } catch (error: ErrnoException) {
            throw IllegalStateException("Could not read: ${source.name}")
        } catch (error: Throwable) {
            null
        }
        val mode = stat?.st_mode
        if (mode != null) {
            check(!OsConstants.S_ISLNK(mode)) {
                "Symbolic links are not copied: ${source.name}"
            }
        } else {
            check(!isSymlink(source)) {
                "Symbolic links are not copied: ${source.name}"
            }
        }
        val directory = if (mode != null) {
            OsConstants.S_ISDIR(mode)
        } else {
            source.isDirectory
        }
        if (directory) {
            check(target.mkdir() || target.isDirectory) { "Could not create ${target.name}" }
            val children = source.listFiles()
            check(children != null) { "Could not read folder: ${source.name}" }
            children.forEach { child ->
                copyRecursively(child, File(target, child.name), buffer)
            }
        } else {
            val regular = if (mode != null) {
                OsConstants.S_ISREG(mode)
            } else {
                source.isFile
            }
            check(regular) { "Not a regular file: ${source.name}" }
            source.inputStream().use { input ->
                target.outputStream().use { output ->
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                    }
                }
            }
            target.setLastModified(
                stat?.let { statModifiedMillis(it) } ?: source.lastModified()
            )
        }
    }
}
