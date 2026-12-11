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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.kira.shell.KiraViewModel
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
                title = "HyperOS tweaks",
                subtitle = "Safe shell presets for HyperOS / Android. No root; unsupported ROM keys are reported, not hidden.",
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                Button(onClick = { viewModel.runHyperOsUnlock120Hz() }) {
                    Icon(Icons.Outlined.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp)); Text("Unlock 120 Hz")
                }
                Button(onClick = { viewModel.runHyperOsDisableAdsAnalytics() }) {
                    Text("Disable ads + analytics")
                }
            }
            Text(
                text = "120 Hz preset clears/freezes `${com.kira.shell.system.HyperOsTweaks.POWERKEEPER_PACKAGE}` when present and requests common refresh-rate settings. Ads preset checks known `msa`, `analytics`, `systemAdSolution`, and `daemon` packages.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Animation speed", color = Color.White)
                    Text("%.2fx".format(animationScale), color = accentColor, fontFamily = FontFamily.Monospace)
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
                    text = "Sets `window_animation_scale`, `transition_animation_scale`, `animator_duration_scale`. Step 0.05x.",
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
                            label = { Text("${preset}x") },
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
                title = "Shizuku file explorer",
                subtitle = "Open closed `Android/data` and `Android/obb`. Copy, delete, rename. Shell UID 2000, not root; ROM restrictions can still apply.",
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = currentRoot == ShizukuFileManager.ANDROID_DATA_ROOT,
                    onClick = {
                        currentRoot = ShizukuFileManager.ANDROID_DATA_ROOT
                        currentPath = currentRoot
                    },
                    label = { Text("Android/data") },
                )
                FilterChip(
                    selected = currentRoot == ShizukuFileManager.ANDROID_OBB_ROOT,
                    onClick = {
                        currentRoot = ShizukuFileManager.ANDROID_OBB_ROOT
                        currentPath = currentRoot
                    },
                    label = { Text("Android/obb") },
                )
                Button(onClick = { requestReload() }) { Text(if (loading) "Loading…" else "Refresh") }
            }

            Text(currentPath, color = accentColor, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { currentPath = ShizukuFileManager.parentOf(currentPath, currentRoot) },
                    enabled = currentPath.trimEnd('/') != currentRoot.trimEnd('/'),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp)); Text("Up")
                }
                OutlinedButton(onClick = { viewModel.showMessage("Current folder: $currentPath") }) { Text("Info") }
            }

            if (entries.isEmpty()) {
                Text(
                    text = if (loading) "Reading folder…" else "Empty folder, unavailable path, or Shizuku not granted.",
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
                        onOpen = { if (entry.isDirectory) currentPath = entry.path else viewModel.showMessage("File: ${entry.path}") },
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
            title = "Copy ${target.name}",
            label = "Destination path or name in current folder",
            value = copyDestination,
            onValueChange = { copyDestination = it },
            confirmLabel = "Copy",
            onConfirm = { destination ->
                val finalDestination = if (destination.contains('/')) {
                    destination
                } else {
                    ShizukuFileManager.joinPath(currentPath, destination)
                }
                scope.launch {
                    val result = ShizukuFileManager.copy(target.path, finalDestination)
                    viewModel.showMessage(if (result.isSuccess) "Copied to $finalDestination" else "Copy failed: ${result.output}")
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
            title = "Rename ${target.name}",
            label = "New name or full destination path",
            value = renameValue,
            onValueChange = { renameValue = it },
            confirmLabel = "Rename",
            onConfirm = { newName ->
                val destination = ShizukuFileManager.renameDestination(target.path, newName, currentPath)
                scope.launch {
                    val result = ShizukuFileManager.rename(target.path, destination)
                    viewModel.showMessage(if (result.isSuccess) "Renamed to $destination" else "Rename failed: ${result.output}")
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
            title = "Delete ${target.name}?",
            message = buildString {
                append(target.path)
                append("\n\n")
                if (target.isDirectory) append("This recursively deletes a folder. ") else append("This deletes a file. ")
                append("Kira will run `rm`. This cannot always be undone.")
            },
            confirmLabel = "Delete",
            onConfirm = {
                scope.launch {
                    val result = ShizukuFileManager.delete(target.path)
                    viewModel.showMessage(if (result.isSuccess) "Deleted ${target.name}" else "Delete failed: ${result.output}")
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
                Text(entry.displaySize, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
            TextButton(onClick = onToggle) { Text(if (expanded) "Less" else "Actions") }
        }
        if (expanded) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                OutlinedButton(onClick = onOpen) {
                    Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp)); Text(if (entry.isDirectory) "Open" else "Info")
                }
                OutlinedButton(onClick = onCopy) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp)); Text("Copy")
                }
                OutlinedButton(onClick = onRename) {
                    Icon(Icons.Outlined.DriveFileRenameOutline, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp)); Text("Rename")
                }
                OutlinedButton(onClick = onDelete) {
                    Icon(Icons.Outlined.Delete, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp)); Text("Delete")
                }
            }
        }
    }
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
                    TextButton(onClick = onDismiss) { Text("Cancel") }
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
                    title = "Mini ADB console",
                    subtitle = "Runs one shell command through Shizuku as ADB shell (UID 2000), not root. History saved locally.",
                    modifier = Modifier.weight(1f),
                )
            }

            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                label = { Text("Shell command, e.g. pm list packages | head") },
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
                ) { Text("Run") }
                OutlinedButton(onClick = viewModel::clearConsole) { Text("Clear") }
            }
            Button(onClick = viewModel::enableWirelessAdbTcpip5555, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Outlined.Wifi, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp)); Text("Activate wireless ADB · tcpip 5555")
            }

            if (history.isNotEmpty()) {
                Text("History", color = Color.White, style = MaterialTheme.typography.titleSmall)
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

            Text("Output", color = Color.White, style = MaterialTheme.typography.titleSmall)
            Text(
                text = consoleOutput.ifBlank { "Console output will appear here." },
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
