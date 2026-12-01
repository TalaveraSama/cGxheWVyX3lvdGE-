package com.nova.iptv.ui.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.nova.iptv.ui.screens.home.HomeScreen
import com.nova.iptv.ui.screens.live.LiveScreen
import com.nova.iptv.ui.screens.login.LoginScreen
import com.nova.iptv.ui.screens.movies.MovieDetailScreen
import com.nova.iptv.ui.screens.movies.MoviesScreen
import com.nova.iptv.ui.screens.player.PlayerScreen
import com.nova.iptv.ui.screens.series.SeriesDetailScreen
import com.nova.iptv.ui.screens.series.SeriesScreen
import com.nova.iptv.ui.screens.settings.SettingsScreen
import com.nova.iptv.ui.screens.splash.SplashScreen

object Routes {
    const val SPLASH = "splash"
    const val LOGIN = "login"
    const val HOME = "home"
    const val LIVE = "live"
    const val MOVIES = "movies"
    const val SERIES = "series"
    const val SETTINGS = "settings"
    const val MOVIE_DETAIL = "movieDetail/{id}"
    const val SERIES_DETAIL = "seriesDetail/{id}"
    const val PLAYER = "player"

    fun movieDetail(id: String) = "movieDetail/$id"
    fun seriesDetail(id: String) = "seriesDetail/$id"
}

data class NavItem(val route: String, val label: String, val icon: ImageVector)

val MAIN_ITEMS = listOf(
    NavItem(Routes.HOME, "Inicio", Icons.Filled.Home),
    NavItem(Routes.LIVE, "TV en vivo", Icons.Filled.LiveTv),
    NavItem(Routes.MOVIES, "Películas", Icons.Filled.Movie),
    NavItem(Routes.SERIES, "Series", Icons.Filled.VideoLibrary),
    NavItem(Routes.SETTINGS, "Ajustes", Icons.Filled.Settings),
)

// Routes that must be shown without the navigation bar / rail.
private val FULLSCREEN_PREFIXES = listOf("splash", "login", "player", "movieDetail/", "seriesDetail/")

@Composable
fun AppRoot() {
    val navController = rememberNavController()
    val backStack = navController.currentBackStackEntryAsState()
    val currentRoute = backStack.value?.destination?.route ?: Routes.SPLASH
    val showBar = FULLSCREEN_PREFIXES.none { currentRoute.startsWith(it) }
    val isWide = LocalConfiguration.current.screenWidthDp >= 600

    when {
        !showBar -> AppNavHost(navController, Modifier.fillMaxSize())
        isWide -> Row(Modifier.fillMaxSize()) {
            NavigationRail {
                MAIN_ITEMS.forEach { item ->
                    NavigationRailItem(
                        selected = currentRoute == item.route,
                        onClick = { navigateTo(navController, item.route) },
                        icon = { Icon(item.icon, contentDescription = item.label) },
                        label = { Text(item.label) },
                    )
                }
            }
            AppNavHost(navController, Modifier.fillMaxSize().weight(1f))
        }
        else -> Scaffold(
            bottomBar = {
                NavigationBar {
                    MAIN_ITEMS.forEach { item ->
                        NavigationBarItem(
                            selected = currentRoute == item.route,
                            onClick = { navigateTo(navController, item.route) },
                            icon = { Icon(item.icon, contentDescription = item.label) },
                            label = { Text(item.label) },
                        )
                    }
                }
            },
        ) { inner ->
            AppNavHost(navController, Modifier.fillMaxSize().padding(inner))
        }
    }
}

@Composable
private fun AppNavHost(navController: NavHostController, modifier: Modifier = Modifier) {
    NavHost(navController = navController, startDestination = Routes.SPLASH, modifier = modifier) {
        composable(Routes.SPLASH) { SplashScreen(navController) }
        composable(Routes.LOGIN) { LoginScreen(navController) }
        composable(Routes.HOME) { HomeScreen(navController) }
        composable(Routes.LIVE) { LiveScreen(navController) }
        composable(Routes.MOVIES) { MoviesScreen(navController) }
        composable(Routes.SERIES) { SeriesScreen(navController) }
        composable(Routes.SETTINGS) { SettingsScreen(navController) }
        composable(Routes.MOVIE_DETAIL) { entry ->
            MovieDetailScreen(navController, entry.arguments?.getString("id") ?: "")
        }
        composable(Routes.SERIES_DETAIL) { entry ->
            SeriesDetailScreen(navController, entry.arguments?.getString("id") ?: "")
        }
        composable(Routes.PLAYER) { PlayerScreen(navController) }
    }
}

private fun navigateTo(navController: NavHostController, route: String) {
    navController.navigate(route) {
        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
