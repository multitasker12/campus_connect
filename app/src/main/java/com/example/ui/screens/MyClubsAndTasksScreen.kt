package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddTask
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.model.CampusConstants
import com.example.data.model.CampusTask
import com.example.data.model.Club
import com.example.data.model.CoordinationTask
import com.example.ui.viewmodel.UiState

@Composable
fun MyClubsAndTasksScreen(
    currentUserId: String,
    profileName: String,
    clubsState: UiState<List<Club>>,
    campusTasksState: UiState<List<CampusTask>>,
    tasksState: UiState<List<CoordinationTask>>,
    isMutating: Boolean,
    onOpenClub: (String) -> Unit,
    onToggleJoin: (Club) -> Unit,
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
    onAddPersonalTask: (title: String, clubName: String, dueLabel: String, priority: String, onSuccess: () -> Unit) -> Unit,
    onTogglePersonalTask: (CoordinationTask) -> Unit,
    onDeletePersonalTask: (String) -> Unit
) {
    var showAddClubTaskDialog by remember { mutableStateOf(false) }
    var showAddPersonalTaskDialog by remember { mutableStateOf(false) }
    var selectedTaskStatus by remember { mutableStateOf("All") }
    var selectedTaskCategory by remember { mutableStateOf("All") }

    val allClubs = (clubsState as? UiState.Success)?.data ?: emptyList()
    val joinedClubs = remember(allClubs, currentUserId) {
        allClubs.filter { currentUserId in it.memberUids }
    }

    val allCampusTasks = (campusTasksState as? UiState.Success)?.data ?: emptyList()
    val filteredCampusTasks = remember(allCampusTasks, selectedTaskStatus, selectedTaskCategory) {
        allCampusTasks.filter { t ->
            val stOk = when (selectedTaskStatus) {
                "Coming Soon" -> t.status == "coming_soon"
                "In Process" -> t.status == "in_progress"
                "Completed" -> t.status == "completed"
                "Rejected" -> t.status == "rejected"
                else -> true
            }
            val catOk = selectedTaskCategory == "All" || t.category.equals(selectedTaskCategory, ignoreCase = true)
            stOk && catOk
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "My Clubs & Tasks",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "Track joined societies, category tasks, and personal prep items.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Joined Clubs Section
            item {
                Text(
                    text = "Joined Societies (${joinedClubs.size})",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            if (clubsState is UiState.Loading) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            } else if (joinedClubs.isEmpty()) {
                item {
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Filled.Groups, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = "Join any society from Discover (Music, Sports, Tech, Robotics, Arts, Literary).",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            } else {
                items(joinedClubs, key = { "my_${it.id}" }) { club ->
                    ClubCard(
                        club = club,
                        currentUserId = currentUserId,
                        isMutating = isMutating,
                        onCardClick = { onOpenClub(club.id) },
                        onToggleJoin = { onToggleJoin(club) }
                    )
                }
            }

            // Campus Club Tasks (All Categories + Images + Statuses)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Club Activity Tasks (${filteredCampusTasks.size})",
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (allClubs.isNotEmpty()) {
                        TextButton(onClick = { showAddClubTaskDialog = true }) {
                            Text("+ New Club Task")
                        }
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("All", "Coming Soon", "In Process", "Completed", "Rejected")) { st ->
                        FilterChip(
                            selected = selectedTaskStatus == st,
                            onClick = { selectedTaskStatus = st },
                            label = { Text(st) }
                        )
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedTaskCategory == "All",
                            onClick = { selectedTaskCategory = "All" },
                            label = { Text("All Categories") }
                        )
                    }
                    items(CampusConstants.clubCategories) { cat ->
                        FilterChip(
                            selected = selectedTaskCategory == cat,
                            onClick = { selectedTaskCategory = cat },
                            label = { Text(cat) }
                        )
                    }
                }
            }

            when (campusTasksState) {
                is UiState.Loading -> {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                }
                is UiState.Error -> {
                    item { ErrorBannerCard(message = campusTasksState.message) }
                }
                is UiState.Success -> {
                    if (filteredCampusTasks.isEmpty()) {
                        item {
                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "No club tasks match this filter.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(18.dp)
                                )
                            }
                        }
                    } else {
                        items(filteredCampusTasks, key = { "ct_${it.id}" }) { task ->
                            CampusTaskCard(task = task)
                        }
                    }
                }
            }

            // Personal Checklist Section
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Personal Checklist",
                        style = MaterialTheme.typography.titleMedium
                    )
                    TextButton(
                        onClick = { showAddPersonalTaskDialog = true },
                        modifier = Modifier.testTag("add_task_inline_button")
                    ) {
                        Text("+ Add Personal Item")
                    }
                }
            }

            when (tasksState) {
                is UiState.Loading -> {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                }
                is UiState.Error -> {
                    item { ErrorBannerCard(message = tasksState.message) }
                }
                is UiState.Success -> {
                    if (tasksState.data.isEmpty()) {
                        item {
                            Card(
                                shape = MaterialTheme.shapes.large,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.TaskAlt,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.tertiary
                                    )
                                    Text(
                                        text = "Keep your private prep notes here — tap + to add one.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(tasksState.data, key = { it.id }) { task ->
                            TaskRowCard(
                                task = task,
                                onToggle = { onTogglePersonalTask(task) },
                                onDelete = { onDeletePersonalTask(task.id) }
                            )
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                if (allClubs.isNotEmpty()) showAddClubTaskDialog = true
                else showAddPersonalTaskDialog = true
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_task_fab")
        ) {
            Icon(Icons.Filled.AddTask, contentDescription = "Add coordination task")
        }
    }

    if (showAddClubTaskDialog && allClubs.isNotEmpty()) {
        AddCampusTaskDialog(
            clubs = allClubs,
            defaultAssignee = profileName,
            isMutating = isMutating,
            onDismiss = { showAddClubTaskDialog = false },
            onAdd = { clubId, clubName, category, title, desc, assignee, due, priority ->
                onCreateCampusTask(clubId, clubName, category, title, desc, assignee, due, priority) {
                    showAddClubTaskDialog = false
                }
            }
        )
    }

    if (showAddPersonalTaskDialog) {
        AddPersonalTaskDialog(
            suggestedClub = joinedClubs.firstOrNull()?.name ?: "Campus Club",
            isMutating = isMutating,
            onDismiss = { showAddPersonalTaskDialog = false },
            onAdd = { title, clubName, dueLabel, priority ->
                onAddPersonalTask(title, clubName, dueLabel, priority) {
                    showAddPersonalTaskDialog = false
                }
            }
        )
    }
}

@Composable
private fun CampusTaskCard(task: CampusTask) {
    val (statusBg, statusFg) = statusColors(task.status)
    val bannerKey = task.bannerKey.ifBlank { CampusConstants.bannerKeyForCategory(task.category) }

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("campus_task_card_${task.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(id = clubBannerDrawable(bannerKey)),
                contentDescription = "${task.category} task",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(12.dp))
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${task.category.uppercase()} • ${task.clubName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(shape = CircleShape, color = statusBg) {
                        Text(
                            text = CampusConstants.statusLabel(task.status),
                            style = MaterialTheme.typography.labelSmall,
                            color = statusFg,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = task.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Lead: ${task.assigneeName} • Due: ${task.dueLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun TaskRowCard(
    task: CoordinationTask,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    val priorityColor = when (task.priority) {
        "high" -> MaterialTheme.colorScheme.errorContainer
        "medium" -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.tertiaryContainer
    }
    val priorityTextColor = when (task.priority) {
        "high" -> MaterialTheme.colorScheme.onErrorContainer
        "medium" -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onTertiaryContainer
    }

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("task_card_${task.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = task.completed,
                onCheckedChange = { onToggle() },
                modifier = Modifier.testTag("task_checkbox_${task.id}")
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 6.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleSmall,
                    textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None,
                    color = if (task.completed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${task.clubName} • ${task.dueLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(shape = CircleShape, color = priorityColor) {
                        Text(
                            text = task.priority.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = priorityTextColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_task_button_${task.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = "Delete task",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddCampusTaskDialog(
    clubs: List<Club>,
    defaultAssignee: String,
    isMutating: Boolean,
    onDismiss: () -> Unit,
    onAdd: (String, String, String, String, String, String, String, String) -> Unit
) {
    var selectedClub by remember { mutableStateOf(clubs.first()) }
    var clubExpanded by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var assignee by remember { mutableStateOf(defaultAssignee) }
    var due by remember { mutableStateOf("Next Week") }
    var priority by remember { mutableStateOf("medium") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Club Activity Task") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ExposedDropdownMenuBox(
                    expanded = clubExpanded,
                    onExpandedChange = { clubExpanded = !clubExpanded }
                ) {
                    OutlinedTextField(
                        value = "${selectedClub.name} (${selectedClub.category})",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Club") },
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
                        onAdd(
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
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun AddPersonalTaskDialog(
    suggestedClub: String,
    isMutating: Boolean,
    onDismiss: () -> Unit,
    onAdd: (String, String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var clubName by remember { mutableStateOf(suggestedClub) }
    var dueLabel by remember { mutableStateOf("Tomorrow • 5 PM") }
    var priority by remember { mutableStateOf("medium") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Personal Task") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; errorMsg = null },
                    label = { Text("Task Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("task_title_input")
                )
                OutlinedTextField(
                    value = clubName,
                    onValueChange = { clubName = it; errorMsg = null },
                    label = { Text("Club Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dueLabel,
                    onValueChange = { dueLabel = it; errorMsg = null },
                    label = { Text("Due Time") },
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
                    when {
                        title.trim().length < 2 -> errorMsg = "Task title needs at least 2 characters."
                        clubName.trim().length < 2 -> errorMsg = "Club name needs at least 2 characters."
                        dueLabel.trim().isEmpty() -> errorMsg = "Due time is required."
                        else -> onAdd(title, clubName, dueLabel, priority)
                    }
                },
                enabled = !isMutating,
                modifier = Modifier.testTag("confirm_add_task_button")
            ) {
                Text("Add Task")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
