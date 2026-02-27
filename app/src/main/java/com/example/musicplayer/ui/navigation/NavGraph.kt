package com.example.musicplayer.ui.navigation

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.*
import com.example.musicplayer.ui.auth.AuthScreen
import com.example.musicplayer.ui.auth.AuthState
import com.example.musicplayer.ui.auth.AuthViewModel
import com.example.musicplayer.ui.components.MiniPlayerBar
import com.example.musicplayer.ui.home.HomeScreen
import com.example.musicplayer.ui.library.LibraryScreen
import com.example.musicplayer.ui.player.NowPlayingScreen
import com.example.musicplayer.ui.player.PlayerViewModel
import com.example.musicplayer.ui.search.SearchScreen
import com.example.musicplayer.ui.theme.Background
import com.example.musicplayer.ui.theme.SurfaceElevated

sealed class Screen(val route: String, val label: String, val icon: ImageVector) {
    object Home : Screen("home", "Home", Icons.Rounded.Home)
    object Search : Screen("search", "Search", Icons.Rounded.Search)
    object Library : Screen("library", "Library", Icons.Rounded.LibraryMusic)
}

private val bottomNavItems = listOf(Screen.Home, Screen.Search, Screen.Library)

@Composable
fun AppNavGraph(
    authViewModel: AuthViewModel = hiltViewModel(),
    playerViewModel: PlayerViewModel = hiltViewModel()
) {
    val authState by authViewModel.authState.collectAsStateWithLifecycle()
    val playerState by playerViewModel.playerState.collectAsStateWithLifecycle()

    // Auth gating
    when (authState) {
        is AuthState.Loading -> {
            // Splash handled by installSplashScreen() in MainActivity
        }
        is AuthState.Unauthenticated, is AuthState.Error -> {
            AuthScreen(onAuthenticated = { /* state update triggers recompose */ })
        }
        is AuthState.Authenticated -> {
            MainScaffold(playerViewModel = playerViewModel)
        }
    }
}

@Composable
private fun MainScaffold(playerViewModel: PlayerViewModel) {
    val navController = rememberNavController()
    val playerState by playerViewModel.playerState.collectAsStateWithLifecycle()
    var showNowPlaying by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Background,
            bottomBar = {
                Column {
                    // Mini Player (above bottom nav)
                    AnimatedVisibility(
                        visible = playerState.currentSong != null,
                        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
                    ) {
                        MiniPlayerBar(
                            song = playerState.currentSong,
                            isPlaying = playerState.isPlaying,
                            progress = playerState.progress,
                            onTogglePlayPause = playerViewModel::togglePlayPause,
                            onSkipNext = playerViewModel::skipNext,
                            onExpand = { showNowPlaying = true }
                        )
                    }

                    // Bottom Navigation
                    NavigationBar(
                        containerColor = SurfaceElevated
                    ) {
                        val navBackStackEntry by navController.currentBackStackEntryAsState()
                        val currentDestination = navBackStackEntry?.destination

                        bottomNavItems.forEach { screen ->
                            val selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true
                            NavigationBarItem(
                                icon = { Icon(screen.icon, screen.label) },
                                label = { Text(screen.label) },
                                selected = selected,
                                onClick = {
                                    navController.navigate(screen.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = com.example.musicplayer.ui.theme.Accent,
                                    selectedTextColor = com.example.musicplayer.ui.theme.Accent,
                                    unselectedIconColor = com.example.musicplayer.ui.theme.OnBackgroundTertiary,
                                    unselectedTextColor = com.example.musicplayer.ui.theme.OnBackgroundTertiary,
                                    indicatorColor = com.example.musicplayer.ui.theme.AccentGlow
                                )
                            )
                        }
                    }
                }
            }
        ) { paddingValues ->
            NavHost(
                navController = navController,
                startDestination = Screen.Home.route,
                modifier = Modifier.padding(paddingValues),
                enterTransition = {
                    slideInHorizontally(
                        initialOffsetX = { it / 3 },
                        animationSpec = tween(300)
                    ) + fadeIn(tween(300))
                },
                exitTransition = {
                    slideOutHorizontally(
                        targetOffsetX = { -it / 3 },
                        animationSpec = tween(300)
                    ) + fadeOut(tween(300))
                },
                popEnterTransition = {
                    slideInHorizontally(
                        initialOffsetX = { -it / 3 },
                        animationSpec = tween(300)
                    ) + fadeIn(tween(300))
                },
                popExitTransition = {
                    slideOutHorizontally(
                        targetOffsetX = { it / 3 },
                        animationSpec = tween(300)
                    ) + fadeOut(tween(300))
                }
            ) {
                composable(Screen.Home.route) {
                    HomeScreen(onSongClick = { showNowPlaying = true })
                }
                composable(Screen.Search.route) {
                    SearchScreen(onSongClick = { showNowPlaying = true })
                }
                composable(Screen.Library.route) {
                    LibraryScreen(onSongClick = { showNowPlaying = true })
                }
            }
        }

        // Full-screen Now Playing overlay
        AnimatedVisibility(
            visible = showNowPlaying,
            modifier = Modifier.fillMaxSize(),
            enter = slideInVertically(initialOffsetY = { it }, animationSpec = tween(400)) + fadeIn(tween(400)),
            exit = slideOutVertically(targetOffsetY = { it }, animationSpec = tween(350)) + fadeOut(tween(350))
        ) {
            NowPlayingScreen(onDismiss = { showNowPlaying = false })
        }
    }
}
