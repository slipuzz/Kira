package com.kira.shell.ui.screens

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.kira.shell.KiraViewModel
import com.kira.shell.R
import com.kira.shell.files.ShizukuFileEntry
import com.kira.shell.files.ShizukuFileManager
import com.kira.shell.ui.components.AcrylicCard
import com.kira.shell.ui.components.ConfirmDialog
import com.kira.shell.ui.components.SectionTitle
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun TweaksFilesScreen(
    viewModel: KiraViewModel,
    hazeState: HazeState,
    blurRadius: Float,
    acrylicOpacity: Float,
    accentColor: Color,
) {
    val settings by viewModel.settings.collectAsState()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 18.dp, 16.dp, 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            HyperOsPanel(
                viewModel = viewModel,
                hazeState = hazeState,
                blurRadius = blurRadius,
                acrylicOpacity = acrylicOpacity,
                accentColor = accentColor,
                initialAnimationScale = settings.animationScale,
            )
        }
        item {
            FileExplorerPanel(
                viewModel = viewModel,
                hazeState = hazeState,
                blurRadius = blurRadius,
                acrylicOpacity = acrylicOpacity,
                accentColor = accentColor,
            )
        }
        item {
            ConsolePanel(
                viewModel = viewModel,
                hazeState = hazeState,
                blurRadius = blurRadius,
                acrylicOpacity = acrylicOpacity,
                accentColor = accentColor,
            )
        }
    }
}

