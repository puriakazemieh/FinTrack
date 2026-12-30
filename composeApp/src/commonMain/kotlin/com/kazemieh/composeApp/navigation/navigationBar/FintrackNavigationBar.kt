package com.kazemieh.composeApp.navigation.navigationBar

import androidx.compose.foundation.layout.width
import com.kazemieh.designsystem.DesignIcons
import com.kazemieh.designsystem.LocalFintrackColors
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.platform.LocalDensity
import fintrack.core.designsystem.generated.resources.transaction
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.kazemieh.composeApp.navigation.Destinations
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.add_transaction
import org.jetbrains.compose.resources.stringResource

@Composable
fun FintrackNavigationBar(
    modifier: Modifier = Modifier,
    navController: NavHostController,
    tabs: List<Destinations> = Destinations.Defaults,
    onFabClick: () -> Unit = {},
    onCustomize: () -> Unit = {}
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()

    val selectedDestination by remember(navBackStackEntry, tabs) {
        derivedStateOf {
            val currentRoute = navBackStackEntry?.destination?.route.toString()
            val isSearchOpen = currentRoute.contains("Search", ignoreCase = true)

            val routeToAnalyze = if (isSearchOpen) {
                navController.previousBackStackEntry?.destination?.route.toString()
            } else {
                currentRoute
            }

            tabs.firstOrNull { routeToAnalyze.contains(it.matchKey, ignoreCase = true) }
                ?: tabs.firstOrNull()
                ?: Destinations.DASHBOARD
        }
    }

    val colors = LocalFintrackColors.current
    val barShape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(86.dp),
        contentAlignment = Alignment.BottomCenter
    ) {

        val compact = maxWidth < 360.dp || LocalDensity.current.fontScale > 1.15f
        val backgroundColor = MaterialTheme.colorScheme.surface
        val borderColor = MaterialTheme.colorScheme.outlineVariant

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .clip(barShape)
                .background(backgroundColor)
                .border(
                    0.5.dp,
                    borderColor,
                    barShape
                )
                .pointerInput(Unit) {
                    detectTapGestures(onLongPress = { onCustomize() })
                }
        )

        // 2. Content Layer (Icons Row)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .padding(horizontal = if (compact) 2.dp else 10.dp)
                .padding(top = 6.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            tabs.forEachIndexed { index, destination ->
                // Center slot for FAB
                if (index == 2) {
                    Spacer(modifier = Modifier.width(64.dp))
                }

                val isSelected = selectedDestination == destination
                val color = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }

                Box(
                    modifier = Modifier
                        .padding(2.dp)
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .selectable(
                            selected = isSelected,
                            role = Role.Tab,
                            onClick = {
                                val currentRoute =
                                    navController.currentBackStackEntry?.destination?.route.toString()
                                val isSearchOpen = currentRoute.contains("Search", ignoreCase = true)

                                if (!isSelected) {
                                    if (isSearchOpen) {
                                        navController.popBackStack()
                                    }
                                    navController.navigate(destination.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                } else if (isSearchOpen) {
                                    // If the same tab is clicked while Search is open, close Search
                                    navController.popBackStack()
                                }
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = destination.icon,
                            contentDescription = null,
                            tint = color,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (compact && destination == Destinations.TRANSACTIONS)
                                stringResource(Res.string.transaction).trim() else stringResource(destination.label),
                            color = color,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 3. Central action
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = 10.dp)
                .size(55.dp)
                .clip(MaterialTheme.shapes.large)
                .background(colors.highlight)
                .clickable(role = Role.Button, onClick = onFabClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = DesignIcons.Plus,
                contentDescription = stringResource(Res.string.add_transaction),
                tint = colors.balanceSurface,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}
