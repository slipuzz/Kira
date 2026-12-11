package com.kira.shell.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.kira.shell.KiraViewModel
import com.kira.shell.R
import com.kira.shell.data.KiraSettings
import com.kira.shell.overlay.OverlayController
import com.kira.shell.system.PrivateDnsPreset
import com.kira.shell.ui.components.AcrylicCard
import com.kira.shell.ui.components.KiraBadge
import com.kira.shell.ui.components.SectionTitle
import dev.chrisbanes.haze.HazeState
import java.io.File

@Composable
fun DashboardScreen(
    viewModel: KiraViewModel,
    hazeState: HazeState,
    blurRadius: Float,
    acrylicOpacity: Float,
    accentColor: Color,
) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsState()
    val shizukuReady by viewModel.shizukuReady.collectAsState()
    val deviceInfo by viewModel.deviceInfo.collectAsState()
    val privateDns by viewModel.privateDns.collectAsState()
    val overlayEnabled by viewModel.overlayEnabled.collectAsState()
    var customDomain by remember { mutableStateOf(settings.privateDnsCustomDomain) }

    val overlayPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { viewModel.refreshOverlayPermission(context) }

    LaunchedEffect(Unit) {
        viewModel.refreshShizuku()
        viewModel.refreshDeviceInfo()
        viewModel.refreshPrivateDns()
        viewModel.refreshPackages()
    }

    LaunchedEffect(settings.privateDnsCustomDomain) {
        if (customDomain.isBlank()) customDomain = settings.privateDnsCustomDomain
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 18.dp, 16.dp, 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            TopBannerCard(
                settings = settings,
                shizukuReady = shizukuReady,
                modelName = deviceInfo.model.ifBlank { stringResource(R.string.model_fallback) },
                hazeState = hazeState,
                blurRadius = blurRadius,
                acrylicOpacity = acrylicOpacity,
                accentColor = accentColor,
            )
        }

        item {
            AcrylicCard(
                hazeState = hazeState,
                blurRadius = blurRadius,
                acrylicOpacity = acrylicOpacity,
                accentColor = accentColor,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Shield, contentDescription = null, tint = accentColor)
                        Spacer(Modifier.width(10.dp))
                        SectionTitle(
                            title = stringResource(R.string.shizuku_safe_shell_title),
                            subtitle = stringResource(R.string.shizuku_safe_shell_subtitle),
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Text(
                        text = if (shizukuReady) stringResource(R.string.shizuku_active) else stringResource(R.string.shizuku_not_connected),
                        color = if (shizukuReady) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = { viewModel.connectShizuku(context) }, modifier = Modifier.weight(1f)) {
                            Text(if (shizukuReady) stringResource(R.string.recheck) else stringResource(R.string.connect))
                        }
                        OutlinedButton(onClick = { viewModel.refreshShizuku() }) {
                            Icon(Icons.Outlined.Refresh, contentDescription = stringResource(R.string.refresh))
                        }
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
                    SectionTitle(stringResource(R.string.device_summary), stringResource(R.string.device_summary_subtitle))
                    InfoRow(
                        stringResource(R.string.cpu),
                        stringResource(
                            R.string.cpu_value,
                            deviceInfo.cpu.ifBlank { stringResource(R.string.unknown) },
                            deviceInfo.processorCount,
                        ),
                    )
                    InfoRow(stringResource(R.string.android), stringResource(R.string.android_value, deviceInfo.androidVersion, deviceInfo.sdkInt))
                    InfoRow(stringResource(R.string.model), "${deviceInfo.manufacturer} ${deviceInfo.model}".trim())
                    InfoRow(stringResource(R.string.battery_temperature), formatTemperature(deviceInfo.batteryTemperatureC))
                    InfoRow(stringResource(R.string.battery_current), formatCurrentMa(deviceInfo.batteryCurrentMa))
                    InfoRow(
                        stringResource(R.string.ram),
                        stringResource(R.string.ram_value, deviceInfo.availableRamMb, deviceInfo.totalRamMb),
                    )
                    InfoRow(
                        stringResource(R.string.platform_hint),
                        if (deviceInfo.hyperOsHint) stringResource(R.string.hyperos_family) else stringResource(R.string.android_hyperos_ready),
                    )
                    Button(onClick = { viewModel.refreshDeviceInfo() }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.refresh_summary))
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
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionTitle(stringResource(R.string.private_dns_title), stringResource(R.string.private_dns_subtitle))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PrivateDnsPreset.entries.forEach { preset ->
                            FilterChip(
                                selected = privateDns.preset == preset,
                                onClick = { viewModel.applyPrivateDns(preset, customDomain) },
                                label = { Text(privateDnsLabel(preset)) },
                            )
                        }
                    }
                    Text(
                        text = if (privateDns.specifier.isNotBlank()) {
                            stringResource(R.string.dns_current_with_specifier, privateDns.mode, privateDns.specifier)
                        } else {
                            stringResource(R.string.dns_current, privateDns.mode)
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                    )
                    OutlinedTextField(
                        value = customDomain,
                        onValueChange = { customDomain = it },
                        label = { Text(stringResource(R.string.custom_domain)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = { viewModel.applyPrivateDns(PrivateDnsPreset.Custom, customDomain) },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(stringResource(R.string.apply_custom_domain)) }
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
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Speed, contentDescription = null, tint = accentColor)
                        Spacer(Modifier.width(10.dp))
                        SectionTitle(
                            title = stringResource(R.string.floating_monitor),
                            subtitle = stringResource(R.string.floating_monitor_subtitle),
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Button(
                        onClick = {
                            if (overlayEnabled) {
                                viewModel.setOverlayEnabled(context, false, settings.accentColor)
                            } else if (OverlayController.canDraw(context)) {
                                viewModel.setOverlayEnabled(context, true, settings.accentColor)
                            } else {
                                overlayPermissionLauncher.launch(OverlayController.permissionIntent(context))
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Outlined.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (overlayEnabled) stringResource(R.string.stop_floating_monitor) else stringResource(R.string.start_floating_monitor))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KiraBadge(stringResource(R.string.badge_fps), accentColor)
                        KiraBadge(stringResource(R.string.badge_battery_temp), accentColor)
                        KiraBadge(stringResource(R.string.badge_current_ma), accentColor)
                        KiraBadge(stringResource(R.string.badge_glass_overlay), accentColor)
                    }
                }
            }
        }
    }
}

