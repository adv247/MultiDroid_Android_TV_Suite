package com.multidroid.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.multidroid.data.InstalledApp

private enum class ProSection(val label: String) {
    FIREWALL("Firewall theo app"),
    DEBLOAT("Gỡ app an toàn")
}

@Composable
fun ProToolsScreen(apps: List<InstalledApp>, onResult: (String) -> Unit) {
    var section by remember { mutableStateOf(ProSection.FIREWALL) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ProSection.entries.forEach { option ->
                FilterChip(
                    selected = section == option,
                    onClick = { section = option },
                    label = { Text(option.label) }
                )
            }
        }
        when (section) {
            ProSection.FIREWALL -> FirewallScreen(apps = apps, onResult = onResult)
            ProSection.DEBLOAT -> SafeDebloatScreen(apps = apps, onResult = onResult)
        }
    }
}
