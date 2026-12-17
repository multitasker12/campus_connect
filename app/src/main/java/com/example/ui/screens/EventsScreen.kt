package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.People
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
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CampusConstants
import com.example.data.model.CampusEvent
import com.example.data.model.Club
import com.example.ui.viewmodel.UiState

@Composable
fun EventsScreen(
    currentUserId: String,
    eventsState: UiState<List<CampusEvent>>,
    clubsState: UiState<List<Club>>,
    isMutating: Boolean,
    onToggleRsvp: (CampusEvent) -> Unit,
    onCreateEvent: (
        clubId: String,
        clubName: String,
        title: String,
        category: String,
        description: String,
        venue: String,
        dateLabel: String,
        epochMillis: Long,
        capacity: Long,
        onSuccess: () -> Unit
    ) -> Unit,
    onUpdateStatus: (eventId: String, status: String) -> Unit
) {
    var selectedStatusFilter by remember { mutableStateOf("All") }
    var selectedCategoryFilter by remember { mutableStateOf("All") }
    var showCreateEventDialog by remember { mutableStateOf(false) }

    val myClubs = ((clubsState as? UiState.Success)?.data ?: emptyList())
        .filter { currentUserId in it.memberUids }

    val allEvents = (eventsState as? UiState.Success)?.data ?: emptyList()
    val filteredEvents = remember(allEvents, selectedStatusFilter, selectedCategoryFilter, currentUserId) {
        allEvents.filter { evt ->
            val statusMatch = when (selectedStatusFilter) {
                "My RSVPs" -> currentUserId in evt.rsvpUids
                "Coming Soon" -> evt.status == "coming_soon" || evt.status == "upcoming"
                "In Process" -> evt.status == "in_progress" || evt.status == "ongoing"
                "Completed" -> evt.status == "completed"
                "Rejected" -> evt.status == "rejected" || evt.status == "cancelled"
                else -> true
            }
            val catMatch = selectedCategoryFilter == "All" || evt.category.equals(selectedCategoryFilter, ignoreCase = true)
            statusMatch && catMatch
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Events Across All Clubs",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "Explore Tech, Music, Sports, Robotics, Arts, Literary & Community schedules.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Status filter row
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("All", "Coming Soon", "In Process", "Completed", "Rejected", "My RSVPs")) { filter ->
                        FilterChip(
                            selected = selectedStatusFilter == filter,
                            onClick = { selectedStatusFilter = filter },
                            label = { Text(filter) }
                        )
                    }
                }
            }

            // Category filter row
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedCategoryFilter == "All",
                            onClick = { selectedCategoryFilter = "All" },
                            label = { Text("All Categories") }
                        )
                    }
                    items(CampusConstants.clubCategories) { category ->
                        FilterChip(
                            selected = selectedCategoryFilter == category,
                            onClick = { selectedCategoryFilter = category },
                            label = { Text(category) }
                        )
                    }
                }
            }

            when (eventsState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }

                is UiState.Error -> {
                    item { ErrorBannerCard(message = eventsState.message) }
                }

                is UiState.Success -> {
                    if (filteredEvents.isEmpty()) {
                        item {
                            Card(
                                shape = MaterialTheme.shapes.large,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.EventAvailable,
                                        contentDescription = null,
                                        modifier = Modifier.size(40.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "No matching events",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "Try switching filters or tap + to publish a new event.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(filteredEvents, key = { it.id }) { event ->
                            EventCard(
                                event = event,
                                currentUserId = currentUserId,
                                isMutating = isMutating,
                                onToggleRsvp = { onToggleRsvp(event) },
                                onCompleteEvent = { onUpdateStatus(event.id, "completed") }
                            )
                        }
                    }
                }
            }
        }

        if (myClubs.isNotEmpty()) {
            FloatingActionButton(
                onClick = { showCreateEventDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("create_event_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Schedule new event")
            }
        }
    }

    if (showCreateEventDialog && myClubs.isNotEmpty()) {
        CreateEventDialog(
            clubs = myClubs,
            isMutating = isMutating,
            onDismiss = { showCreateEventDialog = false },
            onCreate = { clubId, clubName, title, cat, desc, venue, dateLabel, cap ->
                onCreateEvent(
                    clubId,
                    clubName,
                    title,
                    cat,
                    desc,
                    venue,
                    dateLabel,
                    System.currentTimeMillis() + 86_400_000L,
                    cap
                ) {
                    showCreateEventDialog = false
                }
            }
        )
    }
}

