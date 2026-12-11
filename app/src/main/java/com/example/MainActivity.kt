package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalFlorist
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.auth.GoogleAuthManager
import com.example.data.auth.authStateFlow
import com.example.data.firebase.configureAppCheck
import com.example.data.local.PreferencesDataStore
import com.example.data.repository.HydrationRepository
import com.example.domain.HydrationCalculator
import com.example.ui.AquaTrackViewModel
import com.example.ui.DataLoadState
import com.example.ui.screens.AquaAiScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FocusModeScreen
import com.example.ui.screens.GardenScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.InsightsScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProfileAndSettingsScreen
import com.example.ui.screens.RemindersScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.AquaTrackTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private const val ROUTE_HOME = "home"
private const val ROUTE_HISTORY = "history"
private const val ROUTE_GARDEN = "garden"
private const val ROUTE_INSIGHTS = "insights"
private const val ROUTE_PROFILE = "profile"
private const val ROUTE_AQUA_AI = "aqua_ai"
private const val ROUTE_REMINDERS = "reminders"
private const val ROUTE_FOCUS = "focus_mode"

private data class NavTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val PRIMARY_TABS = listOf(
    NavTab(ROUTE_HOME, R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    NavTab(ROUTE_HISTORY, R.string.nav_history, Icons.Filled.History, Icons.Outlined.History, "nav_history"),
    NavTab(ROUTE_GARDEN, R.string.nav_garden, Icons.Filled.LocalFlorist, Icons.Outlined.LocalFlorist, "nav_garden"),
    NavTab(ROUTE_INSIGHTS, R.string.nav_insights, Icons.Filled.Analytics, Icons.Outlined.Analytics, "nav_insights"),
    NavTab(ROUTE_PROFILE, R.string.nav_profile, Icons.Filled.Person, Icons.Outlined.Person, "nav_profile")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            AquaTrackRoot()
        }
    }
}

