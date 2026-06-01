package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.*

class MainActivity : ComponentActivity() {

    private val translatorViewModel: TranslatorViewModel by viewModels()
    private val conversationViewModel: ConversationViewModel by viewModels()
    private val cameraViewModel: CameraTranslationViewModel by viewModels()
    private val dashboardViewModel: DashboardViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        setContent {
            MyApplicationTheme {
                val navController = rememberNavController()
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route ?: "voice"

                val items = listOf(
                    NavigationItem("voice", "Translate", Icons.Default.Translate, Icons.Outlined.Translate),
                    NavigationItem("conversation", "Bilingual", Icons.Default.Forum, Icons.Outlined.Forum),
                    NavigationItem("camera", "Camera", Icons.Default.DocumentScanner, Icons.Outlined.DocumentScanner),
                    NavigationItem("dashboard", "History", Icons.Default.Timeline, Icons.Outlined.Timeline),
                    NavigationItem("settings", "Settings", Icons.Default.Settings, Icons.Outlined.Settings)
                )

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = {
                        NavigationBar(
                            modifier = Modifier.testTag("app_navigation_bar"),
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp
                        ) {
                            items.forEach { item ->
                                val selected = currentRoute == item.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        navController.navigate(item.route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.activeIcon else item.inactiveIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = {
                                        Text(text = item.label, style = MaterialTheme.typography.labelSmall)
                                    },
                                    modifier = Modifier.testTag("nav_item_${item.route}")
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = "voice",
                        modifier = Modifier.padding(innerPadding)
                    ) {
                        composable("voice") {
                            VoiceTranslateScreen(viewModel = translatorViewModel)
                        }
                        composable("conversation") {
                            ConversationScreen(viewModel = conversationViewModel)
                        }
                        composable("camera") {
                            CameraScreen(viewModel = cameraViewModel)
                        }
                        composable("dashboard") {
                            DashboardScreen(viewModel = dashboardViewModel)
                        }
                        composable("settings") {
                            SettingsScreen(
                                translatorViewModel = translatorViewModel,
                                dashboardViewModel = dashboardViewModel
                            )
                        }
                    }
                }
            }
        }
    }
}

data class NavigationItem(
    val route: String,
    val label: String,
    val activeIcon: androidx.compose.ui.graphics.vector.ImageVector,
    val inactiveIcon: androidx.compose.ui.graphics.vector.ImageVector
)
