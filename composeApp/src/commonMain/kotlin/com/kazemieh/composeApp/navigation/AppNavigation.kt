package com.kazemieh.composeApp.navigation

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.kazemieh.composeApp.navigation.navigationBar.bottomBarNavGraph
import com.kazemieh.onboarding.ui.OnboardingScreen


@Composable
fun AppNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
    onCustomizeBar: () -> Unit = {},
    bottomTabCount: Int = Destinations.Defaults.size,
    startDestination: Screen = Screen.BottomBarGraph
) {
    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier
    ) {
        composable<Screen.Onboarding> {
            OnboardingScreen(
                onFinish = {
                    navController.navigate(Screen.BottomBarGraph) {
                        popUpTo(Screen.Onboarding) { inclusive = true }
                    }
                }
            )
        }
        composable<Screen.BackupRestore> {
            BackupSettingsDestination(onBack = { navController.popBackStack() })
        }
        bottomBarNavGraph(navController, onCustomizeBar, bottomTabCount)
    }
}
