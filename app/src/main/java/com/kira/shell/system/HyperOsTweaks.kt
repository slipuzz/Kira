package com.kira.shell.system

import android.content.Context
import com.kira.shell.R
import com.kira.shell.shizuku.ShizukuShell

object HyperOsTweaks {
    val ADS_AND_ANALYTICS_PACKAGES = listOf(
        "com.miui.msa.global",
        "com.miui.systemAdSolution",
        "com.miui.analytics",
        "com.xiaomi.msa",
        "com.xiaomi.analytics",
        "com.miui.daemon",
    )

    val POWERKEEPER_PACKAGE = "com.miui.powerkeeper"

    suspend fun unlock120Hz(context: Context): String {
        val installed = installedPackages()
        val outputs = mutableListOf<String>()
        val ok = context.getString(R.string.shell_ok)

        outputs += shellIfPresent(context, installed, POWERKEEPER_PACKAGE, "pm disable-user ${ShizukuShell.shQuote(POWERKEEPER_PACKAGE)}", ok)
        outputs += runShell("settings put system min_refresh_rate 120", ok)
        outputs += runShell("settings put system peak_refresh_rate 120", ok)
        outputs += runShell("settings put system user_refresh_rate 120", ok)
        outputs += runShell("settings put secure refresh_rate_mode 1", ok)

        return outputs.filter { it.isNotBlank() }.joinToString("\n").ifBlank { context.getString(R.string.hyperos_120_applied) }
    }

    suspend fun disableAdsAndAnalytics(context: Context): String {
        val installed = installedPackages()
        val outputs = mutableListOf<String>()
        val ok = context.getString(R.string.shell_ok)

        ADS_AND_ANALYTICS_PACKAGES.forEach { packageName ->
            outputs += shellIfPresent(context, installed, packageName, "pm disable-user ${ShizukuShell.shQuote(packageName)}", ok)
            outputs += shellIfPresent(context, installed, packageName, "appops set ${ShizukuShell.shQuote(packageName)} RUN_IN_BACKGROUND deny", ok)
        }

        return outputs.filter { it.isNotBlank() }.joinToString("\n").ifBlank { context.getString(R.string.hyperos_no_ads) }
    }

    suspend fun setAnimationScale(context: Context, scale: Float): String {
        val value = scale.coerceIn(0f, 2f).toString()
        val ok = context.getString(R.string.shell_ok)
        val commands = listOf(
            "settings put global window_animation_scale $value",
            "settings put global transition_animation_scale $value",
            "settings put global animator_duration_scale $value",
        )
        val outputs = commands.map { runShell(it, ok) }
        return outputs.filter { it.isNotBlank() }.joinToString("\n").ifBlank { context.getString(R.string.animation_set, value) }
    }

    suspend fun readAnimationScale(): Float {
        if (!ShizukuShell.isReady()) return 1f
        val result = ShizukuShell.run("settings get global animator_duration_scale").stdout.trim()
        return result.toFloatOrNull() ?: 1f
    }

    suspend fun enableWirelessAdbTcpip5555(context: Context): String {
        val outputs = mutableListOf<String>()
        val ok = context.getString(R.string.shell_ok)

        outputs += runShell("setprop service.adb.tcp.port 5555", ok)
        outputs += runShell("settings put global adb_wifi_enabled 1", ok)

        val adbTcpip = ShizukuShell.run("if command -v adb >/dev/null 2>&1; then adb tcpip 5555; fi")
        outputs += ShizukuShell.shellResultSummary(adbTcpip, context.getString(R.string.adb_tcpip_requested))

        // On some builds adbd can only restart tcpip mode this way. Failure is reported, not hidden.
        val restart = ShizukuShell.run(
            "if command -v stop >/dev/null 2>&1 && command -v start >/dev/null 2>&1; then stop adbd; start adbd; fi",
        )
        outputs += ShizukuShell.shellResultSummary(restart, context.getString(R.string.adbd_restart_attempted))
        outputs += context.getString(R.string.wireless_adb_hint)
        return outputs.filter { it.isNotBlank() }.joinToString("\n")
    }

    private suspend fun installedPackages(): Set<String> {
        if (!ShizukuShell.isReady()) return emptySet()
        val result = ShizukuShell.run("pm list packages")
        return result.stdout
            .lineSequence()
            .map { it.trim() }
            .filter { it.startsWith("package:") }
            .map { it.removePrefix("package:").trim() }
            .toSet()
    }

    private suspend fun shellIfPresent(
        context: Context,
        installed: Set<String>,
        packageName: String,
        command: String,
        successMessage: String,
    ): String {
        if (packageName !in installed) return context.getString(R.string.package_not_installed, packageName)
        return runShell(command, successMessage)
    }

    private suspend fun runShell(command: String, successMessage: String): String {
        val result = ShizukuShell.run(command)
        return ShizukuShell.shellResultSummary(result, successMessage)
    }
}
