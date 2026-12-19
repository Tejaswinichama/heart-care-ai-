package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.firebase.HeartAiService
import com.example.data.firebase.HeartCareRepository
import com.example.data.firebase.authStateFlow
import com.example.data.firebase.configureAppCheck
import com.example.data.firebase.signOut
import com.example.ui.components.EmergencyAlertDialog
import com.example.ui.components.LogVitalDialog
import com.example.ui.screens.AssessmentScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.LearnScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ResultScreen
import com.example.ui.theme.HeartCareTheme
import com.example.ui.viewmodel.DataUiState
import com.example.ui.viewmodel.HeartCareViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private data class NavDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val primaryDestinations = listOf(
    NavDestination("dashboard", "Home", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    NavDestination("assess", "Assess", Icons.Filled.Analytics, Icons.Outlined.Analytics),
    NavDestination("history", "History", Icons.Filled.History, Icons.Outlined.History),
    NavDestination("learn", "Guide", Icons.Filled.MenuBook, Icons.Outlined.MenuBook),
    NavDestination("profile", "Profile", Icons.Filled.Person, Icons.Outlined.Person)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Must configure App Check with launch intent before setContent, ViewModels, or Firebase calls
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            HeartCareTheme {
                HeartCareApp()
            }
        }
    }
}

@Composable
fun HeartCareApp(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            AuthenticatedShell(
                userId = user.uid,
                displayName = user.displayName.orEmpty(),
                userEmail = user.email.orEmpty()
            )
        }
    }
}

@Composable
private fun AuthenticatedShell(
    userId: String,
    displayName: String,
    userEmail: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: HeartCareViewModel = viewModel(
        key = userId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                HeartCareViewModel(
                    repository = HeartCareRepository(db),
                    aiService = HeartAiService(),
                    currentUserId = userId,
                    initialDisplayName = displayName,
                    initialEmail = userEmail
                )
            }
        }
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val assessmentsState by viewModel.assessmentsState.collectAsStateWithLifecycle()
    val vitalsState by viewModel.vitalsState.collectAsStateWithLifecycle()
    val selectedAssessment by viewModel.selectedAssessment.collectAsStateWithLifecycle()
    val selectedContributions by viewModel.selectedContributions.collectAsStateWithLifecycle()
    val aiInsightState by viewModel.aiInsightState.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val showEmergency by viewModel.showEmergencyDialog.collectAsStateWithLifecycle()

    var showLogVitalDialog by remember { mutableStateOf(false) }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: "dashboard"

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMessage) {
        toastMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearToast()
        }
    }

    if (showEmergency) {
        EmergencyAlertDialog(onDismiss = { viewModel.triggerEmergencyDialog(false) })
    }

    if (showLogVitalDialog) {
        LogVitalDialog(
            isSaving = isSaving,
            onDismiss = { showLogVitalDialog = false },
            onSave = { sys, dia, hr, note ->
                viewModel.addVital(sys, dia, hr, note) {
                    showLogVitalDialog = false
                }
            }
        )
    }

    val navigateTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo("dashboard") { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail && currentRoute != "result") {
                    androidx.compose.foundation.layout.Column {
                        androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp
                        ) {
                            primaryDestinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTab(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = { Text(dest.label) },
                                    modifier = Modifier.testTag("nav_${dest.route}")
                                )
                            }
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
                if (useRail && currentRoute != "result") {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        primaryDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTab(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) }
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = "dashboard",
                        modifier = Modifier.widthIn(max = 840.dp).fillMaxSize()
                    ) {
                        composable("dashboard") {
                            DashboardScreen(
                                profileState = profileState,
                                assessmentsState = assessmentsState,
                                vitalsState = vitalsState,
                                fallbackName = displayName,
                                isSaving = isSaving,
                                onStartAssessment = { navigateTab("assess") },
                                onOpenAssessment = { report ->
                                    viewModel.openAssessment(report)
                                    navController.navigate("result")
                                },
                                onOpenLogVital = { showLogVitalDialog = true },
                                onOpenHistory = { navigateTab("history") },
                                onOpenProfile = { navigateTab("profile") },
                                onOpenEmergency = { viewModel.triggerEmergencyDialog(true) },
                                onLoadSampleData = { viewModel.loadSampleData() }
                            )
                        }

                        composable("assess") {
                            AssessmentScreen(
                                isSaving = isSaving,
                                onSubmit = { input ->
                                    viewModel.submitAssessment(input) {
                                        navController.navigate("result")
                                    }
                                },
                                onTriggerEmergency = { viewModel.triggerEmergencyDialog(true) }
                            )
                        }

                        composable("result") {
                            ResultScreen(
                                assessment = selectedAssessment,
                                contributions = selectedContributions,
                                profile = (profileState as? DataUiState.Success)?.data,
                                aiInsightState = aiInsightState,
                                onBack = { navController.popBackStack() },
                                onGenerateAiInsight = { viewModel.generateAiInsight(it) },
                                onOpenEmergency = { viewModel.triggerEmergencyDialog(true) },
                                onOpenLearn = { navigateTab("learn") },
                                onToast = { viewModel.postMessage(it) }
                            )
                        }

                        composable("history") {
                            HistoryScreen(
                                assessmentsState = assessmentsState,
                                vitalsState = vitalsState,
                                profile = (profileState as? DataUiState.Success)?.data,
                                onOpenAssessment = { report ->
                                    viewModel.openAssessment(report)
                                    navController.navigate("result")
                                },
                                onDeleteAssessment = { viewModel.deleteAssessment(it) },
                                onOpenLogVital = { showLogVitalDialog = true },
                                onDeleteVital = { viewModel.deleteVital(it) },
                                onStartAssessment = { navigateTab("assess") },
                                onToast = { viewModel.postMessage(it) }
                            )
                        }

                        composable("learn") {
                            LearnScreen()
                        }

                        composable("profile") {
                            ProfileScreen(
                                profileState = profileState,
                                fallbackName = displayName,
                                userEmail = userEmail,
                                isSaving = isSaving,
                                onSaveProfile = { name, dob, gender, blood, emName, emPhone, physician, exists ->
                                    viewModel.saveProfile(name, dob, gender, blood, emName, emPhone, physician, exists)
                                },
                                onLoadSampleData = { viewModel.loadSampleData() },
                                onSignOut = {
                                    signOut(credentialManager, scope)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
