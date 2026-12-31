package com.multidroid.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.multidroid.core.AppAction
import com.multidroid.core.AppActionEngine
import com.multidroid.core.ShellActionRunner
import com.multidroid.data.InstalledApp
import com.multidroid.ui.components.AppCard
import com.multidroid.ui.components.EmptyState
import com.multidroid.ui.components.SearchField
import kotlinx.coroutines.launch

enum class AppFilter(val label: String) {
    ALL("Tất cả"),
    USER("Người dùng"),
    SYSTEM("Hệ thống"),
    DISABLED("Đã tắt"),
    FAVORITES("Yêu thích")
}

enum class AppSort(val label: String) {
    NAME("Tên A-Z"),
    PACKAGE("Package A-Z"),
    SYSTEM_FIRST("Hệ thống trước")
}

@Composable
fun AppsScreen(
    apps: List<InstalledApp>,
    isLoading: Boolean,
    query: String,
    onQueryChange: (String) -> Unit,
    filter: AppFilter,
    onFilterChange: (AppFilter) -> Unit,
    sort: AppSort,
    onSortChange: (AppSort) -> Unit,
    favorites: Set<String>,
    onToggleFavorite: (InstalledApp) -> Unit,
    onSelect: (InstalledApp) -> Unit,
    isTvMode: Boolean,
    onResult: (String) -> Unit,
    onReload: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var selectionMode by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<Set<String>>(emptySet()) }
    var confirmUninstall by remember { mutableStateOf(false) }

    fun runBatch(action: AppAction) {
        val targets = selected.toList()
        if (targets.isEmpty()) {
            onResult("Chưa chọn ứng dụng nào.")
            return
        }
        scope.launch {
            var ok = 0
            var firstError: String? = null
            for (pkg in targets) {
                ShellActionRunner.execute(AppActionEngine.command(pkg, action)).fold(
                    onSuccess = { ok++ },
                    onFailure = { if (firstError == null) firstError = "$pkg: ${it.message}" }
                )
            }
            val error = firstError
            onResult(
                "${action.label}: $ok/${targets.size} thành công" +
                    if (error == null) "" else " • lỗi: $error"
            )
            selected = emptySet()
            selectionMode = false
            onReload()
        }
    }

    val visible = remember(apps, query, filter, sort, favorites) {
        val filtered = apps.filter { app ->
            val matchQuery = query.isBlank() ||
                app.label.contains(query, ignoreCase = true) ||
                app.packageName.contains(query, ignoreCase = true)
            val matchFilter = when (filter) {
                AppFilter.ALL -> true
                AppFilter.USER -> !app.isSystem
                AppFilter.SYSTEM -> app.isSystem
                AppFilter.DISABLED -> !app.enabled
                AppFilter.FAVORITES -> app.packageName in favorites
            }
            matchQuery && matchFilter
        }
        when (sort) {
            AppSort.NAME -> filtered.sortedBy { it.label.lowercase() }
            AppSort.PACKAGE -> filtered.sortedBy { it.packageName }
            AppSort.SYSTEM_FIRST ->
                filtered.sortedWith(compareByDescending<InstalledApp> { it.isSystem }.thenBy { it.label.lowercase() })
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SearchField(
                query = query,
                onQueryChange = onQueryChange,
                modifier = Modifier.weight(1f)
            )
            SortMenu(current = sort, onSelect = onSortChange)
            IconButton(onClick = {
                selectionMode = !selectionMode
                if (!selectionMode) selected = emptySet()
            }) {
                Icon(
                    imageVector = Icons.Rounded.SelectAll,
                    contentDescription = if (selectionMode) "Thoát chọn nhiều" else "Chọn nhiều ứng dụng",
                    tint = if (selectionMode) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppFilter.entries.forEach { option ->
                FilterChip(
                    selected = option == filter,
                    onClick = { onFilterChange(option) },
                    label = { Text(option.label) }
                )
            }
        }

        if (isLoading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        if (filter != AppFilter.ALL || query.isNotBlank()) {
            Text(
                text = "${visible.size} ứng dụng" + if (filter == AppFilter.ALL) "" else " • ${filter.label}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (selectionMode) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Đã chọn ${selected.size}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                AssistChip(
                    onClick = { runBatch(AppAction.DISABLE) },
                    label = { Text("Vô hiệu hoá") }
                )
                AssistChip(
                    onClick = { runBatch(AppAction.ENABLE) },
                    label = { Text("Kích hoạt") }
                )
                AssistChip(
                    onClick = { runBatch(AppAction.FORCE_STOP) },
                    label = { Text("Dừng chạy") }
                )
                AssistChip(
                    onClick = { confirmUninstall = true },
                    label = { Text("Gỡ cài đặt") }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            if (visible.isEmpty() && !isLoading) {
                item {
                    EmptyState(
                        icon = Icons.Rounded.Apps,
                        title = "Không tìm thấy ứng dụng",
                        description = "Thử đổi từ khoá hoặc bộ lọc khác."
                    )
                }
            }
            items(visible, key = { it.packageName }) { app ->
                AppCard(
                    app = app,
                    isFavorite = app.packageName in favorites,
                    onToggleFavorite = { onToggleFavorite(app) },
                    onClick = {
                        if (selectionMode) {
                            selected = if (app.packageName in selected) {
                                selected - app.packageName
                            } else {
                                selected + app.packageName
                            }
                        } else {
                            onSelect(app)
                        }
                    },
                    isTvMode = isTvMode,
                    selectionMode = selectionMode,
                    selected = app.packageName in selected
                )
            }
        }
    }

    if (confirmUninstall) {
        AlertDialog(
            onDismissRequest = { confirmUninstall = false },
            title = { Text("Gỡ ${selected.size} ứng dụng?") },
            text = { Text("Ứng dụng sẽ bị gỡ cho người dùng hiện tại. Với app hệ thống, bạn nên dùng Vô hiệu hoá để có thể khôi phục.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmUninstall = false
                    runBatch(AppAction.UNINSTALL)
                }) { Text("Gỡ") }
            },
            dismissButton = {
                TextButton(onClick = { confirmUninstall = false }) { Text("Huỷ") }
            }
        )
    }
}

@Composable
private fun SortMenu(current: AppSort, onSelect: (AppSort) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Rounded.Sort, contentDescription = "Sắp xếp")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            AppSort.entries.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option.label) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    },
                    trailingIcon = if (option == current) {
                        { Icon(Icons.Rounded.Check, contentDescription = null) }
                    } else {
                        null
                    }
                )
            }
        }
    }
}
