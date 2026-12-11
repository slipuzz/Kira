package com.kira.shell.shizuku

import android.content.Context
import androidx.annotation.Keep
import com.kira.shell.R
import org.json.JSONObject
import java.io.FileOutputStream
import java.util.concurrent.CompletableFuture

class ShizukuUserService() : IShizukuShellService.Stub() {
    private var appContext: Context? = null

    @Keep
    constructor(@Suppress("UNUSED_PARAMETER") context: Context) : this() {
        appContext = context.applicationContext
    }

    override fun destroy() {
        System.exit(0)
    }

    override fun exec(command: String): String {
        return try {
            val process = Runtime.getRuntime().exec(arrayOf("sh", "-c", command))

            val stdoutFuture = CompletableFuture.supplyAsync {
                process.inputStream.bufferedReader().use { it.readText() }
            }
            val stderrFuture = CompletableFuture.supplyAsync {
                process.errorStream.bufferedReader().use { it.readText() }
            }

            runCatching { process.outputStream.close() }
            val exitCode = process.waitFor()
            val stdout = runCatching { stdoutFuture.get() }.getOrDefault("")
            val stderr = runCatching { stderrFuture.get() }.getOrDefault("")

            shellResultJson(stdout = stdout, stderr = stderr, exitCode = exitCode)
        } catch (t: InterruptedException) {
            Thread.currentThread().interrupt()
            val message = t.message ?: appContext?.getString(R.string.command_interrupted).orEmpty()
            shellResultJson("", message, -1)
        } catch (t: Throwable) {
            shellResultJson("", t.message ?: t.javaClass.simpleName, -1)
        }
    }

    override fun writeFileChunk(remotePath: String, chunk: ByteArray, append: Boolean) {
        FileOutputStream(remotePath, append).use { output ->
            output.write(chunk)
            output.flush()
        }
    }

    private fun shellResultJson(stdout: String, stderr: String, exitCode: Int): String =
        JSONObject()
            .put("stdout", stdout)
            .put("stderr", stderr)
            .put("exitCode", exitCode)
            .toString()
}
