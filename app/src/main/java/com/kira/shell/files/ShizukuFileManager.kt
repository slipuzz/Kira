package com.kira.shell.files

import com.kira.shell.shizuku.ShizukuShell
import com.kira.shell.shizuku.ShizukuShell.shQuote

data class ShizukuFileEntry(
    val name: String,
    val path: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
) {
    val displaySize: String
        get() = if (isDirectory) "Folder" else formatSize(sizeBytes)

    private fun formatSize(size: Long): String {
        if (size < 1024) return "$size B"
        val kib = size / 1024.0
        if (kib < 1024) return "%.1f KB".format(kib)
        val mib = kib / 1024.0
        if (mib < 1024) return "%.1f MB".format(mib)
        return "%.1f GB".format(mib / 1024.0)
    }
}

object ShizukuFileManager {
    const val ANDROID_DATA_ROOT = "/sdcard/Android/data"
    const val ANDROID_OBB_ROOT = "/sdcard/Android/obb"

    suspend fun listDirectory(directory: String): List<ShizukuFileEntry> {
        val normalized = directory.trim().trimEnd('/').ifBlank { "/" }
        val listing = ShizukuShell.run("ls -A1 ${shQuote(normalized)} 2>/dev/null")
        if (!listing.isSuccess && listing.stdout.isBlank()) return emptyList()

        val names = listing.stdout
            .lineSequence()
            .map { it.trimEnd('\r') }
            .filter { it.isNotBlank() && it != "." && it != ".." }
            .toList()

        return names.map { name ->
            val path = joinPath(normalized, name)
            val directoryFlag = ShizukuShell.run("test -d ${shQuote(path)}")
            val size = if (directoryFlag.isSuccess) {
                0L
            } else {
                val stat = ShizukuShell.run("stat -c %s ${shQuote(path)} 2>/dev/null")
                stat.stdout.trim().toLongOrNull() ?: 0L
            }
            ShizukuFileEntry(
                name = name,
                path = path,
                isDirectory = directoryFlag.isSuccess,
                sizeBytes = size,
            )
        }.sortedWith(compareByDescending<ShizukuFileEntry> { it.isDirectory }.thenBy { it.name.lowercase() })
    }

    suspend fun copy(sourcePath: String, destinationPath: String): ShizukuShell.ShellResult {
        if (sourcePath.isBlank() || destinationPath.isBlank()) {
            return ShizukuShell.ShellResult("", "Source and destination are required.", -1)
        }
        val sourceIsDirectory = ShizukuShell.run("test -d ${shQuote(sourcePath)}").isSuccess
        val command = if (sourceIsDirectory) {
            "cp -r ${shQuote(sourcePath)} ${shQuote(destinationPath)}"
        } else {
            "cp ${shQuote(sourcePath)} ${shQuote(destinationPath)}"
        }
        return ShizukuShell.run(command)
    }

    suspend fun rename(sourcePath: String, newPath: String): ShizukuShell.ShellResult {
        if (sourcePath.isBlank() || newPath.isBlank()) {
            return ShizukuShell.ShellResult("", "Source and destination are required.", -1)
        }
        return ShizukuShell.run("mv ${shQuote(sourcePath)} ${shQuote(newPath)}")
    }

    suspend fun delete(path: String): ShizukuShell.ShellResult {
        if (path.isBlank()) return ShizukuShell.ShellResult("", "Path is required.", -1)
        val sourceIsDirectory = ShizukuShell.run("test -d ${shQuote(path)}").isSuccess
        val command = if (sourceIsDirectory) {
            "rm -rf ${shQuote(path)}"
        } else {
            "rm -f ${shQuote(path)}"
        }
        return ShizukuShell.run(command)
    }

    fun joinPath(directory: String, name: String): String =
        directory.trimEnd('/') + "/" + name.trimStart('/')

    fun parentOf(path: String, root: String): String {
        val normalizedRoot = root.trimEnd('/')
        val normalizedPath = path.trimEnd('/')
        if (normalizedPath == normalizedRoot || normalizedPath.length <= normalizedRoot.length) return normalizedRoot
        val parent = normalizedPath.substringBeforeLast('/', normalizedRoot).ifBlank { normalizedRoot }
        return if (parent.startsWith(normalizedRoot)) parent else normalizedRoot
    }

    fun renameDestination(sourcePath: String, newNameOrPath: String, currentDirectory: String): String {
        val trimmed = newNameOrPath.trim()
        return if (trimmed.contains('/')) trimmed else joinPath(currentDirectory, trimmed)
    }
}
