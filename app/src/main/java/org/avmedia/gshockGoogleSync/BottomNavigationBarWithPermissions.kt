package org.avmedia.gshockGoogleSync

import android.Manifest.permission.ACCESS_COARSE_LOCATION
import android.Manifest.permission.CALL_PHONE
import android.Manifest.permission.CAMERA
import android.Manifest.permission.READ_CALENDAR
import android.Manifest.permission.WRITE_EXTERNAL_STORAGE
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import dagger.hilt.android.EntryPointAccessors
import org.avmedia.gshockGoogleSync.di.GShockRepository
import org.avmedia.gshockGoogleSync.di.ApplicationContextEntryPoint
import org.avmedia.gshockGoogleSync.services.InactivityHandler
import org.avmedia.gshockGoogleSync.services.InactivityTimeout
import org.avmedia.gshockGoogleSync.ui.actions.ActionsScreen
import org.avmedia.gshockGoogleSync.ui.alarms.AlarmsScreen
import org.avmedia.gshockGoogleSync.ui.common.AppButton
import org.avmedia.gshockGoogleSync.ui.common.AppButtonStyle
import org.avmedia.gshockGoogleSync.ui.common.AppCard
import org.avmedia.gshockGoogleSync.ui.common.AppSnackbar
import org.avmedia.gshockGoogleSync.ui.events.EventsScreen
import org.avmedia.gshockGoogleSync.ui.health.HealthScreen
import org.avmedia.gshockGoogleSync.ui.settings.SettingsScreen
import org.avmedia.gshockGoogleSync.ui.time.TimeScreen
import org.avmedia.gshockGoogleSync.ui.watchhealth.NotificationSettingsScreen
import org.avmedia.gshockGoogleSync.ui.watchhealth.TideScreen
import org.avmedia.gshockGoogleSync.ui.watchhealth.WatchFaceScreen
import org.avmedia.gshockGoogleSync.ui.watchhealth.WorkoutActivityScreen
import org.avmedia.gshockGoogleSync.ui.watchhealth.WorkoutSettingsListScreen
import org.avmedia.gshockGoogleSync.ui.watchhealth.WatchHealthSettingsScreen
import org.avmedia.gshockapi.ProgressEvents
import org.avmedia.gshockapi.EventAction
import org.avmedia.gshockGoogleSync.voice.VoiceNavigation
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.first