@Composable
fun AquaTrackRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember(context) { PreferencesDataStore(context.applicationContext) }
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val onboardingDone by prefs.onboardingCompletedFlow.collectAsStateWithLifecycle(initialValue = true)
    val guestModeActive by prefs.guestModeActiveFlow.collectAsStateWithLifecycle(initialValue = false)
    val baseSettings by prefs.userSettingsFlow.collectAsStateWithLifecycle(
        initialValue = com.example.domain.model.UserSettings()
    )

    var showSplash by rememberSaveable { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        if (!guestModeActive && auth.currentUser == null) {
            GoogleAuthManager.attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {},
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    AquaTrackTheme(themeMode = baseSettings.themeMode) {
        when {
            showSplash -> {
                SplashScreen(onFinished = { showSplash = false })
            }

            !onboardingDone && currentUser == null && !guestModeActive -> {
                OnboardingScreen(
                    initialGoalMl = baseSettings.dailyGoalMl,
                    onContinueAsGuest = { chosenGoalMl ->
                        scope.launch {
                            val current = prefs.userSettingsFlow.first()
                            prefs.saveUserSettings(current.copy(dailyGoalMl = chosenGoalMl))
                            prefs.setGuestModeActive(true)
                            prefs.setOnboardingCompleted(true)
                        }
                    },
                    onGoogleSignInSuccess = { chosenGoalMl ->
                        scope.launch {
                            val current = prefs.userSettingsFlow.first()
                            prefs.saveUserSettings(current.copy(dailyGoalMl = chosenGoalMl))
                            prefs.setGuestModeActive(false)
                            prefs.setOnboardingCompleted(true)
                        }
                    }
                )
            }

            else -> {
                val uid = currentUser?.uid
                val sessionKey = uid ?: "guest"
                key(sessionKey) {
                    AuthenticatedOrGuestShell(
                        sessionKey = sessionKey,
                        currentUser = currentUser
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedOrGuestShell(
    sessionKey: String,
    currentUser: FirebaseUser?
) {
    val uid = currentUser?.uid
    val viewModel: AquaTrackViewModel = viewModel(
        key = sessionKey,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                AquaTrackViewModel(
                    appContext = app,
                    repository = HydrationRepository(app, uid)
                )
            }
        }
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_HOME

    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            try {
                val csv = viewModel.buildCsvContent()
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(csv.toByteArray(Charsets.UTF_8))
                }
            } catch (_: Exception) {
            }
        }
    }

    LaunchedEffect(uiState.bannerMessage, uiState.lastAddedEntry) {
        val msg = uiState.bannerMessage ?: return@LaunchedEffect
        val actionLabel = if (msg.startsWith("Added") && uiState.lastAddedEntry != null) "Undo" else null
        val res = snackbarHostState.showSnackbar(
            message = msg,
            actionLabel = actionLabel,
            duration = SnackbarDuration.Short
        )
        if (res == SnackbarResult.ActionPerformed) {
            viewModel.undoLastAdd()
        }
        viewModel.clearBanner()
    }

    LaunchedEffect(uiState.errorMessage) {
        val err = uiState.errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(
            message = err,
            duration = SnackbarDuration.Long
        )
        viewModel.clearError()
    }

    val isTopLevelRoute = PRIMARY_TABS.any { it.route == currentRoute }

    AquaTrackTheme(themeMode = uiState.settings.themeMode) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useRail && isTopLevelRoute) {
                        NavigationBar {
                            PRIMARY_TABS.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        navController.navigate(tab.route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(tab.labelRes), maxLines = 1) },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail && isTopLevelRoute) {
                        NavigationRail(modifier = Modifier.fillMaxHeight()) {
                            PRIMARY_TABS.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        navController.navigate(tab.route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(tab.labelRes)) },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        if (uiState.loadState is DataLoadState.Loading) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        } else {
                            NavHost(
                                navController = navController,
                                startDestination = ROUTE_HOME,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .widthIn(max = 1040.dp)
                            ) {
                                composable(ROUTE_HOME) {
                                    DashboardScreen(
                                        uiState = uiState,
                                        onAddWater = { ml, note -> viewModel.addWater(ml, note = note) },
                                        onEditEntry = { viewModel.updateWater(it) },
                                        onDeleteEntry = { viewModel.deleteWater(it) },
                                        onUndoLast = { viewModel.undoLastAdd() },
                                        onOpenAquaAi = { navController.navigate(ROUTE_AQUA_AI) },
                                        onOpenReminders = { navController.navigate(ROUTE_REMINDERS) },
                                        onOpenFocusMode = { navController.navigate(ROUTE_FOCUS) },
                                        onRefreshWeather = { viewModel.refreshWeather() }
                                    )
                                }
                                composable(ROUTE_HISTORY) {
                                    HistoryScreen(
                                        uiState = uiState,
                                        selectedDate = selectedDate,
                                        onSelectDate = { viewModel.selectDate(it) },
                                        onAddForDate = { ml, date, note ->
                                            viewModel.addWater(ml, date = date, note = note)
                                        },
                                        onEditEntry = { viewModel.updateWater(it) },
                                        onDeleteEntry = { viewModel.deleteWater(it) }
                                    )
                                }
                                composable(ROUTE_GARDEN) {
                                    GardenScreen(uiState = uiState)
                                }
                                composable(ROUTE_INSIGHTS) {
                                    InsightsScreen(uiState = uiState)
                                }
                                composable(ROUTE_PROFILE) {
                                    ProfileAndSettingsScreen(
                                        uiState = uiState,
                                        currentUser = currentUser,
                                        onSaveSettings = { viewModel.saveSettings(it) },
                                        onOpenReminders = { navController.navigate(ROUTE_REMINDERS) },
                                        onOpenFocusMode = { navController.navigate(ROUTE_FOCUS) },
                                        onOpenAquaAi = { navController.navigate(ROUTE_AQUA_AI) },
                                        onExportCsvFile = {
                                            val fileName = "aquatrack_hydration_${HydrationCalculator.todayDateString()}.csv"
                                            exportCsvLauncher.launch(fileName)
                                        },
                                        onShareCsvText = {
                                            val csv = viewModel.buildCsvContent()
                                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/csv"
                                                putExtra(Intent.EXTRA_SUBJECT, "AquaTrack Hydration Export")
                                                putExtra(Intent.EXTRA_TEXT, csv)
                                            }
                                            context.startActivity(
                                                Intent.createChooser(shareIntent, "Share Hydration CSV")
                                            )
                                        },
                                        onResetAllData = { viewModel.resetAllData() }
                                    )
                                }
                                composable(ROUTE_AQUA_AI) {
                                    AquaAiScreen(
                                        uiState = uiState,
                                        onSendMessage = { viewModel.sendAiMessage(it) },
                                        onDismissError = { viewModel.dismissAiError() },
                                        onBack = { navController.popBackStack() }
                                    )
                                }
                                composable(ROUTE_REMINDERS) {
                                    RemindersScreen(
                                        settings = uiState.settings,
                                        onSaveSettings = { viewModel.saveSettings(it) },
                                        onBack = { navController.popBackStack() }
                                    )
                                }
                                composable(ROUTE_FOCUS) {
                                    FocusModeScreen(
                                        uiState = uiState,
                                        onStartSession = { mode, mins -> viewModel.startFocusSession(mode, mins) },
                                        onTogglePause = { viewModel.toggleFocusPause() },
                                        onStopSession = { completed -> viewModel.stopFocusSession(completed) },
                                        onBack = { navController.popBackStack() }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
