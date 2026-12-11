package com.kira.shell.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.InstallMobile
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Snowflake
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kira.shell.KiraViewModel
import com.kira.shell.system.AppFilter
import com.kira.shell.system.AppOpsController
import com.kira.shell.system.KiraPackage
import com.kira.shell.ui.components.AcrylicCard
import com.kira.shell.ui.components.ConfirmDialog
import com.kira.shell.ui.components.KiraBadge
import com.kira.shell.ui.components.SectionTitle
import dev.chrisbanes.haze.HazeState

@Composable
fun AppsScreen(
    viewModel: KiraViewModel,
    hazeState: HazeState,
    blurRadius: Float,
    acrylicOpacity: Float,
    accentColor: Color,
) {
    val packages by viewModel.packages.collectAsState()
    val packagesLoading by viewModel.packagesLoading.collectAsState()
    val selectedPackage by viewModel.selectedPackage.collectAsState()
    val appOps by viewModel.appOps.collectAsState()
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(AppFilter.All) }
    var pendingUninstall by remember { mutableStateOf<KiraPackage?>(null) }
    var pendingFreeze by remember { mutableStateOf<KiraPackage?>(null) }

    val apkPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(viewModel::installApk)
    }

    LaunchedEffect(Unit) { viewModel.refreshPackages() }

    val filtered = packages.filter { pkg ->
        val matchesQuery = query.isBlank() ||
            pkg.packageName.contains(query, ignoreCase = true) ||
            pkg.label.contains(query, ignoreCase = true)
        val matchesFilter = when (filter) {
            AppFilter.All -> true
            AppFilter.User -> pkg.isUser
            AppFilter.System -> pkg.isSystem
            AppFilter.Frozen -> pkg.isFrozen
            AppFilter.Unfrozen -> !pkg.isFrozen
        }
        matchesQuery && matchesFilter
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 18.dp, 16.dp, 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            AcrylicCard(
                hazeState = hazeState,
                blurRadius = blurRadius,
                acrylicOpacity = acrylicOpacity,
                accentColor = accentColor,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitle(
                        title = "Apps & App Ops",
                        subtitle = "System + user packages, safe reversible operations, per-app Android App Ops. Shizuku shell only; no root.",
                    )
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = { Text("Search package or app name") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AppFilter.entries.forEach { item ->
                            FilterChip(
                                selected = filter == item,
                                onClick = { filter = item },
                                label = { Text(item.label) },
                            )
                        }
                    }
                    Text(
                        text = if (packagesLoading) "Loading packages…" else "${filtered.size} shown / ${packages.size} total",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { viewModel.refreshPackages() }, modifier = Modifier.weight(1f)) { Text("Refresh") }
                        OutlinedButton(onClick = { viewModel.selectPackage(null) }) { Text("Clear") }
                    }
                }
            }
        }

        item {
            AcrylicCard(
                hazeState = hazeState,
                blurRadius = blurRadius,
                acrylicOpacity = acrylicOpacity,
                accentColor = accentColor,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.InstallMobile, contentDescription = null, tint = accentColor)
                        Spacer(Modifier.width(10.dp))
                        SectionTitle(
                            title = "APK installer",
                            subtitle = "Uses `pm install --bypass-low-target-sdk-block`. Review APKs from trusted sources.",
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Button(
                        onClick = { apkPicker.launch(arrayOf("application/vnd.android.package-archive", "*/*")) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Choose APK")
                    }
                }
            }
        }

        selectedPackage?.let { pkg ->
            item {
                PackageDetailsCard(
                    pkg = pkg,
                    appOps = appOps,
                    hazeState = hazeState,
                    blurRadius = blurRadius,
                    acrylicOpacity = acrylicOpacity,
                    accentColor = accentColor,
                    onSetAppOp = viewModel::setAppOp,
                    onRefreshAppOps = viewModel::refreshSelectedAppOps,
                )
            }
        }

        items(filtered, key = { it.packageName }) { pkg ->
            PackageCard(
                pkg = pkg,
                hazeState = hazeState,
                blurRadius = blurRadius,
                acrylicOpacity = acrylicOpacity,
                accentColor = accentColor,
                onOpen = { viewModel.selectPackage(pkg) },
                onFreeze = { pendingFreeze = pkg },
                onUnfreeze = { viewModel.freezePackage(pkg, freeze = false) },
                onUninstall = { pendingUninstall = pkg },
                onRestore = { viewModel.restorePackage(pkg) },
                onBackupApk = { viewModel.backupApk(pkg) },
            )
        }
    }

    pendingFreeze?.let { pkg ->
        ConfirmDialog(
            title = if (pkg.isFrozen) "Unfreeze app?" else "Freeze app?",
            message = if (pkg.isFrozen) {
                "Run `pm enable` for ${pkg.packageName}."
            } else {
                "Run `pm disable-user` for ${pkg.packageName}. You can unfreeze it anytime. System-app behavior varies by ROM."
            },
            confirmLabel = if (pkg.isFrozen) "Unfreeze" else "Freeze",
            onConfirm = { viewModel.freezePackage(pkg, freeze = !pkg.isFrozen) },
            onDismiss = { pendingFreeze = null },
            hazeState = hazeState,
            blurRadius = blurRadius,
            acrylicOpacity = acrylicOpacity,
            accentColor = accentColor,
        )
    }

    pendingUninstall?.let { pkg ->
        ConfirmDialog(
            title = "Safe uninstall for user 0?",
            message = buildString {
                append("Package: ${pkg.packageName}\n\n")
                append("Command: pm uninstall -k --user 0 ${pkg.packageName}\n\n")
                append("Removes it for current user, keeps app data/cache with -k. Restore uses `cmd package install-existing`. ")
                append("System app restoration depends on ROM; back up APK first if needed.")
            },
            confirmLabel = "Uninstall safe",
            onConfirm = { viewModel.safeUninstall(pkg) },
            onDismiss = { pendingUninstall = null },
            hazeState = hazeState,
            blurRadius = blurRadius,
            acrylicOpacity = acrylicOpacity,
            accentColor = accentColor,
            destructive = true,
        )
    }
}

