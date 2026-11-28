package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AuthScreen
import com.example.auth.attemptAutoSignIn
import com.example.auth.signOutUser
import com.example.data.BayanihanRepository
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.CommunityMapScreen
import com.example.ui.screens.GovernmentServicesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RequestsHubScreen
import com.example.ui.screens.SecureInboxScreen
import com.example.ui.screens.VolunteerFinderScreen
import com.example.ui.theme.BayanihanTheme
import com.example.viewmodel.BayanihanViewModel
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class MainTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", "Home", Icons.Filled.Home, Icons.Outlined.Home),
    MAP("community_map", "Map", Icons.Filled.Map, Icons.Outlined.Map),
    REQUESTS("requests", "Requests", Icons.Filled.Assignment, Icons.Outlined.Assignment),
    NOTIFICATIONS("notifications", "Alerts", Icons.Filled.Notifications, Icons.Outlined.Notifications),
    PROFILE("profile", "Profile", Icons.Filled.Person, Icons.Outlined.Person)
}

private enum class SecondaryOverlay {
    NONE,
    ADMIN_DASHBOARD,
    VOLUNTEER_FINDER,
    GOV_SERVICES,
    SECURE_INBOX
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BayanihanTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            BayanihanMainShell(
                currentUserId = user.uid,
                initialDisplayName = user.displayName ?: "Community Member",
                initialEmail = user.email ?: "",
                onSignOut = {
                    signOutUser(
                        credentialManager = credentialManager,
                        scope = scope,
                        onSignOutComplete = { currentUser = null }
                    )
                }
            )
        }
    }
}

