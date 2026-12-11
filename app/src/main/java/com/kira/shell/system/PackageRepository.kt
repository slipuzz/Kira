package com.kira.shell.system

import android.content.Context
import com.kira.shell.R
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import com.kira.shell.shizuku.ShizukuShell
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class KiraPackage(
    val packageName: String,
    val label: String,
    val isSystem: Boolean,
    val isFrozen: Boolean,
    val sourceDir: String? = null,
    val versionName: String? = null,
    val uid: Int? = null,
) {
    val isUser: Boolean
        get() = !isSystem
}

enum class AppFilter {
    All,
    User,
    System,
    Frozen,
    Unfrozen,
}

data class BackupApkResult(
    val success: Boolean,
    val message: String,
    val destinationDirectory: String? = null,
)

class PackageRepository(context: Context) {
    private val appContext = context.applicationContext
    private val packageManager: PackageManager = appContext.packageManager

    suspend fun loadPackages(): List<KiraPackage> = withContext(Dispatchers.IO) {
        val installedMap = runCatching {
            packageManager.getInstalledApplications(PackageManager.GET_META_DATA).associateBy { it.packageName }
        }.getOrDefault(emptyMap())

        if (!ShizukuShell.isReady()) {
            return@withContext installedMap.values
                .filterNot { it.packageName == appContext.packageName }
                .map { appInfo -> appInfo.toKiraPackage(isFrozen = !appInfo.enabled, isSystemHint = null) }
                .sortedWith(compareBy({ !it.isUser }, { it.label.lowercase() }))
        }

        val allNames = listPmPackages("-u").ifEmpty { installedMap.keys }
        val systemNames = listPmPackages("-s", "-u")
        val userNames = listPmPackages("-3", "-u")
        val disabledNames = listPmPackages("-d")
        val removedOrInstalledNames = allNames + installedMap.keys

        removedOrInstalledNames
            .distinct()
            .filter { it.isNotBlank() }
            .map { name ->
                val appInfo = installedMap[name]
                val label = appInfo?.let { info ->
                    runCatching { packageManager.getApplicationLabel(info).toString() }.getOrNull()
                }?.takeIf { it.isNotBlank() } ?: name

                val isSystem = name in systemNames ||
                    ((appInfo?.flags ?: 0) and ApplicationInfo.FLAG_SYSTEM) != 0
                val isUser = name in userNames || (!isSystem && appInfo != null)
                val versionName = runCatching {
                    packageManager.getPackageInfo(name, 0).versionName
                }.getOrNull()

                KiraPackage(
                    packageName = name,
                    label = label,
                    isSystem = isSystem && !isUser,
                    isFrozen = name in disabledNames || appInfo?.enabled == false,
                    sourceDir = appInfo?.sourceDir,
                    versionName = versionName,
                    uid = appInfo?.uid,
                )
            }
            .sortedWith(compareBy({ !it.isUser }, { it.label.lowercase() }, { it.packageName }))
    }

    suspend fun currentlyFrozenPackages(): List<String> = withContext(Dispatchers.IO) {
        if (!ShizukuShell.isReady()) {
            return@withContext runCatching {
                packageManager.getInstalledApplications(0)
                    .filterNot { it.enabled }
                    .map { it.packageName }
                    .sorted()
            }.getOrDefault(emptyList())
        }
        listPmPackages("-d").sorted()
    }

    suspend fun freeze(packageName: String): ShizukuShell.ShellResult {
        requirePackageName(packageName)
        return ShizukuShell.run("pm disable-user ${ShizukuShell.shQuote(packageName)}")
    }

    suspend fun unfreeze(packageName: String): ShizukuShell.ShellResult {
        requirePackageName(packageName)
        return ShizukuShell.run("pm enable ${ShizukuShell.shQuote(packageName)}")
    }

    suspend fun safeUninstall(packageName: String): ShizukuShell.ShellResult {
        requirePackageName(packageName)
        return ShizukuShell.run("pm uninstall -k --user 0 ${ShizukuShell.shQuote(packageName)}")
    }

    suspend fun restore(packageName: String): ShizukuShell.ShellResult {
        requirePackageName(packageName)
        return ShizukuShell.run("cmd package install-existing ${ShizukuShell.shQuote(packageName)}")
    }