@Composable
fun BottomNavigationBarWithPermissions(
    repository: GShockRepository,
    onOpenPlugin: (String) -> Unit = {},
    onOpenWatchList: () -> Unit = {},
    keepsLink: () -> Boolean = { false },
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    TimeTabBack(currentDestination?.route, onOpenWatchList)
    // A plugin's screen opened from Settings > Plugins comes back to Settings.
    val openPluginFromSettings = { id: String -> MainTabReturn.set(Screens.Settings.route); onOpenPlugin(id) }
    // A plugin turned on from any switch (Settings > Plugins, the Actions tab) that asks for its screen: it opens, and
    // closing it comes back to the tab it was turned on from.
    val pluginsVm: org.avmedia.gshockGoogleSync.plugins.PluginsViewModel = androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel()
    LaunchedEffect(pluginsVm) {
        pluginsVm.toOpen.collect { id -> MainTabReturn.set(navController.currentDestination?.route); onOpenPlugin(id) }
    }
    LaunchedEffect(navController) {
        MainTabReturn.take()?.let { route ->
            // The graph is set once the NavHost has composed: its first back stack entry says so.
            navController.currentBackStackEntryFlow.first()
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
            }
        }
    }

    val localContext = LocalContext.current.applicationContext
    val appContext = remember {
        EntryPointAccessors.fromApplication(
            localContext,
            ApplicationContextEntryPoint::class.java
        ).getApplicationContext()
    }

    val inactivityHandler = remember {
        InactivityHandler(timeout = (3 * 60).seconds) {
            InactivityTimeout.run(
                keepsLink = keepsLink(),
                goHome = {
                    navController.navigate(Screens.Time.route) {
                        popUpTo(navController.graph.findStartDestination().id)
                        launchSingleTop = true
                    }
                },
                disconnect = { repository.disconnect() },
                tellDisconnected = { AppSnackbar(appContext.getString(R.string.disconnected_due_to_inactivity)) },
            )
        }
    }

    DisposableEffect(navController) {
        val subscription = ProgressEvents.subscribe(arrayOf(
            EventAction("NavigateTo") {
                val nav = ProgressEvents.getPayload("NavigateTo") as? VoiceNavigation ?: return@EventAction
                navController.navigate(nav.route) {
                    popUpTo(navController.graph.findStartDestination().id) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            }
        ))
        onDispose { subscription.close() }
    }

    DisposableEffect(Unit) {
        inactivityHandler.startMonitoring()
        onDispose {
            inactivityHandler.stopMonitoring()
        }
    }

    fun Modifier.detectInactivity(handler: InactivityHandler): Modifier {
        return this.pointerInput(Unit) {
            while (true) {
                awaitPointerEventScope {
                    awaitPointerEvent()
                    handler.registerInteraction()
                }
            }
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .detectInactivity(inactivityHandler),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                tonalElevation = 0.dp,
            ) {
                BottomNavigationItem().bottomNavigationItems()
                    .forEachIndexed { _, navigationItem ->
                        NavigationBarItem(
                            selected = navigationItem.route == currentDestination?.route,
                            label = {
                                Text(
                                    text = navigationItem.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            icon = {
                                Icon(
                                    navigationItem.icon,
                                    contentDescription = navigationItem.label
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                            onClick = {
                                navController.navigate(navigationItem.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            alwaysShowLabel = true,
                        )
                    }
            }
        }
    ) { paddingValues ->
        NavHost(
            navController = navController,
            startDestination = Screens.Time.route,
            enterTransition = { fadeIn(animationSpec = tween(180)) },
            exitTransition = { fadeOut(animationSpec = tween(150)) },
            modifier = Modifier.padding(paddingValues = paddingValues)
        ) {
            composable(Screens.Time.route) {
                TimeScreen(onOpenWatchList = onOpenWatchList)
            }
            composable(Screens.Health.route) {
                HealthScreen()
            }
            composable(Screens.Alarms.route) {
                AlarmsScreen()
            }
            composable(Screens.Events.route) {
                PermissionGateScreen(
                    requiredPermissions = listOf(READ_CALENDAR),
                    title = stringResource(id = R.string.events),
                    rationale = stringResource(R.string.calendar_permission_denied_cannot_access_events),
                    destinationScreen = { EventsScreen() },
                )
            }
            composable(Screens.Actions.route) {
                val permissions = mutableListOf(CAMERA, CALL_PHONE).also {
                    if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.Q) {
                        it += WRITE_EXTERNAL_STORAGE
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        it += ACCESS_COARSE_LOCATION
                    }
                }

                PermissionGateScreen(
                    requiredPermissions = permissions,
                    title = stringResource(id = R.string.actions),
                    rationale = stringResource(R.string.required_permissions_denied_cannot_access_actions),
                    destinationScreen = {
                        ActionsScreen(
                            onOpenPluginSetup = openPluginFromSettings,
                        )
                    },
                )
            }
            composable(Screens.Settings.route) {
                SettingsScreen(
                    onOpenPlugins = { navController.navigate(Screens.Plugins.route) },
                    onOpenAbout = { navController.navigate(Screens.About.route) },
                    onOpenWatchFace = { navController.navigate(Screens.WatchFace.route) },
                    onOpenWatchHealth = { navController.navigate(Screens.WatchHealth.route) },
                    onOpenNotifications = { navController.navigate(Screens.NotificationSettings.route) },
                    onOpenWorkouts = { navController.navigate(Screens.WorkoutSettings.route) },
                    onOpenTide = { navController.navigate(Screens.Tide.route) },
                )
            }
            composable(Screens.Plugins.route) {
                org.avmedia.gshockGoogleSync.plugins.PluginsScreen(onBack = { navController.popBackStack() }, onOpenPlugin = openPluginFromSettings)
            }
            composable(Screens.About.route) {
                org.avmedia.gshockGoogleSync.ui.settings.AboutScreen(
                    onBack = { navController.popBackStack() },
                    onOpenAppLog = { navController.navigate(Screens.AppLog.route) },
                )
            }
            composable(Screens.WatchFace.route) {
                WatchFaceScreen(onBack = { navController.popBackStack() })
            }
            composable(Screens.AppLog.route) {
                org.avmedia.gshockGoogleSync.ui.settings.AppLogScreen(onBack = { navController.popBackStack() })
            }
            composable(Screens.Tide.route) {
                TideScreen(onBack = { navController.popBackStack() })
            }
            composable(Screens.WatchHealth.route) {
                WatchHealthSettingsScreen(onBack = { navController.popBackStack() })
            }
            composable(Screens.NotificationSettings.route) {
                NotificationSettingsScreen(onBack = { navController.popBackStack() })
            }
            composable(Screens.WorkoutSettings.route) {
                WorkoutSettingsListScreen(
                    onBack = { navController.popBackStack() },
                    onOpen = { navController.navigate(Screens.WorkoutActivity.route(it)) },
                )
            }
            composable(
                Screens.WorkoutActivity.route,
                arguments = listOf(androidx.navigation.navArgument("activity") { type = androidx.navigation.NavType.IntType }),
            ) { entry ->
                WorkoutActivityScreen(
                    activity = entry.arguments?.getInt("activity") ?: 0,
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
}

@Composable
fun PermissionGateScreen(
    requiredPermissions: List<String>,
    title: String,
    rationale: String,
    destinationScreen: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    fun allGranted(): Boolean = requiredPermissions.all { permission ->
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }

    val permissionsKey = requiredPermissions.joinToString()
    var granted by remember(requiredPermissions) { mutableStateOf(allGranted()) }
    var requestedOnce by rememberSaveable(permissionsKey) { mutableStateOf(false) }
    var hasChecked by rememberSaveable(permissionsKey) { mutableStateOf(granted) }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
        onResult = { results ->
            granted = (results.isNotEmpty() && results.values.all { it }) || allGranted()
            requestedOnce = true
            hasChecked = true
        }
    )

    DisposableEffect(lifecycleOwner, requiredPermissions) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                granted = allGranted()
                if (granted) hasChecked = true
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(requiredPermissions) {
        if (!granted && !requestedOnce) {
            requestedOnce = true
            launcher.launch(requiredPermissions.toTypedArray())
        }
    }

    if (granted) {
        destinationScreen()
    } else if (!hasChecked) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        )
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AppCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LockOpen,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                    Text(
                        text = stringResource(R.string.permission_required_title, title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = rationale,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    AppButton(
                        text = stringResource(R.string.grant_permission),
                        onClick = { launcher.launch(requiredPermissions.toTypedArray()) },
                        style = AppButtonStyle.Primary,
                        icon = Icons.Rounded.LockOpen,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    AppButton(
                        text = stringResource(R.string.open_app_settings),
                        onClick = {
                            val intent = Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", context.packageName, null)
                            )
                            context.startActivity(intent)
                        },
                        style = AppButtonStyle.Tonal,
                        icon = Icons.Rounded.Settings,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}