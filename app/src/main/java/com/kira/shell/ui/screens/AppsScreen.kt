package com.kira.shell.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.InstallMobile
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Search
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kira.shell.KiraViewModel
import com.kira.shell.R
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
                    SectionTitle(stringResource(R.string.apps_title), stringResource(R.string.apps_subtitle))
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = { Text(stringResource(R.string.search)) },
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
                                label = { Text(appFilterLabel(item)) },
                            )
                        }
                    }
                    Text(
                        text = if (packagesLoading) {
                            stringResource(R.string.packages_loading)
                        } else {
                            stringResource(R.string.packages_count, filtered.size, packages.size)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { viewModel.refreshPackages() }, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.refresh)) }
                        OutlinedButton(onClick = { viewModel.selectPackage(null) }) { Text(stringResource(R.string.clear)) }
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
                            title = stringResource(R.string.apk_installer),
                            subtitle = stringResource(R.string.apk_installer_subtitle),
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Button(
                        onClick = { apkPicker.launch(arrayOf("application/vnd.android.package-archive", "*/*")) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.choose_apk))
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
            title = if (pkg.isFrozen) stringResource(R.string.pending_unfreeze_title) else stringResource(R.string.pending_freeze_title),
            message = if (pkg.isFrozen) {
                stringResource(R.string.pending_unfreeze_message, pkg.packageName)
            } else {
                stringResource(R.string.pending_freeze_message, pkg.packageName)
            },
            confirmLabel = if (pkg.isFrozen) stringResource(R.string.unfreeze) else stringResource(R.string.freeze),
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
            title = stringResource(R.string.safe_uninstall_title),
            message = stringResource(R.string.safe_uninstall_message, pkg.packageName, pkg.packageName),
            confirmLabel = stringResource(R.string.safe_uninstall),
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
private fun appFilterLabel(filter: AppFilter): String = stringResource(
    when (filter) {
        AppFilter.All -> R.string.filter_all
        AppFilter.User -> R.string.filter_user
        AppFilter.System -> R.string.filter_system
        AppFilter.Frozen -> R.string.filter_frozen
        AppFilter.Unfrozen -> R.string.filter_unfrozen
    },
)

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
                KiraBadge(if (pkg.isSystem) stringResource(R.string.badge_system) else stringResource(R.string.badge_user), accentColor)
                KiraBadge(if (pkg.isFrozen) stringResource(R.string.badge_frozen) else stringResource(R.string.badge_active), accentColor)
                pkg.versionName?.let { KiraBadge(stringResource(R.string.version_badge, it), accentColor) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                if (pkg.isFrozen) {
                    OutlinedButton(onClick = onUnfreeze) {
                        Icon(Icons.Outlined.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp)); Text(stringResource(R.string.unfreeze))
                    }
                } else {
                    OutlinedButton(onClick = onFreeze) {
                        Icon(Icons.Outlined.AcUnit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp)); Text(stringResource(R.string.freeze))
                    }
                }
                OutlinedButton(onClick = onUninstall) {
                    Icon(Icons.Outlined.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp)); Text(stringResource(R.string.uninstall))
                }
                OutlinedButton(onClick = onRestore) {
                    Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp)); Text(stringResource(R.string.restore))
                }
                OutlinedButton(onClick = onBackupApk) {
                    Icon(Icons.Outlined.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp)); Text(stringResource(R.string.backup_apk))
                }
                OutlinedButton(onClick = onOpen) {
                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp)); Text(stringResource(R.string.app_ops))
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
            SectionTitle(stringResource(R.string.selected_app, pkg.label), pkg.packageName)
            Button(onClick = onRefreshAppOps, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.refresh_app_ops)) }
            AppOpsController.OPS.forEach { op ->
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(appOpLabel(op.op), color = Color.White, style = MaterialTheme.typography.titleSmall)
                    Text(op.op, color = accentColor, style = MaterialTheme.typography.labelSmall)
                    Text(
                        appOps[op.op] ?: stringResource(R.string.app_op_querying),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppOpsController.MODES.forEach { mode ->
                            FilterChip(
                                selected = appOps[op.op]?.contains(mode, ignoreCase = true) == true,
                                onClick = { onSetAppOp(op.op, mode) },
                                label = { Text(appOpModeLabel(mode)) },
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.app_ops_footer),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun appOpLabel(op: String): String {
    val resource = when (op) {
        "RUN_IN_BACKGROUND" -> R.string.app_op_run_background
        "WAKE_LOCK" -> R.string.app_op_wake_lock
        "READ_CLIPBOARD" -> R.string.app_op_read_clipboard
        else -> return op
    }
    return stringResource(resource)
}

@Composable
private fun appOpModeLabel(mode: String): String {
    val resource = when (mode) {
        "allow" -> R.string.app_op_mode_allow
        "deny" -> R.string.app_op_mode_deny
        else -> return mode
    }
    return stringResource(resource)
}