@Composable
private fun PackageCard(
    pkg: KiraPackage,
    hazeState: HazeState,
    blurRadius: Float,
    acrylicOpacity: Float,
    accentColor: Color,
    onOpen: () -> Unit,
    onFreeze: () -> Unit,
    onUnfreeze: () -> Unit,
    onUninstall: () -> Unit,
    onRestore: () -> Unit,
    onBackupApk: () -> Unit,
) {
    AcrylicCard(
        hazeState = hazeState,
        blurRadius = blurRadius,
        acrylicOpacity = acrylicOpacity,
        accentColor = accentColor,
        modifier = Modifier.fillMaxWidth(),
        onClick = onOpen,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Android, contentDescription = null, tint = accentColor, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(pkg.label, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    Text(pkg.packageName, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                KiraBadge(if (pkg.isSystem) "System" else "User", accentColor)
                KiraBadge(if (pkg.isFrozen) "Frozen" else "Active", accentColor)
                pkg.versionName?.let { KiraBadge("v$it", accentColor) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                if (pkg.isFrozen) {
                    OutlinedButton(onClick = onUnfreeze) {
                        Icon(Icons.Outlined.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp)); Text("Unfreeze")
                    }
                } else {
                    OutlinedButton(onClick = onFreeze) {
                        Icon(Icons.Outlined.AcUnit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp)); Text("Freeze")
                    }
                }
                OutlinedButton(onClick = onUninstall) {
                    Icon(Icons.Outlined.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp)); Text("Uninstall")
                }
                OutlinedButton(onClick = onRestore) {
                    Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp)); Text("Restore")
                }
                OutlinedButton(onClick = onBackupApk) {
                    Icon(Icons.Outlined.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp)); Text("Backup APK")
                }
                OutlinedButton(onClick = onOpen) {
                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp)); Text("App Ops")
                }
            }
        }
    }
}

@Composable
private fun PackageDetailsCard(
    pkg: KiraPackage,
    appOps: Map<String, String>,
    hazeState: HazeState,
    blurRadius: Float,
    acrylicOpacity: Float,
    accentColor: Color,
    onSetAppOp: (String, String) -> Unit,
    onRefreshAppOps: () -> Unit,
) {
    AcrylicCard(
        hazeState = hazeState,
        blurRadius = blurRadius,
        acrylicOpacity = acrylicOpacity,
        accentColor = accentColor,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionTitle(
                title = "Selected app: ${pkg.label}",
                subtitle = pkg.packageName,
            )
            Button(onClick = onRefreshAppOps, modifier = Modifier.fillMaxWidth()) { Text("Refresh App Ops") }
            AppOpsController.OPS.forEach { op ->
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(op.label, color = Color.White, style = MaterialTheme.typography.titleSmall)
                    Text(op.op, color = accentColor, style = MaterialTheme.typography.labelSmall)
                    Text(
                        appOps[op.op] ?: "Querying `appops get`…",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppOpsController.MODES.forEach { mode ->
                            FilterChip(
                                selected = appOps[op.op]?.contains(mode, ignoreCase = true) == true,
                                onClick = { onSetAppOp(op.op, mode) },
                                label = { Text(mode) },
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "READ_CLIPBOARD, WAKE_LOCK and RUN_IN_BACKGROUND are sent with `appops set`. Denying ops can break app features; re-allow anytime.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
