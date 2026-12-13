package com.example.ui.navigation

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.auth.signOutSafely
import com.example.data.repo.DeviceRepository
import com.example.data.repo.ProfileRepository
import com.example.data.repo.WriteResult
import com.example.ui.devices.DeviceDetailScreen
import com.example.ui.devices.DeviceDetailViewModel
import com.example.ui.devices.DeviceFormScreen
import com.example.ui.devices.DeviceFormViewModel
import com.example.ui.devices.DeviceListScreen
import com.example.ui.devices.DeviceListViewModel
import com.example.ui.eco.EcoScreen
import com.example.ui.home.HomeScreen
import com.example.ui.home.HomeViewModel
import com.example.ui.profile.ProfileScreen
import com.example.ui.profile.ProfileViewModel
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

object Routes {
    const val HOME = "home"
    const val DEVICES = "devices"
    const val ECO = "eco"
    const val PROFILE = "profile"
    const val DEVICE_FORM_BASE = "device_form"
    const val DEVICE_FORM_PATTERN = "device_form?deviceId={deviceId}"
    const val DEVICE_DETAIL_BASE = "device_detail"
    const val DEVICE_DETAIL_PATTERN = "device_detail/{deviceId}"

    fun deviceForm(deviceId: String? = null): String =
        if (deviceId.isNullOrBlank()) DEVICE_FORM_BASE else "$DEVICE_FORM_BASE?deviceId=$deviceId"

    fun deviceDetail(deviceId: String): String = "$DEVICE_DETAIL_BASE/$deviceId"
}

private data class TopTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val TopTabs = listOf(
    TopTab(
        route = Routes.HOME,
        labelRes = R.string.nav_home,
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_home"
    ),
    TopTab(
        route = Routes.DEVICES,
        labelRes = R.string.nav_devices,
        selectedIcon = Icons.Filled.Devices,
        unselectedIcon = Icons.Outlined.Devices,
        testTag = "nav_devices"
    ),
    TopTab(
        route = Routes.ECO,
        labelRes = R.string.nav_eco,
        selectedIcon = Icons.Filled.Eco,
        unselectedIcon = Icons.Outlined.Eco,
        testTag = "nav_eco"
    ),
    TopTab(
        route = Routes.PROFILE,
        labelRes = R.string.nav_profile,
        selectedIcon = Icons.Filled.Person,
        unselectedIcon = Icons.Outlined.Person,
        testTag = "nav_profile"
    )
)

