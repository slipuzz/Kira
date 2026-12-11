package com.kira.shell.system

import com.kira.shell.shizuku.ShizukuShell

enum class PrivateDnsPreset(val label: String) {
    Off("Off"),
    Auto("Auto"),
    AdGuard("AdGuard"),
    Custom("Custom"),
}

data class PrivateDnsState(
    val mode: String = "off",
    val specifier: String = "",
) {
    val preset: PrivateDnsPreset
        get() = when {
            mode == "off" -> PrivateDnsPreset.Off
            mode == "opportunistic" -> PrivateDnsPreset.Auto
            mode == "hostname" && specifier == ADGUARD_DNS_HOSTNAME -> PrivateDnsPreset.AdGuard
            mode == "hostname" -> PrivateDnsPreset.Custom
            else -> PrivateDnsPreset.Auto
        }

    companion object {
        const val ADGUARD_DNS_HOSTNAME = "dns.adguard.com"
    }
}

object PrivateDnsController {
    suspend fun read(): PrivateDnsState {
        if (!ShizukuShell.isReady()) return PrivateDnsState()
        val modeResult = ShizukuShell.run("settings get global private_dns_mode")
        val specifierResult = ShizukuShell.run("settings get global private_dns_specifier")
        val mode = modeResult.stdout.trim().takeIf { it.isNotBlank() && it != "null" } ?: "off"
        val specifier = specifierResult.stdout.trim().takeIf { it != "null" }.orEmpty()
        return PrivateDnsState(mode = mode, specifier = specifier)
    }

    suspend fun apply(preset: PrivateDnsPreset, customDomain: String = ""): ShizukuShell.ShellResult {
        val commands = when (preset) {
            PrivateDnsPreset.Off -> listOf(
                "settings put global private_dns_mode off",
            )
            PrivateDnsPreset.Auto -> listOf(
                "settings put global private_dns_mode opportunistic",
            )
            PrivateDnsPreset.AdGuard -> listOf(
                "settings put global private_dns_mode hostname",
                "settings put global private_dns_specifier ${ShizukuShell.shQuote(PrivateDnsState.ADGUARD_DNS_HOSTNAME)}",
            )
            PrivateDnsPreset.Custom -> {
                val domain = customDomain.trim()
                if (domain.isBlank()) {
                    return ShizukuShell.ShellResult("", "Custom Private DNS domain cannot be empty.", -1)
                }
                listOf(
                    "settings put global private_dns_mode hostname",
                    "settings put global private_dns_specifier ${ShizukuShell.shQuote(domain)}",
                )
            }
        }

        val outputs = mutableListOf<String>()
        var lastResult = ShizukuShell.ShellResult("", "", 0)
        commands.forEach { command ->
            lastResult = ShizukuShell.run(command)
            outputs += lastResult.output
            if (!lastResult.isSuccess) {
                return ShizukuShell.ShellResult(lastResult.stdout, lastResult.stderr, lastResult.exitCode)
            }
        }
        return ShizukuShell.ShellResult(outputs.filter { it.isNotBlank() }.joinToString("\n"), "", 0)
    }
}