@Composable
private fun HyperOsPanel(
    viewModel: KiraViewModel,
    hazeState: HazeState,
    blurRadius: Float,
    acrylicOpacity: Float,
    accentColor: Color,
    initialAnimationScale: Float,
) {
    var animationScale by remember { mutableFloatStateOf(initialAnimationScale) }
    LaunchedEffect(initialAnimationScale) { animationScale = initialAnimationScale }

    AcrylicCard(
        hazeState = hazeState,
        blurRadius = blurRadius,
        acrylicOpacity = acrylicOpacity,
        accentColor = accentColor,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionTitle(
                title = stringResource(R.string.hyperos_title),
                subtitle = stringResource(R.string.hyperos_subtitle),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                Button(onClick = { viewModel.runHyperOsUnlock120Hz() }) {
                    Icon(Icons.Outlined.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.unlock_120))
                }
                Button(onClick = { viewModel.runHyperOsDisableAdsAnalytics() }) {
                    Text(stringResource(R.string.disable_ads))
                }
            }
            Text(
                text = stringResource(R.string.hyperos_hint),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.animation_speed), color = Color.White)
                    Text(stringResource(R.string.animation_speed_value, animationScale), color = accentColor, fontFamily = FontFamily.Monospace)
                }
                Slider(
                    value = animationScale,
                    onValueChange = { value ->
                        animationScale = ((value / 0.05f).roundToInt() * 0.05f).coerceIn(0f, 2f)
                    },
                    onValueChangeFinished = { viewModel.setAnimationScale(animationScale) },
                    valueRange = 0f..2f,
                    steps = 39,
                )
                Text(
                    text = stringResource(R.string.animation_hint),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0.5f, 1.0f, 1.5f, 2.0f).forEach { preset ->
                        FilterChip(
                            selected = animationScale == preset,
                            onClick = {
                                animationScale = preset
                                viewModel.setAnimationScale(preset)
                            },
                            label = { Text(stringResource(R.string.animation_speed_value, preset)) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FileExplorerPanel(
    viewModel: KiraViewModel,
    hazeState: HazeState,
    blurRadius: Float,
    acrylicOpacity: Float,
    accentColor: Color,
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var currentRoot by remember { mutableStateOf(ShizukuFileManager.ANDROID_DATA_ROOT) }
    var currentPath by remember { mutableStateOf(ShizukuFileManager.ANDROID_DATA_ROOT) }
    var entries by remember { mutableStateOf<List<ShizukuFileEntry>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var reloadCounter by remember { mutableStateOf(0) }
    var actionTarget by remember { mutableStateOf<ShizukuFileEntry?>(null) }

    var copyTarget by remember { mutableStateOf<ShizukuFileEntry?>(null) }
    var copyDestination by remember { mutableStateOf("") }
    var renameTarget by remember { mutableStateOf<ShizukuFileEntry?>(null) }
    var renameValue by remember { mutableStateOf("") }
    var deleteTarget by remember { mutableStateOf<ShizukuFileEntry?>(null) }

    suspend fun reload() {
        loading = true
        entries = runCatching { ShizukuFileManager.listDirectory(currentPath) }.getOrDefault(emptyList())
        loading = false
    }

    fun requestReload() { reloadCounter += 1 }

    LaunchedEffect(currentPath, currentRoot, reloadCounter) { reload() }

    AcrylicCard(
        hazeState = hazeState,
        blurRadius = blurRadius,
        acrylicOpacity = acrylicOpacity,
        accentColor = accentColor,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionTitle(
                title = stringResource(R.string.files_title),
                subtitle = stringResource(R.string.files_subtitle),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = currentRoot == ShizukuFileManager.ANDROID_DATA_ROOT,
                    onClick = {
                        currentRoot = ShizukuFileManager.ANDROID_DATA_ROOT
                        currentPath = currentRoot
                    },
                    label = { Text(stringResource(R.string.files_root_data)) },
                )
                FilterChip(
                    selected = currentRoot == ShizukuFileManager.ANDROID_OBB_ROOT,
                    onClick = {
                        currentRoot = ShizukuFileManager.ANDROID_OBB_ROOT
                        currentPath = currentRoot
                    },
                    label = { Text(stringResource(R.string.files_root_obb)) },
                )
                Button(onClick = { requestReload() }) { Text(if (loading) stringResource(R.string.loading) else stringResource(R.string.refresh)) }
            }

            Text(currentPath, color = accentColor, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { currentPath = ShizukuFileManager.parentOf(currentPath, currentRoot) },
                    enabled = currentPath.trimEnd('/') != currentRoot.trimEnd('/'),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp)); Text(stringResource(R.string.up))
                }
                OutlinedButton(onClick = { viewModel.showMessage(context.getString(R.string.current_folder, currentPath)) }) { Text(stringResource(R.string.info)) }
            }

            if (entries.isEmpty()) {
                Text(
                    text = if (loading) stringResource(R.string.reading_folder) else stringResource(R.string.empty_folder),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.height(460.dp).verticalScroll(rememberScrollState())) {
                entries.forEach { entry ->
                    FileEntryCard(
                        entry = entry,
                        accentColor = accentColor,
                        expanded = actionTarget?.path == entry.path,
                        onToggle = { actionTarget = if (actionTarget?.path == entry.path) null else entry },
                        onOpen = { if (entry.isDirectory) currentPath = entry.path else viewModel.showMessage(context.getString(R.string.file_info, entry.path)) },
                        onCopy = {
                            copyTarget = entry
                            copyDestination = ShizukuFileManager.joinPath(currentPath, "${entry.name}.copy")
                        },
                        onRename = {
                            renameTarget = entry
                            renameValue = entry.name
                        },
                        onDelete = { deleteTarget = entry },
                    )
                }
            }
        }
    }

    copyTarget?.let { target ->
        TextInputDialog(
            title = stringResource(R.string.copy_dialog_title, target.name),
            label = stringResource(R.string.copy_dialog_label),
            value = copyDestination,
            onValueChange = { copyDestination = it },
            confirmLabel = stringResource(R.string.copy),
            onConfirm = { destination ->
                val finalDestination = if (destination.contains('/')) {
                    destination
                } else {
                    ShizukuFileManager.joinPath(currentPath, destination)
                }
                scope.launch {
                    val result = ShizukuFileManager.copy(target.path, finalDestination)
                    viewModel.showMessage(
                        if (result.isSuccess) {
                            context.getString(R.string.copy_success, finalDestination)
                        } else {
                            context.getString(R.string.copy_failed, result.output)
                        },
                    )
                    requestReload()
                }
                copyTarget = null
            },
            onDismiss = { copyTarget = null },
            hazeState = hazeState,
            blurRadius = blurRadius,
            acrylicOpacity = acrylicOpacity,
            accentColor = accentColor,
        )
    }

    renameTarget?.let { target ->
        TextInputDialog(
            title = stringResource(R.string.rename_dialog_title, target.name),
            label = stringResource(R.string.rename_dialog_label),
            value = renameValue,
            onValueChange = { renameValue = it },
            confirmLabel = stringResource(R.string.rename),
            onConfirm = { newName ->
                val destination = ShizukuFileManager.renameDestination(target.path, newName, currentPath)
                scope.launch {
                    val result = ShizukuFileManager.rename(target.path, destination)
                    viewModel.showMessage(
                        if (result.isSuccess) {
                            context.getString(R.string.rename_success, destination)
                        } else {
                            context.getString(R.string.rename_failed, result.output)
                        },
                    )
                    requestReload()
                }
                renameTarget = null
            },
            onDismiss = { renameTarget = null },
            hazeState = hazeState,
            blurRadius = blurRadius,
            acrylicOpacity = acrylicOpacity,
            accentColor = accentColor,
        )
    }

    deleteTarget?.let { target ->
        ConfirmDialog(
            title = stringResource(R.string.delete_dialog_title, target.name),
            message = target.path + "\n\n" +
                (if (target.isDirectory) stringResource(R.string.delete_folder) else stringResource(R.string.delete_file)) +
                stringResource(R.string.delete_dialog_suffix),
            confirmLabel = stringResource(R.string.delete),
            onConfirm = {
                scope.launch {
                    val result = ShizukuFileManager.delete(target.path)
                    viewModel.showMessage(
                        if (result.isSuccess) {
                            context.getString(R.string.deleted, target.name)
                        } else {
                            context.getString(R.string.delete_failed, result.output)
                        },
                    )
                    requestReload()
                }
            },
            onDismiss = { deleteTarget = null },
            hazeState = hazeState,
            blurRadius = blurRadius,
            acrylicOpacity = acrylicOpacity,
            accentColor = accentColor,
            destructive = true,
        )
    }
}

