package com.kira.shell

import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kira.shell.data.KiraSettings
import com.kira.shell.data.KiraSettingsRepository
import com.kira.shell.files.ShizukuFileManager
import com.kira.shell.overlay.OverlayController
import com.kira.shell.shizuku.ShizukuManager
import com.kira.shell.shizuku.ShizukuShell
import com.kira.shell.shizuku.ShizukuShell.ShellResult
import com.kira.shell.system.AppOpsController
import com.kira.shell.system.DeviceInfoReader
import com.kira.shell.system.DeviceSummary
import com.kira.shell.system.FrozenPackagesBackup
import com.kira.shell.system.HyperOsTweaks
import com.kira.shell.system.KiraPackage
import com.kira.shell.system.PackageRepository
import com.kira.shell.system.PrivateDnsController
import com.kira.shell.system.PrivateDnsPreset
import com.kira.shell.system.PrivateDnsState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku
import java.io.File

class KiraViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val repository = KiraSettingsRepository(appContext)
    private val packageRepository = PackageRepository(appContext)

    val settings: StateFlow<KiraSettings> = repository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = KiraSettings(),
    )

    private val _shizukuReady = MutableStateFlow(ShizukuManager.isReady())
    val shizukuReady: StateFlow<Boolean> = _shizukuReady.asStateFlow()

    private val _packages = MutableStateFlow<List<KiraPackage>>(emptyList())
    val packages: StateFlow<List<KiraPackage>> = _packages.asStateFlow()

    private val _packagesLoading = MutableStateFlow(false)
    val packagesLoading: StateFlow<Boolean> = _packagesLoading.asStateFlow()

    private val _selectedPackage = MutableStateFlow<KiraPackage?>(null)
    val selectedPackage: StateFlow<KiraPackage?> = _selectedPackage.asStateFlow()

    private val _appOps = MutableStateFlow<Map<String, String>>(emptyMap())
    val appOps: StateFlow<Map<String, String>> = _appOps.asStateFlow()

    private val _deviceInfo = MutableStateFlow(DeviceInfoReader.read(appContext))
    val deviceInfo: StateFlow<DeviceSummary> = _deviceInfo.asStateFlow()

    private val _privateDns = MutableStateFlow(PrivateDnsState())
    val privateDns: StateFlow<PrivateDnsState> = _privateDns.asStateFlow()

    private val _overlayEnabled = MutableStateFlow(false)
    val overlayEnabled: StateFlow<Boolean> = _overlayEnabled.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _consoleOutput = MutableStateFlow("")
    val consoleOutput: StateFlow<String> = _consoleOutput.asStateFlow()

    private val _consoleHistory = MutableStateFlow<List<String>>(emptyList())
    val consoleHistory: StateFlow<List<String>> = _consoleHistory.asStateFlow()

    private val permissionResultListener = Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
        if (requestCode == ShizukuManager.PERMISSION_REQUEST_CODE) {
            refreshShizuku()
            if (grantResult == PackageManager.PERMISSION_GRANTED) {
                refreshPackages()
                _message.value = "Shizuku permission granted. Safe Shell ready (ADB shell, no root)."
            } else {
                _message.value = "Shizuku permission denied."
            }
        }
    }

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        refreshShizuku()
        refreshPackages()
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        _shizukuReady.value = false
        _message.value = "Shizuku binder disconnected."
    }

    init {
        runCatching { Shizuku.addBinderReceivedListener(binderReceivedListener) }
        runCatching { Shizuku.addBinderDeadListener(binderDeadListener) }
        runCatching { Shizuku.addRequestPermissionResultListener(permissionResultListener) }

        viewModelScope.launch {
            _consoleHistory.value = repository.settings.first().consoleHistory
        }
        refreshDeviceInfo()
        refreshPrivateDns()
    }

    override fun onCleared() {
        runCatching { Shizuku.removeBinderReceivedListener(binderReceivedListener) }
        runCatching { Shizuku.removeBinderDeadListener(binderDeadListener) }
        runCatching { Shizuku.removeRequestPermissionResultListener(permissionResultListener) }
        super.onCleared()
    }

    fun refreshShizuku() {
        _shizukuReady.value = ShizukuManager.isReady()
    }

    fun connectShizuku(context: Context) {
        _message.value = ShizukuManager.connectOrRequest(context.applicationContext)
        refreshShizuku()
    }

    fun refreshDeviceInfo() {
        viewModelScope.launch(Dispatchers.IO) {
            _deviceInfo.value = DeviceInfoReader.read(appContext)
        }
    }

    fun refreshPackages() {
        viewModelScope.launch {
            _packagesLoading.value = true
            val result = runCatching { packageRepository.loadPackages() }
                .getOrElse {
                    _message.value = it.message ?: "Failed to load packages."
                    emptyList()
                }
            _packages.value = result
            _packagesLoading.value = false
            _shizukuReady.value = ShizukuManager.isReady()
            _selectedPackage.value = _selectedPackage.value?.let { selected ->
                result.firstOrNull { it.packageName == selected.packageName } ?: selected
            }
        }
    }

    fun selectPackage(packageInfo: KiraPackage?) {
        _selectedPackage.value = packageInfo
        _appOps.value = emptyMap()
        if (packageInfo != null) refreshSelectedAppOps()
    }

    fun refreshSelectedAppOps() {
        val packageName = _selectedPackage.value?.packageName ?: return
        viewModelScope.launch {
            val result = runCatching { AppOpsController.queryAll(packageName) }
                .getOrElse { mapOf("ERROR" to (it.message ?: "App Ops query failed.")) }
            _appOps.value = result
        }
    }

    fun setAppOp(op: String, mode: String) {
        val packageName = _selectedPackage.value?.packageName ?: return
        viewModelScope.launch {
            val result = runCatching { AppOpsController.setMode(packageName, op, mode) }
                .getOrElse { ShellResult("", it.message ?: "appops failed", -1) }
            _message.value = ShizukuShell.shellResultSummary(result, "$op set to $mode for $packageName")
            refreshSelectedAppOps()
        }
    }

    fun freezePackage(packageInfo: KiraPackage, freeze: Boolean) {
        viewModelScope.launch {
            val result = runCatching {
                if (freeze) packageRepository.freeze(packageInfo.packageName) else packageRepository.unfreeze(packageInfo.packageName)
            }.getOrElse { ShellResult("", it.message ?: "Package operation failed", -1) }
            val action = if (freeze) "Freeze" else "Unfreeze"
            _message.value = ShizukuShell.shellResultSummary(result, "$action sent for ${packageInfo.packageName}")
            refreshPackages()
        }
    }

    fun safeUninstall(packageInfo: KiraPackage) {
        viewModelScope.launch {
            val result = runCatching { packageRepository.safeUninstall(packageInfo.packageName) }
                .getOrElse { ShellResult("", it.message ?: "Uninstall failed", -1) }
            _message.value = ShizukuShell.shellResultSummary(
                result,
                "Safe uninstall sent for ${packageInfo.packageName}; data kept, restore with install-existing.",
            )
            refreshPackages()
        }
    }

    fun restorePackage(packageInfo: KiraPackage) {
        viewModelScope.launch {
            val result = runCatching { packageRepository.restore(packageInfo.packageName) }
                .getOrElse { ShellResult("", it.message ?: "Restore failed", -1) }
            _message.value = ShizukuShell.shellResultSummary(result, "Restore sent for ${packageInfo.packageName}")
            refreshPackages()
        }
    }

    fun backupApk(packageInfo: KiraPackage) {
        viewModelScope.launch {
            val result = runCatching { packageRepository.backupApk(packageInfo.packageName) }
                .getOrElse { com.kira.shell.system.BackupApkResult(false, it.message ?: "Backup failed") }
            _message.value = listOfNotNull(
                result.message,
                result.destinationDirectory?.let { "Directory: $it" },
            ).joinToString("\n")
        }
    }

    fun installApk(uri: Uri) {
        viewModelScope.launch {
            val result = runCatching { packageRepository.installApk(uri) }
                .getOrElse { ShellResult("", it.message ?: "APK install failed", -1) }
            _message.value = ShizukuShell.shellResultSummary(
                result,
                "APK install requested with pm install --bypass-low-target-sdk-block.",
            )
            refreshPackages()
        }
    }

    fun readPrivateDns() = refreshPrivateDns()

    fun refreshPrivateDns() {
        viewModelScope.launch {
            _privateDns.value = runCatching { PrivateDnsController.read() }.getOrDefault(PrivateDnsState())
        }
    }

    fun applyPrivateDns(preset: PrivateDnsPreset, customDomain: String) {
        viewModelScope.launch {
            if (preset == PrivateDnsPreset.Custom) repository.setPrivateDnsCustomDomain(customDomain)
            val result = runCatching { PrivateDnsController.apply(preset, customDomain) }
                .getOrElse { ShellResult("", it.message ?: "Private DNS update failed", -1) }
            _message.value = ShizukuShell.shellResultSummary(result, "Private DNS: ${preset.label}")
            refreshPrivateDns()
        }
    }

    fun runHyperOsUnlock120Hz() = runShellOperation("HyperOS 120 Hz preset") { HyperOsTweaks.unlock120Hz() }
    fun runHyperOsDisableAdsAnalytics() = runShellOperation("HyperOS ads / analytics preset") { HyperOsTweaks.disableAdsAndAnalytics() }

    fun setAnimationScale(scale: Float) {
        val rounded = DeviceInfoReader.roundToStep(scale.coerceIn(0f, 2f), 0.05f)
            .coerceIn(0f, 2f)
        viewModelScope.launch {
            repository.setAnimationScale(rounded)
            val output = runCatching { HyperOsTweaks.setAnimationScale(rounded) }
                .getOrElse { it.message ?: "Animation scale update failed" }
            _message.value = output
            appendConsole(output)
        }
    }

    fun enableWirelessAdbTcpip5555() = runShellOperation("Wireless ADB tcpip 5555") { HyperOsTweaks.enableWirelessAdbTcpip5555() }

    fun runConsoleCommand(command: String) {
        val trimmed = command.trim()
        if (trimmed.isBlank()) return
        viewModelScope.launch {
            val result = runCatching { ShizukuShell.run(trimmed) }
                .getOrElse { ShellResult("", it.message ?: "Command failed", -1) }
            val renderedOutput = result.output.ifBlank { "(no output)" }
            val exit = "[exit ${result.exitCode}]"
            appendConsole("$ ${trimmed}\n$renderedOutput\n$exit")
            val history = (_consoleHistory.value + trimmed).takeLast(80)
            _consoleHistory.value = history
            runCatching { repository.setConsoleHistory(history) }
        }
    }

    fun clearConsole() { _consoleOutput.value = "" }
    fun clearMessage() { _message.value = null }
    fun showMessage(message: String) { _message.value = message }

    fun setTitle(value: String) = viewModelScope.launch { repository.setTitle(value) }
    fun setBlurRadius(value: Float) = viewModelScope.launch { repository.setBlurRadius(value) }
    fun setAcrylicOpacity(value: Float) = viewModelScope.launch { repository.setAcrylicOpacity(value) }
    fun setAccentColor(value: Long) = viewModelScope.launch { repository.setAccentColor(value) }
    fun setPrivateDnsCustomDomain(value: String) = viewModelScope.launch { repository.setPrivateDnsCustomDomain(value) }

    fun setWallpaper(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val destination = appContext.filesDir.resolve("kira-images").resolve("wallpaper.img")
                val path = copyPickedImage(uri, destination)
                repository.setWallpaperPath(path)
            }.onFailure { _message.value = it.message ?: "Cannot set wallpaper." }
        }
    }

    fun setBannerImage(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val destination = appContext.filesDir.resolve("kira-images").resolve("banner.img")
                val path = copyPickedImage(uri, destination)
                repository.setBannerImagePath(path)
            }.onFailure { _message.value = it.message ?: "Cannot set banner image." }
        }
    }

    fun clearWallpaper() {
        viewModelScope.launch { repository.setWallpaperPath("") }
    }

    fun clearBannerImage() {
        viewModelScope.launch { repository.setBannerImagePath("") }
    }

    fun setOverlayEnabled(context: Context, enabled: Boolean, accentColor: Long) {
        if (enabled) {
            if (!OverlayController.canDraw(context)) {
                _message.value = "Overlay permission is required."
                return
            }
            val started = OverlayController.start(context.applicationContext, accentColor)
            _overlayEnabled.value = started
            _message.value = if (started) "Floating acrylic monitor started." else "Cannot start floating monitor."
        } else {
            OverlayController.stop(context.applicationContext)
            _overlayEnabled.value = false
            _message.value = "Floating acrylic monitor stopped."
        }
    }

    fun refreshOverlayPermission(context: Context) {
        _message.value = if (OverlayController.canDraw(context)) "Overlay permission granted." else "Overlay permission not granted."
    }

    fun exportFrozenPackages(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val frozen = packageRepository.currentlyFrozenPackages()
                val json = FrozenPackagesBackup.encodeFrozenPackages(frozen)
                withContext(Dispatchers.IO) {
                    appContext.contentResolver.openOutputStream(uri)?.use { output ->
                        output.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Cannot open output file.")
                }
                _message.value = "Exported ${frozen.size} frozen package(s)."
            }.onFailure { _message.value = it.message ?: "Export failed." }
        }
    }

    fun importFrozenPackages(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val rawJson = withContext(Dispatchers.IO) {
                    appContext.contentResolver.openInputStream(uri)?.use { input ->
                        input.bufferedReader(Charsets.UTF_8).readText()
                    } ?: error("Cannot open input file.")
                }
                val packages = FrozenPackagesBackup.decodeFrozenPackages(rawJson)
                if (packages.isEmpty()) {
                    _message.value = "No valid frozenPackages entries found."
                    return@launch
                }
                val outputs = mutableListOf<String>()
                packages.forEach { packageName ->
                    val result = packageRepository.freeze(packageName)
                    outputs += ShizukuShell.shellResultSummary(result, packageName)
                }
                _message.value = "Imported ${packages.size} package(s); requested disable-user.\n" + outputs.take(12).joinToString("\n")
                refreshPackages()
            }.onFailure { _message.value = it.message ?: "Import failed." }
        }
    }

    private fun runShellOperation(label: String, block: suspend () -> String) {
        viewModelScope.launch {
            val output = runCatching { block() }.getOrElse { it.message ?: "$label failed." }
            _message.value = output
            appendConsole("## $label\n$output")
            refreshPackages()
        }
    }

    private fun appendConsole(text: String) {
        if (text.isBlank()) return
        val current = _consoleOutput.value
        val next = if (current.isBlank()) text else current + "\n\n" + text
        _consoleOutput.value = next.takeLast(30_000)
    }

    private suspend fun copyPickedImage(uri: Uri, destination: File): String = withContext(Dispatchers.IO) {
        destination.parentFile?.mkdirs()
        appContext.contentResolver.openInputStream(uri)?.use { input ->
            destination.outputStream().use { output -> input.copyTo(output) }
        } ?: error("Cannot read selected image.")
        destination.absolutePath
    }
}
