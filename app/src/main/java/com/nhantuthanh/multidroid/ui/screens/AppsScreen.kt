package com.nhantuthanh.multidroid.ui.screens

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
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.nhantuthanh.multidroid.data.InstalledApp
import com.nhantuthanh.multidroid.ui.components.AppCard
import com.nhantuthanh.multidroid.ui.components.EmptyState
import com.nhantuthanh.multidroid.ui.components.SearchField

enum class AppFilter(val label: String) {
    ALL("Tat ca"),
    USER("Nguoi dung"),
    SYSTEM("He thong"),
    DISABLED("Da tat"),
    FAVORITES("Yeu thich")
}

enum class AppSort(val label: String) {
    NAME("Ten A-Z"),
    PACKAGE("Package A-Z"),
    SYSTEM_FIRST("He thong truoc")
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
    isTvMode: Boolean
) {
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
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SearchField(query = query, onQueryChange = onQueryChange)

        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AppFilter.entries.forEach { option ->
                    FilterChip(
                        selected = option == filter,
                        onClick = { onFilterChange(option) },
                        label = { Text(option.label) }
                    )
                }
            }
            SortMenu(current = sort, onSelect = onSortChange)
        }

        if (isLoading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        Text(
            text = "${visible.size} ung dung" + if (filter == AppFilter.ALL) "" else " • ${filter.label}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            if (visible.isEmpty() && !isLoading) {
                item {
                    EmptyState(
                        icon = Icons.Rounded.Apps,
                        title = "Khong tim thay ung dung",
                        description = "Thu doi tu khoa hoac bo loc khac."
                    )
                }
            }
            items(visible, key = { it.packageName }) { app ->
                AppCard(
                    app = app,
                    isFavorite = app.packageName in favorites,
                    onToggleFavorite = { onToggleFavorite(app) },
                    onClick = { onSelect(app) },
                    isTvMode = isTvMode
                )
            }
        }
    }
}

@Composable
private fun SortMenu(current: AppSort, onSelect: (AppSort) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Rounded.Sort, contentDescription = "Sap xep")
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
