package org.avmedia.gshockGoogleSync.plugins

import AppSwitch
import AppText
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import org.avmedia.gshockGoogleSync.ui.common.AppButton
import org.avmedia.gshockGoogleSync.ui.common.AppButtonStyle
import org.avmedia.gshockGoogleSync.ui.common.AppCard
import org.avmedia.gshockGoogleSync.ui.common.AppCardGroup
import org.avmedia.gshockGoogleSync.ui.common.AppSubScreen
import org.avmedia.gshockGoogleSync.ui.common.ButtonData
import org.avmedia.gshockGoogleSync.ui.common.ButtonsRow
import org.avmedia.gshockGoogleSync.ui.common.CardGroupDivider
import org.avmedia.gshockGoogleSync.ui.common.PreviewContainer
import org.avmedia.gshockGoogleSync.ui.common.ThemePreviews
import org.avmedia.smartsync.plugin.api.PluginAccess
import org.avmedia.smartsync.plugin.api.PluginApi
import org.avmedia.smartsync.plugin.api.PluginHost
import org.avmedia.smartsync.plugin.api.WatchEvent
import org.avmedia.smartsync.plugin.api.WatchPlugin

/** One row of the Plugins screen. */
internal data class PluginRow(val id: String, val plugin: WatchPlugin, val status: String, val on: Boolean, val needsPermission: Boolean = false)

/**
 * Settings > Plugins: every plugin found (icon, name, version, status, switch). A tap opens its details page (what it
 * does, its switch and guide; the rest behind "Details"); switching one on for the first time shows what it uses before
 * it starts. A plugin that asks for it gets its screen each time it is turned on (the hub opens it, from any switch).
 */
@Composable
fun PluginsScreen(onBack: () -> Unit, onOpenPlugin: (String) -> Unit, vm: PluginsViewModel = hiltViewModel()) {
    val states by vm.states.collectAsState()
    val health by vm.health.collectAsState()
    val missing by vm.permissions.collectAsState()
    var details by remember { mutableStateOf<String?>(null) }
    var asking by remember { mutableStateOf<String?>(null) }
    var dataChanged by remember { mutableIntStateOf(0) }
    val switch = { id: String, on: Boolean -> if (on && !vm.accessShown(id)) asking = id else vm.setEnabled(id, on) }
    val rows = vm.ids().mapNotNull { id ->
        val m = missing[id].orEmpty()
        vm.plugin(id)?.let { PluginRow(id, it, statusText(states[id], health[id], m), states[id] == PluginState.Active, m.isNotEmpty()) }
    }
    val leftOver = remember(dataChanged) { vm.leftOver() }

    val open = details?.let { id -> rows.firstOrNull { it.id == id } }
    if (open != null) {
        PluginDetailsPage(
            row = open, worksWith = vm.worksWith(open.plugin),
            onSwitch = { switch(open.id, it) },
            onOpenScreen = if (open.plugin.ui != null) ({ onOpenPlugin(open.id) }) else null,
            onDeleteData = { vm.clearData(open.id); dataChanged++ },
            onBack = { details = null },
            onGrant = { vm.requestPermissions(open.id) },
        )
    } else {
        PluginsContent(rows, leftOver, onSwitch = switch, onOpen = { details = it }, onDeleteLeftOver = { vm.clearData(it); dataChanged++ }, onGrant = vm::requestPermissions, onBack = onBack)
    }
    asking?.let { id ->
        vm.plugin(id)?.let { p -> FirstOnDialog(p, onTurnOn = { vm.markAccessShown(id); asking = null; vm.setEnabled(id, true) }, onCancel = { asking = null }) }
    }
}

