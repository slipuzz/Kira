package com.kira.shell.shizuku

import android.content.ComponentName
import android.content.ContentResolver
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.net.Uri
import android.os.IBinder
import androidx.annotation.StringRes
import com.kira.shell.R
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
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

    private const val SERVICE_BIND_TIMEOUT_MS = 10_000L
    private const val COPY_CHUNK_SIZE = 256 * 1024
    private const val APPLICATION_PACKAGE = "com.kira.shell"

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var service: IShizukuShellService? = null

    @Volatile
    private var connectedSignal: CompletableDeferred<Unit>? = null

    @Volatile
    private var binding = false

    private val serviceMutex = Mutex()

    private val userServiceArgs = Shizuku.UserServiceArgs(
        ComponentName(APPLICATION_PACKAGE, ShizukuUserService::class.java.name),
    )
        .daemon(false)
        .processNameSuffix("kira-shell")
        .debuggable(false)
        .version(1)
        .tag("kira-safe-shell-v1")

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            if (binder == null || !binder.pingBinder()) {
                connectedSignal?.completeExceptionally(IllegalStateException(s(R.string.shell_bind_failed)))
                binding = false
                return
            }
            service = IShizukuShellService.Stub.asInterface(binder)
            binding = false
            connectedSignal?.complete(Unit)
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            service = null
            binding = false
        }
    }

    fun initialize(context: Context) {
        appContext = context.applicationContext
    }

    fun isAvailable(): Boolean = runCatching { Shizuku.pingBinder() }.getOrDefault(false)

    fun isPermissionGranted(): Boolean = runCatching {
        Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    }.getOrDefault(false)

    fun isReady(): Boolean = isAvailable() && isPermissionGranted()

    fun shizukuUid(): Int = runCatching { Shizuku.getUid() }.getOrDefault(-1)

    suspend fun run(command: String): ShellResult = withContext(Dispatchers.IO) {
        if (command.isBlank()) return@withContext ShellResult("", s(R.string.empty_command), -1)
        if (!isReady()) return@withContext notReady()

        val shellService = try {
            obtainService()
        } catch (t: Throwable) {
            return@withContext ShellResult("", t.message ?: s(R.string.shell_bind_failed), -1)
        } ?: return@withContext ShellResult(
            stdout = "",
            stderr = s(R.string.shell_bind_failed),
            exitCode = -1,
        )

        try {
            parseShellResult(shellService.exec(command))
        } catch (t: Throwable) {
            ShellResult("", t.message ?: s(R.string.shell_exec_failed), -1)
        }
    }

    suspend fun writeUriToFile(
        contentResolver: ContentResolver,
        uri: Uri,
        remotePath: String,
    ): ShellResult = withContext(Dispatchers.IO) {
        if (!isReady()) return@withContext notReady()

        val shellService = try {
            obtainService()
        } catch (t: Throwable) {
            return@withContext ShellResult("", t.message ?: s(R.string.shell_bind_failed), -1)
        } ?: return@withContext ShellResult(
            stdout = "",
            stderr = s(R.string.shell_bind_failed),
            exitCode = -1,
        )

        try {
            val input = contentResolver.openInputStream(uri)
                ?: return@withContext ShellResult("", s(R.string.cannot_open_apk), -1)

            var append = false
            input.use { stream ->
                val buffer = ByteArray(COPY_CHUNK_SIZE)
                while (true) {
                    val read = stream.read(buffer)
                    if (read == -1) break
                    if (read == 0) continue
                    shellService.writeFileChunk(remotePath, buffer.copyOf(read), append)
                    append = true
                }
                if (!append) {
                    shellService.writeFileChunk(remotePath, ByteArray(0), false)
                }
            }

            ShellResult("", "", 0)
        } catch (t: Throwable) {
            ShellResult("", t.message ?: s(R.string.shell_copy_failed), -1)
        }
    }

    fun shQuote(value: String): String = "'" + value.replace("'", "'\\''") + "'"

    fun localized(@StringRes id: Int, vararg args: Any): String = s(id, *args)

    fun shellResultSummary(result: ShellResult, successMessage: String): String {
        val body = result.output
        return if (result.isSuccess) {
            listOf(successMessage, body).filter { it.isNotBlank() }.joinToString("\n")
        } else {
            listOf(s(R.string.command_failed, result.exitCode), body).filter { it.isNotBlank() }.joinToString("\n")
        }
    }

    fun reset() {
        service = null
        binding = false
        connectedSignal?.cancel()
        connectedSignal = null
    }

    private suspend fun obtainService(): IShizukuShellService? = serviceMutex.withLock {
        val existing = service
        if (existing != null && runCatching { existing.asBinder().pingBinder() }.getOrDefault(false)) {
            return@withLock existing
        }
        service = null

        if (!isReady()) return@withLock null
        val signal = CompletableDeferred<Unit>()
        connectedSignal = signal
        binding = true

        try {
            Shizuku.bindUserService(userServiceArgs, serviceConnection)
        } catch (t: Throwable) {
            binding = false
            connectedSignal = null
            return@withLock null
        }

        val connected = withTimeoutOrNull(SERVICE_BIND_TIMEOUT_MS) {
            runCatching { signal.await() }.isSuccess
        } ?: false

        if (!connected) {
            binding = false
            connectedSignal = null
            return@withLock null
        }

        connectedSignal = null
        service
    }

    private fun parseShellResult(raw: String): ShellResult {
        val json = JSONObject(raw)
        return ShellResult(
            stdout = json.optString("stdout", ""),
            stderr = json.optString("stderr", ""),
            exitCode = json.optInt("exitCode", -1),
        )
    }

    private fun notReady(): ShellResult = ShellResult(
        stdout = "",
        stderr = s(R.string.shell_not_ready),
        exitCode = -1,
    )

    private fun s(@StringRes id: Int, vararg args: Any): String =
        appContext?.getString(id, *args).orEmpty()
}