@Composable
fun AuthenticatedApp(
    user: FirebaseUser,
    credentialManager: CredentialManager,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val app = context.applicationContext as Application
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val db = remember(app) {
        FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
    }
    val profileRepository = remember(db) { ProfileRepository(db) }
    val deviceRepository = remember(db) { DeviceRepository(db) }

    val uid = user.uid
    val displayName = user.displayName.orEmpty()
    val email = user.email.orEmpty()

    LaunchedEffect(uid) {
        profileRepository.ensureInitialProfile(uid, displayName, email)
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val currentRoute = currentDestination?.route
    val showChrome = currentRoute in setOf(Routes.HOME, Routes.DEVICES, Routes.ECO, Routes.PROFILE)

    fun navigateTopTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0.dp),
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = if (showChrome && !useRail) {
                        Modifier
                    } else {
                        Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    }
                )
            },
            bottomBar = {
                if (showChrome && !useRail) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets(0.dp)
                        ) {
                            TopTabs.forEach { tab ->
                                val selected = currentDestination?.hierarchy?.any {
                                    it.route == tab.route
                                } == true
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTopTab(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(tab.labelRes),
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .windowInsetsPadding(WindowInsets.statusBars)
            ) {
                if (showChrome && useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        TopTabs.forEach { tab ->
                            val selected = currentDestination?.hierarchy?.any {
                                it.route == tab.route
                            } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                    VerticalDivider(
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    NavHost(
                        navController = navController,
                        startDestination = Routes.HOME,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        composable(Routes.HOME) {
                            val homeVm: HomeViewModel = viewModel(
                                key = "home_$uid",
                                factory = viewModelFactory {
                                    initializer {
                                        HomeViewModel(
                                            deviceRepository = deviceRepository,
                                            profileRepository = profileRepository,
                                            currentUserId = uid,
                                            fallbackDisplayName = displayName
                                        )
                                    }
                                }
                            )
                            HomeScreen(
                                viewModel = homeVm,
                                onAddDeviceClick = {
                                    navController.navigate(Routes.deviceForm())
                                },
                                onDevicesClick = { navigateTopTab(Routes.DEVICES) },
                                onEcoClick = { navigateTopTab(Routes.ECO) },
                                onProfileClick = { navigateTopTab(Routes.PROFILE) },
                                onDeviceClick = { deviceId ->
                                    navController.navigate(Routes.deviceDetail(deviceId))
                                }
                            )
                        }

                        composable(Routes.DEVICES) {
                            val listVm: DeviceListViewModel = viewModel(
                                key = "devices_$uid",
                                factory = viewModelFactory {
                                    initializer {
                                        DeviceListViewModel(
                                            deviceRepository = deviceRepository,
                                            profileRepository = profileRepository,
                                            currentUserId = uid
                                        )
                                    }
                                }
                            )
                            DeviceListScreen(
                                viewModel = listVm,
                                onAddClick = { navController.navigate(Routes.deviceForm()) },
                                onEditClick = { deviceId ->
                                    navController.navigate(Routes.deviceForm(deviceId))
                                },
                                onDeviceClick = { deviceId ->
                                    navController.navigate(Routes.deviceDetail(deviceId))
                                }
                            )
                        }

                        composable(Routes.ECO) {
                            EcoScreen()
                        }

                        composable(Routes.PROFILE) {
                            val profileVm: ProfileViewModel = viewModel(
                                key = "profile_$uid",
                                factory = viewModelFactory {
                                    initializer {
                                        ProfileViewModel(
                                            profileRepository = profileRepository,
                                            currentUserId = uid,
                                            userEmail = email,
                                            fallbackDisplayName = displayName
                                        )
                                    }
                                }
                            )
                            ProfileScreen(
                                viewModel = profileVm,
                                onShowSnackbar = { msg ->
                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                },
                                onConfirmSignOut = {
                                    signOutSafely(
                                        credentialManager = credentialManager,
                                        scope = scope
                                    )
                                }
                            )
                        }

                        composable(
                            route = Routes.DEVICE_FORM_PATTERN,
                            arguments = listOf(
                                navArgument("deviceId") {
                                    type = NavType.StringType
                                    nullable = true
                                    defaultValue = null
                                }
                            )
                        ) { entry ->
                            val deviceId = entry.arguments?.getString("deviceId")
                            val formVm: DeviceFormViewModel = viewModel(
                                key = "form_${uid}_${deviceId ?: "new"}",
                                factory = viewModelFactory {
                                    initializer {
                                        DeviceFormViewModel(
                                            deviceRepository = deviceRepository,
                                            profileRepository = profileRepository,
                                            currentUserId = uid,
                                            deviceId = deviceId
                                        )
                                    }
                                }
                            )
                            DeviceFormScreen(
                                viewModel = formVm,
                                onBack = { navController.popBackStack() },
                                onSavedWithMessage = { msg ->
                                    navController.popBackStack()
                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                }
                            )
                        }

                        composable(
                            route = Routes.DEVICE_DETAIL_PATTERN,
                            arguments = listOf(
                                navArgument("deviceId") { type = NavType.StringType }
                            )
                        ) { entry ->
                            val deviceId = entry.arguments?.getString("deviceId").orEmpty()
                            val detailVm: DeviceDetailViewModel = viewModel(
                                key = "detail_${uid}_$deviceId",
                                factory = viewModelFactory {
                                    initializer {
                                        DeviceDetailViewModel(
                                            deviceRepository = deviceRepository,
                                            profileRepository = profileRepository,
                                            currentUserId = uid,
                                            deviceId = deviceId
                                        )
                                    }
                                }
                            )
                            DeviceDetailScreen(
                                viewModel = detailVm,
                                onBack = { navController.popBackStack() },
                                onEditClick = { id ->
                                    navController.navigate(Routes.deviceForm(id))
                                },
                                onDeletedDevice = { deletedDevice ->
                                    navController.popBackStack()
                                    scope.launch {
                                        val res = snackbarHostState.showSnackbar(
                                            message = context.getString(R.string.msg_deleted),
                                            actionLabel = context.getString(R.string.action_undo),
                                            duration = SnackbarDuration.Short
                                        )
                                        if (res == SnackbarResult.ActionPerformed) {
                                            when (val restored = deviceRepository.restore(uid, deletedDevice)) {
                                                is WriteResult.Success -> {
                                                    snackbarHostState.showSnackbar(
                                                        context.getString(R.string.msg_restored)
                                                    )
                                                }
                                                is WriteResult.Queued -> {
                                                    snackbarHostState.showSnackbar(
                                                        context.getString(R.string.msg_saved_offline)
                                                    )
                                                }
                                                is WriteResult.Failure -> {
                                                    snackbarHostState.showSnackbar(
                                                        context.getString(restored.messageRes)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
