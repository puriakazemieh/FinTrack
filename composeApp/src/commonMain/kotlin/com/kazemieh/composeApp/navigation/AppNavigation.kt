package com.kazemieh.composeApp.navigation

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.kazemieh.composeApp.navigation.navigationBar.bottomBarNavGraph
import com.kazemieh.backup_export.ui.ExportSheet
import com.kazemieh.onboarding.ui.OnboardingScreen
import com.kazemieh.sync.ui.BackupRestoreScreen


@Composable
fun AppNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
    onCustomizeBar: () -> Unit = {},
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
            BackupRestoreScreen(
                onBackClick = { navController.popBackStack() },
                exportSheet = { onDismiss -> ExportSheet(onClose = onDismiss) }
            )
        }
        bottomBarNavGraph(navController, onCustomizeBar)
    }
}
