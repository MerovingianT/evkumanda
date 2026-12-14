package com.taylan.evkumanda.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.taylan.evkumanda.R
import com.taylan.evkumanda.ui.adddevice.AddDeviceScreen
import com.taylan.evkumanda.ui.device.DeviceScreen
import com.taylan.evkumanda.ui.device.ScanActionScreen
import com.taylan.evkumanda.ui.home.HomeScreen
import com.taylan.evkumanda.ui.manual.ManualAddScreen
import com.taylan.evkumanda.ui.scenes.SceneEditScreen
import com.taylan.evkumanda.ui.scenes.ScenesScreen
import com.taylan.evkumanda.ui.settings.SettingsScreen
import kotlin.reflect.KClass

private data class TopLevel(val route: Any, val routeClass: KClass<*>, @StringRes val label: Int, val icon: ImageVector)

private val topLevels = listOf(
    TopLevel(HomeRoute, HomeRoute::class, R.string.nav_home, Icons.Outlined.Home),
    TopLevel(ScenesRoute, ScenesRoute::class, R.string.nav_scenes, Icons.Outlined.AutoAwesome),
    TopLevel(SettingsRoute, SettingsRoute::class, R.string.nav_settings, Icons.Outlined.Settings),
)

@Composable
fun EvKumandaNavHost() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination
    val showBottomBar = topLevels.any { destination?.hasRoute(it.routeClass) == true }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    topLevels.forEach { item ->
                        NavigationBarItem(
                            selected = destination?.hasRoute(item.routeClass) == true,
                            onClick = {
                                navController.navigate(item.route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(item.icon, contentDescription = null) },
                            label = { Text(stringResource(item.label)) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = HomeRoute,
            modifier = Modifier.padding(bottom = padding.calculateBottomPadding()),
        ) {
            composable<HomeRoute> {
                HomeScreen(
                    onAddDevice = { navController.navigate(AddDeviceRoute) },
                    onOpenDevice = { id -> navController.navigate(DeviceRoute(id)) },
                )
            }
            composable<ScenesRoute> { ScenesScreen(onEdit = { id -> navController.navigate(SceneEditRoute(id)) }) }
            composable<SceneEditRoute> { SceneEditScreen(onBack = { navController.popBackStack() }) }
            composable<SettingsRoute> { SettingsScreen() }
            composable<AddDeviceRoute> {
                AddDeviceScreen(
                    onBack = { navController.popBackStack() },
                    onSaved = { id ->
                        navController.navigate(DeviceRoute(id)) { popUpTo<AddDeviceRoute> { inclusive = true } }
                    },
                    onManualAdd = { navController.navigate(ManualAddRoute()) },
                )
            }
            composable<ManualAddRoute> {
                ManualAddScreen(
                    onBack = { navController.popBackStack() },
                    onSaved = { id, newDevice ->
                        if (newDevice) {
                            navController.navigate(DeviceRoute(id)) {
                                popUpTo<ManualAddRoute> { inclusive = true }
                                popUpTo<AddDeviceRoute> { inclusive = true }
                            }
                        } else {
                            navController.popBackStack()
                        }
                    },
                )
            }
            composable<DeviceRoute> {
                DeviceScreen(
                    onBack = { navController.popBackStack() },
                    onScanAction = { id -> navController.navigate(ScanActionRoute(id)) },
                    onManualAction = { id -> navController.navigate(ManualAddRoute(id)) },
                )
            }
            composable<ScanActionRoute> { entry ->
                val route = entry.toRoute<ScanActionRoute>()
                ScanActionScreen(
                    onBack = { navController.popBackStack() },
                    onManual = {
                        navController.navigate(ManualAddRoute(route.deviceId)) { popUpTo<ScanActionRoute> { inclusive = true } }
                    },
                )
            }
        }
    }
}
