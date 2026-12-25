package org.avmedia.gshockGoogleSync

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.EventNote
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import org.avmedia.gshockGoogleSync.ui.common.LocalWatchFeatureManager

data class BottomNavigationItem(
    val label: String = "",
    val icon: ImageVector = Icons.Rounded.Schedule,
    val route: String = "",
) {
    @Composable
    fun bottomNavigationItems(): List<BottomNavigationItem> {
        val watchFeatureManager = LocalWatchFeatureManager.current

        val baseItems = mutableListOf(
            BottomNavigationItem(
                label = stringResource(R.string.time),
                icon = Icons.Rounded.Schedule,
                route = Screens.Time.route,
            )
        )

        if (watchFeatureManager.isFeatureSupported("time.step_counter")) {
            baseItems.add(
                BottomNavigationItem(
                    label = stringResource(R.string.health),
                    icon = Icons.Rounded.FavoriteBorder,
                    route = Screens.Health.route,
                )
            )
        }

        if (watchFeatureManager.isFeatureSupported("alarms")) {
            baseItems.add(
                BottomNavigationItem(
                    label = stringResource(R.string.alarms),
                    icon = Icons.Rounded.Alarm,
                    route = Screens.Alarms.route,
                )
            )
        }

        if (watchFeatureManager.isFeatureSupported("actions.reminders")) {
            baseItems.add(
                BottomNavigationItem(
                    label = stringResource(R.string.events),
                    icon = Icons.AutoMirrored.Rounded.EventNote,
                    route = Screens.Events.route,
                )
            )
        }

        // Actions are stored on the watch, so they can only be configured where it has room for them.
        if (watchFeatureManager.isFeatureSupported("actions.configurable")) {
            baseItems.add(
                BottomNavigationItem(
                    label = stringResource(R.string.actions),
                    icon = Icons.Rounded.Bolt,
                    route = Screens.Actions.route,
                )
            )
        }

        baseItems.add(
            BottomNavigationItem(
                label = stringResource(R.string.settings),
                icon = Icons.Rounded.Tune,
                route = Screens.Settings.route,
            )
        )

        return baseItems
    }
}