/** The list itself (also for screenshots). */
@Composable
internal fun PluginsContent(
    rows: List<PluginRow>,
    leftOver: Set<String> = emptySet(),
    onSwitch: (String, Boolean) -> Unit = { _, _ -> },
    onOpen: (String) -> Unit = {},
    onDeleteLeftOver: (String) -> Unit = {},
    onGrant: (String) -> Unit = {},
    onBack: () -> Unit = {},
) {
    AppSubScreen(title = "Plugins", onBack = onBack) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (rows.isEmpty()) AppText(text = "No plugins in this app.", modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp))
            if (rows.isNotEmpty()) {
                AppCardGroup {
                    rows.forEachIndexed { index, r ->
                        if (index > 0) CardGroupDivider()
                        PluginRowContent(
                            r.plugin, r.status, r.on, onSwitch = { onSwitch(r.id, it) }, onOpen = { onOpen(r.id) },
                            onStatus = if (r.on && r.needsPermission) ({ onGrant(r.id) }) else null,
                        )
                    }
                }
            }
            val sortedLeftOver = leftOver.sorted()
            if (sortedLeftOver.isNotEmpty()) {
                AppCardGroup {
                    sortedLeftOver.forEachIndexed { index, id ->
                        if (index > 0) CardGroupDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AppText(text = "Data of $id, a plugin no longer in this app", fontSize = 14.sp, modifier = Modifier.weight(1f))
                            TextButton(onClick = { onDeleteLeftOver(id) }) { Text("Delete") }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

/**
 * A plugin's details page, readable in seconds: what it does (its description), its switch and status, what it needs
 * and its guide. Everything about data and permissions sits behind one "Details" row ([PluginDetailSections]).
 */
@Composable
internal fun PluginDetailsPage(
    row: PluginRow,
    worksWith: List<String>,
    onSwitch: (Boolean) -> Unit,
    onOpenScreen: (() -> Unit)?,
    onDeleteData: () -> Unit,
    onBack: () -> Unit,
    onGrant: () -> Unit = {},
) {
    var confirm by remember { mutableStateOf(false) }
    val uri = androidx.compose.ui.platform.LocalUriHandler.current
    AppSubScreen(title = row.plugin.name, onBack = onBack) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AppCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        PluginIconView(row.plugin.icon, active = row.on)
                        Text(
                            text = row.plugin.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = versionOf(row.plugin),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    PluginDetails.description(row.plugin).takeIf { it.isNotBlank() }?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = row.status,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        AppSwitch(checked = row.on, onCheckedChange = onSwitch)
                    }
                    PluginDetails.needs(row.plugin)?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    PluginDetails.guide(row.plugin)?.let { url ->
                        TextButton(onClick = { runCatching { uri.openUri(url) } }) { Text("Guide") }
                    }
                }
            }
            if (row.on && row.needsPermission) {
                AppButton(
                    text = "Grant permissions",
                    onClick = onGrant,
                    style = AppButtonStyle.Tonal,
                )
            }
            AppCard(modifier = Modifier.fillMaxWidth()) { PluginDetailSections(PluginDetails.sections(row.plugin, worksWith)) }
            if (row.on) {
                Text(
                    text = "Turn it off to delete its data.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
        ButtonsRow(
            buttons = buildList {
                if (onOpenScreen != null) {
                    add(ButtonData("Open", onOpenScreen, style = AppButtonStyle.Tonal))
                }
                // Only while off: a running plugin would write its data again at once.
                add(ButtonData("Delete its data", { confirm = true }, enabled = !row.on, style = AppButtonStyle.Outlined))
            }
        )
    }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("Delete ${row.plugin.name}'s data?") },
            text = { Text("Its settings, tokens and per-watch data go.") },
            confirmButton = { TextButton(onClick = { confirm = false; onDeleteData() }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } },
        )
    }
}

/** Before a plugin is turned on the first time: what it uses. */
@Composable
internal fun FirstOnDialog(plugin: WatchPlugin, onTurnOn: () -> Unit, onCancel: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCancel,
        icon = { PluginIconView(plugin.icon) },
        title = { Text("Turn on ${plugin.name}?") },
        text = { Column { AccessLines(plugin) } },
        confirmButton = { TextButton(onClick = onTurnOn) { Text("Turn on") } },
        dismissButton = { TextButton(onClick = onCancel) { Text("Cancel") } },
    )
}

private fun previewPlugin(id: String, name: String, summary: String): WatchPlugin =
    object : WatchPlugin {
        override val id: String = id
        override val name: String = name
        override val apiVersion: String = PluginApi.VERSION
        override val version: String = "0.1.0"
        override val summary: String = summary
        override val access: PluginAccess = PluginAccess()
        override suspend fun activate(host: PluginHost) {}
        override suspend fun deactivate() {}
        override suspend fun onEvent(event: WatchEvent) {}
    }

@ThemePreviews
@Composable
private fun PluginsScreenPreview() {
    val rows = listOf(
        PluginRow("home_assistant", previewPlugin("home_assistant", "Home Assistant", "Each watch as a Home Assistant device."), "Connected", on = true),
        PluginRow("trmnl", previewPlugin("trmnl", "TRMNL", "Send watch events to your e-ink display."), "Off", on = false),
    )
    PreviewContainer {
        PluginsContent(rows = rows)
    }
}

@ThemePreviews
@Composable
private fun PluginDetailsPreview() {
    val plugin = previewPlugin("home_assistant", "Home Assistant", "Each watch as a Home Assistant device.")
    PreviewContainer {
        PluginDetailsPage(
            row = PluginRow("home_assistant", plugin, "Connected", on = true),
            worksWith = listOf("GA-B2100 (actions, reminders)", "DW-H5600 (all features)"),
            onSwitch = {},
            onOpenScreen = {},
            onDeleteData = {},
            onBack = {},
        )
    }
}
