package com.kira.shell.system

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

    suspend fun unlock120Hz(): String {
        val installed = installedPackages()
        val outputs = mutableListOf<String>()

        outputs += shellIfPresent(installed, POWERKEEPER_PACKAGE, "pm disable-user ${ShizukuShell.shQuote(POWERKEEPER_PACKAGE)}")
        outputs += runShell("settings put system min_refresh_rate 120")
        outputs += runShell("settings put system peak_refresh_rate 120")
        outputs += runShell("settings put system user_refresh_rate 120")
        outputs += runShell("settings put secure refresh_rate_mode 1")

        return outputs.filter { it.isNotBlank() }.joinToString("\n").ifBlank { "120 Hz preset applied." }
    }

    suspend fun disableAdsAndAnalytics(): String {
        val installed = installedPackages()
        val outputs = mutableListOf<String>()

        ADS_AND_ANALYTICS_PACKAGES.forEach { packageName ->
            outputs += shellIfPresent(installed, packageName, "pm disable-user ${ShizukuShell.shQuote(packageName)}")
            outputs += shellIfPresent(installed, packageName, "appops set ${ShizukuShell.shQuote(packageName)} RUN_IN_BACKGROUND deny")
        }

        return outputs.filter { it.isNotBlank() }.joinToString("\n").ifBlank { "No known ads/analytics packages found." }
    }

    suspend fun setAnimationScale(scale: Float): String {
        val value = scale.coerceIn(0f, 2f).toString()
        val commands = listOf(
            "settings put global window_animation_scale $value",
            "settings put global transition_animation_scale $value",
            "settings put global animator_duration_scale $value",
        )
        val outputs = commands.map { runShell(it) }
        return outputs.filter { it.isNotBlank() }.joinToString("\n").ifBlank { "Animation scale set to ${value}x." }
    }

    suspend fun readAnimationScale(): Float {
        if (!ShizukuShell.isReady()) return 1f
        val result = ShizukuShell.run("settings get global animator_duration_scale").stdout.trim()
        return result.toFloatOrNull() ?: 1f
    }

    suspend fun enableWirelessAdbTcpip5555(): String {
        val outputs = mutableListOf<String>()

        outputs += runShell("setprop service.adb.tcp.port 5555")
        outputs += runShell("settings put global adb_wifi_enabled 1")

        val adbTcpip = ShizukuShell.run("if command -v adb >/dev/null 2>&1; then adb tcpip 5555; fi")
        outputs += ShizukuShell.shellResultSummary(adbTcpip, "adb tcpip 5555 requested.")

        // On some builds adbd can only restart tcpip mode this way. Failure is reported, not hidden.
        val restart = ShizukuShell.run(
            "if command -v stop >/dev/null 2>&1 && command -v start >/dev/null 2>&1; then stop adbd; start adbd; fi",
        )
        outputs += ShizukuShell.shellResultSummary(restart, "adbd restart attempted.")

        outputs += "Try from a PC: adb connect <phone-ip>:5555. On Android 11+, Wireless debugging may also be required."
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

    private suspend fun shellIfPresent(installed: Set<String>, packageName: String, command: String): String {
        if (packageName !in installed) return "$packageName: not installed, skipped."
        return runShell(command)
    }

    private suspend fun runShell(command: String): String {
        val result = ShizukuShell.run(command)
        return ShizukuShell.shellResultSummary(result, "OK")
    }
}
