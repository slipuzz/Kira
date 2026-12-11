package com.kira.shell.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.kira.shell.KiraViewModel
import com.kira.shell.R
import com.kira.shell.data.KiraSettings
import com.kira.shell.ui.components.AcrylicCard
import com.kira.shell.ui.components.SectionTitle
import dev.chrisbanes.haze.HazeState
import java.io.File

private val AccentSwatches = listOf(
    0xFF7C4DFF,
    0xFF00D4FF,
    0xFF14F1A5,
    0xFFFF4D8D,
    0xFFFFB84D,
    0xFF4D7CFF,
    0xFFFFFFFF,
    0xFFFF6B6B,
)

@Composable
fun CustomizeScreen(
    viewModel: KiraViewModel,
    hazeState: HazeState,
    blurRadius: Float,
    acrylicOpacity: Float,
    accentColor: Color,
) {
    val wallpaperPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { viewModel.setWallpaper(it) }
    }
    val bannerPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { viewModel.setBannerImage(it) }
    }
    val exportPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let { viewModel.exportFrozenPackages(it) }
    }
    val importPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { viewModel.importFrozenPackages(it) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 18.dp, 16.dp, 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { BannerCustomizationCard(viewModel, hazeState, blurRadius, acrylicOpacity, accentColor, bannerPicker) }
        item { WallpaperCustomizationCard(viewModel, hazeState, blurRadius, acrylicOpacity, accentColor, wallpaperPicker) }
        item { AcrylicCustomizationCard(viewModel, hazeState, blurRadius, acrylicOpacity, accentColor) }
        item { BackupCustomizationCard(viewModel, hazeState, blurRadius, acrylicOpacity, accentColor, exportPicker, importPicker) }
    }
}

@Composable
private fun BannerCustomizationCard(
    viewModel: KiraViewModel,
    hazeState: HazeState,
    blurRadius: Float,
    acrylicOpacity: Float,
    accentColor: Color,
    bannerPicker: ActivityResultLauncher<PickVisualMediaRequest>,
) {
    val settings by viewModel.settings.collectAsState()

    AcrylicCard(
        hazeState = hazeState,
        blurRadius = blurRadius,
        acrylicOpacity = acrylicOpacity,
        accentColor = accentColor,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Palette, contentDescription = null, tint = accentColor)
                Spacer(Modifier.width(10.dp))
                SectionTitle(
                    title = stringResource(R.string.customize_title),
                    subtitle = stringResource(R.string.customize_subtitle),
                    modifier = Modifier.weight(1f),
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.Black.copy(alpha = 0.25f)),
            ) {
                if (settings.bannerImagePath.isNotBlank()) {
                    AsyncImage(
                        model = File(settings.bannerImagePath),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.28f)))
                }
                Text(
                    text = settings.title.ifBlank { KiraSettings.DEFAULT_TITLE },
                    color = Color.White,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.align(Alignment.BottomStart).padding(14.dp),
                )
            }

            OutlinedTextField(
                value = settings.title,
                onValueChange = { viewModel.setTitle(it) },
                label = { Text(stringResource(R.string.banner_title)) },
                placeholder = { Text(KiraSettings.DEFAULT_TITLE) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { bannerPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.choose_banner))
                }
                OutlinedButton(onClick = { viewModel.clearBannerImage() }) { Text(stringResource(R.string.reset)) }
            }
        }
    }
}

@Composable
private fun WallpaperCustomizationCard(
    viewModel: KiraViewModel,
    hazeState: HazeState,
    blurRadius: Float,
    acrylicOpacity: Float,
    accentColor: Color,
    wallpaperPicker: ActivityResultLauncher<PickVisualMediaRequest>,
) {
    val settings by viewModel.settings.collectAsState()

    AcrylicCard(
        hazeState = hazeState,
        blurRadius = blurRadius,
        acrylicOpacity = acrylicOpacity,
        accentColor = accentColor,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionTitle(stringResource(R.string.app_wallpaper), stringResource(R.string.app_wallpaper_subtitle))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.Black.copy(alpha = 0.25f)),
            ) {
                if (settings.wallpaperPath.isNotBlank()) {
                    AsyncImage(
                        model = File(settings.wallpaperPath),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Box(Modifier.fillMaxSize().background(accentColor.copy(alpha = 0.18f)))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { wallpaperPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.weight(1f),
                ) { Text(stringResource(R.string.choose_wallpaper)) }
                OutlinedButton(onClick = { viewModel.clearWallpaper() }) { Text(stringResource(R.string.reset)) }
            }
        }
    }
}

