package com.azeolxc.zwrap.data

import android.content.Context
import android.os.Build
import android.os.Environment
import android.os.storage.StorageManager
import java.io.File

private val VOLUME_UUID = Regex("[0-9A-Fa-f]{4}-[0-9A-Fa-f]{4}")

data class StorageVolumeInfo(
    val label: String,
    val path: String,
    val isRemovable: Boolean,
    val isPrimary: Boolean,
    val freeBytes: Long,
    val totalBytes: Long
)

fun dedupeVolumes(volumes: List<StorageVolumeInfo>): List<StorageVolumeInfo> {
    val seen = mutableSetOf<String>()
    return volumes.filter { volume ->
        val trimmed = volume.path.trimEnd('/')
        val key = if (volume.isRemovable) {
            "removable:" + trimmed.substringAfterLast('/')
        } else {
            trimmed.ifEmpty { "/" }
        }
        seen.add(key)
    }
}

fun listStorageVolumes(context: Context): List<StorageVolumeInfo> {
    val storageManager =
        context.getSystemService(Context.STORAGE_SERVICE) as StorageManager
    val volumes = mutableListOf<StorageVolumeInfo>()

    val primaryRoot = Environment.getExternalStorageDirectory()
    volumes += volumeInfo(
        label = "Device storage",
        root = primaryRoot,
        isRemovable = false,
        isPrimary = true
    )

    val roots = linkedSetOf<String>()
    context.getExternalFilesDirs(null).forEach { dir ->
        if (dir != null) {
            var root = dir
            repeat(4) { root = root.parentFile ?: root }
            roots += root.absolutePath
        }
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        storageManager.storageVolumes.forEach { volume ->
            volume.directory?.let { roots += it.absolutePath }
        }
    }

    for (rootPath in roots) {
        if (rootPath == primaryRoot.absolutePath) continue
        val root = File(rootPath)
        val volume = runCatching { storageManager.getStorageVolume(root) }.getOrNull()
        val description = volume?.getDescription(context)?.takeIf { it.isNotBlank() }
        val label = when {
            description != null && description != "External" &&
                !description.matches(VOLUME_UUID) ->
                description
            rootPath.startsWith("/mnt/media_rw/") -> "USB drive"
            else -> "SD card"
        }
        volumes += volumeInfo(
            label = label,
            root = root,
            isRemovable = volume?.isRemovable ?: true,
            isPrimary = false
        )
    }

    return dedupeVolumes(volumes)
}

private fun volumeInfo(
    label: String,
    root: File,
    isRemovable: Boolean,
    isPrimary: Boolean
): StorageVolumeInfo = StorageVolumeInfo(
    label = label,
    path = root.absolutePath,
    isRemovable = isRemovable,
    isPrimary = isPrimary,
    freeBytes = runCatching { root.freeSpace }.getOrDefault(0L),
    totalBytes = runCatching { root.totalSpace }.getOrDefault(0L)
)

fun hasAllFilesAccess(): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.R ||
        Environment.isExternalStorageManager()
