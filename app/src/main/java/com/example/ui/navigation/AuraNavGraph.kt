package com.example.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.local.entity.SongEntity
import com.example.ui.components.AddToPlaylistSheet
import com.example.ui.components.CreatePlaylistDialog
import com.example.ui.components.MiniPlayerBar
import com.example.ui.components.MoodPickerSheet
import com.example.ui.screens.AiDiscoverScreen
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.NowPlayingScreen
import com.example.ui.screens.PlaylistDetailScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.viewmodel.AiDiscoverViewModel
import com.example.ui.viewmodel.MainViewModel

object AuraRoutes {
    const val HOME = "home"
    const val NOW_PLAYING = "now_playing"
    const val LIBRARY = "library"
    const val DISCOVER = "discover"
    const val ANALYTICS = "analytics"
    const val PROFILE = "profile"
    const val PLAYLIST_DETAIL = "playlist/{playlistId}"

    fun playlistDetail(playlistId: Long) = "playlist/$playlistId"
}

private data class TopDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val PrimaryDestinations = listOf(
    TopDestination(AuraRoutes.HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    TopDestination(AuraRoutes.NOW_PLAYING, "Playing", Icons.Filled.GraphicEq, Icons.Outlined.GraphicEq, "nav_now_playing"),
    TopDestination(AuraRoutes.LIBRARY, "Library", Icons.Filled.LibraryMusic, Icons.Outlined.LibraryMusic, "nav_library"),
    TopDestination(AuraRoutes.DISCOVER, "AI Discover", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_discover")
)

@Composable
fun AuraNavGraph(
    mainViewModel: MainViewModel,
    aiDiscoverViewModel: AiDiscoverViewModel,
    onRequestScanPermission: () -> Unit,
    onRequestImportFiles: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val playbackState by mainViewModel.playbackState.collectAsStateWithLifecycle()
    val playlists by mainViewModel.playlists.collectAsStateWithLifecycle()
    val statusMessage by mainViewModel.statusMessage.collectAsStateWithLifecycle()
    val savedMixNotice by aiDiscoverViewModel.savedMixNotice.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var songForPlaylist by remember { mutableStateOf<SongEntity?>(null) }
    var songForMood by remember { mutableStateOf<SongEntity?>(null) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }

    LaunchedEffect(statusMessage) {
        statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            mainViewModel.clearStatusMessage()
        }
    }

    LaunchedEffect(savedMixNotice) {
        savedMixNotice?.let {
            snackbarHostState.showSnackbar(it)
            aiDiscoverViewModel.clearSavedMixNotice()
        }
    }

    val navigateToTopLevel: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val showChromeNav = currentRoute in setOf(
        AuraRoutes.HOME,
        AuraRoutes.NOW_PLAYING,
        AuraRoutes.LIBRARY,
        AuraRoutes.DISCOVER
    )
    val showMiniPlayer = playbackState.currentSong != null && currentRoute != AuraRoutes.NOW_PLAYING

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (!useNavRail) {
                    Column {
                        if (showMiniPlayer) {
                            MiniPlayerBar(
                                playbackState = playbackState,
                                onExpand = { navigateToTopLevel(AuraRoutes.NOW_PLAYING) },
                                onTogglePlayPause = mainViewModel::togglePlayPause,
                                onSkipNext = mainViewModel::skipNext
                            )
                        }
                        if (showChromeNav) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                windowInsets = WindowInsets.navigationBars,
                                tonalElevation = 0.dp
                            ) {
                                PrimaryDestinations.forEach { dest ->
                                    val selected = currentRoute == dest.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateToTopLevel(dest.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.label
                                            )
                                        },
                                        label = { Text(dest.label, maxLines = 1) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        modifier = Modifier.testTag(dest.testTag)
                                    )
                                }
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
            ) {
                if (useNavRail && showChromeNav) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        PrimaryDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                ),
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    Box(modifier = Modifier.weight(1f)) {
                        NavHost(
                            navController = navController,
                            startDestination = AuraRoutes.HOME
                        ) {
                            composable(AuraRoutes.HOME) {
                                HomeScreen(
                                    mainViewModel = mainViewModel,
                                    onOpenAnalytics = { navController.navigate(AuraRoutes.ANALYTICS) },
                                    onOpenProfile = { navController.navigate(AuraRoutes.PROFILE) },
                                    onOpenDiscover = { mood ->
                                        aiDiscoverViewModel.selectMood(mood)
                                        navigateToTopLevel(AuraRoutes.DISCOVER)
                                    },
                                    onOpenNowPlaying = { navigateToTopLevel(AuraRoutes.NOW_PLAYING) },
                                    onScanClick = onRequestScanPermission,
                                    onImportClick = onRequestImportFiles,
                                    onAddToPlaylist = { songForPlaylist = it },
                                    onChangeMood = { songForMood = it }
                                )
                            }
                            composable(AuraRoutes.NOW_PLAYING) {
                                NowPlayingScreen(
                                    mainViewModel = mainViewModel,
                                    onNavigateToLibrary = { navigateToTopLevel(AuraRoutes.LIBRARY) },
                                    onAddToPlaylist = { songForPlaylist = it },
                                    onChangeMood = { songForMood = it }
                                )
                            }
                            composable(AuraRoutes.LIBRARY) {
                                LibraryScreen(
                                    mainViewModel = mainViewModel,
                                    onOpenPlaylist = { id -> navController.navigate(AuraRoutes.playlistDetail(id)) },
                                    onCreatePlaylistClick = { showCreatePlaylistDialog = true },
                                    onScanClick = onRequestScanPermission,
                                    onImportClick = onRequestImportFiles,
                                    onAddToPlaylist = { songForPlaylist = it },
                                    onChangeMood = { songForMood = it }
                                )
                            }
                            composable(AuraRoutes.DISCOVER) {
                                AiDiscoverScreen(
                                    mainViewModel = mainViewModel,
                                    aiDiscoverViewModel = aiDiscoverViewModel,
                                    onScanClick = onRequestScanPermission,
                                    onImportClick = onRequestImportFiles,
                                    onAddToPlaylist = { songForPlaylist = it },
                                    onChangeMood = { songForMood = it }
                                )
                            }
                            composable(AuraRoutes.ANALYTICS) {
                                AnalyticsScreen(
                                    mainViewModel = mainViewModel,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(AuraRoutes.PROFILE) {
                                ProfileScreen(
                                    mainViewModel = mainViewModel,
                                    onBack = { navController.popBackStack() },
                                    onScanClick = onRequestScanPermission,
                                    onImportClick = onRequestImportFiles
                                )
                            }
                            composable(
                                route = AuraRoutes.PLAYLIST_DETAIL,
                                arguments = listOf(navArgument("playlistId") { type = NavType.LongType })
                            ) { entry ->
                                val playlistId = entry.arguments?.getLong("playlistId") ?: -1L
                                PlaylistDetailScreen(
                                    playlistId = playlistId,
                                    mainViewModel = mainViewModel,
                                    onBack = { navController.popBackStack() },
                                    onAddToPlaylist = { songForPlaylist = it },
                                    onChangeMood = { songForMood = it }
                                )
                            }
                        }
                    }

                    if (useNavRail && showMiniPlayer) {
                        MiniPlayerBar(
                            playbackState = playbackState,
                            onExpand = { navigateToTopLevel(AuraRoutes.NOW_PLAYING) },
                            onTogglePlayPause = mainViewModel::togglePlayPause,
                            onSkipNext = mainViewModel::skipNext
                        )
                    }
                }
            }
        }
    }

    if (showCreatePlaylistDialog) {
        CreatePlaylistDialog(
            onDismiss = { showCreatePlaylistDialog = false },
            onCreate = { name, desc -> mainViewModel.createPlaylist(name, desc) }
        )
    }

    songForPlaylist?.let { song ->
        AddToPlaylistSheet(
            song = song,
            playlists = playlists,
            onDismiss = { songForPlaylist = null },
            onSelectPlaylist = { playlistId -> mainViewModel.addSongToPlaylist(playlistId, song.id) },
            onCreateNewPlaylist = { showCreatePlaylistDialog = true }
        )
    }

    songForMood?.let { song ->
        MoodPickerSheet(
            song = song,
            onDismiss = { songForMood = null },
            onSelectMood = { mood -> mainViewModel.updateSongMood(song.id, mood) }
        )
    }
}
