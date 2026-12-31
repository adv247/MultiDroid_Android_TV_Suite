package com.multidroid

import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.multidroid.core.AppAction
import com.multidroid.core.AppActionEngine
import com.multidroid.core.ShellActionRunner
import com.multidroid.data.InstalledApp
import com.multidroid.data.InstalledAppRepository
import com.multidroid.theme.MultiDroidTheme
import com.multidroid.theme.MultiDroidThemeOption
import com.multidroid.ui.components.AdbTcpInstallDialog
import com.multidroid.ui.components.AppDetailDialog
import com.multidroid.ui.components.GradientHeader
import com.multidroid.ui.components.HeaderStat
import com.multidroid.ui.screens.AboutScreen
import com.multidroid.ui.screens.AppFilter
import com.multidroid.ui.screens.AppSort
import com.multidroid.ui.screens.AppsScreen
import com.multidroid.ui.screens.DebloatScreen
import com.multidroid.ui.screens.ProToolsScreen
import com.multidroid.ui.screens.SystemScreen
import com.multidroid.ui.screens.ToolsScreen
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val uiModeManager = getSystemService(Context.UI_MODE_SERVICE) as UiModeManager
        val isTelevision = uiModeManager.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION

        setContent {
            var themeOption by remember { mutableStateOf(MultiDroidThemeOption.OBSIDIAN_MICA) }
            MultiDroidTheme(option = themeOption) {
                MultiDroidApp(
                    isTvMode = isTelevision || BuildConfig.ENABLE_TV_LEANBACK,
                    editionName = BuildConfig.EDITION_NAME,
                    currentTheme = themeOption,
                    onThemeChange = { themeOption = it }
                )
            }
        }
    }
}

private enum class MainTab(val label: String, val icon: ImageVector) {
    APPS("Ứng dụng", Icons.Rounded.Apps),
    DEBLOAT("Tinh giản", Icons.Rounded.Shield),
    SYSTEM("Hệ thống", Icons.Rounded.Memory),
    TOOLS("Công cụ", Icons.Rounded.Build),
    PRO("Pro", Icons.Rounded.Security),
    ABOUT("Thông tin", Icons.Rounded.Info)
}

