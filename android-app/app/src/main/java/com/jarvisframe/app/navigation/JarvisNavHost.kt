package com.jarvisframe.app.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.jarvisframe.feature.jarvis.JarvisDashboardScreen
import com.jarvisframe.feature.memory.AddMemoryScreen
import com.jarvisframe.feature.memory.MemoryDetailScreen
import com.jarvisframe.feature.session.SessionScreen
import com.jarvisframe.feature.settings.DeviceStatusScreen
import com.jarvisframe.feature.settings.ProfileMemoriesScreen
import com.jarvisframe.feature.settings.SettingsScreen
import com.jarvisframe.feature.timeline.SearchScreen
import com.jarvisframe.feature.timeline.TimelineScreen

/**
 * Phase 1: screens are skeletons backed by fake repos. Wiring is complete so the
 * app is navigable end-to-end from day one — we just fill out each screen in later
 * phases without touching this file.
 */
@Composable
fun JarvisNavHost(navController: NavHostController) {
    NavHost(
        navController = navController,
        startDestination = JarvisRoutes.Dashboard,
    ) {
        composable(JarvisRoutes.Dashboard) {
            JarvisDashboardScreen(
                onOpenTimeline  = { navController.navigate(JarvisRoutes.Timeline) },
                onOpenAddMemory = { navController.navigate(JarvisRoutes.AddMemory) },
                onOpenDevice    = { navController.navigate(JarvisRoutes.DeviceStatus) },
                onOpenSettings  = { navController.navigate(JarvisRoutes.Settings) },
                onOpenSearch    = { navController.navigate(JarvisRoutes.Search) },
            )
        }

        composable(JarvisRoutes.Timeline) {
            TimelineScreen(
                onMemoryClick = { id -> navController.navigate(JarvisRoutes.memoryDetail(id)) },
                onBack = { navController.popBackStack() },
            )
        }

        composable(JarvisRoutes.AddMemory) {
            AddMemoryScreen(onClose = { navController.popBackStack() })
        }

        composable(
            route = JarvisRoutes.MemoryDetail,
            arguments = listOf(navArgument("memoryId") { type = NavType.StringType }),
        ) { backStack ->
            val id = backStack.arguments?.getString("memoryId").orEmpty()
            MemoryDetailScreen(memoryId = id, onBack = { navController.popBackStack() })
        }

        composable(JarvisRoutes.Search) {
            SearchScreen(
                onMemoryClick = { id -> navController.navigate(JarvisRoutes.memoryDetail(id)) },
                onBack = { navController.popBackStack() },
            )
        }

        composable(JarvisRoutes.DeviceStatus) {
            DeviceStatusScreen(onBack = { navController.popBackStack() })
        }

        composable(
            route = JarvisRoutes.Session,
            arguments = listOf(navArgument("sessionId") { type = NavType.StringType }),
        ) { backStack ->
            val id = backStack.arguments?.getString("sessionId").orEmpty()
            SessionScreen(sessionId = id, onBack = { navController.popBackStack() })
        }

        composable(JarvisRoutes.Settings) {
            SettingsScreen(
                onBack = { navController.popBackStack() },
                onOpenProfile = { navController.navigate(JarvisRoutes.ProfileMemories) },
            )
        }

        composable(JarvisRoutes.ProfileMemories) {
            ProfileMemoriesScreen(onBack = { navController.popBackStack() })
        }
    }
}
