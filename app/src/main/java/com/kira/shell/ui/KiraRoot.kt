package com.kira.shell.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.kira.shell.KiraViewModel
import com.kira.shell.R
import com.kira.shell.ui.components.AcrylicCard
import com.kira.shell.ui.screens.AppsScreen
import com.kira.shell.ui.screens.CustomizeScreen
import com.kira.shell.ui.screens.DashboardScreen
import com.kira.shell.ui.screens.TweaksFilesScreen
import com.kira.shell.ui.theme.KiraTheme
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import java.io.File

enum class KiraTab(val labelRes: Int, val icon: ImageVector) {
    Dashboard(R.string.tab_dashboard, Icons.Outlined.Dashboard),
    Apps(R.string.tab_apps, Icons.Outlined.Apps),
    TweaksFiles(R.string.tab_tweaks, Icons.Outlined.Tune),
    Customize(R.string.tab_customize, Icons.Outlined.Palette),
}

@Composable
fun KiraRoot(viewModel: KiraViewModel = viewModel()) {
    val settings by viewModel.settings.collectAsState()
    val accent = Color(settings.accentColor)

    KiraTheme(accentColor = accent) {
        KiraShell(viewModel = viewModel)
    }
}

@Composable
private fun KiraShell(viewModel: KiraViewModel) {
    val settings by viewModel.settings.collectAsState()
    val accent = Color(settings.accentColor)
    val message by viewModel.message.collectAsState()
    val hazeState = remember { HazeState() }
    val snackbarHostState = remember { SnackbarHostState() }
    var tab by rememberSaveable { mutableStateOf(KiraTab.Dashboard) }

    LaunchedEffect(message) {
        val text = message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(text.take(1200))
        viewModel.clearMessage()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .hazeSource(state = hazeState),
    ) {
        if (settings.wallpaperPath.isNotBlank()) {
            AsyncImage(
                model = File(settings.wallpaperPath),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF07090F),
                                Color(0xFF11141D),
                                accent.copy(alpha = 0.22f),
                                Color(0xFF07090F),
                            ),
                        ),
                    ),
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.38f)),
        )

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentColor = Color.White,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                FloatingBottomBar(
                    selected = tab,
                    onSelect = { tab = it },
                    hazeState = hazeState,
                    blurRadius = settings.blurRadius,
                    acrylicOpacity = settings.acrylicOpacity,
                    accentColor = accent,
                )
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                AnimatedContent(
                    targetState = tab,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "kira-tab",
                ) { currentTab ->
                    when (currentTab) {
                        KiraTab.Dashboard -> DashboardScreen(
                            viewModel = viewModel,
                            hazeState = hazeState,
                            blurRadius = settings.blurRadius,
                            acrylicOpacity = settings.acrylicOpacity,
                            accentColor = accent,
                        )
                        KiraTab.Apps -> AppsScreen(
                            viewModel = viewModel,
                            hazeState = hazeState,
                            blurRadius = settings.blurRadius,
                            acrylicOpacity = settings.acrylicOpacity,
                            accentColor = accent,
                        )
                        KiraTab.TweaksFiles -> TweaksFilesScreen(
                            viewModel = viewModel,
                            hazeState = hazeState,
                            blurRadius = settings.blurRadius,
                            acrylicOpacity = settings.acrylicOpacity,
                            accentColor = accent,
                        )
                        KiraTab.Customize -> CustomizeScreen(
                            viewModel = viewModel,
                            hazeState = hazeState,
                            blurRadius = settings.blurRadius,
                            acrylicOpacity = settings.acrylicOpacity,
                            accentColor = accent,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingBottomBar(
    selected: KiraTab,
    onSelect: (KiraTab) -> Unit,
    hazeState: HazeState,
    blurRadius: Float,
    acrylicOpacity: Float,
    accentColor: Color,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        AcrylicCard(
            hazeState = hazeState,
            blurRadius = blurRadius,
            acrylicOpacity = acrylicOpacity,
            accentColor = accentColor,
            cornerRadius = 32.dp,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .shadow(22.dp, RoundedCornerShape(32.dp), clip = false)
                .clip(RoundedCornerShape(32.dp)),
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                KiraTab.entries.forEach { item ->
                    NavigationBarItem(
                        selected = selected == item,
                        onClick = { onSelect(item) },
                        icon = {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = stringResource(item.labelRes),
                                modifier = Modifier.size(22.dp),
                            )
                        },
                        label = { Text(stringResource(item.labelRes), style = MaterialTheme.typography.labelSmall) },
                        alwaysShowLabel = true,
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = accentColor,
                            selectedTextColor = accentColor,
                            indicatorColor = accentColor.copy(alpha = 0.18f),
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
