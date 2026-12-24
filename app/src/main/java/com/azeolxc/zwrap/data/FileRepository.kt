package com.azeolxc.zwrap.data

import java.io.File

object FileRepository {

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
                if (child.isDirectory) stack.add(child)
            }
        }
        return results
    }

    fun createFolder(parent: File, name: String): Result<File> = runCatching {
        val target = File(parent, name)
        check(!target.exists()) { "Already exists: $name" }
        check(target.mkdirs()) { "Could not create folder" }
        target
    }

    fun createFile(parent: File, name: String): Result<File> = runCatching {
        val target = File(parent, name)
        check(!target.exists()) { "Already exists: $name" }
        check(target.createNewFile()) { "Could not create file" }
        target
    }

    fun rename(entry: FileEntry, newName: String): Result<File> = runCatching {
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
            copyRecursively(entry.file, target)
            if (move) entry.file.deleteRecursively()
            done++
        }
        done
    }

    private fun copyRecursively(source: File, target: File) {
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
                if (child.isDirectory) stack.add(child) else total += child.length()
            }
        }
        return total
    }
}
