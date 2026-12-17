package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.auth.authStateFlow
import com.example.data.remote.FirebaseMiddleware
import com.example.data.repository.CampusRepository
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.ErrorBannerCard
import com.example.ui.screens.EventsScreen
import com.example.ui.screens.MyClubsAndTasksScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SignUpOnboardingScreen
import com.example.ui.theme.CampusConnectTheme
import com.example.ui.theme.WhitePinkBackgroundBrush
import com.example.ui.viewmodel.CampusViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CampusConnectTheme {
                AppNavigation()
            }
        }
    }
}

@Composable
fun AppNavigation() {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            CampusConnectRoot(
                currentUserId = user.uid,
                userEmail = user.email ?: "${user.uid}@campusconnect.app",
                userDisplayName = user.displayName ?: ""
            )
        }
    }
}

private enum class CampusTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    Discover("Discover", Icons.Filled.Explore, Icons.Outlined.Explore, "nav_discover"),
    Events("Events", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_events"),
    MyClubs("My Clubs", Icons.Filled.Groups, Icons.Outlined.Groups, "nav_my_clubs"),
    Profile("Profile", Icons.Filled.Person, Icons.Outlined.Person, "nav_profile"),
    Admin("Admin", Icons.Filled.AdminPanelSettings, Icons.Outlined.AdminPanelSettings, "nav_admin")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CampusConnectRoot(
    currentUserId: String,
    userEmail: String,
    userDisplayName: String
) {
    val viewModel: CampusViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val db = FirebaseMiddleware.getFirestore(app)
                CampusViewModel(
                    repository = CampusRepository(db),
                    currentUserId = currentUserId,
                    userEmail = userEmail,
                    userDisplayName = userDisplayName
                )
            }
        }
    )

    val isAdmin by viewModel.isAdminState.collectAsStateWithLifecycle()
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val clubsState by viewModel.clubsState.collectAsStateWithLifecycle()
    val eventsState by viewModel.eventsState.collectAsStateWithLifecycle()
    val campusTasksState by viewModel.campusTasksState.collectAsStateWithLifecycle()
    val campusMembersState by viewModel.campusMembersState.collectAsStateWithLifecycle()
    val noticesState by viewModel.noticesState.collectAsStateWithLifecycle()
    val tasksState by viewModel.tasksState.collectAsStateWithLifecycle()
    val adminsRosterState by viewModel.adminsRosterState.collectAsStateWithLifecycle()
    val selectedClubId by viewModel.selectedClubId.collectAsStateWithLifecycle()
    val announcementsState by viewModel.selectedClubAnnouncements.collectAsStateWithLifecycle()
    val isMutating by viewModel.isMutating.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(WhitePinkBackgroundBrush)
    ) {
        when (val pState = profileState) {
            is UiState.Loading -> {
                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets.safeDrawing
                ) { padding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }

            is UiState.Error -> {
                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets.safeDrawing
                ) { padding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        ErrorBannerCard(message = pState.message)
                    }
                }
            }

            is UiState.Success -> {
                val profile = pState.data
                if (profile == null) {
                    SignUpOnboardingScreen(
                        defaultName = userDisplayName,
                        verifiedEmail = userEmail,
                        isSubmitting = isMutating,
                        onSubmitSignUp = { name, roll, dept, year, role, bio, interests ->
                            viewModel.registerProfile(name, roll, dept, year, role, bio, interests)
                        }
                    )
                } else {
                    LaunchedEffect(currentUserId, profile.fullName) {
                        viewModel.ensureCampusStarterData(profile.fullName)
                    }

                    val tabs = remember(isAdmin) {
                        if (isAdmin) CampusTab.entries
                        else listOf(CampusTab.Discover, CampusTab.Events, CampusTab.MyClubs, CampusTab.Profile)
                    }
                    var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) }
                    if (selectedTabIndex >= tabs.size) selectedTabIndex = 0
                    val currentTab = tabs[selectedTabIndex]

                    BackHandler(enabled = selectedClubId != null || selectedTabIndex != 0) {
                        if (selectedClubId != null) {
                            viewModel.selectClub(null)
                        } else {
                            selectedTabIndex = 0
                        }
                    }

                    val joinedClubCount = remember(clubsState, currentUserId) {
                        (clubsState as? UiState.Success)?.data?.count { currentUserId in it.memberUids } ?: 0
                    }
                    val rsvpCount = remember(eventsState, currentUserId) {
                        (eventsState as? UiState.Success)?.data?.count { currentUserId in it.rsvpUids } ?: 0
                    }
                    val pendingTaskCount = remember(tasksState) {
                        (tasksState as? UiState.Success)?.data?.count { !it.completed } ?: 0
                    }

                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val useNavRail = maxWidth >= 840.dp

                        Scaffold(
                            containerColor = Color.Transparent,
                            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                            topBar = {
                                CenterAlignedTopAppBar(
                                    title = {
                                        Text(
                                            text = when (currentTab) {
                                                CampusTab.Discover -> "CampusConnect"
                                                CampusTab.Events -> "Campus Events"
                                                CampusTab.MyClubs -> "My Clubs & Tasks"
                                                CampusTab.Profile -> "Student Pass"
                                                CampusTab.Admin -> "Admin Console"
                                            },
                                            style = MaterialTheme.typography.titleLarge
                                        )
                                    },
                                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                                        containerColor = Color.Transparent
                                    )
                                )
                            },
                            bottomBar = {
                                if (!useNavRail) {
                                    NavigationBar(
                                        windowInsets = WindowInsets.navigationBars,
                                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
                                    ) {
                                        tabs.forEachIndexed { index, tab ->
                                            val selected = selectedTabIndex == index
                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = { selectedTabIndex = index },
                                                icon = {
                                                    Icon(
                                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                        contentDescription = tab.label
                                                    )
                                                },
                                                label = { Text(tab.label, maxLines = 1) },
                                                modifier = Modifier.testTag(tab.tag)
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
                                if (useNavRail) {
                                    NavigationRail(
                                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
                                    ) {
                                        tabs.forEachIndexed { index, tab ->
                                            val selected = selectedTabIndex == index
                                            NavigationRailItem(
                                                selected = selected,
                                                onClick = { selectedTabIndex = index },
                                                icon = {
                                                    Icon(
                                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                        contentDescription = tab.label
                                                    )
                                                },
                                                label = { Text(tab.label, maxLines = 1) },
                                                modifier = Modifier.testTag(tab.tag)
                                            )
                                        }
                                    }
                                }

                                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                                    when (currentTab) {
                                        CampusTab.Discover -> DiscoverScreen(
                                            currentUserId = currentUserId,
                                            profile = profile,
                                            clubsState = clubsState,
                                            noticesState = noticesState,
                                            announcementsState = announcementsState,
                                            selectedClubId = selectedClubId,
                                            isMutating = isMutating,
                                            onSelectClub = viewModel::selectClub,
                                            onToggleJoin = viewModel::toggleJoinClub,
                                            onCreateClub = { name, cat, tagline, desc, sched, venue, onSuccess ->
                                                viewModel.createClub(
                                                    name, cat, tagline, desc, sched, venue,
                                                    ownerName = profile.fullName,
                                                    onSuccess = onSuccess
                                                )
                                            },
                                            onPostAnnouncement = { clubId, title, body, onSuccess ->
                                                viewModel.postAnnouncement(
                                                    clubId = clubId,
                                                    authorName = profile.fullName,
                                                    title = title,
                                                    body = body,
                                                    onSuccess = onSuccess
                                                )
                                            },
                                            onSeedStarterClubs = {
                                                viewModel.seedStarterDirectory(profile.fullName)
                                            }
                                        )

                                        CampusTab.Events -> EventsScreen(
                                            currentUserId = currentUserId,
                                            eventsState = eventsState,
                                            clubsState = clubsState,
                                            isMutating = isMutating,
                                            onToggleRsvp = viewModel::toggleRsvp,
                                            onCreateEvent = viewModel::createEvent,
                                            onUpdateStatus = viewModel::updateEventStatus
                                        )

                                        CampusTab.MyClubs -> MyClubsAndTasksScreen(
                                            currentUserId = currentUserId,
                                            profileName = profile.fullName,
                                            clubsState = clubsState,
                                            campusTasksState = campusTasksState,
                                            tasksState = tasksState,
                                            isMutating = isMutating,
                                            onOpenClub = { clubId ->
                                                viewModel.selectClub(clubId)
                                                selectedTabIndex = 0
                                            },
                                            onToggleJoin = viewModel::toggleJoinClub,
                                            onCreateCampusTask = viewModel::createCampusTask,
                                            onAddPersonalTask = viewModel::addTask,
                                            onTogglePersonalTask = viewModel::toggleTask,
                                            onDeletePersonalTask = viewModel::deleteTask
                                        )

                                        CampusTab.Profile -> ProfileScreen(
                                            profile = profile,
                                            isAdmin = isAdmin,
                                            joinedClubCount = joinedClubCount,
                                            rsvpCount = rsvpCount,
                                            pendingTaskCount = pendingTaskCount,
                                            isMutating = isMutating,
                                            onUpdateProfile = viewModel::updateProfile
                                        )

                                        CampusTab.Admin -> AdminPanelScreen(
                                            profile = profile,
                                            userEmail = userEmail,
                                            clubsState = clubsState,
                                            eventsState = eventsState,
                                            campusTasksState = campusTasksState,
                                            campusMembersState = campusMembersState,
                                            noticesState = noticesState,
                                            adminsRosterState = adminsRosterState,
                                            isMutating = isMutating,
                                            onToggleClubVerified = viewModel::toggleClubVerified,
                                            onSetClubStatus = viewModel::setClubStatus,
                                            onDeleteClub = viewModel::adminDeleteClub,
                                            onSeedCatalog = { viewModel.seedStarterDirectory(profile.fullName) },
                                            onSetEventStatus = viewModel::updateEventStatus,
                                            onDeleteEvent = viewModel::adminDeleteEvent,
                                            onCreateCampusTask = viewModel::createCampusTask,
                                            onSetTaskStatus = viewModel::updateCampusTaskStatus,
                                            onDeleteCampusTask = viewModel::adminDeleteCampusTask,
                                            onSetMemberStatus = viewModel::updateMemberStatus,
                                            onDeleteMember = viewModel::adminDeleteMember,
                                            onPublishNotice = { title, body, category, onSuccess ->
                                                viewModel.publishNotice(title, body, category, profile.fullName, onSuccess)
                                            },
                                            onDeleteNotice = viewModel::deleteNotice,
                                            onAddDelegatedAdmin = viewModel::addDelegatedAdmin,
                                            onRemoveDelegatedAdmin = viewModel::removeDelegatedAdmin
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
}
