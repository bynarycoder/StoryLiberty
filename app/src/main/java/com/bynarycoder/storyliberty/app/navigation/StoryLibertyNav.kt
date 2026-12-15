package com.bynarycoder.storyliberty.app.navigation

import com.bynarycoder.storyliberty.feature.story.domain.StoryRepository
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.bynarycoder.storyliberty.feature.settings.data.SettingsRepository
import com.bynarycoder.storyliberty.feature.library.presentation.LibraryScreen
import com.bynarycoder.storyliberty.feature.onboarding.presentation.OnboardingScreen
import com.bynarycoder.storyliberty.feature.reader.presentation.ReaderScreen
import com.bynarycoder.storyliberty.feature.settings.presentation.SettingsScreen
import com.bynarycoder.storyliberty.feature.sensing.data.VitalsManager

object Routes {
    const val ONBOARDING = "onboarding"
    const val LIBRARY = "library"
    const val READER = "reader/{storyId}"
    const val SETTINGS = "settings"

    fun reader(storyId: String) = "reader/$storyId"
}

@Composable
fun StoryLibertyNav(
    settings: SettingsRepository,
    vitalsManager: VitalsManager,
    stories: StoryRepository,
) {
    val navController = rememberNavController()
    val onboardingDone by settings.onboardingDone.collectAsState(initial = false)
    val reducedMotion by settings.reducedMotion.collectAsState(initial = false)
    val startDestination = if (onboardingDone) Routes.LIBRARY else Routes.ONBOARDING

    NavHost(
        navController = navController,
        startDestination = startDestination,
        enterTransition = { if (reducedMotion) EnterTransition.None else fadeIn(tween(220)) },
        exitTransition = { if (reducedMotion) ExitTransition.None else fadeOut(tween(220)) },
        popEnterTransition = { if (reducedMotion) EnterTransition.None else fadeIn(tween(220)) },
        popExitTransition = { if (reducedMotion) ExitTransition.None else fadeOut(tween(220)) },
    ) {
        composable(Routes.ONBOARDING) {
            OnboardingScreen(
                settings = settings,
                onFinished = {
                    navController.navigate(Routes.LIBRARY) {
                        popUpTo(Routes.ONBOARDING) { inclusive = true }
                    }
                },
            )
        }
        composable(Routes.LIBRARY) {
            LibraryScreen(
                stories = stories,
                onOpenStory = { storyId ->
                    navController.navigate(Routes.reader(storyId))
                },
                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
            )
        }
        composable(
            route = Routes.READER,
            arguments = listOf(navArgument("storyId") { type = NavType.StringType }),
        ) { backStackEntry ->
            ReaderScreen(
                storyId = backStackEntry.arguments?.getString("storyId").orEmpty(),
                stories = stories,
                settings = settings,
                vitalsManager = vitalsManager,
                onExit = { navController.popBackStack() },
            )
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(
                settings = settings,
                onBack = { navController.popBackStack() },
            )
        }
    }
}
