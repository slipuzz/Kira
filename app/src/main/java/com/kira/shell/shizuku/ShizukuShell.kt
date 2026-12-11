package com.kira.shell.shizuku

import android.content.ContentResolver
import android.content.pm.PackageManager
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku

object ShizukuShell {
    data class ShellResult(
        val stdout: String,
        val stderr: String,
        val exitCode: Int,
    ) {
        val output: String
            get() = listOf(stdout.trim(), stderr.trim()).filter { it.isNotBlank() }.joinToString("\n")

        val isSuccess: Boolean
            get() = exitCode == 0
    }

    fun isAvailable(): Boolean = runCatching { Shizuku.pingBinder() }.getOrDefault(false)

    fun isPermissionGranted(): Boolean = runCatching {
        Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    }.getOrDefault(false)

    fun isReady(): Boolean = isAvailable() && isPermissionGranted()

    fun shizukuUid(): Int = runCatching { Shizuku.getUid() }.getOrDefault(-1)

    suspend fun run(command: String): ShellResult = withContext(Dispatchers.IO) {
        if (command.isBlank()) return@withContext ShellResult("", "Empty command", -1)
        if (!isReady()) return@withContext notReady()

        val process = try {
            Shizuku.newProcess(arrayOf("sh", "-c", command), null, null)
        } catch (t: Throwable) {
            return@withContext ShellResult("", t.message ?: "Failed to start Shizuku process", -1)
        }

        try {
            coroutineScope {
                val stdout = async(Dispatchers.IO) {
                    process.inputStream.bufferedReader().use { it.readText() }
                }
                val stderr = async(Dispatchers.IO) {
                    process.errorStream.bufferedReader().use { it.readText() }
                }

                runCatching { process.outputStream.close() }
                val exitCode = process.waitFor()
                ShellResult(stdout.await(), stderr.await(), exitCode)
            }
        } catch (t: Throwable) {
            runCatching { process.destroy() }
            ShellResult("", t.message ?: "Shizuku command failed", -1)
        }
    }

    suspend fun writeUriToFile(
        contentResolver: ContentResolver,
        uri: Uri,
        remotePath: String,
    ): ShellResult = withContext(Dispatchers.IO) {
        if (!isReady()) return@withContext notReady()

        val quotedRemote = shQuote(remotePath)
        val process = try {
            Shizuku.newProcess(arrayOf("sh", "-c", "cat > $quotedRemote"), null, null)
        } catch (t: Throwable) {
            return@withContext ShellResult("", t.message ?: "Failed to start Shizuku writer", -1)
        }

        try {
            coroutineScope {
                val stdout = async(Dispatchers.IO) {
                    process.inputStream.bufferedReader().use { it.readText() }
                }
                val stderr = async(Dispatchers.IO) {
                    process.errorStream.bufferedReader().use { it.readText() }
                }

                val input = contentResolver.openInputStream(uri)
                    ?: error("Cannot open selected APK")
                process.outputStream.use { output ->
                    input.use { it.copyTo(output) }
                }

                val exitCode = process.waitFor()
                ShellResult(stdout.await(), stderr.await(), exitCode)
            }
        } catch (t: Throwable) {
            runCatching { process.destroy() }
            ShellResult("", t.message ?: "Failed to copy APK through Shizuku", -1)
        }
    }

    fun shQuote(value: String): String = "'" + value.replace("'", "'\\''") + "'"

    fun shellResultSummary(result: ShellResult, successMessage: String): String {
        val body = result.output
        return if (result.isSuccess) {
            listOf(successMessage, body).filter { it.isNotBlank() }.joinToString("\n")
        } else {
            listOf("Command failed (${result.exitCode})", body).filter { it.isNotBlank() }.joinToString("\n")
        }
    }

    private fun notReady(): ShellResult = ShellResult(
        stdout = "",
        stderr = "Shizuku is not ready. Start Shizuku, grant Kira permission, and try again.",
        exitCode = -1,
    )
}
