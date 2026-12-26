package org.avmedia.gshockGoogleSync.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import org.avmedia.gshockGoogleSync.BuildConfig
import org.avmedia.gshockGoogleSync.plugins.PluginsViewModel
import org.avmedia.gshockGoogleSync.ui.common.AppCard
import org.avmedia.gshockGoogleSync.ui.common.AppCardGroup
import org.avmedia.gshockGoogleSync.ui.common.AppChevron
import org.avmedia.gshockGoogleSync.ui.common.AppSubScreen
import org.avmedia.gshockGoogleSync.ui.common.CardGroupDivider
import org.avmedia.gshockGoogleSync.ui.common.PreviewContainer
import org.avmedia.gshockGoogleSync.ui.common.SectionHeader
import org.avmedia.gshockGoogleSync.ui.common.ThemePreviews
import org.avmedia.gshockGoogleSync.ui.watchhealth.ValueRowContent
import org.avmedia.gshockapi.io.TideStations
import org.avmedia.smartsync.plugin.api.PluginApi

/** One row of Settings that opens a screen: icon, title, a short summary on the right. */
@Composable
fun SettingsLinkRowContent(icon: ImageVector, title: String, summary: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = summary,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        AppChevron()
    }
}

@Composable
fun SettingsLinkRow(icon: ImageVector, title: String, summary: String, onClick: () -> Unit) {
    AppCard(modifier = Modifier.fillMaxWidth()) {
        SettingsLinkRowContent(icon = icon, title = title, summary = summary, onClick = onClick)
    }
}

/** The bottom of Settings: the Plugins row ([pluginSummary], "2 on"), then About, last. */
@Composable
fun SettingsBottomRows(pluginSummary: String?, onOpenPlugins: () -> Unit, onOpenAbout: () -> Unit) {
    AppCardGroup(modifier = Modifier.padding(top = 4.dp)) {
        if (pluginSummary != null) {
            SettingsLinkRowContent(org.avmedia.gshockGoogleSync.plugins.FALLBACK_ICON, "Plugins", pluginSummary, onOpenPlugins)
            CardGroupDivider()
        }
        SettingsLinkRowContent(Icons.Filled.Info, "About", BuildConfig.VERSION_NAME, onOpenAbout)
    }
}

/** [SettingsBottomRows] with the plugins' count from the hub. */
@Composable
fun SettingsBottomLinks(onOpenPlugins: () -> Unit, onOpenAbout: () -> Unit, vm: PluginsViewModel = hiltViewModel()) {
    val states by vm.states.collectAsState()
    val count = vm.ids().size
    SettingsBottomRows(if (count == 0) null else org.avmedia.gshockGoogleSync.plugins.onSummary(states, count), onOpenPlugins, onOpenAbout)
}

/** The licences and credits About shows. */
internal val CREDITS: List<Pair<String, String>> = listOf(
    "Smart Sync" to "MIT License 2.0 (the LICENSE file of the app's repository).",
    "G-Shock library (GShockAPI)" to "MIT License.",
    "Home Assistant icon" to "Material Design Icons (Pictogrammers), Apache License 2.0.",
    "Tide data" to TideStations.ATTRIBUTION,
)

/** Settings > About: the versions, the licences and credits, and the App log (its screen has Share). */
@Composable
fun AboutScreen(onBack: () -> Unit, onOpenAppLog: () -> Unit) {
    AboutContent(BuildConfig.VERSION_NAME, BuildConfig.LIBRARY_VERSION, PluginApi.VERSION, onOpenAppLog, onBack)
}

@Composable
internal fun AboutContent(
    appVersion: String,
    libraryVersion: String,
    pluginApiVersion: String,
    onOpenAppLog: () -> Unit,
    onBack: () -> Unit = {},
) {
    AppSubScreen(title = "About", onBack = onBack) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AppCardGroup {
                ValueRowContent(title = "App version", value = appVersion)
                CardGroupDivider()
                ValueRowContent(title = "Library version", value = libraryVersion)
                CardGroupDivider()
                ValueRowContent(title = "Plugin interface", value = pluginApiVersion)
                CardGroupDivider()
                ValueRowContent(title = "App log", value = ">", onClick = onOpenAppLog)
            }
            SectionHeader(
                title = "Licences and credits",
                modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 2.dp),
            )
            AppCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CREDITS.forEach { (title, text) ->
                        Column {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@ThemePreviews
@Composable
private fun AboutScreenPreview() {
    PreviewContainer {
        AboutContent(
            appVersion = "42.9.49",
            libraryVersion = "2.0.9",
            pluginApiVersion = "0.1.0",
            onOpenAppLog = {},
        )
    }
}
