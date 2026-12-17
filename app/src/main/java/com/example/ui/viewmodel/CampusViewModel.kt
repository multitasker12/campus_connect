package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AdminRecord
import com.example.data.model.CampusEvent
import com.example.data.model.CampusMember
import com.example.data.model.CampusNotice
import com.example.data.model.CampusTask
import com.example.data.model.Club
import com.example.data.model.ClubAnnouncement
import com.example.data.model.CoordinationTask
import com.example.data.model.StudentProfile
import com.example.data.remote.FirebaseMiddleware
import com.example.data.remote.unwrapFirestoreMessage
import com.example.data.repository.CampusRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class CampusViewModel(
    private val repository: CampusRepository,
    val currentUserId: String,
    val userEmail: String,
    val userDisplayName: String
) : ViewModel() {

    val isAdminState: StateFlow<Boolean> =
        repository.observeIsAdmin(currentUserId, userEmail)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = FirebaseMiddleware.isBootstrapAdminEmail(userEmail)
            )

    val profileState: StateFlow<UiState<StudentProfile?>> =
        repository.observeStudentProfile(currentUserId)
            .toUiState("Failed to load student profile")

    val clubsState: StateFlow<UiState<List<Club>>> =
        repository.observeCampusClubs()
            .toUiState("Failed to load campus clubs")

    val eventsState: StateFlow<UiState<List<CampusEvent>>> =
        repository.observeCampusEvents()
            .toUiState("Failed to load campus events")

    val campusTasksState: StateFlow<UiState<List<CampusTask>>> =
        repository.observeCampusTasks()
            .toUiState("Failed to load campus tasks")

    val campusMembersState: StateFlow<UiState<List<CampusMember>>> =
        repository.observeCampusMembers()
            .toUiState("Failed to load campus members")

    val noticesState: StateFlow<UiState<List<CampusNotice>>> =
        repository.observeCampusNotices()
            .toUiState("Failed to load campus notices")

    val tasksState: StateFlow<UiState<List<CoordinationTask>>> =
        repository.observeTasks(currentUserId)
            .toUiState("Failed to load personal checklist")

    @OptIn(ExperimentalCoroutinesApi::class)
    val adminsRosterState: StateFlow<UiState<List<AdminRecord>>> =
        isAdminState.flatMapLatest { isAdmin ->
            if (!isAdmin) flowOf(UiState.Success(emptyList()))
            else repository.observeAdmins()
                .map<List<AdminRecord>, UiState<List<AdminRecord>>> { UiState.Success(it) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    emit(UiState.Error(unwrapFirestoreMessage(firestoreError ?: error, "Unable to load admin roster")))
                }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Success(emptyList())
        )

    private val _selectedClubId = MutableStateFlow<String?>(null)
    val selectedClubId: StateFlow<String?> = _selectedClubId.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val selectedClubAnnouncements: StateFlow<UiState<List<ClubAnnouncement>>> =
        _selectedClubId.flatMapLatest { clubId ->
            if (clubId.isNullOrBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeClubAnnouncements(clubId)
                    .map<List<ClubAnnouncement>, UiState<List<ClubAnnouncement>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        Log.w(TAG, "Announcements stream error", rootError)
                        emit(UiState.Error(unwrapFirestoreMessage(rootError, "Unable to load announcements")))
                    }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Success(emptyList())
        )

    private val _isMutating = MutableStateFlow(false)
    val isMutating: StateFlow<Boolean> = _isMutating.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private var didAutoSeedCheck = false

    fun ensureCampusStarterData(coordinatorName: String) {
        if (didAutoSeedCheck) return
        didAutoSeedCheck = true
        viewModelScope.launch {
            repository.seedIfEmpty(coordinatorName)
        }
    }

    fun selectClub(clubId: String?) {
        _selectedClubId.value = clubId
    }

    fun registerProfile(
        fullName: String,
        rollNumber: String,
        department: String,
        academicYear: String,
        campusRole: String,
        bio: String,
        interests: List<String>
    ) {
        launchMutation("CampusConnect account created!") {
            repository.registerStudentProfile(
                fullName = fullName,
                email = userEmail,
                rollNumber = rollNumber,
                department = department,
                academicYear = academicYear,
                campusRole = campusRole,
                bio = bio,
                interests = interests
            )
        }
    }

    fun updateProfile(
        fullName: String,
        rollNumber: String,
        department: String,
        academicYear: String,
        campusRole: String,
        bio: String,
        interests: List<String>,
        onSuccess: () -> Unit = {}
    ) {
        launchMutation("Profile updated.", onSuccess) {
            repository.updateStudentProfile(
                fullName = fullName,
                rollNumber = rollNumber,
                department = department,
                academicYear = academicYear,
                campusRole = campusRole,
                bio = bio,
                interests = interests
            )
        }
    }

    fun createClub(
        name: String,
        category: String,
        tagline: String,
        description: String,
        meetingSchedule: String,
        venue: String,
        ownerName: String,
        onSuccess: () -> Unit = {}
    ) {
        launchMutation("Club \"$name\" launched on CampusConnect!", onSuccess) {
            repository.createClub(
                name = name,
                category = category,
                tagline = tagline,
                description = description,
                meetingSchedule = meetingSchedule,
                venue = venue,
                ownerName = ownerName
            ).map { Unit }
        }
    }

    fun toggleJoinClub(club: Club) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.toggleClubMembership(club.id)
            _isMutating.value = false
            result.onSuccess { joined ->
                _snackbarEvents.tryEmit(
                    if (joined) "Joined ${club.name}" else "Left ${club.name}"
                )
            }.onFailure { err ->
                _snackbarEvents.tryEmit(unwrapFirestoreMessage(err, "Unable to update membership"))
            }
        }
    }

    fun postAnnouncement(
        clubId: String,
        authorName: String,
        title: String,
        body: String,
        onSuccess: () -> Unit = {}
    ) {
        launchMutation("Announcement posted to club feed.", onSuccess) {
            repository.postClubAnnouncement(clubId, authorName, title, body)
        }
    }

    fun createEvent(
        clubId: String,
        clubName: String,
        title: String,
        category: String,
        description: String,
        venue: String,
        eventDateLabel: String,
        eventEpochMillis: Long,
        capacity: Long,
        onSuccess: () -> Unit = {}
    ) {
        launchMutation("Event \"$title\" published!", onSuccess) {
            repository.createEvent(
                clubId = clubId,
                clubName = clubName,
                title = title,
                category = category,
                description = description,
                venue = venue,
                eventDateLabel = eventDateLabel,
                eventEpochMillis = eventEpochMillis,
                capacity = capacity
            ).map { Unit }
        }
    }

    fun toggleRsvp(event: CampusEvent) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.toggleEventRsvp(event.id)
            _isMutating.value = false
            result.onSuccess { registered ->
                _snackbarEvents.tryEmit(
                    if (registered) "RSVP confirmed for ${event.title}"
                    else "RSVP cancelled for ${event.title}"
                )
            }.onFailure { err ->
                _snackbarEvents.tryEmit(unwrapFirestoreMessage(err, "Could not update RSVP"))
            }
        }
    }

    fun updateEventStatus(eventId: String, newStatus: String) {
        launchMutation("Event status updated.") {
            repository.updateEventStatus(eventId, newStatus)
        }
    }

    fun createCampusTask(
        clubId: String,
        clubName: String,
        category: String,
        title: String,
        description: String,
        assigneeName: String,
        dueLabel: String,
        priority: String,
        onSuccess: () -> Unit = {}
    ) {
        launchMutation("Club task created.", onSuccess) {
            repository.createCampusTask(
                clubId = clubId,
                clubName = clubName,
                category = category,
                title = title,
                description = description,
                assigneeName = assigneeName,
                dueLabel = dueLabel,
                priority = priority
            )
        }
    }

    fun updateCampusTaskStatus(taskId: String, newStatus: String) {
        launchMutation("Task status updated.") {
            repository.updateCampusTaskStatus(taskId, newStatus)
        }
    }

    fun adminDeleteCampusTask(taskId: String) {
        launchMutation("Club task removed.") {
            repository.deleteCampusTask(taskId)
        }
    }

    fun addTask(
        title: String,
        clubName: String,
        dueLabel: String,
        priority: String,
        onSuccess: () -> Unit = {}
    ) {
        launchMutation("Checklist item added.", onSuccess) {
            repository.addCoordinationTask(title, clubName, dueLabel, priority)
        }
    }

    fun toggleTask(task: CoordinationTask) {
        viewModelScope.launch {
            val result = repository.toggleTaskCompleted(task.id, !task.completed)
            result.onFailure { err ->
                _snackbarEvents.tryEmit(unwrapFirestoreMessage(err, "Could not update task"))
            }
        }
    }

    fun deleteTask(taskId: String) {
        launchMutation("Task removed.") {
            repository.deleteCoordinationTask(taskId)
        }
    }

    fun seedStarterDirectory(coordinatorName: String) {
        launchMutation("Campus clubs, members, events & tasks synced!") {
            repository.seedStarterCampusDirectory(coordinatorName)
        }
    }

    // --- ADMIN PANEL ACTIONS ---

    fun toggleClubVerified(club: Club) {
        val next = !club.verified
        launchMutation(if (next) "${club.name} verified!" else "Verification removed for ${club.name}.") {
            repository.setClubVerified(club.id, next)
        }
    }

    fun toggleClubStatus(club: Club) {
        val next = if (club.clubStatus == "active") "suspended" else "active"
        launchMutation("${club.name} marked as $next.") {
            repository.setClubStatus(club.id, next)
        }
    }

    fun setClubStatus(clubId: String, status: String) {
        launchMutation("Club status updated.") {
            repository.setClubStatus(clubId, status)
        }
    }

    fun adminDeleteClub(club: Club) {
        launchMutation("Removed club ${club.name}.") {
            repository.deleteClub(club.id)
        }
    }

    fun adminDeleteEvent(event: CampusEvent) {
        launchMutation("Removed event ${event.title}.") {
            repository.deleteEvent(event.id)
        }
    }

    fun updateMemberStatus(memberId: String, newStatus: String) {
        launchMutation("Member status updated.") {
            repository.setMemberStatus(memberId, newStatus)
        }
    }

    fun adminDeleteMember(memberId: String) {
        launchMutation("Member removed from roster.") {
            repository.deleteCampusMember(memberId)
        }
    }

    fun publishNotice(
        title: String,
        body: String,
        category: String,
        authorName: String,
        onSuccess: () -> Unit = {}
    ) {
        launchMutation("Campus notice broadcast live!", onSuccess) {
            repository.publishNotice(
                title = title,
                body = body,
                category = category,
                authorName = authorName,
                authorEmail = userEmail
            )
        }
    }

    fun deleteNotice(noticeId: String) {
        launchMutation("Campus notice removed.") {
            repository.deleteNotice(noticeId)
        }
    }

    fun addDelegatedAdmin(
        targetUid: String,
        targetEmail: String,
        label: String,
        onSuccess: () -> Unit = {}
    ) {
        launchMutation("Delegated admin added.", onSuccess) {
            repository.addDelegatedAdmin(targetUid, targetEmail, label)
        }
    }

    fun removeDelegatedAdmin(targetUid: String) {
        launchMutation("Admin access revoked.") {
            repository.removeDelegatedAdmin(targetUid)
        }
    }

    private fun launchMutation(
        successMessage: String,
        onSuccess: () -> Unit = {},
        block: suspend () -> Result<Unit>
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = block()
            _isMutating.value = false
            result.onSuccess {
                _snackbarEvents.tryEmit(successMessage)
                onSuccess()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(unwrapFirestoreMessage(err, "Operation failed"))
            }
        }
    }

    private fun <T> Flow<T>.toUiState(fallbackError: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, fallbackError, rootError)
                emit(UiState.Error(unwrapFirestoreMessage(rootError, fallbackError)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    private companion object {
        const val TAG = "CampusVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
