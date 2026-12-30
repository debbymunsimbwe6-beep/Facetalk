package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.screens.CallScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.RecentsScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.state.FaceTalkViewModel
import com.example.ui.theme.FaceTalkTheme
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.ObsidianBg

object Routes {
    const val HOME = "home"
    const val STUDIO = "studio"
    const val RECENTS = "recents"
    const val CALL = "call"
}

private data class NavDestinationItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val TopDestinations = listOf(
    NavDestinationItem(
        route = Routes.HOME,
        labelRes = R.string.nav_talk,
        selectedIcon = Icons.Filled.Videocam,
        unselectedIcon = Icons.Outlined.Videocam,
        testTag = "nav_talk",
    ),
    NavDestinationItem(
        route = Routes.STUDIO,
        labelRes = R.string.nav_studio,
        selectedIcon = Icons.Filled.AutoAwesome,
        unselectedIcon = Icons.Outlined.AutoAwesome,
        testTag = "nav_studio",
    ),
    NavDestinationItem(
        route = Routes.RECENTS,
        labelRes = R.string.nav_recents,
        selectedIcon = Icons.Filled.History,
        unselectedIcon = Icons.Outlined.History,
        testTag = "nav_recents",
    ),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            FaceTalkTheme {
                FaceTalkApp()
            }
        }
    }
}

@Composable
fun FaceTalkApp(vm: FaceTalkViewModel = viewModel()) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: Routes.HOME

    val contacts by vm.contacts.collectAsStateWithLifecycle()
    val callLogs by vm.callLogs.collectAsStateWithLifecycle()
    val maskPresets by vm.maskPresets.collectAsStateWithLifecycle()
    val selectedMask by vm.selectedMask.collectAsStateWithLifecycle()
    val selectedTint by vm.selectedTint.collectAsStateWithLifecycle()
    val intensity by vm.maskIntensity.collectAsStateWithLifecycle()
    val isFrontCamera by vm.isFrontCamera.collectAsStateWithLifecycle()
    val useDemoAvatar by vm.useDemoAvatar.collectAsStateWithLifecycle()
    val showDebugMesh by vm.showDebugMesh.collectAsStateWithLifecycle()
    val trackingState by vm.trackingState.collectAsStateWithLifecycle()
    val reactions by vm.reactions.collectAsStateWithLifecycle()
    val callSession by vm.callSession.collectAsStateWithLifecycle()
    val snapshotBanner by vm.snapshotBanner.collectAsStateWithLifecycle()

    val showChrome = currentRoute != Routes.CALL

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        val useRail = maxWidth >= 840.dp

        val navigateTopLevel: (String) -> Unit = { route ->
            if (currentRoute != route) {
                navController.navigate(route) {
                    popUpTo(Routes.HOME) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            }
        }

        val startCallAndNavigate: (com.example.data.local.ContactEntity, com.example.data.model.ArMaskId?) -> Unit =
            { contact, mask ->
                vm.startCall(contact, mask)
                navController.navigate(Routes.CALL) {
                    launchSingleTop = true
                }
            }

        Scaffold(
            containerColor = ObsidianBg,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (showChrome && !useRail) {
                    NavigationBar(
                        containerColor = MidnightSurface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        tonalElevation = 0.dp,
                    ) {
                        TopDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.secondary,
                                    selectedTextColor = MaterialTheme.colorScheme.secondary,
                                    indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag(dest.testTag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (showChrome && useRail) {
                    NavigationRail(
                        containerColor = MidnightSurface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing),
                    ) {
                        TopDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.secondary,
                                    selectedTextColor = MaterialTheme.colorScheme.secondary,
                                    indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag(dest.testTag),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = Routes.HOME,
                    ) {
                        composable(Routes.HOME) {
                            HomeScreen(
                                contacts = contacts,
                                maskPresets = maskPresets,
                                onOpenStudio = { mask ->
                                    mask?.let(vm::selectMask)
                                    navigateTopLevel(Routes.STUDIO)
                                },
                                onStartCall = startCallAndNavigate,
                                onToggleFavoriteContact = vm::toggleContactFavorite,
                                onAddContact = vm::addContact,
                                modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars),
                            )
                        }

                        composable(Routes.STUDIO) {
                            StudioScreen(
                                selectedMask = selectedMask,
                                selectedTint = selectedTint,
                                intensity = intensity,
                                presets = maskPresets,
                                isFrontCamera = isFrontCamera,
                                useDemoAvatar = useDemoAvatar,
                                showDebugMesh = showDebugMesh,
                                trackingState = trackingState,
                                snapshotBanner = snapshotBanner,
                                contacts = contacts,
                                onSelectMask = vm::selectMask,
                                onSelectTint = vm::selectTint,
                                onIntensityChange = vm::setMaskIntensity,
                                onToggleFavoriteMask = vm::toggleMaskFavorite,
                                onFlipCamera = vm::flipCamera,
                                onSetDemoAvatar = vm::setUseDemoAvatar,
                                onToggleDebugMesh = vm::toggleDebugMesh,
                                onTrackingUpdated = vm::updateTracking,
                                onSnapshot = vm::captureSnapshot,
                                onStartCallWithMask = { contact ->
                                    startCallAndNavigate(contact, selectedMask)
                                },
                            )
                        }

                        composable(Routes.RECENTS) {
                            RecentsScreen(
                                callLogs = callLogs,
                                contacts = contacts,
                                onRedial = startCallAndNavigate,
                                onDeleteLog = vm::deleteCallLog,
                                onClearAll = vm::clearCallLogs,
                                modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars),
                            )
                        }

                        composable(Routes.CALL) {
                            CallScreen(
                                session = callSession,
                                selectedMask = selectedMask,
                                selectedTint = selectedTint,
                                intensity = intensity,
                                presets = maskPresets,
                                isFrontCamera = isFrontCamera,
                                useDemoAvatar = useDemoAvatar,
                                reactions = reactions,
                                onSelectMask = vm::selectMask,
                                onSelectTint = vm::selectTint,
                                onIntensityChange = vm::setMaskIntensity,
                                onToggleFavoriteMask = vm::toggleMaskFavorite,
                                onFlipCamera = vm::flipCamera,
                                onTriggerReaction = vm::triggerReaction,
                                onToggleMute = vm::toggleMute,
                                onToggleVideo = vm::toggleCallVideo,
                                onToggleSpeaker = vm::toggleSpeaker,
                                onTogglePipSwap = vm::togglePipSwap,
                                onToggleMaskDrawer = vm::toggleMaskDrawer,
                                onSetChatVisible = vm::setChatSheetVisible,
                                onSendChat = vm::sendChatMessage,
                                onEndCall = {
                                    vm.endCall()
                                    navController.popBackStack()
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
