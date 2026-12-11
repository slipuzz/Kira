package com.kira.shell.system

import com.kira.shell.shizuku.ShizukuShell

object AppOpsController {
    val OPS = listOf(
        AppOp("RUN_IN_BACKGROUND", "Background activity"),
        AppOp("WAKE_LOCK", "Wake locks"),
        AppOp("READ_CLIPBOARD", "Clipboard reads"),
    )

    val MODES = listOf("allow", "deny")

    suspend fun query(packageName: String, op: String): ShizukuShell.ShellResult {
        val quotedPackage = ShizukuShell.shQuote(packageName)
        val quotedOp = ShizukuShell.shQuote(op)
        return ShizukuShell.run("appops get $quotedPackage $quotedOp")
    }

    suspend fun queryAll(packageName: String): Map<String, String> {
        return OPS.associate { op ->
            val result = query(packageName, op.op)
            op.op to result.output.ifBlank { "No App Ops output." }
        }
    }

    suspend fun setMode(packageName: String, op: String, mode: String): ShizukuShell.ShellResult {
        val quotedPackage = ShizukuShell.shQuote(packageName)
        val quotedOp = ShizukuShell.shQuote(op)
        val quotedMode = ShizukuShell.shQuote(mode)
        return ShizukuShell.run("appops set $quotedPackage $quotedOp $quotedMode")
    }
}

data class AppOp(
    val op: String,
    val label: String,
)