@Composable
private fun AcrylicCustomizationCard(
    viewModel: KiraViewModel,
    hazeState: HazeState,
    blurRadius: Float,
    acrylicOpacity: Float,
    accentColor: Color,
) {
    val settings by viewModel.settings.collectAsState()
    var hexInput by remember { mutableStateOf(accentColor.toHexRgb()) }

    AcrylicCard(
        hazeState = hazeState,
        blurRadius = blurRadius,
        acrylicOpacity = acrylicOpacity,
        accentColor = accentColor,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionTitle(stringResource(R.string.acrylic_title), stringResource(R.string.acrylic_subtitle))
            SliderSetting(
                title = stringResource(R.string.blur_radius),
                valueLabel = stringResource(R.string.blur_value, settings.blurRadius.toInt()),
                value = settings.blurRadius,
                valueRange = 0f..48f,
                onValueChange = { value -> viewModel.setBlurRadius(value) },
            )
            SliderSetting(
                title = stringResource(R.string.acrylic_opacity),
                valueLabel = stringResource(R.string.percent_value, settings.acrylicOpacity),
                value = settings.acrylicOpacity,
                valueRange = 0.05f..0.95f,
                onValueChange = { value -> viewModel.setAcrylicOpacity(value) },
            )

            Text(stringResource(R.string.accent_color), color = Color.White, style = MaterialTheme.typography.titleSmall)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
                AccentSwatches.forEach { swatch ->
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(swatch))
                            .border(2.dp, if (settings.accentColor == swatch) Color.White else Color.Transparent, CircleShape)
                            .clickable {
                                viewModel.setAccentColor(swatch)
                                hexInput = Color(swatch).toHexRgb()
                            },
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.size(34.dp).clip(CircleShape).background(accentColor))
                OutlinedTextField(
                    value = hexInput,
                    onValueChange = { hexInput = it },
                    label = { Text(stringResource(R.string.hex_color)) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Button(onClick = { parseHexColor(hexInput)?.let { viewModel.setAccentColor(it) } }) { Text(stringResource(R.string.apply)) }
            }
        }
    }
}

@Composable
private fun BackupCustomizationCard(
    viewModel: KiraViewModel,
    hazeState: HazeState,
    blurRadius: Float,
    acrylicOpacity: Float,
    accentColor: Color,
    exportPicker: ActivityResultLauncher<String>,
    importPicker: ActivityResultLauncher<Array<String>>,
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
                title = stringResource(R.string.frozen_backup_title),
                subtitle = stringResource(R.string.frozen_backup_subtitle),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { exportPicker.launch("kira-frozen-packages.json") }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.Upload, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.export_json))
                }
                OutlinedButton(
                    onClick = { importPicker.launch(arrayOf("application/json", "text/plain", "*/*")) },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.import_json))
                }
            }
            OutlinedButton(onClick = { viewModel.refreshPackages() }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.refresh_frozen))
            }
        }
    }
}

@Composable
private fun SliderSetting(
    title: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title, color = Color.White)
            Text(valueLabel, color = MaterialTheme.colorScheme.primary)
        }
        Slider(value = value, onValueChange = onValueChange, valueRange = valueRange)
    }
}

private fun parseHexColor(input: String): Long? {
    val clean = input.trim().removePrefix("#").removePrefix("0x")
    if (clean.length != 6) return null
    val rgb = clean.toLongOrNull(16) ?: return null
    return 0xFF000000L or rgb
}

private fun Color.toHexRgb(): String {
    val red = (red * 255).toInt().coerceIn(0, 255)
    val green = (green * 255).toInt().coerceIn(0, 255)
    val blue = (blue * 255).toInt().coerceIn(0, 255)
    return "#%02X%02X%02X".format(red, green, blue)
}
