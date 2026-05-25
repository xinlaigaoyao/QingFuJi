package com.bookkeeping.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.bookkeeping.data.local.AppDatabase
import com.bookkeeping.ui.screens.*

sealed class Screen(val route: String, val label: String, val icon: ImageVector) {
    object Home : Screen("home", "首页", Icons.Default.Home)
    object Analysis : Screen("analysis", "分析", Icons.Default.DateRange)
    object Budget : Screen("budget", "预算", Icons.Default.ShoppingCart)
    object Profile : Screen("profile", "我的", Icons.Default.Person)
}

val bottomNavItems = listOf(Screen.Home, Screen.Analysis, Screen.Budget, Screen.Profile)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppNavigation(db: AppDatabase) {
    val navController = rememberNavController()

    Scaffold(
        bottomBar = {
            NavigationBar {
                val currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route
                bottomNavItems.forEach { screen ->
                    NavigationBarItem(
                        icon = { Icon(screen.icon, contentDescription = screen.label) },
                        label = { Text(screen.label) },
                        selected = currentRoute == screen.route,
                        onClick = {
                            if (currentRoute != screen.route) {
                                navController.navigate(screen.route) {
                                    popUpTo(Screen.Home.route) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(Screen.Home.route) { HomeScreen(db = db) }
            composable(Screen.Analysis.route) { AnalysisScreen(db = db) }
            composable(Screen.Budget.route) { BudgetScreen(db = db) }
            composable(Screen.Profile.route) {
                ProfileScreen(
                    db = db,
                    onNavigateToTemplates = { navController.navigate("templates") },
                    onNavigateToCategories = { navController.navigate("categories") },
                    onNavigateToSearch = { navController.navigate("search") },
                    onNavigateToAccounts = { navController.navigate("accounts") },
                    onNavigateToBooks = { navController.navigate("books") },
                )
            }
            composable("search") { SearchScreen(db = db) }
            composable("categories") { CategoryManageScreen(db = db) }
            composable("templates") { TemplateManageScreen(db = db) }
            composable("accounts") { AccountManageScreen(db = db) }
            composable("books") { BookManageScreen(db = db) }
        }
    }
}