@Composable
private fun FileEntryCard(
    entry: ShizukuFileEntry,
    accentColor: Color,
    expanded: Boolean,
    onToggle: () -> Unit,
    onOpen: () -> Unit,
    onCopy: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Icon(
                imageVector = if (entry.isDirectory) Icons.Outlined.Folder else Icons.Outlined.InsertDriveFile,
                contentDescription = null,
                tint = if (entry.isDirectory) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(entry.name, color = Color.White, maxLines = 1)
                Text(fileSizeLabel(entry), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
            TextButton(onClick = onToggle) { Text(if (expanded) stringResource(R.string.less) else stringResource(R.string.actions)) }
        }
        if (expanded) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                OutlinedButton(onClick = onOpen) {
                    Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp)); Text(if (entry.isDirectory) stringResource(R.string.open) else stringResource(R.string.info))
                }
                OutlinedButton(onClick = onCopy) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp)); Text(stringResource(R.string.copy))
                }
                OutlinedButton(onClick = onRename) {
                    Icon(Icons.Outlined.DriveFileRenameOutline, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp)); Text(stringResource(R.string.rename))
                }
                OutlinedButton(onClick = onDelete) {
                    Icon(Icons.Outlined.Delete, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp)); Text(stringResource(R.string.delete))
                }
            }
        }
    }
}

@Composable
private fun fileSizeLabel(entry: ShizukuFileEntry): String {
    if (entry.isDirectory) return stringResource(R.string.folder)
    val size = entry.sizeBytes
    if (size < 1024) return stringResource(R.string.size_bytes, size)
    val kib = size / 1024.0
    if (kib < 1024) return stringResource(R.string.size_kb, kib)
    val mib = kib / 1024.0
    if (mib < 1024) return stringResource(R.string.size_mb, mib)
    return stringResource(R.string.size_gb, mib / 1024.0)
}

@Composable
private fun TextInputDialog(
    title: String,
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    confirmLabel: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
    hazeState: HazeState,
    blurRadius: Float,
    acrylicOpacity: Float,
    accentColor: Color,
) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        AcrylicCard(
            hazeState = hazeState,
            blurRadius = blurRadius,
            acrylicOpacity = acrylicOpacity,
            accentColor = accentColor,
            cornerRadius = 28.dp,
            contentPadding = PaddingValues(20.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(title, style = MaterialTheme.typography.titleLarge, color = Color.White)
                OutlinedTextField(
                    value = value,
                    onValueChange = onValueChange,
                    label = { Text(label) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = false,
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
                    Button(
                        onClick = { if (value.isNotBlank()) onConfirm(value) },
                        enabled = value.isNotBlank(),
                        modifier = Modifier.padding(start = 8.dp),
                    ) { Text(confirmLabel) }
                }
            }
        }
    }
}

@Composable
private fun ConsolePanel(
    viewModel: KiraViewModel,
    hazeState: HazeState,
    blurRadius: Float,
    acrylicOpacity: Float,
    accentColor: Color,
) {
    val consoleOutput by viewModel.consoleOutput.collectAsState()
    val history by viewModel.consoleHistory.collectAsState()
    var input by remember { mutableStateOf("") }

    AcrylicCard(
        hazeState = hazeState,
        blurRadius = blurRadius,
        acrylicOpacity = acrylicOpacity,
        accentColor = accentColor,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Terminal, contentDescription = null, tint = accentColor)
                Spacer(Modifier.width(10.dp))
                SectionTitle(
                    title = stringResource(R.string.console_title),
                    subtitle = stringResource(R.string.console_subtitle),
                    modifier = Modifier.weight(1f),
                )
            }

            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                label = { Text(stringResource(R.string.console_input)) },
                modifier = Modifier.fillMaxWidth(),
                minLines = 1,
                maxLines = 4,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        viewModel.runConsoleCommand(input)
                        input = ""
                    },
                    enabled = input.isNotBlank(),
                    modifier = Modifier.weight(1f),
                ) { Text(stringResource(R.string.run)) }
                OutlinedButton(onClick = viewModel::clearConsole) { Text(stringResource(R.string.clear)) }
            }
            Button(onClick = viewModel::enableWirelessAdbTcpip5555, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Outlined.Wifi, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.wireless_adb))
            }

            if (history.isNotEmpty()) {
                Text(stringResource(R.string.history), color = Color.White, style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    history.takeLast(16).reversed().forEach { command ->
                        FilterChip(
                            selected = false,
                            onClick = { input = command },
                            label = { Text(command.take(48), maxLines = 1) },
                        )
                    }
                }
            }

            Text(stringResource(R.string.output), color = Color.White, style = MaterialTheme.typography.titleSmall)
            Text(
                text = consoleOutput.ifBlank { stringResource(R.string.console_empty) },
                color = if (consoleOutput.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else Color(0xFFD7F5E8),
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(10.dp),
            )
        }
    }
}
