package com.bunc.tv.nav

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.bunc.tv.data.NavState
import com.bunc.tv.data.PlaybackQueue
import com.bunc.tv.data.ServiceLocator
import com.bunc.tv.ui.screen.EpisodesScreen
import com.bunc.tv.ui.screen.GuideScreen
import com.bunc.tv.ui.screen.HomeScreen
import com.bunc.tv.ui.screen.LoginScreen
import com.bunc.tv.ui.screen.PlayerScreen
import com.bunc.tv.ui.screen.ProfilesScreen
import com.bunc.tv.ui.screen.SearchScreen
import com.bunc.tv.ui.screen.SettingsScreen
import com.bunc.tv.ui.screen.SplashScreen

object Routes {
    const val PROFILES = "profiles"
    const val LOGIN = "login"
    const val HOME = "home"
    const val PLAYER = "player"
    const val EPISODES = "episodes"
    const val SEARCH = "search"
    const val SETTINGS = "settings"
    const val GUIDE = "guide"
}

/**
 * Pop one screen, but only from a screen that is fully shown and never the last one.
 * A quick double Back (or Back during a screen change) used to pop Home as well,
 * leaving an empty screen and then closing the app.
 */
private fun NavController.safePop() {
    val entry = currentBackStackEntry ?: return
    if (entry.lifecycle.currentState != Lifecycle.State.RESUMED) return
    if (previousBackStackEntry == null) return
    popBackStack()
}

/**
 * Open the player once. A double press of OK (or a tap that also fires a key event)
 * used to stack two players; both opened the stream, which single-connection
 * providers answer by freezing one of them.
 */
private fun NavController.openPlayer() {
    val entry = currentBackStackEntry ?: return
    if (entry.lifecycle.currentState != Lifecycle.State.RESUMED) return
    if (entry.destination.route == Routes.PLAYER) return
    navigate(Routes.PLAYER) { launchSingleTop = true }
}

/** Navigate only from a screen that is fully shown (ignores repeated clicks during a screen change). */
private fun NavController.go(route: String) {
    val entry = currentBackStackEntry ?: return
    if (entry.lifecycle.currentState != Lifecycle.State.RESUMED) return
    navigate(route) { launchSingleTop = true }
}

@Composable
fun BuncRoot() {
    val nav = rememberNavController()
    var start by remember { mutableStateOf<String?>(null) }

    // Look for a newer Bunc on GitHub once per start; the dialog appears only if one exists.
    LaunchedEffect(Unit) { com.bunc.tv.data.Updater.autoCheck() }
    com.bunc.tv.ui.screen.UpdateDialog()

    LaunchedEffect(Unit) {
        // Profiles exist → show the picker; none yet → go straight to login.
        start = if (ServiceLocator.prefs.loadProfiles().isNotEmpty()) Routes.PROFILES else Routes.LOGIN
    }

    val startRoute = start
    if (startRoute == null) {
        SplashScreen()
        return
    }

    // No cross-fade between screens: instant on TV boxes, and the old player is gone
    // before the next screen starts (no two streams open at once).
    NavHost(
        navController = nav,
        startDestination = startRoute,
        enterTransition = { EnterTransition.None },
        exitTransition = { ExitTransition.None },
        popEnterTransition = { EnterTransition.None },
        popExitTransition = { ExitTransition.None }
    ) {

        composable(Routes.PROFILES) {
            ProfilesScreen(
                onUseProfile = {
                    nav.navigate(Routes.HOME) {
                        popUpTo(nav.graph.id) { inclusive = true }
                    }
                },
                onAddProfile = { nav.go(Routes.LOGIN) }
            )
        }

        composable(Routes.LOGIN) {
            LoginScreen(onConnected = {
                // Clear login/picker from the back stack; HOME becomes the root.
                nav.navigate(Routes.HOME) {
                    popUpTo(nav.graph.id) { inclusive = true }
                }
            })
        }

        composable(Routes.HOME) {
            HomeScreen(
                onPlay = { url, title ->
                    PlaybackQueue.setSingle(url, title)
                    nav.openPlayer()
                },
                onPlayList = { list, startIndex ->
                    PlaybackQueue.setList(list, startIndex)
                    nav.openPlayer()
                },
                onOpenSeries = { seriesId, title ->
                    NavState.seriesTitle = title
                    nav.go("${Routes.EPISODES}/$seriesId")
                },
                onLogout = {
                    // Back to the profile picker (profiles are kept).
                    nav.navigate(Routes.PROFILES) {
                        popUpTo(nav.graph.id) { inclusive = true }
                    }
                },
                onSearch = { nav.go(Routes.SEARCH) },
                onSettings = { nav.go(Routes.SETTINGS) },
                onGuide = { nav.go(Routes.GUIDE) }
            )
        }

        composable(Routes.SEARCH) {
            SearchScreen(
                onPlay = { url, title ->
                    PlaybackQueue.setSingle(url, title)
                    nav.openPlayer()
                },
                onPlayList = { list, startIndex ->
                    PlaybackQueue.setList(list, startIndex)
                    nav.openPlayer()
                },
                onOpenSeries = { seriesId, title ->
                    NavState.seriesTitle = title
                    nav.go("${Routes.EPISODES}/$seriesId")
                }
            )
        }

        composable(Routes.SETTINGS) {
            SettingsScreen()
        }

        composable(
            route = "${Routes.EPISODES}/{seriesId}",
            arguments = listOf(
                navArgument("seriesId") { type = NavType.IntType }
            )
        ) { entry ->
            val seriesId = entry.arguments?.getInt("seriesId") ?: 0
            EpisodesScreen(
                seriesId = seriesId,
                title = NavState.seriesTitle,
                onPlay = { url, t ->
                    PlaybackQueue.setSingle(url, t)
                    nav.openPlayer()
                },
                onBack = { nav.safePop() }
            )
        }

        composable(Routes.PLAYER) {
            PlayerScreen(
                onBack = { nav.safePop() },
                onOpenGuide = { nav.go(Routes.GUIDE) }
            )
        }

        composable(Routes.GUIDE) {
            GuideScreen(onPlay = { list, startIndex ->
                val entry = nav.currentBackStackEntry
                if (entry?.lifecycle?.currentState != Lifecycle.State.RESUMED) return@GuideScreen
                PlaybackQueue.setList(list, startIndex)
                // Opened from the player: replace that player. Opened from Home: Back returns to the guide.
                nav.navigate(Routes.PLAYER) {
                    launchSingleTop = true
                    popUpTo(Routes.PLAYER) { inclusive = true }
                }
            })
        }
    }

    // Android can kill the app in the background and later restore the last screen,
    // but the signed-in account is gone by then. Start over instead of showing empty lists.
    LaunchedEffect(Unit) {
        val route = nav.currentDestination?.route
        if (ServiceLocator.repo.account == null && route != null &&
            route != Routes.LOGIN && route != Routes.PROFILES
        ) {
            nav.navigate(startRoute) { popUpTo(nav.graph.id) { inclusive = true } }
        }
    }
}
