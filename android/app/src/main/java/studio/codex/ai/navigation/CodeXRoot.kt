package studio.codex.ai.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import studio.codex.ai.ui.screens.*
import studio.codex.ai.ui.theme.*
import studio.codex.ai.vm.AppViewModel

enum class Route(val path: String, val label: String, val icon: ImageVector) {
    Home("home", "Home", Icons.Filled.Home),
    Projects("projects", "Projects", Icons.Filled.List),
    Analyzer("analyzer", "Analyze", Icons.Filled.Add),
    Teacher("teacher", "Teacher", Icons.Filled.Email),
    Academy("academy", "Learn", Icons.Filled.Star),
}

@Composable
fun CodeXRoot() {
    val vm: AppViewModel = viewModel()
    val nav: NavHostController = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val current = backStack?.destination?.route

    Scaffold(
        containerColor = Bg,
        bottomBar = {
            val hideBar = current == "settings" || current?.startsWith("result") == true || current?.startsWith("explain") == true
            if (!hideBar) {
                CodeXTabBar(current) { route -> nav.navigate(route.path) { launchSingleTop = true } }
            }
        },
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = Route.Home.path,
            modifier = Modifier.padding(padding),
            enterTransition = { fadeIn(tween(240)) + slideInHorizontally(tween(240)) { it / 14 } },
            exitTransition = { fadeOut(tween(160)) },
            popEnterTransition = { fadeIn(tween(240)) + slideInHorizontally(tween(240)) { -it / 14 } },
            popExitTransition = { fadeOut(tween(160)) },
        ) {
            composable(Route.Home.path) {
                HomeScreen(vm) { target ->
                    if (target == "settings") nav.navigate("settings") else nav.navigate(target)
                }
            }
            composable(Route.Projects.path) {
                ProjectsScreen(
                    vm = vm,
                    onOpen = { id -> nav.navigate("result/$id") },
                    onAnalyze = { nav.navigate(Route.Analyzer.path) { launchSingleTop = true } },
                    onSettings = { nav.navigate("settings") },
                )
            }
            composable(Route.Analyzer.path) {
                AnalyzerScreen(vm) { id ->
                    vm.resetAnalysis()
                    nav.navigate("result/$id")
                }
            }
            composable("result/{id}") { entry ->
                val id = entry.arguments?.getString("id") ?: ""
                ResultScreen(
                    vm = vm,
                    projectId = id,
                    onBack = { nav.popBackStack() },
                    onAskAi = { nav.navigate(Route.Teacher.path) { launchSingleTop = true } },
                    onExplain = { nav.navigate("explain/$id") },
                )
            }
            composable("explain/{id}") { entry ->
                val id = entry.arguments?.getString("id") ?: ""
                ExplainScreen(
                    vm = vm,
                    projectId = id,
                    onBack = { nav.popBackStack() },
                    onAskAi = {
                        vm.setActiveProject(id)
                        nav.navigate(Route.Teacher.path) { launchSingleTop = true }
                    },
                )
            }
            composable(Route.Teacher.path) { TeacherScreen(vm) }
            composable(Route.Academy.path) { AcademyScreen(vm) }
            composable("settings") { SettingsScreen(vm) }
        }
    }
}

@Composable
private fun CodeXTabBar(current: String?, onSelect: (Route) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(Surface2)
            .border(1.dp, BorderSoft, RoundedCornerShape(26.dp))
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Route.entries.forEach { route ->
            val selected = current == route.path
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelect(route) }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Icon(
                    imageVector = route.icon,
                    contentDescription = route.label,
                    tint = if (selected) Accent else TextFaint,
                    modifier = Modifier.size(21.dp),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = route.label,
                    color = if (selected) TextPrimary else TextFaint,
                    fontSize = 9.5.sp,
                )
            }
        }
    }
}