@Composable
private fun MultiDroidApp(
    isTvMode: Boolean,
    editionName: String,
    currentTheme: MultiDroidThemeOption,
    onThemeChange: (MultiDroidThemeOption) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val clipboard = LocalClipboardManager.current

    var tab by remember { mutableStateOf(MainTab.APPS) }
    var apps by remember { mutableStateOf<List<InstalledApp>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(AppFilter.ALL) }
    var sort by remember { mutableStateOf(AppSort.NAME) }
    var favorites by remember { mutableStateOf<Set<String>>(emptySet()) }
    var selectedApp by remember { mutableStateOf<InstalledApp?>(null) }
    var showAdbQuick by remember { mutableStateOf(false) }

    val reload: () -> Unit = {
        scope.launch {
            isLoading = true
            apps = InstalledAppRepository.load(context)
            isLoading = false
        }
    }

    LaunchedEffect(Unit) { reload() }

    fun notify(message: String) {
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    fun runAction(app: InstalledApp, action: AppAction) {
        scope.launch {
            val command = AppActionEngine.command(app.packageName, action)
            val result = ShellActionRunner.execute(command)
            snackbarHostState.showSnackbar(
                result.fold(
                    onSuccess = { "${action.label} • ${app.label}: thành công" },
                    onFailure = { it.message ?: "Thất bại: ${action.label}" }
                )
            )
            if (result.isSuccess) reload()
        }
    }

    val batteryPercent = remember {
        val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
    }

    val headerStats = listOf(
        HeaderStat(
            icon = Icons.Rounded.Apps,
            value = apps.size.toString(),
            label = "ứng dụng",
            selected = filter == AppFilter.ALL,
            onClick = { filter = AppFilter.ALL }
        ),
        HeaderStat(
            icon = Icons.Rounded.Warning,
            value = apps.count { !it.enabled }.toString(),
            label = "đã tắt",
            selected = filter == AppFilter.DISABLED,
            onClick = { filter = AppFilter.DISABLED }
        ),
        HeaderStat(
            icon = Icons.Rounded.Star,
            value = favorites.size.toString(),
            label = "yêu thích",
            selected = filter == AppFilter.FAVORITES,
            onClick = { filter = AppFilter.FAVORITES }
        ),
        HeaderStat(
            icon = Icons.Rounded.BatteryFull,
            value = if (batteryPercent >= 0) "$batteryPercent%" else "-",
            label = "pin"
        )
    )

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar {
                val visibleTabs = MainTab.entries.filter {
                    it != MainTab.PRO || BuildConfig.ENABLE_PRO_FEATURES
                }
                visibleTabs.forEach { item ->
                    NavigationBarItem(
                        selected = tab == item,
                        onClick = { tab = item },
                        icon = { Icon(item.icon, contentDescription = item.label) },
                        label = { Text(item.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
            if (tab == MainTab.APPS) {
                GradientHeader(
                    title = editionName,
                    subtitle = "${Build.MANUFACTURER} ${Build.MODEL}",
                    statusText = "Kết nối: ${ShellActionRunner.statusLabel()}",
                    stats = headerStats,
                    onRefresh = reload,
                    onAbout = { tab = MainTab.ABOUT },
                    modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 8.dp)
                )
                if (!BuildConfig.ENABLE_PRO_FEATURES) {
                    OutlinedButton(
                        onClick = { showAdbQuick = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 14.dp, bottom = 6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.PhoneAndroid,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Cài APK qua ADB TCP")
                    }
                }
            } else {
                Text(
                    text = when (tab) {
                        MainTab.DEBLOAT -> "Tinh giản hệ thống"
                        MainTab.SYSTEM -> "Hệ thống & thiết bị"
                        MainTab.TOOLS -> "Công cụ ADB"
                        MainTab.PRO -> "Công cụ Pro"
                        MainTab.ABOUT -> "Thông tin phần mềm"
                        MainTab.APPS -> ""
                    },
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 12.dp),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (tab) {
                    MainTab.APPS -> AppsScreen(
                        apps = apps,
                        isLoading = isLoading,
                        query = query,
                        onQueryChange = { query = it },
                        filter = filter,
                        onFilterChange = { filter = it },
                        sort = sort,
                        onSortChange = { sort = it },
                        favorites = favorites,
                        onToggleFavorite = { app ->
                            favorites = if (app.packageName in favorites) {
                                favorites - app.packageName
                            } else {
                                favorites + app.packageName
                            }
                        },
                        onSelect = { selectedApp = it },
                        isTvMode = isTvMode,
                        onResult = { notify(it) },
                        onReload = reload
                    )
                    MainTab.DEBLOAT -> DebloatScreen(onResult = { notify(it) })
                    MainTab.SYSTEM -> SystemScreen(onResult = { notify(it) })
                    MainTab.TOOLS -> ToolsScreen(onResult = { notify(it) })
                    MainTab.PRO -> ProToolsScreen(apps = apps, onResult = { notify(it) })
                    MainTab.ABOUT -> AboutScreen(
                        currentTheme = currentTheme,
                        onThemeChange = onThemeChange,
                        onResult = { notify(it) }
                    )
                }
            }
        }
    }

    if (showAdbQuick) {
        AdbTcpInstallDialog(
            onDismiss = { showAdbQuick = false },
            onResult = { notify(it) }
        )
    }

    val app = selectedApp
    if (app != null) {
        AppDetailDialog(
            app = app,
            isFavorite = app.packageName in favorites,
            onToggleFavorite = {
                favorites = if (app.packageName in favorites) {
                    favorites - app.packageName
                } else {
                    favorites + app.packageName
                }
            },
            onDismiss = { selectedApp = null },
            onCopyCommand = { command ->
                clipboard.setText(AnnotatedString(command))
                notify("Đã sao chép: ${command.take(70)}")
            },
            onAction = { action ->
                selectedApp = null
                runAction(app, action)
            },
            onMessage = { notify(it) }
        )
    }
}