@Composable
private fun BayanihanMainShell(
    currentUserId: String,
    initialDisplayName: String,
    initialEmail: String,
    onSignOut: () -> Unit
) {
    val viewModel: BayanihanViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                BayanihanViewModel(
                    repository = BayanihanRepository(db),
                    currentUserId = currentUserId,
                    initialDisplayName = initialDisplayName,
                    initialEmail = initialEmail
                )
            }
        }
    )

    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val privateInfo by viewModel.privateInfo.collectAsStateWithLifecycle()
    val isOfficial by viewModel.isOfficial.collectAsStateWithLifecycle()
    val currentLocation by viewModel.currentLocation.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()

    val helpRequestsState by viewModel.helpRequestsState.collectAsStateWithLifecycle()
    val communityReportsState by viewModel.communityReportsState.collectAsStateWithLifecycle()
    val emergencyAlertsState by viewModel.emergencyAlertsState.collectAsStateWithLifecycle()
    val lostFoundState by viewModel.lostFoundState.collectAsStateWithLifecycle()
    val secureMessagesState by viewModel.secureMessagesState.collectAsStateWithLifecycle()
    val donationsState by viewModel.donationsState.collectAsStateWithLifecycle()
    val volunteersState by viewModel.volunteersState.collectAsStateWithLifecycle()
    val volunteerOpportunitiesState by viewModel.volunteerOpportunitiesState.collectAsStateWithLifecycle()
    val serviceCentersState by viewModel.serviceCentersState.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable { mutableStateOf(MainTab.HOME) }
    var requestsSubTab by rememberSaveable { mutableIntStateOf(0) }
    var overlay by rememberSaveable { mutableStateOf(SecondaryOverlay.NONE) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(actionMessage) {
        val msg = actionMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearActionMessage()
    }

    val unreadNotifs = (notificationsState as? UiState.Success)?.data?.count { !it.read } ?: 0
    val unreadMessages = (secureMessagesState as? UiState.Success)?.data
        ?.count { it.recipientId == currentUserId && !it.read } ?: 0
    val totalAlertBadge = unreadNotifs + unreadMessages

    // Responsive NavigationBar vs NavigationRail
    val isWideScreen = LocalConfiguration.current.screenWidthDp >= 700

    when (overlay) {
        SecondaryOverlay.ADMIN_DASHBOARD -> {
            AdminDashboardScreen(
                reportsState = communityReportsState,
                requestsState = helpRequestsState,
                donationsState = donationsState,
                onModerateReport = viewModel::moderateReport,
                onPublishAlert = viewModel::publishEmergencyAlert,
                onUpdateHelpStatus = viewModel::updateHelpRequestStatus,
                onUpdateDonationStatus = viewModel::updateDonationStatus,
                onAppointOfficial = viewModel::appointOfficial,
                onSeedDemoData = viewModel::seedDemoData,
                onBack = { overlay = SecondaryOverlay.NONE }
            )
            return
        }
        SecondaryOverlay.VOLUNTEER_FINDER -> {
            VolunteerFinderScreen(
                currentUserId = currentUserId,
                volunteersState = volunteersState,
                opportunitiesState = volunteerOpportunitiesState,
                onToggleJoinOpportunity = viewModel::toggleJoinOpportunity,
                onOpenVolunteerRegistration = {
                    overlay = SecondaryOverlay.NONE
                    selectedTab = MainTab.PROFILE
                },
                onBack = { overlay = SecondaryOverlay.NONE }
            )
            return
        }
        SecondaryOverlay.GOV_SERVICES -> {
            GovernmentServicesScreen(
                centersState = serviceCentersState,
                alertsState = emergencyAlertsState,
                onBack = { overlay = SecondaryOverlay.NONE }
            )
            return
        }
        SecondaryOverlay.SECURE_INBOX -> {
            SecureInboxScreen(
                currentUserId = currentUserId,
                messagesState = secureMessagesState,
                onMarkRead = viewModel::markSecureMessageRead,
                onBack = { overlay = SecondaryOverlay.NONE }
            )
            return
        }
        SecondaryOverlay.NONE -> Unit
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        contentWindowInsets = WindowInsets.statusBars,
        bottomBar = {
            if (!isWideScreen) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    MainTab.entries.forEach { tab ->
                        val selected = selectedTab == tab
                        NavigationBarItem(
                            selected = selected,
                            onClick = { selectedTab = tab },
                            icon = {
                                val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
                                if (tab == MainTab.NOTIFICATIONS && totalAlertBadge > 0) {
                                    BadgedBox(badge = { Badge { Text(totalAlertBadge.toString()) } }) {
                                        Icon(icon, contentDescription = tab.label)
                                    }
                                } else {
                                    Icon(icon, contentDescription = tab.label)
                                }
                            },
                            label = { Text(tab.label, maxLines = 1) },
                            modifier = Modifier.testTag("nav_${tab.route}")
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
            if (isWideScreen) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    MainTab.entries.forEach { tab ->
                        val selected = selectedTab == tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { selectedTab = tab },
                            icon = {
                                val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
                                if (tab == MainTab.NOTIFICATIONS && totalAlertBadge > 0) {
                                    BadgedBox(badge = { Badge { Text(totalAlertBadge.toString()) } }) {
                                        Icon(icon, contentDescription = tab.label)
                                    }
                                } else {
                                    Icon(icon, contentDescription = tab.label)
                                }
                            },
                            label = { Text(tab.label) },
                            modifier = Modifier.testTag("rail_${tab.route}")
                        )
                    }
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                when (selectedTab) {
                    MainTab.HOME -> HomeScreen(
                        userProfile = userProfile,
                        displayName = userProfile?.displayName ?: initialDisplayName,
                        isOfficial = isOfficial,
                        alertsState = emergencyAlertsState,
                        reportsState = communityReportsState,
                        requestsState = helpRequestsState,
                        onNavigateRequestsTab = { subTab ->
                            requestsSubTab = subTab
                            selectedTab = MainTab.REQUESTS
                        },
                        onOpenMap = { selectedTab = MainTab.MAP },
                        onOpenVolunteerFinder = { overlay = SecondaryOverlay.VOLUNTEER_FINDER },
                        onOpenGovServices = { overlay = SecondaryOverlay.GOV_SERVICES },
                        onOpenAdminDashboard = { overlay = SecondaryOverlay.ADMIN_DASHBOARD },
                        onSeedDemoData = viewModel::seedDemoData
                    )
                    MainTab.MAP -> CommunityMapScreen(
                        currentLocation = currentLocation,
                        reportsState = communityReportsState,
                        requestsState = helpRequestsState,
                        centersState = serviceCentersState,
                        onLocationUpdated = viewModel::updateLiveLocation
                    )
                    MainTab.REQUESTS -> RequestsHubScreen(
                        selectedTab = requestsSubTab,
                        onSelectTab = { requestsSubTab = it },
                        currentUserId = currentUserId,
                        isOfficial = isOfficial,
                        defaultBarangay = userProfile?.barangay ?: "Barangay San Isidro",
                        currentLocation = currentLocation,
                        onLocationUpdated = viewModel::updateLiveLocation,
                        requestsState = helpRequestsState,
                        reportsState = communityReportsState,
                        donationsState = donationsState,
                        lostFoundState = lostFoundState,
                        unreadMessageCount = unreadMessages,
                        onSubmitHelpRequest = viewModel::submitHelpRequest,
                        onUpdateHelpStatus = viewModel::updateHelpRequestStatus,
                        onSubmitReport = viewModel::submitCommunityReport,
                        onModerateReport = viewModel::moderateReport,
                        onPledgeDonation = viewModel::pledgeDonation,
                        onUpdateDonationStatus = viewModel::updateDonationStatus,
                        onSubmitLostFound = viewModel::submitLostFoundItem,
                        onResolveLostFound = viewModel::markLostFoundResolved,
                        onSendSecureInquiry = viewModel::sendSecureInquiry,
                        onOpenSecureInbox = { overlay = SecondaryOverlay.SECURE_INBOX }
                    )
                    MainTab.NOTIFICATIONS -> NotificationsScreen(
                        currentUserId = currentUserId,
                        alertsState = emergencyAlertsState,
                        notificationsState = notificationsState,
                        secureMessagesState = secureMessagesState,
                        onMarkNotificationRead = viewModel::markNotificationRead,
                        onMarkMessageRead = viewModel::markSecureMessageRead
                    )
                    MainTab.PROFILE -> ProfileScreen(
                        currentUserId = currentUserId,
                        initialName = initialDisplayName,
                        initialEmail = initialEmail,
                        userProfile = userProfile,
                        privateInfo = privateInfo,
                        isOfficial = isOfficial,
                        requestsState = helpRequestsState,
                        reportsState = communityReportsState,
                        donationsState = donationsState,
                        onSaveVolunteerProfile = viewModel::toggleVolunteerRegistration,
                        onSavePrivateInfo = viewModel::savePrivateContactSettings,
                        onOpenVolunteerFinder = { overlay = SecondaryOverlay.VOLUNTEER_FINDER },
                        onOpenAdminDashboard = { overlay = SecondaryOverlay.ADMIN_DASHBOARD },
                        onSignOut = onSignOut
                    )
                }
            }
        }
    }
}
