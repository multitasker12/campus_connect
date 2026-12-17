package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddTask
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.MarkEmailUnread
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminRecord
import com.example.data.model.CampusConstants
import com.example.data.model.CampusEvent
import com.example.data.model.CampusMember
import com.example.data.model.CampusNotice
import com.example.data.model.CampusTask
import com.example.data.model.Club
import com.example.data.model.StudentProfile
import com.example.data.remote.FirebaseMiddleware
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@Composable
fun AdminPanelScreen(
    profile: StudentProfile,
    userEmail: String,
    clubsState: UiState<List<Club>>,
    eventsState: UiState<List<CampusEvent>>,
    campusTasksState: UiState<List<CampusTask>>,
    campusMembersState: UiState<List<CampusMember>>,
    noticesState: UiState<List<CampusNotice>>,
    adminsRosterState: UiState<List<AdminRecord>>,
    isMutating: Boolean,
    onToggleClubVerified: (Club) -> Unit,
    onSetClubStatus: (clubId: String, status: String) -> Unit,
    onDeleteClub: (Club) -> Unit,
    onSeedCatalog: () -> Unit,
    onSetEventStatus: (eventId: String, status: String) -> Unit,
    onDeleteEvent: (CampusEvent) -> Unit,
    onCreateCampusTask: (
        clubId: String,
        clubName: String,
        category: String,
        title: String,
        description: String,
        assigneeName: String,
        dueLabel: String,
        priority: String,
        onSuccess: () -> Unit
    ) -> Unit,
    onSetTaskStatus: (taskId: String, status: String) -> Unit,
    onDeleteCampusTask: (String) -> Unit,
    onSetMemberStatus: (memberId: String, status: String) -> Unit,
    onDeleteMember: (String) -> Unit,
    onPublishNotice: (title: String, body: String, category: String, onSuccess: () -> Unit) -> Unit,
    onDeleteNotice: (String) -> Unit,
    onAddDelegatedAdmin: (uid: String, email: String, label: String, onSuccess: () -> Unit) -> Unit,
    onRemoveDelegatedAdmin: (uid: String) -> Unit
) {
    var selectedSection by remember { mutableIntStateOf(0) } // 0=Clubs, 1=Events, 2=Tasks, 3=Users, 4=Notices
    var showPublishNoticeDialog by remember { mutableStateOf(false) }
    var showAddAdminDialog by remember { mutableStateOf(false) }
    var showCreateTaskDialog by remember { mutableStateOf(false) }
    var pendingDeleteClub by remember { mutableStateOf<Club?>(null) }
    var pendingDeleteEvent by remember { mutableStateOf<CampusEvent?>(null) }

    val authUser = Firebase.auth.currentUser
    var isEmailVerified by remember(authUser) { mutableStateOf(authUser?.isEmailVerified ?: true) }
    var verifyBannerStatus by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    val clubs = (clubsState as? UiState.Success)?.data ?: emptyList()
    val events = (eventsState as? UiState.Success)?.data ?: emptyList()
    val campusTasks = (campusTasksState as? UiState.Success)?.data ?: emptyList()
    val members = (campusMembersState as? UiState.Success)?.data ?: emptyList()
    val notices = (noticesState as? UiState.Success)?.data ?: emptyList()
    val admins = (adminsRosterState as? UiState.Success)?.data ?: emptyList()

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 900.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Admin Authority Header
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Filled.AdminPanelSettings,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                            Text(
                                text = "CAMPUS ADMIN CONSOLE",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                            )
                        }
                        Text(
                            text = "Real-Time Governance & Control",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Text(
                            text = "Signed in as ${profile.fullName} ($userEmail)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.84f)
                        )
                    }
                }
            }

            if (!isEmailVerified) {
                item {
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Filled.MarkEmailUnread,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Text(
                                    text = "Verify Admin Email to Unlock Cloud Writes",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                            Text(
                                text = "Email/Password sign-in requires clicking the Firebase verification link sent to $userEmail (or use Sync with Google) so Firestore Admin rules authorize writes.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            if (verifyBannerStatus != null) {
                                Text(
                                    text = verifyBannerStatus!!,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            try {
                                                Firebase.auth.currentUser?.sendEmailVerification()?.await()
                                                verifyBannerStatus = "Verification link sent to $userEmail."
                                            } catch (e: Exception) {
                                                verifyBannerStatus = e.localizedMessage ?: "Failed to send verification link."
                                            }
                                        }
                                    }
                                ) {
                                    Text("Resend Link")
                                }
                                Button(
                                    onClick = {
                                        scope.launch {
                                            try {
                                                Firebase.auth.currentUser?.reload()?.await()
                                                val verifiedNow = Firebase.auth.currentUser?.isEmailVerified ?: false
                                                isEmailVerified = verifiedNow
                                                verifyBannerStatus = if (verifiedNow) "Verified!" else "Not verified yet — check inbox."
                                            } catch (e: Exception) {
                                                verifyBannerStatus = e.localizedMessage ?: "Unable to refresh."
                                            }
                                        }
                                    }
                                ) {
                                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Refresh")
                                }
                            }
                        }
                    }
                }
            }

            // Live Campus Metrics Grid
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AdminStatCard("Clubs", clubs.size.toString(), Modifier.weight(1f))
                    AdminStatCard("Events", events.size.toString(), Modifier.weight(1f))
                    AdminStatCard("Tasks", campusTasks.size.toString(), Modifier.weight(1f))
                    AdminStatCard("Members", members.size.toString(), Modifier.weight(1f))
                }
            }

            // Horizontal Section Switcher
            item {
                val sections = listOf(
                    "Clubs (${clubs.size})",
                    "Events (${events.size})",
                    "Tasks (${campusTasks.size})",
                    "Users (${members.size})",
                    "Notices (${notices.size})"
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(sections.size) { idx ->
                        FilterChip(
                            selected = selectedSection == idx,
                            onClick = { selectedSection = idx },
                            label = { Text(sections[idx]) },
                            modifier = Modifier.testTag("admin_tab_$idx")
                        )
                    }
                }
            }

            when (selectedSection) {
                0 -> {
                    item {
                        OutlinedButton(
                            onClick = onSeedCatalog,
                            enabled = !isMutating,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_sync_directory_button")
                        ) {
                            Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Sync Starter Clubs, 21 Events, 14 Tasks & 6 Members")
                        }
                    }
                    when (clubsState) {
                        is UiState.Loading -> item { LoadingCentered() }
                        is UiState.Error -> item { ErrorBannerCard(clubsState.message) }
                        is UiState.Success -> {
                            if (clubs.isEmpty()) {
                                item { EmptyAdminSection("No clubs registered yet.") }
                            } else {
                                items(clubs, key = { "adm_club_${it.id}" }) { club ->
                                    AdminClubModerationCard(
                                        club = club,
                                        isMutating = isMutating,
                                        onToggleVerify = { onToggleClubVerified(club) },
                                        onSetStatus = { status -> onSetClubStatus(club.id, status) },
                                        onDeleteRequest = { pendingDeleteClub = club }
                                    )
                                }
                            }
                        }
                    }
                }

                1 -> {
                    when (eventsState) {
                        is UiState.Loading -> item { LoadingCentered() }
                        is UiState.Error -> item { ErrorBannerCard(eventsState.message) }
                        is UiState.Success -> {
                            if (events.isEmpty()) {
                                item { EmptyAdminSection("No events scheduled yet.") }
                            } else {
                                items(events, key = { "adm_evt_${it.id}" }) { evt ->
                                    AdminEventGovernanceCard(
                                        event = evt,
                                        isMutating = isMutating,
                                        onSetStatus = { status -> onSetEventStatus(evt.id, status) },
                                        onDeleteRequest = { pendingDeleteEvent = evt }
                                    )
                                }
                            }
                        }
                    }
                }

                2 -> {
                    item {
                        Button(
                            onClick = { showCreateTaskDialog = true },
                            enabled = !isMutating && clubs.isNotEmpty(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_new_task_button")
                        ) {
                            Icon(Icons.Filled.AddTask, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Create Category Club Task")
                        }
                    }
                    when (campusTasksState) {
                        is UiState.Loading -> item { LoadingCentered() }
                        is UiState.Error -> item { ErrorBannerCard(campusTasksState.message) }
                        is UiState.Success -> {
                            if (campusTasks.isEmpty()) {
                                item { EmptyAdminSection("No campus tasks found.") }
                            } else {
                                items(campusTasks, key = { "adm_task_${it.id}" }) { task ->
                                    AdminTaskGovernanceCard(
                                        task = task,
                                        isMutating = isMutating,
                                        onSetStatus = { status -> onSetTaskStatus(task.id, status) },
                                        onDelete = { onDeleteCampusTask(task.id) }
                                    )
                                }
                            }
                        }
                    }
                }

                3 -> {
                    when (campusMembersState) {
                        is UiState.Loading -> item { LoadingCentered() }
                        is UiState.Error -> item { ErrorBannerCard(campusMembersState.message) }
                        is UiState.Success -> {
                            if (members.isEmpty()) {
                                item { EmptyAdminSection("No registered campus members synced yet.") }
                            } else {
                                items(members, key = { "adm_member_${it.id}" }) { member ->
                                    AdminMemberModerationCard(
                                        member = member,
                                        isMutating = isMutating,
                                        onSetStatus = { status -> onSetMemberStatus(member.id, status) },
                                        onDelete = { onDeleteMember(member.id) }
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("Primary Bootstrapped Admin", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = FirebaseMiddleware.ADMIN_EMAIL,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Passwords are secured in Firebase Auth and never stored or displayed in the app.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    item {
                        OutlinedButton(
                            onClick = { showAddAdminDialog = true },
                            enabled = !isMutating,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_add_coadmin_button")
                        ) {
                            Icon(Icons.Filled.PersonAdd, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Delegate Co-Admin by UID")
                        }
                    }

                    if (admins.isNotEmpty()) {
                        items(admins, key = { "adm_user_${it.adminUid}" }) { rec ->
                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(rec.email, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = "${rec.label} • UID: ${rec.adminUid}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onRemoveDelegatedAdmin(rec.adminUid) }) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove co-admin")
                                    }
                                }
                            }
                        }
                    }
                }

                4 -> {
                    item {
                        Button(
                            onClick = { showPublishNoticeDialog = true },
                            enabled = !isMutating,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_new_notice_button")
                        ) {
                            Icon(Icons.Filled.Campaign, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Broadcast Official Campus Notice")
                        }
                    }
                    when (noticesState) {
                        is UiState.Loading -> item { LoadingCentered() }
                        is UiState.Error -> item { ErrorBannerCard(noticesState.message) }
                        is UiState.Success -> {
                            if (notices.isEmpty()) {
                                item { EmptyAdminSection("No campus notices published yet.") }
                            } else {
                                items(notices, key = { "adm_notice_${it.id}" }) { notice ->
                                    AdminNoticeCard(
                                        notice = notice,
                                        onDelete = { onDeleteNotice(notice.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPublishNoticeDialog) {
        PublishNoticeDialog(
            isMutating = isMutating,
            onDismiss = { showPublishNoticeDialog = false },
            onPublish = { title, body, cat ->
                onPublishNotice(title, body, cat) {
                    showPublishNoticeDialog = false
                }
            }
        )
    }

    if (showAddAdminDialog) {
        AddDelegatedAdminDialog(
            isMutating = isMutating,
            onDismiss = { showAddAdminDialog = false },
            onAdd = { uid, email, label ->
                onAddDelegatedAdmin(uid, email, label) {
                    showAddAdminDialog = false
                }
            }
        )
    }

    if (showCreateTaskDialog && clubs.isNotEmpty()) {
        AdminCreateTaskDialog(
            clubs = clubs,
            defaultAssignee = profile.fullName,
            isMutating = isMutating,
            onDismiss = { showCreateTaskDialog = false },
            onCreate = { clubId, clubName, category, title, desc, assignee, due, priority ->
                onCreateCampusTask(clubId, clubName, category, title, desc, assignee, due, priority) {
                    showCreateTaskDialog = false
                }
            }
        )
    }

    pendingDeleteClub?.let { club ->
        AlertDialog(
            onDismissRequest = { pendingDeleteClub = null },
            title = { Text("Delete Club?") },
            text = { Text("Permanently remove \"${club.name}\" from CampusConnect?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteClub(club)
                        pendingDeleteClub = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteClub = null }) { Text("Cancel") }
            }
        )
    }

    pendingDeleteEvent?.let { evt ->
        AlertDialog(
            onDismissRequest = { pendingDeleteEvent = null },
            title = { Text("Delete Event?") },
            text = { Text("Permanently remove \"${evt.title}\" (${evt.rsvpCount} RSVPs)?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteEvent(evt)
                        pendingDeleteEvent = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteEvent = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun AdminStatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun AdminClubModerationCard(
    club: Club,
    isMutating: Boolean,
    onToggleVerify: () -> Unit,
    onSetStatus: (String) -> Unit,
    onDeleteRequest: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_club_card_${club.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(id = clubBannerDrawable(club.bannerKey)),
                    contentDescription = club.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(club.name, style = MaterialTheme.typography.titleMedium)
                        if (club.verified) {
                            Icon(
                                Icons.Filled.Verified,
                                contentDescription = "Verified club",
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Text(
                        text = "${club.category} • ${club.memberCount} members • ${club.ownerName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDeleteRequest, enabled = !isMutating) {
                    Icon(
                        Icons.Filled.DeleteOutline,
                        contentDescription = "Delete club",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onToggleVerify,
                    enabled = !isMutating
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (club.verified) "Unverify" else "Verify")
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("active", "suspended", "rejected")) { statusOpt ->
                        FilterChip(
                            selected = club.clubStatus == statusOpt,
                            onClick = { if (!isMutating && club.clubStatus != statusOpt) onSetStatus(statusOpt) },
                            label = { Text(CampusConstants.statusLabel(statusOpt)) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminEventGovernanceCard(
    event: CampusEvent,
    isMutating: Boolean,
    onSetStatus: (String) -> Unit,
    onDeleteRequest: () -> Unit
) {
    val bannerKey = event.bannerKey.ifBlank { CampusConstants.bannerKeyForCategory(event.category) }
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(id = clubBannerDrawable(bannerKey)),
                    contentDescription = event.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(event.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "${event.category} • ${event.clubName} • ${event.rsvpCount}/${event.capacity} RSVPs",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDeleteRequest, enabled = !isMutating) {
                    Icon(
                        Icons.Filled.DeleteOutline,
                        contentDescription = "Delete event",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(CampusConstants.activityStatuses) { statusOption ->
                    FilterChip(
                        selected = event.status == statusOption,
                        onClick = { if (!isMutating && event.status != statusOption) onSetStatus(statusOption) },
                        label = { Text(CampusConstants.statusLabel(statusOption)) }
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminTaskGovernanceCard(
    task: CampusTask,
    isMutating: Boolean,
    onSetStatus: (String) -> Unit,
    onDelete: () -> Unit
) {
    val bannerKey = task.bannerKey.ifBlank { CampusConstants.bannerKeyForCategory(task.category) }
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(id = clubBannerDrawable(bannerKey)),
                    contentDescription = task.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(task.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "${task.category} • ${task.clubName} • Lead: ${task.assigneeName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDelete, enabled = !isMutating) {
                    Icon(
                        Icons.Filled.DeleteOutline,
                        contentDescription = "Delete task",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(CampusConstants.activityStatuses) { statusOption ->
                    FilterChip(
                        selected = task.status == statusOption,
                        onClick = { if (!isMutating && task.status != statusOption) onSetStatus(statusOption) },
                        label = { Text(CampusConstants.statusLabel(statusOption)) }
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminMemberModerationCard(
    member: CampusMember,
    isMutating: Boolean,
    onSetStatus: (String) -> Unit,
    onDelete: () -> Unit
) {
    val (bgColor, fgColor) = statusColors(member.status)
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = member.fullName.take(2).uppercase(),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    Column {
                        Text(member.fullName, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "${member.rollNumber} • ${member.department} (${member.academicYear})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(shape = CircleShape, color = bgColor) {
                    Text(
                        text = CampusConstants.statusLabel(member.status).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = fgColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                IconButton(onClick = onDelete, enabled = !isMutating) {
                    Icon(
                        Icons.Filled.DeleteOutline,
                        contentDescription = "Remove member",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            if (member.joinedClubsLabel.isNotBlank()) {
                Text(
                    text = "Clubs: ${member.joinedClubsLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(listOf("active", "pending", "rejected")) { statusOption ->
                    FilterChip(
                        selected = member.status == statusOption,
                        onClick = { if (!isMutating && member.status != statusOption) onSetStatus(statusOption) },
                        label = { Text(CampusConstants.statusLabel(statusOption)) }
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminNoticeCard(
    notice: CampusNotice,
    onDelete: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = notice.category.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Text(notice.title, style = MaterialTheme.typography.titleSmall)
                Text(notice.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete notice")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminCreateTaskDialog(
    clubs: List<Club>,
    defaultAssignee: String,
    isMutating: Boolean,
    onDismiss: () -> Unit,
    onCreate: (
        clubId: String,
        clubName: String,
        category: String,
        title: String,
        description: String,
        assigneeName: String,
        dueLabel: String,
        priority: String
    ) -> Unit
) {
    var selectedClub by remember { mutableStateOf(clubs.first()) }
    var clubExpanded by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var assignee by remember { mutableStateOf(defaultAssignee) }
    var due by remember { mutableStateOf("This Week") }
    var priority by remember { mutableStateOf("medium") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Category Club Task") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ExposedDropdownMenuBox(
                    expanded = clubExpanded,
                    onExpandedChange = { clubExpanded = it }
                ) {
                    OutlinedTextField(
                        value = "${selectedClub.name} (${selectedClub.category})",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Target Club & Category") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = clubExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = clubExpanded,
                        onDismissRequest = { clubExpanded = false }
                    ) {
                        clubs.forEach { club ->
                            DropdownMenuItem(
                                text = { Text("${club.name} (${club.category})") },
                                onClick = {
                                    selectedClub = club
                                    clubExpanded = false
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; errorMsg = null },
                    label = { Text("Task Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it; errorMsg = null },
                    label = { Text("Task Details") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = assignee,
                    onValueChange = { assignee = it },
                    label = { Text("Assigned Coordinator") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = due,
                    onValueChange = { due = it },
                    label = { Text("Due Window") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(CampusConstants.taskPriorities) { p ->
                        FilterChip(
                            selected = priority == p,
                            onClick = { priority = p },
                            label = { Text(p.replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }
                if (errorMsg != null) {
                    Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.trim().length < 2 || desc.trim().length < 4) {
                        errorMsg = "Title and details are required."
                    } else {
                        onCreate(
                            selectedClub.id,
                            selectedClub.name,
                            selectedClub.category,
                            title,
                            desc,
                            assignee,
                            due,
                            priority
                        )
                    }
                },
                enabled = !isMutating
            ) { Text("Publish Task") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun PublishNoticeDialog(
    isMutating: Boolean,
    onDismiss: () -> Unit,
    onPublish: (String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(CampusConstants.noticeCategories.first()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Broadcast Campus Notice") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(CampusConstants.noticeCategories) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; errorMsg = null },
                    label = { Text("Notice Headline") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_notice_title_input")
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it; errorMsg = null },
                    label = { Text("Notice Details (5+ chars)") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("admin_notice_body_input")
                )
                if (errorMsg != null) {
                    Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.trim().length < 3 || body.trim().length < 5) {
                        errorMsg = "Headline (3+ chars) and details (5+ chars) required."
                    } else {
                        onPublish(title, body, category)
                    }
                },
                enabled = !isMutating,
                modifier = Modifier.testTag("confirm_publish_notice_button")
            ) { Text("Broadcast") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddDelegatedAdminDialog(
    isMutating: Boolean,
    onDismiss: () -> Unit,
    onAdd: (String, String, String) -> Unit
) {
    var uid by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var label by remember { mutableStateOf("Faculty Co-Admin") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delegate Co-Admin Access") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = uid,
                    onValueChange = { uid = it; errorMsg = null },
                    label = { Text("Student / Faculty UID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it; errorMsg = null },
                    label = { Text("Email Address") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it; errorMsg = null },
                    label = { Text("Role Label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMsg != null) {
                    Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (uid.trim().length < 4 || !email.contains("@")) {
                        errorMsg = "Enter a valid Firebase UID and email."
                    } else {
                        onAdd(uid, email, label)
                    }
                },
                enabled = !isMutating
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Grant Access")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun LoadingCentered() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator()
    }
}

@Composable
private fun EmptyAdminSection(text: String) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(20.dp)
        )
    }
}
