package com.example.data.repository

import android.content.Context
import com.example.data.model.AdminRecord
import com.example.data.model.CampusConstants
import com.example.data.model.CampusEvent
import com.example.data.model.CampusMember
import com.example.data.model.CampusNotice
import com.example.data.model.CampusTask
import com.example.data.model.Club
import com.example.data.model.ClubAnnouncement
import com.example.data.model.CoordinationTask
import com.example.data.model.StudentProfile
import com.example.data.remote.FirebaseMiddleware
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CampusRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(FirebaseMiddleware.getFirestore(context))

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in before accessing Firestore.")
    }

    // --- ADMIN DETECTION & ROSTER ---

    fun observeIsAdmin(userId: String, userEmail: String): Flow<Boolean> {
        if (FirebaseMiddleware.isBootstrapAdminEmail(userEmail)) {
            return flowOf(true)
        }
        return flow {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user admin check." }
            val docRef = db.collection("admins").document(uid)
            emitAll(
                docRef.snapshots()
                    .map { it.exists() }
                    .catch { emit(false) }
            )
        }
    }

    fun observeAdmins(): Flow<List<AdminRecord>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("admins")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(AdminRecord::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.email }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, "admins", uid)
                    throw error
                }
        )
    }

    suspend fun addDelegatedAdmin(
        targetUid: String,
        targetEmail: String,
        label: String
    ): Result<Unit> {
        var docPath = "admins"
        return try {
            val uid = requireUserId()
            val cleanTargetUid = targetUid.trim()
            val cleanEmail = targetEmail.trim()
            val cleanLabel = label.trim().ifBlank { "Co-Admin" }
            require(cleanTargetUid.matches(Regex("^[a-zA-Z0-9_\\-]{4,128}$"))) {
                "Enter a valid Firebase User UID."
            }
            require(cleanEmail.contains("@") && cleanEmail.length in 3..120) {
                "Enter a valid admin email."
            }
            require(cleanLabel.length in 2..60) { "Role label must be 2 to 60 characters." }

            val docRef = db.collection("admins").document(cleanTargetUid)
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "adminUid" to cleanTargetUid,
                    "email" to cleanEmail,
                    "label" to cleanLabel,
                    "addedBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun removeDelegatedAdmin(targetUid: String): Result<Unit> {
        val docPath = "admins/$targetUid"
        return try {
            requireUserId()
            require(targetUid.isNotBlank()) { "Admin UID required." }
            db.collection("admins").document(targetUid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- CAMPUS MEMBERS DIRECTORY (NO PASSWORDS STORED OR SHOWN) ---

    fun observeCampusMembers(): Flow<List<CampusMember>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("campus_members")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CampusMember::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.fullName }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, "campus_members", uid)
                    throw error
                }
        )
    }

    suspend fun setMemberStatus(memberId: String, status: String): Result<Unit> {
        val docPath = "campus_members/$memberId"
        return try {
            requireUserId()
            require(memberId.isNotBlank()) { "Member ID is required." }
            require(status in listOf("active", "pending", "rejected")) { "Invalid member status." }
            db.collection("campus_members").document(memberId).update(
                mapOf(
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCampusMember(memberId: String): Result<Unit> {
        val docPath = "campus_members/$memberId"
        return try {
            requireUserId()
            require(memberId.isNotBlank()) { "Member ID is required." }
            db.collection("campus_members").document(memberId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- CAMPUS NOTICES (ADMIN BROADCASTS) ---

    fun observeCampusNotices(): Flow<List<CampusNotice>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("notices")
                .whereEqualTo("visibility", "campus")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CampusNotice::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, "notices", uid)
                    throw error
                }
        )
    }

    suspend fun publishNotice(
        title: String,
        body: String,
        category: String,
        authorName: String,
        authorEmail: String
    ): Result<Unit> {
        var docPath = "notices"
        return try {
            requireUserId()
            val cleanTitle = title.trim()
            val cleanBody = body.trim()
            val cleanAuthor = authorName.trim().ifBlank { "Campus Admin" }
            val cleanEmail = authorEmail.trim().ifBlank { FirebaseMiddleware.ADMIN_EMAIL }

            require(cleanTitle.length in 3..100) { "Notice headline must be 3 to 100 characters." }
            require(cleanBody.length in 5..800) { "Notice body must be 5 to 800 characters." }
            require(category in CampusConstants.noticeCategories) { "Invalid notice category." }

            val docRef = db.collection("notices").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "title" to cleanTitle,
                    "body" to cleanBody,
                    "category" to category,
                    "authorName" to cleanAuthor,
                    "authorEmail" to cleanEmail,
                    "visibility" to "campus",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteNotice(noticeId: String): Result<Unit> {
        val docPath = "notices/$noticeId"
        return try {
            requireUserId()
            require(noticeId.isNotBlank()) { "Notice ID required." }
            db.collection("notices").document(noticeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- STUDENT PROFILE (SIGN-UP & PROFILE MANAGEMENT) ---

    fun observeStudentProfile(userId: String): Flow<StudentProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user profile observation." }
        val docRef = db.collection("users").document(uid)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(StudentProfile::class.java, ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.GET, docRef.path, uid)
                    throw error
                }
        )
    }

    suspend fun registerStudentProfile(
        fullName: String,
        email: String,
        rollNumber: String,
        department: String,
        academicYear: String,
        campusRole: String,
        bio: String,
        interests: List<String>
    ): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val cleanName = fullName.trim()
            val cleanEmail = email.trim()
            val cleanRoll = rollNumber.trim().uppercase()
            val cleanDept = department.trim()
            val cleanYear = academicYear.trim()
            val cleanBio = bio.trim()
            val cleanInterests = interests.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(6)

            require(cleanName.length in 2..80) { "Full name must be 2 to 80 characters." }
            require(cleanEmail.length in 3..120) { "Valid email is required." }
            require(cleanRoll.length in 2..32) { "Roll / Student ID must be 2 to 32 characters." }
            require(cleanDept.length in 2..60) { "Department must be 2 to 60 characters." }
            require(cleanYear.length in 2..32) { "Academic year is required." }
            require(campusRole in listOf("student", "coordinator")) { "Invalid role selected." }
            require(cleanBio.length <= 240) { "Bio must be 240 characters or less." }

            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val batch = db.batch()
            batch.set(
                docRef,
                mapOf(
                    "userId" to uid,
                    "fullName" to cleanName,
                    "email" to cleanEmail,
                    "rollNumber" to cleanRoll,
                    "department" to cleanDept,
                    "academicYear" to cleanYear,
                    "campusRole" to campusRole,
                    "bio" to cleanBio,
                    "interests" to cleanInterests,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("campus_members").document(uid),
                mapOf(
                    "memberUid" to uid,
                    "fullName" to cleanName,
                    "rollNumber" to cleanRoll,
                    "department" to cleanDept,
                    "academicYear" to cleanYear,
                    "campusRole" to campusRole,
                    "status" to "active",
                    "joinedClubsLabel" to "Campus Member",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateStudentProfile(
        fullName: String,
        rollNumber: String,
        department: String,
        academicYear: String,
        campusRole: String,
        bio: String,
        interests: List<String>
    ): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val cleanName = fullName.trim()
            val cleanRoll = rollNumber.trim().uppercase()
            val cleanDept = department.trim()
            val cleanYear = academicYear.trim()
            val cleanBio = bio.trim()
            val cleanInterests = interests.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(6)

            require(cleanName.length in 2..80) { "Full name must be 2 to 80 characters." }
            require(cleanRoll.length in 2..32) { "Roll / Student ID must be 2 to 32 characters." }
            require(cleanDept.length in 2..60) { "Department must be 2 to 60 characters." }
            require(cleanYear.length in 2..32) { "Academic year is required." }
            require(campusRole in listOf("student", "coordinator")) { "Invalid role selected." }
            require(cleanBio.length <= 240) { "Bio must be 240 characters or less." }

            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "fullName" to cleanName,
                    "rollNumber" to cleanRoll,
                    "department" to cleanDept,
                    "academicYear" to cleanYear,
                    "campusRole" to campusRole,
                    "bio" to cleanBio,
                    "interests" to cleanInterests,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            runCatching {
                db.collection("campus_members").document(uid).update(
                    mapOf(
                        "fullName" to cleanName,
                        "rollNumber" to cleanRoll,
                        "department" to cleanDept,
                        "academicYear" to cleanYear,
                        "campusRole" to campusRole,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- CAMPUS CLUBS & ADMIN MODERATION ---

    fun observeCampusClubs(): Flow<List<Club>> = flow {
        val uid = requireUserId()
        val query = db.collection("clubs").whereEqualTo("visibility", "campus")
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Club::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<Club> { it.verified }
                                .thenByDescending { it.memberCount }
                        )
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, "clubs", uid)
                    throw error
                }
        )
    }

    fun observeClubAnnouncements(clubId: String): Flow<List<ClubAnnouncement>> = flow {
        val uid = requireUserId()
        require(clubId.isNotBlank()) { "Club ID cannot be blank" }
        val path = "clubs/$clubId/announcements"
        val query = db.collection("clubs").document(clubId)
            .collection("announcements")
            .whereEqualTo("visibility", "campus")
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ClubAnnouncement::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun createClub(
        name: String,
        category: String,
        tagline: String,
        description: String,
        meetingSchedule: String,
        venue: String,
        ownerName: String
    ): Result<String> {
        var docPath = "clubs"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim()
            val cleanTagline = tagline.trim()
            val cleanDesc = description.trim()
            val cleanSchedule = meetingSchedule.trim()
            val cleanVenue = venue.trim()
            val cleanOwnerName = ownerName.trim().ifBlank { "Student Coordinator" }

            require(cleanName.length in 3..80) { "Club name must be 3 to 80 characters." }
            require(category in CampusConstants.clubCategories) { "Invalid club category." }
            require(cleanTagline.length in 3..120) { "Tagline must be 3 to 120 characters." }
            require(cleanDesc.length in 10..800) { "Description must be 10 to 800 characters." }
            require(cleanSchedule.length in 3..80) { "Meeting schedule must be 3 to 80 characters." }
            require(cleanVenue.length in 2..80) { "Venue must be 2 to 80 characters." }

            val bannerKey = CampusConstants.bannerKeyForCategory(category)

            val docRef = db.collection("clubs").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "name" to cleanName,
                    "category" to category,
                    "tagline" to cleanTagline,
                    "description" to cleanDesc,
                    "meetingSchedule" to cleanSchedule,
                    "venue" to cleanVenue,
                    "ownerId" to uid,
                    "ownerName" to cleanOwnerName,
                    "memberUids" to listOf(uid),
                    "memberCount" to 1L,
                    "visibility" to "campus",
                    "bannerKey" to bannerKey,
                    "verified" to false,
                    "clubStatus" to "active",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setClubVerified(clubId: String, verified: Boolean): Result<Unit> {
        val docPath = "clubs/$clubId"
        return try {
            requireUserId()
            require(clubId.isNotBlank()) { "Club ID is required." }
            db.collection("clubs").document(clubId).update(
                mapOf(
                    "verified" to verified,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setClubStatus(clubId: String, clubStatus: String): Result<Unit> {
        val docPath = "clubs/$clubId"
        return try {
            requireUserId()
            require(clubId.isNotBlank()) { "Club ID is required." }
            require(clubStatus in listOf("active", "suspended", "pending", "rejected")) { "Invalid club status." }
            db.collection("clubs").document(clubId).update(
                mapOf(
                    "clubStatus" to clubStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteClub(clubId: String): Result<Unit> {
        val docPath = "clubs/$clubId"
        return try {
            requireUserId()
            require(clubId.isNotBlank()) { "Club ID is required." }
            db.collection("clubs").document(clubId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleClubMembership(clubId: String): Result<Boolean> {
        val docPath = "clubs/$clubId"
        return try {
            val uid = requireUserId()
            require(clubId.isNotBlank()) { "Club ID is required." }
            val docRef = db.collection("clubs").document(clubId)
            val joinedNow = db.runTransaction { tx ->
                val snap = tx.get(docRef)
                val ownerId = snap.getString("ownerId") ?: ""
                val status = snap.getString("clubStatus") ?: "active"
                @Suppress("UNCHECKED_CAST")
                val currentMembers = (snap.get("memberUids") as? List<String>) ?: emptyList()
                val isAlreadyMember = uid in currentMembers
                if (isAlreadyMember) {
                    check(uid != ownerId) { "Club coordinator cannot leave their own club." }
                    val updated = currentMembers.filterNot { it == uid }
                    tx.update(
                        docRef,
                        mapOf(
                            "memberUids" to updated,
                            "memberCount" to updated.size.toLong(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    false
                } else {
                    check(status == "active") { "This club is currently ${CampusConstants.statusLabel(status)} by admin." }
                    check(currentMembers.size < 150) { "Club member capacity reached (150)." }
                    val updated = currentMembers + uid
                    tx.update(
                        docRef,
                        mapOf(
                            "memberUids" to updated,
                            "memberCount" to updated.size.toLong(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    true
                }
            }.await()
            Result.success(joinedNow)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun postClubAnnouncement(
        clubId: String,
        authorName: String,
        title: String,
        body: String
    ): Result<Unit> {
        var docPath = "clubs/$clubId/announcements"
        return try {
            val uid = requireUserId()
            require(clubId.isNotBlank()) { "Club ID is required." }
            val cleanTitle = title.trim()
            val cleanBody = body.trim()
            val cleanAuthor = authorName.trim().ifBlank { "Club Coordinator" }
            require(cleanTitle.length in 3..100) { "Announcement title must be 3 to 100 characters." }
            require(cleanBody.length in 5..600) { "Announcement details must be 5 to 600 characters." }

            val docRef = db.collection("clubs").document(clubId)
                .collection("announcements").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "clubId" to clubId,
                    "authorId" to uid,
                    "authorName" to cleanAuthor,
                    "title" to cleanTitle,
                    "body" to cleanBody,
                    "visibility" to "campus",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    // --- CAMPUS EVENTS & RSVP COORDINATION ---

    fun observeCampusEvents(): Flow<List<CampusEvent>> = flow {
        val uid = requireUserId()
        val query = db.collection("events").whereEqualTo("visibility", "campus")
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CampusEvent::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.eventEpochMillis }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, "events", uid)
                    throw error
                }
        )
    }

    suspend fun createEvent(
        clubId: String,
        clubName: String,
        title: String,
        category: String,
        description: String,
        venue: String,
        eventDateLabel: String,
        eventEpochMillis: Long,
        capacity: Long,
        status: String = "coming_soon"
    ): Result<String> {
        var docPath = "events"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            val cleanDesc = description.trim()
            val cleanVenue = venue.trim()
            val cleanDateLabel = eventDateLabel.trim()
            require(clubId.isNotBlank()) { "Select a hosting club." }
            require(clubName.trim().length in 3..80) { "Invalid club name." }
            require(cleanTitle.length in 3..100) { "Event title must be 3 to 100 characters." }
            require(category in CampusConstants.eventCategories) { "Invalid event category." }
            require(cleanDesc.length in 10..800) { "Description must be 10 to 800 characters." }
            require(cleanVenue.length in 2..80) { "Venue must be 2 to 80 characters." }
            require(cleanDateLabel.length in 3..60) { "Date & time label is required." }
            require(capacity in 5L..500L) { "Capacity must be between 5 and 500." }

            val bannerKey = CampusConstants.bannerKeyForCategory(category)
            val docRef = db.collection("events").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "clubId" to clubId,
                    "clubName" to clubName.trim(),
                    "creatorId" to uid,
                    "title" to cleanTitle,
                    "category" to category,
                    "bannerKey" to bannerKey,
                    "description" to cleanDesc,
                    "venue" to cleanVenue,
                    "eventDateLabel" to cleanDateLabel,
                    "eventEpochMillis" to eventEpochMillis,
                    "capacity" to capacity,
                    "rsvpUids" to emptyList<String>(),
                    "rsvpCount" to 0L,
                    "status" to status,
                    "visibility" to "campus",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleEventRsvp(eventId: String): Result<Boolean> {
        val docPath = "events/$eventId"
        return try {
            val uid = requireUserId()
            require(eventId.isNotBlank()) { "Event ID is required." }
            val docRef = db.collection("events").document(eventId)
            val rsvpedNow = db.runTransaction { tx ->
                val snap = tx.get(docRef)
                val status = snap.getString("status") ?: "coming_soon"
                check(status in listOf("coming_soon", "in_progress", "upcoming", "ongoing")) {
                    "RSVPs are closed for ${CampusConstants.statusLabel(status)} events."
                }
                val capacity = snap.getLong("capacity") ?: 50L
                @Suppress("UNCHECKED_CAST")
                val currentRsvps = (snap.get("rsvpUids") as? List<String>) ?: emptyList()
                val isRegistered = uid in currentRsvps
                if (isRegistered) {
                    val updated = currentRsvps.filterNot { it == uid }
                    tx.update(
                        docRef,
                        mapOf(
                            "rsvpUids" to updated,
                            "rsvpCount" to updated.size.toLong(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    false
                } else {
                    check(currentRsvps.size < capacity) { "This event has reached full capacity." }
                    val updated = currentRsvps + uid
                    tx.update(
                        docRef,
                        mapOf(
                            "rsvpUids" to updated,
                            "rsvpCount" to updated.size.toLong(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    true
                }
            }.await()
            Result.success(rsvpedNow)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateEventStatus(eventId: String, newStatus: String): Result<Unit> {
        val docPath = "events/$eventId"
        return try {
            requireUserId()
            require(eventId.isNotBlank()) { "Event ID is required." }
            require(newStatus in listOf("coming_soon", "in_progress", "completed", "rejected", "upcoming", "ongoing", "cancelled")) {
                "Invalid status."
            }
            db.collection("events").document(eventId).update(
                mapOf(
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteEvent(eventId: String): Result<Unit> {
        val docPath = "events/$eventId"
        return try {
            requireUserId()
            require(eventId.isNotBlank()) { "Event ID is required." }
            db.collection("events").document(eventId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- CAMPUS CATEGORY TASKS (CONTROLLED BY ADMIN PANEL) ---

    fun observeCampusTasks(): Flow<List<CampusTask>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("campus_tasks")
                .whereEqualTo("visibility", "campus")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CampusTask::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, "campus_tasks", uid)
                    throw error
                }
        )
    }

    suspend fun createCampusTask(
        clubId: String,
        clubName: String,
        category: String,
        title: String,
        description: String,
        assigneeName: String,
        dueLabel: String,
        priority: String
    ): Result<Unit> {
        var docPath = "campus_tasks"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            val cleanDesc = description.trim().ifBlank { "Club coordination milestone" }
            val cleanAssignee = assigneeName.trim().ifBlank { "Student Coordinator" }
            val cleanDue = dueLabel.trim()
            require(clubId.isNotBlank()) { "Select a club." }
            require(category in CampusConstants.clubCategories) { "Invalid category." }
            require(cleanTitle.length in 2..100) { "Task title must be 2 to 100 characters." }
            require(cleanDesc.length in 4..400) { "Description must be 4 to 400 characters." }
            require(cleanDue.length in 1..60) { "Due time is required." }
            require(priority in CampusConstants.taskPriorities) { "Invalid priority." }

            val docRef = db.collection("campus_tasks").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "creatorId" to uid,
                    "clubId" to clubId,
                    "clubName" to clubName.trim(),
                    "category" to category,
                    "bannerKey" to CampusConstants.bannerKeyForCategory(category),
                    "title" to cleanTitle,
                    "description" to cleanDesc,
                    "assigneeName" to cleanAssignee,
                    "dueLabel" to cleanDue,
                    "priority" to priority,
                    "status" to "coming_soon",
                    "visibility" to "campus",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateCampusTaskStatus(taskId: String, newStatus: String): Result<Unit> {
        val docPath = "campus_tasks/$taskId"
        return try {
            requireUserId()
            require(taskId.isNotBlank()) { "Task ID is required." }
            require(newStatus in CampusConstants.activityStatuses) { "Invalid task status." }
            db.collection("campus_tasks").document(taskId).update(
                mapOf(
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCampusTask(taskId: String): Result<Unit> {
        val docPath = "campus_tasks/$taskId"
        return try {
            requireUserId()
            require(taskId.isNotBlank()) { "Task ID is required." }
            db.collection("campus_tasks").document(taskId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- PERSONAL COORDINATION TASKS ---

    fun observeTasks(userId: String): Flow<List<CoordinationTask>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user task observation." }
        val path = "users/$uid/tasks"
        emitAll(
            db.collection("users").document(uid).collection("tasks")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CoordinationTask::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareBy<CoordinationTask> { it.completed }
                                .thenByDescending { it.createdAt?.seconds ?: 0L }
                        )
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun addCoordinationTask(
        title: String,
        clubName: String,
        dueLabel: String,
        priority: String
    ): Result<Unit> {
        var docPath = "users/unauthenticated/tasks"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            val cleanClub = clubName.trim()
            val cleanDue = dueLabel.trim()
            require(cleanTitle.length in 2..100) { "Task title must be 2 to 100 characters." }
            require(cleanClub.length in 2..80) { "Club name must be 2 to 80 characters." }
            require(cleanDue.length in 1..40) { "Due label is required." }
            require(priority in CampusConstants.taskPriorities) { "Invalid priority." }

            val docRef = db.collection("users").document(uid).collection("tasks").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "clubName" to cleanClub,
                    "dueLabel" to cleanDue,
                    "priority" to priority,
                    "completed" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleTaskCompleted(taskId: String, completed: Boolean): Result<Unit> {
        var docPath = "users/unauthenticated/tasks/$taskId"
        return try {
            val uid = requireUserId()
            require(taskId.isNotBlank()) { "Task ID is required." }
            val docRef = db.collection("users").document(uid).collection("tasks").document(taskId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "completed" to completed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCoordinationTask(taskId: String): Result<Unit> {
        var docPath = "users/unauthenticated/tasks/$taskId"
        return try {
            val uid = requireUserId()
            require(taskId.isNotBlank()) { "Task ID is required." }
            val docRef = db.collection("users").document(uid).collection("tasks").document(taskId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- COMPLETE CAMPUS STARTER SEEDING (6 MEMBERS + 7 CLUBS + 21 EVENTS + 14 TASKS) ---

    suspend fun seedIfEmpty(coordinatorName: String) {
        try {
            requireUserId()
            val hasClubs = !db.collection("clubs").limit(1).get().await().isEmpty
            val hasMembers = !db.collection("campus_members").limit(1).get().await().isEmpty
            val hasTasks = !db.collection("campus_tasks").limit(1).get().await().isEmpty
            if (!hasClubs || !hasMembers || !hasTasks) {
                seedStarterCampusDirectory(coordinatorName)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Non-fatal if background check fails before user action
        }
    }

    private data class SeedClub(
        val id: String,
        val name: String,
        val category: String,
        val tagline: String,
        val description: String,
        val schedule: String,
        val venue: String,
        val ownerName: String,
        val bannerKey: String,
        val verified: Boolean
    )

    private data class SeedEvent(
        val id: String,
        val clubId: String,
        val clubName: String,
        val category: String,
        val title: String,
        val desc: String,
        val venue: String,
        val dateLabel: String,
        val offsetDays: Long,
        val capacity: Long,
        val status: String
    )

    private data class SeedTask(
        val id: String,
        val clubId: String,
        val clubName: String,
        val category: String,
        val title: String,
        val desc: String,
        val assignee: String,
        val due: String,
        val priority: String,
        val status: String
    )

    suspend fun seedStarterCampusDirectory(coordinatorName: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            val fallbackOwner = coordinatorName.trim().ifBlank { "Campus Coordinator" }
            val nowMillis = System.currentTimeMillis()

            // 6 Pre-populated Students / Coordinators (ZERO passwords!)
            val seedMembers = listOf(
                listOf("seed_member_1", "Aarav Sharma", "24CSE104", "Computer Science", "3rd Year", "coordinator", "active", "Developer & Open Source Society"),
                listOf("seed_member_2", "Priya Verma", "24MUS208", "Design & Media", "2nd Year", "coordinator", "active", "Campus Harmony & Acoustic Club"),
                listOf("seed_member_3", "Rohan Kulkarni", "24MEC311", "Mechanical Engg", "4th Year", "coordinator", "active", "Robotics & Autonomous Lab"),
                listOf("seed_member_4", "Kabir Singh", "24SPT112", "Business & Mgmt", "3rd Year", "coordinator", "active", "Athletics & Varsity Sports Union"),
                listOf("seed_member_5", "Ananya Iyer", "25CSE019", "Computer Science", "1st Year", "student", "active", "Fine Arts & Photography Guild, Music"),
                listOf("seed_member_6", "Meera Nair", "25LIT088", "Civil & Architecture", "2nd Year", "student", "pending", "Debate & Literary Chronicle")
            )

            // All 7 Categories with Distinct Artwork
            val clubs = listOf(
                SeedClub("starter_tech_club", "Developer & Open Source Society", "Tech", "Mobile engineering jams, cloud labs & coding sprints", "Weekly engineering workshops, open-source sprint teams, and campus software builds.", "Fridays • 4:30 PM", "CS Seminar Hall 301", "Aarav Sharma", "tech", true),
                SeedClub("starter_music_club", "Campus Harmony & Acoustic Club", "Music", "Live acoustic nights, indie bands & studio jam sessions", "Vocal ensembles, guitar & keyboard workshops, sound production, and campus fest concerts.", "Tuesdays • 6:30 PM", "Music Studio Room 12", "Priya Verma", "music", true),
                SeedClub("starter_sports_club", "Athletics & Varsity Sports Union", "Sports", "Inter-college tournaments, basketball leagues & fitness", "Organizing basketball, cricket, badminton, and annual campus athletics meets.", "Daily • 5:30 PM", "Central Sports Complex", "Kabir Singh", "sports", true),
                SeedClub("starter_robotics_club", "Robotics & Autonomous Lab", "Robotics", "Mars rovers, FPV drones & embedded vision prototypes", "Hands-on ROS2, PCB design, autonomous bots, and inter-university robotics cups.", "Wednesdays • 5:30 PM", "Innovation Lab B2", "Rohan Kulkarni", "robotics", true),
                SeedClub("starter_arts_club", "Fine Arts & Photography Guild", "Arts", "Campus gallery nights, sketching & film photography", "Visual arts exhibitions, mural painting, portrait studio labs, and zine printmaking.", "Thursdays • 5:00 PM", "Arts Studio 104", "Ananya Iyer", "arts", false),
                SeedClub("starter_literary_club", "Debate & Literary Chronicle", "Literary", "Parliamentary debates, MUN & campus editorial journal", "Public speaking bootcamps, poetry open mics, and publishing the semester campus chronicle.", "Mondays • 4:00 PM", "Library Heritage Room", "Meera Nair", "literary", true),
                SeedClub("starter_community_club", "Eco & Civic Impact Network", "Community", "Zero-waste drives, STEM outreach & campus green fair", "Coordinating sustainability campaigns, weekend teaching drives, and social innovation fairs.", "Saturdays • 10:30 AM", "Central Quad Pavilion", fallbackOwner, "community", false)
            )

            // 3 Events per Category (21 Events total across coming_soon, in_progress, completed, rejected)
            val events = listOf(
                // Tech
                SeedEvent("evt_tech_1", "starter_tech_club", "Developer & Open Source Society", "Tech", "Winter Android Buildathon", "24-hour mobile app sprint building real campus productivity tools.", "Main Auditorium", "Sat, Dec 20 • 9:30 AM", 2, 120, "coming_soon"),
                SeedEvent("evt_tech_2", "starter_tech_club", "Developer & Open Source Society", "Tech", "Kotlin & Cloud Architecture Lab", "Live workshop deploying Compose apps with Firestore security rules.", "CS Block Lab 2", "Today • 4:00 PM", 0, 60, "in_progress"),
                SeedEvent("evt_tech_3", "starter_tech_club", "Developer & Open Source Society", "Tech", "Open Source Contribution Day", "Freshers pull-request marathon across university repositories.", "CS Seminar Hall", "Last Week", -5, 80, "completed"),
                // Music
                SeedEvent("evt_music_1", "starter_music_club", "Campus Harmony & Acoustic Club", "Music", "Twilight Acoustic Jam Night", "Unplugged vocal and guitar showcase under the amphitheatre lights.", "Central Amphitheatre", "Sun, Dec 21 • 6:30 PM", 3, 150, "coming_soon"),
                SeedEvent("evt_music_2", "starter_music_club", "Campus Harmony & Acoustic Club", "Music", "Battle of the Bands Auditions", "Live band screening round for the annual spring music festival.", "Student Center Stage", "Today • 5:30 PM", 0, 90, "in_progress"),
                SeedEvent("evt_music_3", "starter_music_club", "Campus Harmony & Acoustic Club", "Music", "Lo-Fi Synth & Mixing Workshop", "Hands-on DAW production and live looping demo for beginners.", "Music Studio Room 12", "Last Month", -12, 40, "completed"),
                // Sports
                SeedEvent("evt_sports_1", "starter_sports_club", "Athletics & Varsity Sports Union", "Sports", "Inter-Department Basketball Cup", "Knockout 5v5 tournament across all engineering & design branches.", "Main Basketball Court", "Mon, Dec 22 • 4:30 PM", 4, 200, "coming_soon"),
                SeedEvent("evt_sports_2", "starter_sports_club", "Athletics & Varsity Sports Union", "Sports", "Campus Night Cricket League", "Floodlight 8-over league qualifiers running through this week.", "University Cricket Ground", "Ongoing • 7:00 PM", 0, 180, "in_progress"),
                SeedEvent("evt_sports_3", "starter_sports_club", "Athletics & Varsity Sports Union", "Sports", "Morning 5K Campus Marathon", "Annual fitness run across the academic loop with hydration booths.", "North Gate Track", "Last Sunday", -4, 300, "completed"),
                // Robotics
                SeedEvent("evt_robotics_1", "starter_robotics_club", "Robotics & Autonomous Lab", "Robotics", "RoboWars & Rover Obstacle Run", "Custom combat bots and autonomous line-follower track challenge.", "Tech Park Arena", "Tue, Dec 23 • 2:00 PM", 5, 110, "coming_soon"),
                SeedEvent("evt_robotics_2", "starter_robotics_club", "Robotics & Autonomous Lab", "Robotics", "Autonomous Drone Calibration", "Indoor PID tuning and LiDAR navigation trials in the robotics bay.", "Innovation Lab B2", "Today • 3:30 PM", 0, 45, "in_progress"),
                SeedEvent("evt_robotics_3", "starter_robotics_club", "Robotics & Autonomous Lab", "Robotics", "Midnight Drone Night Show", "Cancelled due to heavy wind advisory; awaiting reschedule.", "Central Quad", "Pending Review", 8, 120, "rejected"),
                // Arts
                SeedEvent("evt_arts_1", "starter_arts_club", "Fine Arts & Photography Guild", "Arts", "Campus Winter Art Exhibition", "Student oil paintings, charcoal sketches, and street photography gallery.", "Exhibition Hall A", "Wed, Dec 24 • 11:00 AM", 6, 95, "coming_soon"),
                SeedEvent("evt_arts_2", "starter_arts_club", "Fine Arts & Photography Guild", "Arts", "Quad Mural Painting Sprint", "Collaborative wall mural project brightening the student center entrance.", "Student Center Wall", "Today • 2:00 PM", 0, 35, "in_progress"),
                SeedEvent("evt_arts_3", "starter_arts_club", "Fine Arts & Photography Guild", "Arts", "35mm Street Photo Walk", "Golden-hour campus architecture and candid portrait photography walk.", "Heritage Gate", "Last Friday", -6, 30, "completed"),
                // Literary
                SeedEvent("evt_lit_1", "starter_literary_club", "Debate & Literary Chronicle", "Literary", "Parliamentary Debate Nationals", "Asian Parliamentary style inter-college debate quarterfinals.", "Library Heritage Room", "Thu, Dec 25 • 10:00 AM", 7, 70, "coming_soon"),
                SeedEvent("evt_lit_2", "starter_literary_club", "Debate & Literary Chronicle", "Literary", "Winter Magazine Editorial Review", "Final layout proofing and poetry curation for issue #14.", "Seminar Room 204", "Today • 4:15 PM", 0, 25, "in_progress"),
                SeedEvent("evt_lit_3", "starter_literary_club", "Debate & Literary Chronicle", "Literary", "Midnight Rooftop Slam Poetry", "Rejected by safety committee for late rooftop access.", "Library Terrace", "Hold", 9, 50, "rejected"),
                // Community
                SeedEvent("evt_comm_1", "starter_community_club", "Eco & Civic Impact Network", "Community", "Green Campus Sustainability Fair", "Zero-waste student stalls, e-waste recycling, and plant swaps.", "Central Quad Pavilion", "Fri, Dec 26 • 10:30 AM", 8, 250, "coming_soon"),
                SeedEvent("evt_comm_2", "starter_community_club", "Eco & Civic Impact Network", "Community", "Weekend STEM School Outreach", "Volunteers preparing science kits for local high school students.", "Community Hall", "Today • 1:00 PM", 0, 50, "in_progress"),
                SeedEvent("evt_comm_3", "starter_community_club", "Eco & Civic Impact Network", "Community", "Campus Solar Tree Plantation", "Planted 65 native saplings along the south hostel boulevard.", "South Hostel Lawn", "Last Week", -8, 100, "completed")
            )

            // 2 Tasks per Category (14 Tasks across all 7 categories with mixed statuses)
            val tasks = listOf(
                SeedTask("task_tech_1", "starter_tech_club", "Developer & Open Source Society", "Tech", "Configure Wi-Fi Voucher Pool", "Coordinate IT helpdesk for 120 hackathon guest credentials.", "Aarav Sharma", "Tomorrow • 5 PM", "high", "in_progress"),
                SeedTask("task_tech_2", "starter_tech_club", "Developer & Open Source Society", "Tech", "Publish Starter API Docs", "Upload Firebase & Kotlin setup checklist for fresher teams.", "Aarav Sharma", "Done", "medium", "completed"),
                SeedTask("task_music_1", "starter_music_club", "Campus Harmony & Acoustic Club", "Music", "Test Acoustic PA & Microphones", "Verify condenser mics, stage monitors, and mixer channels.", "Priya Verma", "Sat • 4 PM", "high", "in_progress"),
                SeedTask("task_music_2", "starter_music_club", "Campus Harmony & Acoustic Club", "Music", "Book Amphitheatre Sound Rig", "Reserve wireless mics and lighting truss for acoustic night.", "Priya Verma", "Next Week", "medium", "coming_soon"),
                SeedTask("task_sports_1", "starter_sports_club", "Athletics & Varsity Sports Union", "Sports", "Approve Referee & First-Aid Kit", "Confirm sports clinic nurse and match referee roster.", "Kabir Singh", "Fri • 3 PM", "high", "in_progress"),
                SeedTask("task_sports_2", "starter_sports_club", "Athletics & Varsity Sports Union", "Sports", "Distribute Varsity Jerseys", "Handed out numbered kits to all 8 branch teams.", "Kabir Singh", "Done", "low", "completed"),
                SeedTask("task_robotics_1", "starter_robotics_club", "Robotics & Autonomous Lab", "Robotics", "Order LiPo Battery Safe Bags", "Safety storage pouches for rover & drone battery charging.", "Rohan Kulkarni", "Mon • 2 PM", "high", "coming_soon"),
                SeedTask("task_robotics_2", "starter_robotics_club", "Robotics & Autonomous Lab", "Robotics", "Outdoor Night Pyrotechnics Permit", "Rejected due to campus fire safety policy.", "Rohan Kulkarni", "Closed", "high", "rejected"),
                SeedTask("task_arts_1", "starter_arts_club", "Fine Arts & Photography Guild", "Arts", "Set Up Gallery Display Easels", "Arrange 24 wooden easels and spot lamps in Hall A.", "Ananya Iyer", "Tue • 11 AM", "medium", "coming_soon"),
                SeedTask("task_arts_2", "starter_arts_club", "Fine Arts & Photography Guild", "Arts", "Restock Acrylic & Canvas Kits", "Purchased 40 primed canvases and brushes for mural sprint.", "Ananya Iyer", "Done", "low", "completed"),
                SeedTask("task_lit_1", "starter_literary_club", "Debate & Literary Chronicle", "Literary", "Finalize Debate Motion Packets", "Prepare 6 balanced adjudication motions for quarterfinals.", "Meera Nair", "Wed • 6 PM", "medium", "in_progress"),
                SeedTask("task_lit_2", "starter_literary_club", "Debate & Literary Chronicle", "Literary", "Print 200 Chronicle Booklets", "Send final PDF to campus press for issue #14.", "Meera Nair", "Next Fri", "low", "coming_soon"),
                SeedTask("task_comm_1", "starter_community_club", "Eco & Civic Impact Network", "Community", "Set Up E-Waste Drop Bins", "Install 6 labeled recycling stations across hostel blocks.", fallbackOwner, "Done", "medium", "completed"),
                SeedTask("task_comm_2", "starter_community_club", "Eco & Civic Impact Network", "Community", "Single-Use Plastic Stall Request", "Rejected — all fest stalls must use compostable packaging.", fallbackOwner, "Closed", "low", "rejected")
            )

            val batch = db.batch()
            var writeCount = 0

            for (m in seedMembers) {
                val ref = db.collection("campus_members").document(m[0])
                if (!ref.get().await().exists()) {
                    batch.set(
                        ref,
                        mapOf(
                            "memberUid" to m[0],
                            "fullName" to m[1],
                            "rollNumber" to m[2],
                            "department" to m[3],
                            "academicYear" to m[4],
                            "campusRole" to m[5],
                            "status" to m[6],
                            "joinedClubsLabel" to m[7],
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    writeCount++
                }
            }

            for (club in clubs) {
                val ref = db.collection("clubs").document(club.id)
                if (!ref.get().await().exists()) {
                    batch.set(
                        ref,
                        mapOf(
                            "name" to club.name,
                            "category" to club.category,
                            "tagline" to club.tagline,
                            "description" to club.description,
                            "meetingSchedule" to club.schedule,
                            "venue" to club.venue,
                            "ownerId" to uid,
                            "ownerName" to club.ownerName,
                            "memberUids" to listOf(uid),
                            "memberCount" to 1L,
                            "visibility" to "campus",
                            "bannerKey" to club.bannerKey,
                            "verified" to club.verified,
                            "clubStatus" to "active",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    writeCount++
                }
            }

            for (evt in events) {
                val ref = db.collection("events").document(evt.id)
                if (!ref.get().await().exists()) {
                    batch.set(
                        ref,
                        mapOf(
                            "clubId" to evt.clubId,
                            "clubName" to evt.clubName,
                            "creatorId" to uid,
                            "title" to evt.title,
                            "category" to evt.category,
                            "bannerKey" to CampusConstants.bannerKeyForCategory(evt.category),
                            "description" to evt.desc,
                            "venue" to evt.venue,
                            "eventDateLabel" to evt.dateLabel,
                            "eventEpochMillis" to (nowMillis + evt.offsetDays * 86_400_000L),
                            "capacity" to evt.capacity,
                            "rsvpUids" to if (evt.status == "in_progress") listOf(uid) else emptyList(),
                            "rsvpCount" to if (evt.status == "in_progress") 1L else 0L,
                            "status" to evt.status,
                            "visibility" to "campus",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    writeCount++
                }
            }

            for (t in tasks) {
                val ref = db.collection("campus_tasks").document(t.id)
                if (!ref.get().await().exists()) {
                    batch.set(
                        ref,
                        mapOf(
                            "creatorId" to uid,
                            "clubId" to t.clubId,
                            "clubName" to t.clubName,
                            "category" to t.category,
                            "bannerKey" to CampusConstants.bannerKeyForCategory(t.category),
                            "title" to t.title,
                            "description" to t.desc,
                            "assigneeName" to t.assignee,
                            "dueLabel" to t.due,
                            "priority" to t.priority,
                            "status" to t.status,
                            "visibility" to "campus",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    writeCount++
                }
            }

            if (writeCount > 0) {
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "campus_seed")
            Result.failure(e)
        }
    }

    private fun logStreamErrorIfActive(
        error: Throwable,
        operationType: OperationType,
        path: String,
        uid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }
}
