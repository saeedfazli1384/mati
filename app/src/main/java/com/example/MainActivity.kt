package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.DiaryViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: DiaryViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    DiaryAppNavigation(
                        viewModel = viewModel,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
fun DiaryAppNavigation(
    viewModel: DiaryViewModel,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val isUserLoggedIn by viewModel.isUserLoggedIn.collectAsState()

    // Determine the start destination dynamically: if the user is already logged in with Firebase, start on Home
    val startDestination = if (isUserLoggedIn) "home" else "auth"

    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier
    ) {
        // --- Authentication Screen ---
        composable("auth") {
            AuthScreen(
                viewModel = viewModel,
                onAuthSuccess = {
                    navController.navigate("home") {
                        popUpTo("auth") { inclusive = true }
                    }
                }
            )
        }

        // --- Home Screen ---
        composable("home") {
            HomeScreen(
                viewModel = viewModel,
                onNavigateToProfile = { personId ->
                    navController.navigate("profile/$personId")
                },
                onNavigateToCalendar = {
                    navController.navigate("calendar")
                },
                onNavigateToSettings = {
                    navController.navigate("settings")
                }
            )
        }

        // --- Person Profile Screen ---
        composable(
            route = "profile/{personId}",
            arguments = listOf(navArgument("personId") { type = NavType.StringType })
        ) { backStackEntry ->
            val personId = backStackEntry.arguments?.getString("personId") ?: ""
            PersonProfileScreen(
                personId = personId,
                viewModel = viewModel,
                onNavigateBack = {
                    navController.navigateUp()
                }
            )
        }

        // --- Calendar Screen ---
        composable("calendar") {
            CalendarScreen(
                viewModel = viewModel,
                onNavigateToDailyNote = { date ->
                    navController.navigate("daily_note/$date")
                },
                onNavigateBack = {
                    navController.navigateUp()
                }
            )
        }

        // --- Daily Note Screen ---
        composable(
            route = "daily_note/{date}",
            arguments = listOf(navArgument("date") { type = NavType.StringType })
        ) { backStackEntry ->
            val date = backStackEntry.arguments?.getString("date") ?: ""
            DailyNoteScreen(
                date = date,
                viewModel = viewModel,
                onNavigateBack = {
                    navController.navigateUp()
                }
            )
        }

        // --- Settings Screen ---
        composable("settings") {
            SettingsScreen(
                viewModel = viewModel,
                onNavigateBack = {
                    navController.navigateUp()
                },
                onNavigateToAuth = {
                    navController.navigate("auth") {
                        popUpTo("home") { inclusive = true }
                    }
                }
            )
        }
    }
}
