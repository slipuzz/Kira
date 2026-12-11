package com.kira.shell.system

import com.kira.shell.R
import com.kira.shell.shizuku.ShizukuShell

object AppOpsController {
    val OPS = listOf(
        AppOp("RUN_IN_BACKGROUND"),
        AppOp("WAKE_LOCK"),
        AppOp("READ_CLIPBOARD"),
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
            op.op to result.output.ifBlank { ShizukuShell.localized(R.string.no_app_ops_output) }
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
)
