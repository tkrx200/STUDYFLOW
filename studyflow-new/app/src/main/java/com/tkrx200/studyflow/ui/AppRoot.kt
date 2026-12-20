package com.tkrx200.studyflow.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.tkrx200.studyflow.AppViewModel

data class NavTab(val route: String, val label: String, val icon: ImageVector)

val NavTabs = listOf(
    NavTab("home", "Home", Icons.Rounded.Home),
    NavTab("subjects", "Subjects", Icons.Rounded.MenuBook),
    NavTab("planner", "Planner", Icons.Rounded.CalendarMonth),
    NavTab("tasks", "Tasks", Icons.Rounded.TaskAlt),
    NavTab("progress", "Progress", Icons.Rounded.BarChart)
)

@Composable
fun AppRoot(vm: AppViewModel) {
    val ready by vm.ready.collectAsStateWithLifecycle()
    GlassBackground {
        if (ready) AppContent(vm)
    }
}

@Composable
private fun AppContent(vm: AppViewModel) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val showBar = NavTabs.any { it.route == route }

    Box(Modifier.fillMaxSize()) {
        NavHost(
            navController = nav,
            startDestination = "home",
            modifier = Modifier.fillMaxSize(),
            enterTransition = { fadeIn(tween(160)) },
            exitTransition = { fadeOut(tween(120)) },
            popEnterTransition = { fadeIn(tween(160)) },
            popExitTransition = { fadeOut(tween(120)) }
        ) {
            composable("home") { HomeScreen(vm, nav) }
            composable("subjects") { SubjectsScreen(vm, nav) }
            composable("planner") { PlannerScreen(vm) }
            composable("tasks") { TasksScreen(vm, nav) }
            composable("progress") { ProgressScreen(vm) }
            composable("settings") { SettingsScreen(vm, nav) }
            composable(
                "subject/{id}",
                arguments = listOf(navArgument("id") { type = NavType.LongType })
            ) { SubjectDetailScreen(vm, nav, it.arguments?.getLong("id") ?: -1L) }
            composable(
                "exam/{id}",
                arguments = listOf(navArgument("id") { type = NavType.LongType })
            ) { ExamDetailScreen(vm, nav, it.arguments?.getLong("id") ?: -1L) }
        }

        AnimatedVisibility(
            visible = showBar,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = fadeIn(tween(160)) + slideInVertically(tween(200)) { it / 2 },
            exit = fadeOut(tween(100)) + slideOutVertically(tween(150)) { it / 2 }
        ) {
            FloatingNavBar(route) { tab ->
                nav.navigate(tab.route) {
                    popUpTo("home") { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            }
        }
    }
}

@Composable
private fun FloatingNavBar(current: String?, onSelect: (NavTab) -> Unit) {
    Row(
        Modifier
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 12.dp)
            .fillMaxWidth()
            .glass(RoundedCornerShape(30.dp), strong = true)
            .padding(6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        NavTabs.forEach { tab ->
            NavItem(tab, tab.route == current, Modifier.weight(1f)) { onSelect(tab) }
        }
    }
}

@Composable
private fun NavItem(tab: NavTab, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val primary = MaterialTheme.colorScheme.primary
    val muted = LocalGlass.current.muted
    val pill by animateColorAsState(if (selected) primary.copy(alpha = 0.16f) else Color.Transparent, label = "pill")
    val tint by animateColorAsState(if (selected) primary else muted, label = "tint")
    Column(
        modifier.clip(RoundedCornerShape(24.dp)).clickable(onClick = onClick).padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.clip(CircleShape).background(pill).padding(horizontal = 18.dp, vertical = 4.dp)) {
            Icon(tab.icon, tab.label, Modifier.size(24.dp), tint = tint)
        }
        Text(tab.label, style = MaterialTheme.typography.labelSmall, color = tint, maxLines = 1)
    }
}