@Composable
private fun EventCard(
    event: CampusEvent,
    currentUserId: String,
    isMutating: Boolean,
    onToggleRsvp: () -> Unit,
    onCompleteEvent: () -> Unit
) {
    val isRegistered = currentUserId in event.rsvpUids
    val isCreator = event.creatorId == currentUserId
    val isClosed = event.status in listOf("completed", "rejected", "cancelled")
    val progress = if (event.capacity > 0) (event.rsvpCount.toFloat() / event.capacity.toFloat()).coerceIn(0f, 1f) else 0f
    val bannerKey = event.bannerKey.ifBlank { CampusConstants.bannerKeyForCategory(event.category) }

    val (statusBg, statusFg) = statusColors(event.status)

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("event_card_${event.id}")
    ) {
        Column {
            // Event Artwork Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
            ) {
                Image(
                    painter = painterResource(id = clubBannerDrawable(bannerKey)),
                    contentDescription = "${event.title} banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(MaterialTheme.shapes.large)
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Black.copy(alpha = 0.15f), Color.Black.copy(alpha = 0.7f))
                            )
                        )
                )

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                ) {
                    Text(
                        text = "${event.category.uppercase()} • ${event.clubName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = statusBg,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                ) {
                    Text(
                        text = CampusConstants.statusLabel(event.status).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = statusFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }

                Text(
                    text = event.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = event.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Filled.CalendarToday, contentDescription = null, modifier = Modifier.size(15.dp))
                        Text(event.eventDateLabel, style = MaterialTheme.typography.bodySmall)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(15.dp))
                        Text(event.venue, style = MaterialTheme.typography.bodySmall)
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Filled.People, contentDescription = null, modifier = Modifier.size(15.dp))
                        Text(
                            text = "${event.rsvpCount} / ${event.capacity} seats reserved",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!isClosed) {
                        if (isRegistered) {
                            OutlinedButton(
                                onClick = onToggleRsvp,
                                enabled = !isMutating,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("cancel_rsvp_button_${event.id}")
                            ) {
                                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Going (Cancel)")
                            }
                        } else {
                            Button(
                                onClick = onToggleRsvp,
                                enabled = !isMutating && event.rsvpCount < event.capacity,
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("rsvp_event_button_${event.id}")
                            ) {
                                Text(if (event.rsvpCount >= event.capacity) "Full" else "RSVP Seat")
                            }
                        }
                    }

                    if (isCreator && !isClosed) {
                        OutlinedButton(
                            onClick = onCompleteEvent,
                            enabled = !isMutating,
                            modifier = Modifier.testTag("complete_event_button_${event.id}")
                        ) {
                            Text("Mark Completed")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun statusColors(status: String): Pair<Color, Color> = when (status) {
    "completed" -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
    "in_progress", "ongoing" -> Color(0xFFFFF0D6) to Color(0xFF6F4200)
    "rejected", "cancelled", "suspended" -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
    else -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateEventDialog(
    clubs: List<Club>,
    isMutating: Boolean,
    onDismiss: () -> Unit,
    onCreate: (String, String, String, String, String, String, String, Long) -> Unit
) {
    var selectedClub by remember { mutableStateOf(clubs.first()) }
    var clubExpanded by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(selectedClub.category) }
    var description by remember { mutableStateOf("") }
    var venue by remember { mutableStateOf("") }
    var dateLabel by remember { mutableStateOf("Sat, Dec 26 • 4:00 PM") }
    var capacityText by remember { mutableStateOf("60") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Schedule Campus Event") },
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
                        value = selectedClub.name,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Hosting Club") },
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
                                text = { Text(club.name) },
                                onClick = {
                                    selectedClub = club
                                    category = club.category
                                    clubExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; errorMsg = null },
                    label = { Text("Event Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("event_title_input")
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(CampusConstants.clubCategories) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it; errorMsg = null },
                    label = { Text("Agenda & Details (10+ chars)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = venue,
                    onValueChange = { venue = it; errorMsg = null },
                    label = { Text("Venue") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dateLabel,
                    onValueChange = { dateLabel = it; errorMsg = null },
                    label = { Text("Date & Time") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = capacityText,
                    onValueChange = { capacityText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Seat Capacity (5–500)") },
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
                    val cap = capacityText.toLongOrNull() ?: 0L
                    when {
                        title.trim().length < 3 -> errorMsg = "Title needs at least 3 characters."
                        description.trim().length < 10 -> errorMsg = "Description needs at least 10 characters."
                        venue.trim().length < 2 -> errorMsg = "Venue is required."
                        dateLabel.trim().length < 3 -> errorMsg = "Date & time is required."
                        cap !in 5L..500L -> errorMsg = "Capacity must be between 5 and 500."
                        else -> onCreate(
                            selectedClub.id,
                            selectedClub.name,
                            title,
                            category,
                            description,
                            venue,
                            dateLabel,
                            cap
                        )
                    }
                },
                enabled = !isMutating,
                modifier = Modifier.testTag("confirm_create_event_button")
            ) {
                Text("Publish Event")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