@Composable
private fun privateDnsLabel(preset: PrivateDnsPreset): String = stringResource(
    when (preset) {
        PrivateDnsPreset.Off -> R.string.dns_off
        PrivateDnsPreset.Auto -> R.string.dns_auto
        PrivateDnsPreset.AdGuard -> R.string.dns_adguard
        PrivateDnsPreset.Custom -> R.string.dns_custom
    },
)

@Composable
private fun formatTemperature(value: Float?): String =
    value?.let { stringResource(R.string.temperature_value, it) } ?: stringResource(R.string.metric_na)

@Composable
private fun formatCurrentMa(value: Float?): String =
    value?.let { stringResource(R.string.current_value, it) } ?: stringResource(R.string.metric_na)

@Composable
private fun TopBannerCard(
    settings: KiraSettings,
    shizukuReady: Boolean,
    modelName: String,
    hazeState: HazeState,
    blurRadius: Float,
    acrylicOpacity: Float,
    accentColor: Color,
) {
    AcrylicCard(
        hazeState = hazeState,
        blurRadius = blurRadius,
        acrylicOpacity = acrylicOpacity,
        accentColor = accentColor,
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(205.dp),
    ) {
        Box(Modifier.fillMaxSize()) {
            if (settings.bannerImagePath.isNotBlank()) {
                AsyncImage(
                    model = File(settings.bannerImagePath),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(Color(0xFF151827), accentColor.copy(alpha = 0.36f), Color.Black))),
                )
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f)))),
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = settings.title.ifBlank { KiraSettings.DEFAULT_TITLE },
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    KiraBadge(if (shizukuReady) stringResource(R.string.shizuku_active) else stringResource(R.string.shizuku_ready), accentColor)
                    KiraBadge(stringResource(R.string.safe_shell), accentColor)
                    KiraBadge(modelName, accentColor)
                }
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.width(12.dp))
        Text(value, color = Color.White, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f), maxLines = 2)
    }
}
