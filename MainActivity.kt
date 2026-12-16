package com.focusmate.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.focusmate.app.ui.screens.AppBlockerScreen
import com.focusmate.app.ui.screens.DashboardScreen
import com.focusmate.app.ui.screens.FocusTimerScreen
import com.focusmate.app.ui.screens.ProgressScreen
import com.focusmate.app.ui.screens.TasksScreen
import com.focusmate.app.ui.theme.FocusMateTheme
import com.focusmate.app.ui.viewmodel.FocusMateViewModel

private data class NavTab(val label: String, val icon: ImageVector)

class MainActivity : ComponentActivity() {
    private val viewModel: FocusMateViewModel by viewModels()

    override fun onResume() {
        super.onResume()
        viewModel.refreshPermissions()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val isDark by viewModel.isDarkMode.collectAsState()
            FocusMateTheme(darkTheme = isDark) {
                FocusMateAppScaffold(viewModel = viewModel, isDark = isDark)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FocusMateAppScaffold(viewModel: FocusMateViewModel, isDark: Boolean) {
    val tabs = listOf(
        NavTab("Dashboard", Icons.Outlined.Home),
        NavTab("Tasks", Icons.Outlined.CheckCircle),
        NavTab("Focus", Icons.Outlined.Timer),
        NavTab("Blocker", Icons.Outlined.Shield),
        NavTab("Progress", Icons.Outlined.BarChart)
    )
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("FocusMate") },
                actions = {
                    IconButton(onClick = { showPrivacyDialog = true }) {
                        Icon(Icons.Outlined.PrivacyTip, contentDescription = "Privacy info")
                    }
                    IconButton(onClick = { viewModel.toggleDarkMode() }) {
                        Icon(
                            imageVector = if (isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                            contentDescription = "Toggle theme"
                        )
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                tabs.forEachIndexed { index, tab ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Crossfade(
            targetState = selectedTab,
            modifier = Modifier.padding(innerPadding),
            label = "FocusMateTabCrossfade"
        ) { tabIndex ->
            when (tabIndex) {
                0 -> DashboardScreen(viewModel = viewModel, onQuickFocus = { selectedTab = 2 })
                1 -> TasksScreen(viewModel = viewModel)
                2 -> FocusTimerScreen(viewModel = viewModel)
                3 -> AppBlockerScreen(viewModel = viewModel, onStartSession = { selectedTab = 2 })
                4 -> ProgressScreen(viewModel = viewModel)
            }
        }
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("Student Privacy Guarantee") },
            text = {
                Text(
                    "FocusMate is 100% free with zero ads and zero subscriptions. " +
                        "All tasks, study sessions, and blocked app lists are stored strictly on your device in Room SQLite. " +
                        "No internet permission is requested, and window content reading is disabled so private data from other apps is never collected."
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) {
                    Text("Close")
                }
            }
        )
    }
}