    suspend fun backupApk(packageName: String): BackupApkResult = withContext(Dispatchers.IO) {
        requirePackageName(packageName)
        if (!ShizukuShell.isReady()) {
            return@withContext BackupApkResult(false, ShizukuShell.localized(R.string.shell_not_ready))
        }

        val safePackage = packageName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val destinationDirectory = "/sdcard/Download/KiraBackups/$safePackage-${System.currentTimeMillis()}"
        val pathResult = ShizukuShell.run("pm path ${ShizukuShell.shQuote(packageName)}")
        val apkPaths = pathResult.stdout
            .lineSequence()
            .map { it.trim() }
            .filter { it.startsWith("package:") }
            .map { it.removePrefix("package:").trim() }
            .filter { it.endsWith(".apk", ignoreCase = true) }
            .distinct()
            .toList()

        if (apkPaths.isEmpty()) {
            val detail = pathResult.output.ifBlank { ShizukuShell.localized(R.string.backup_no_apk_detail) }
            return@withContext BackupApkResult(false, ShizukuShell.localized(R.string.backup_no_apk, packageName, detail))
        }

        val mkdir = ShizukuShell.run("mkdir -p ${ShizukuShell.shQuote(destinationDirectory)}")
        if (!mkdir.isSuccess) {
            return@withContext BackupApkResult(false, ShizukuShell.localized(R.string.backup_mkdir_failed, mkdir.output))
        }

        val failures = mutableListOf<String>()
        apkPaths.forEachIndexed { index, source ->
            val originalName = File(source).name.ifBlank { "split_$index.apk" }
            val destinationName = if (index == 0) {
                "base.apk"
            } else {
                "split_${index - 1}_$originalName"
            }
            val destination = "$destinationDirectory/$destinationName"
            val copy = ShizukuShell.run(
                "cp ${ShizukuShell.shQuote(source)} ${ShizukuShell.shQuote(destination)}",
            )
            if (!copy.isSuccess) failures += "$source -> $destination: ${copy.output}"
        }

        if (failures.isEmpty()) {
            BackupApkResult(
                success = true,
                message = ShizukuShell.localized(R.string.backup_success, apkPaths.size, packageName),
                destinationDirectory = destinationDirectory,
            )
        } else {
            BackupApkResult(
                success = false,
                message = failures.joinToString("\n"),
                destinationDirectory = destinationDirectory,
            )
        }
    }

    suspend fun installApk(uri: android.net.Uri): ShizukuShell.ShellResult = withContext(Dispatchers.IO) {
        if (!ShizukuShell.isReady()) {
            return@withContext ShizukuShell.ShellResult("", ShizukuShell.localized(R.string.shell_not_ready), -1)
        }

        val tmpPath = "/data/local/tmp/kira-install-${System.currentTimeMillis()}.apk"
        val copyResult = ShizukuShell.writeUriToFile(appContext.contentResolver, uri, tmpPath)
        if (!copyResult.isSuccess) {
            ShizukuShell.run("rm -f ${ShizukuShell.shQuote(tmpPath)}")
            return@withContext copyResult
        }

        val installResult = ShizukuShell.run(
            "pm install --bypass-low-target-sdk-block ${ShizukuShell.shQuote(tmpPath)}",
        )
        ShizukuShell.run("rm -f ${ShizukuShell.shQuote(tmpPath)}")
        installResult
    }

    suspend fun listPmPackages(vararg flags: String): Set<String> {
        val args = flags.joinToString(" ")
        val command = if (args.isBlank()) "pm list packages" else "pm list packages $args"
        val result = ShizukuShell.run(command)
        if (!result.isSuccess && result.stdout.isBlank()) return emptySet()
        return result.stdout
            .lineSequence()
            .map { it.trim() }
            .filter { it.startsWith("package:") }
            .map { it.removePrefix("package:").trim() }
            .filter { it.isNotBlank() }
            .toSet()
    }

    private fun ApplicationInfo.toKiraPackage(isFrozen: Boolean, isSystemHint: Boolean?): KiraPackage {
        val system = isSystemHint ?: (((flags) and ApplicationInfo.FLAG_SYSTEM) != 0)
        val label = runCatching { packageManager.getApplicationLabel(this).toString() }.getOrNull().orEmpty()
        val version = runCatching { packageManager.getPackageInfo(packageName, 0).versionName }.getOrNull()
        return KiraPackage(
            packageName = packageName,
            label = label.ifBlank { packageName },
            isSystem = system,
            isFrozen = isFrozen,
            sourceDir = sourceDir,
            versionName = version,
            uid = uid,
        )
    }

    private fun requirePackageName(packageName: String) {
        require(packageName.isNotBlank()) { appContext.getString(R.string.package_name_blank) }
    }
}
