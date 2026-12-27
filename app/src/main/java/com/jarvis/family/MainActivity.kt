package com.jarvis.family

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.jarvis.family.di.AppContainer
import com.jarvis.family.ui.commands.CommandsScreen
import com.jarvis.family.ui.commands.CommandsViewModel
import com.jarvis.family.ui.dashboard.DashboardScreen
import com.jarvis.family.ui.dashboard.DashboardViewModel
import com.jarvis.family.ui.family.FamilyScreen
import com.jarvis.family.ui.family.FamilyViewModel
import com.jarvis.family.ui.music.MusicScreen
import com.jarvis.family.ui.music.MusicViewModel
import com.jarvis.family.ui.reminders.RemindersScreen
import com.jarvis.family.ui.reminders.RemindersViewModel
import com.jarvis.family.ui.security.AdminAuthDialog
import com.jarvis.family.ui.security.FirstRunPinDialog
import com.jarvis.family.ui.settings.AppearanceSettingsScreen
import com.jarvis.family.ui.settings.AssistantSettingsScreen
import com.jarvis.family.ui.settings.AboutSettingsScreen
import com.jarvis.family.ui.settings.SecuritySettingsScreen
import com.jarvis.family.ui.settings.SettingsMenuScreen
import com.jarvis.family.ui.settings.SettingsViewModel
import com.jarvis.family.ui.theme.JarvisTheme
import com.jarvis.family.ui.theme.LocalJarvisPalette
import kotlinx.coroutines.launch

/**
 * Single-activity Compose host. Navigation to administrator-protected screens is gated by
 * [AdminAuthDialog]; calling always opens the dialler via ACTION_DIAL after explicit confirmation.
 */
class MainActivity : FragmentActivity() {
    private val dashboardViewModel: DashboardViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { JarvisApp(dashboardViewModel) }
    }
}

@Composable
private fun JarvisApp(dashboardViewModel: DashboardViewModel) {
    val context = LocalContext.current
    val container = remember { AppContainer.get(context) }
    val themeMode by container.prefs.themeMode.collectAsState(com.jarvis.family.domain.model.ThemeMode.DARK)
    val accentStyle by container.prefs.accentStyle.collectAsState(com.jarvis.family.domain.model.AccentStyle.CYAN)
    val adminPinConfigured by container.prefs.adminPinConfigured.collectAsState(false)
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    JarvisTheme(themeMode = themeMode, accentStyle = accentStyle) {
        val palette = LocalJarvisPalette.current
        val navController = rememberNavController()
        val permissionLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { /* Dashboard and screen status flows re-read live permission state on resume. */ }

        fun requestPermissions(permissions: Array<String>) {
            if (permissions.isNotEmpty()) permissionLauncher.launch(permissions)
        }

        LaunchedEffect(Unit) {
            dashboardViewModel.dialEvent.collect { number ->
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")))
                }
            }
        }

        Box(Modifier.fillMaxSize().background(palette.background)) {
            NavHost(navController = navController, startDestination = "dashboard") {
                composable("dashboard") {
                    DashboardScreen(
                        viewModel = dashboardViewModel,
                        onRequestPermissions = ::requestPermissions,
                        onOpenSettings = { navController.navigate("settings") },
                        onNavigate = { route -> navController.navigate(route) }
                    )
                }
                composable("settings") {
                    val vm: SettingsViewModel = viewModel()
                    SettingsMenuScreen(vm) { category ->
                        navController.navigate("settings/${category.route}")
                    }
                }
                composable("settings/assistant") {
                    val vm: SettingsViewModel = viewModel()
                    AdminGate(container.security, onDismiss = { navController.popBackStack() }) {
                        AssistantSettingsScreen(vm, onBack = { navController.popBackStack() })
                    }
                }
                composable("settings/family") {
                    val vm: FamilyViewModel = viewModel()
                    AdminGate(container.security, onDismiss = { navController.popBackStack() }) {
                        FamilyScreen(vm, onBack = { navController.popBackStack() },
                            onRequestPermissions = ::requestPermissions)
                    }
                }
                composable("settings/commands") {
                    val vm: CommandsViewModel = viewModel()
                    AdminGate(container.security, onDismiss = { navController.popBackStack() }) {
                        CommandsScreen(vm, onBack = { navController.popBackStack() })
                    }
                }
                composable("settings/security") {
                    val vm: SettingsViewModel = viewModel()
                    AdminGate(container.security, onDismiss = { navController.popBackStack() }) {
                        SecuritySettingsScreen(vm, onBack = { navController.popBackStack() })
                    }
                }
                composable("settings/music") {
                    val vm: MusicViewModel = viewModel()
                    MusicScreen(vm, onBack = { navController.popBackStack() },
                        onRequestPermissions = ::requestPermissions)
                }
                composable("settings/reminders") {
                    val vm: RemindersViewModel = viewModel()
                    RemindersScreen(vm, onBack = { navController.popBackStack() },
                        onRequestPermissions = ::requestPermissions)
                }
                composable("settings/appearance") {
                    val vm: SettingsViewModel = viewModel()
                    AppearanceSettingsScreen(vm, onBack = { navController.popBackStack() })
                }
                composable("settings/about") {
                    val vm: SettingsViewModel = viewModel()
                    AboutSettingsScreen(vm, onBack = { navController.popBackStack() })
                }
                // Shortcuts from the dashboard map onto the gated settings screens.
                composable("family") {
                    val vm: FamilyViewModel = viewModel()
                    AdminGate(container.security, onDismiss = { navController.popBackStack() }) {
                        FamilyScreen(vm, onBack = { navController.popBackStack() },
                            onRequestPermissions = ::requestPermissions)
                    }
                }
                composable("commands") {
                    val vm: CommandsViewModel = viewModel()
                    AdminGate(container.security, onDismiss = { navController.popBackStack() }) {
                        CommandsScreen(vm, onBack = { navController.popBackStack() })
                    }
                }
                composable("music") {
                    val vm: MusicViewModel = viewModel()
                    MusicScreen(vm, onBack = { navController.popBackStack() },
                        onRequestPermissions = ::requestPermissions)
                }
                composable("reminders") {
                    val vm: RemindersViewModel = viewModel()
                    RemindersScreen(vm, onBack = { navController.popBackStack() },
                        onRequestPermissions = ::requestPermissions)
                }
            }
        }

        if (!adminPinConfigured) {
            FirstRunPinDialog(container.security) {
                scope.launch { container.prefs.setAdminPinConfigured(true) }
            }
        }
    }
}

@Composable
private fun AdminGate(
    security: com.jarvis.family.security.SecurityManager,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    var unlocked by remember { mutableStateOf(false) }
    // A protected screen is only accessible after verifying the PIN/device unlock in this session.
    if (unlocked) {
        content()
    } else {
        AdminAuthDialog(
            security = security,
            onAuthenticated = { unlocked = true },
            onDismiss = onDismiss
        )
    }
}
