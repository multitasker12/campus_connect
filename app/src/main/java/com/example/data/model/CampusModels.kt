package com.example.data.model

import androidx.annotation.Keep
import com.example.data.remote.FirebaseMiddleware
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class StudentProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val email: String = "",
    val rollNumber: String = "",
    val department: String = "",
    val academicYear: String = "",
    val campusRole: String = "student",
    val bio: String = "",
    val interests: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CampusMember(
    @DocumentId val id: String = "",
    val memberUid: String = "",
    val fullName: String = "",
    val rollNumber: String = "",
    val department: String = "",
    val academicYear: String = "",
    val campusRole: String = "student",
    val status: String = "active", // active, pending, rejected
    val joinedClubsLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminRecord(
    @DocumentId val id: String = "",
    val adminUid: String = "",
    val email: String = "",
    val label: String = "Co-Admin",
    val addedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CampusNotice(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = "General",
    val authorName: String = "",
    val authorEmail: String = "",
    val visibility: String = "campus",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CoordinationTask(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val clubName: String = "",
    val dueLabel: String = "",
    val priority: String = "medium",
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CampusTask(
    @DocumentId val id: String = "",
    val creatorId: String = "",
    val clubId: String = "",
    val clubName: String = "",
    val category: String = "Tech",
    val bannerKey: String = "tech",
    val title: String = "",
    val description: String = "",
    val assigneeName: String = "",
    val dueLabel: String = "",
    val priority: String = "medium", // low, medium, high
    val status: String = "coming_soon", // coming_soon, in_progress, completed, rejected
    val visibility: String = "campus",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Club(
    @DocumentId val id: String = "",
    val name: String = "",
    val category: String = "Tech",
    val tagline: String = "",
    val description: String = "",
    val meetingSchedule: String = "",
    val venue: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val memberUids: List<String> = emptyList(),
    val memberCount: Long = 0L,
    val visibility: String = "campus",
    val bannerKey: String = "tech",
    val verified: Boolean = false,
    val clubStatus: String = "active", // active, suspended, pending, rejected
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ClubAnnouncement(
    @DocumentId val id: String = "",
    val clubId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val title: String = "",
    val body: String = "",
    val visibility: String = "campus",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CampusEvent(
    @DocumentId val id: String = "",
    val clubId: String = "",
    val clubName: String = "",
    val creatorId: String = "",
    val title: String = "",
    val category: String = "Tech",
    val bannerKey: String = "tech",
    val description: String = "",
    val venue: String = "",
    val eventDateLabel: String = "",
    val eventEpochMillis: Long = 0L,
    val capacity: Long = 50L,
    val rsvpUids: List<String> = emptyList(),
    val rsvpCount: Long = 0L,
    val status: String = "coming_soon", // coming_soon, in_progress, completed, rejected
    val visibility: String = "campus",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object CampusConstants {
    const val BOOTSTRAP_ADMIN_EMAIL = FirebaseMiddleware.ADMIN_EMAIL
    val clubCategories = listOf("Tech", "Music", "Sports", "Robotics", "Arts", "Literary", "Community")
    val eventCategories = listOf("Tech", "Music", "Sports", "Robotics", "Arts", "Literary", "Community", "Workshop", "Hackathon", "Cultural", "Seminar")
    val noticeCategories = listOf("General", "Academic", "Fest", "Urgent")
    val activityStatuses = listOf("coming_soon", "in_progress", "completed", "rejected")
    val departments = listOf(
        "Computer Science",
        "Electronics & ECE",
        "Mechanical Engg",
        "Civil & Architecture",
        "Design & Media",
        "Business & Mgmt",
        "Biotechnology"
    )
    val academicYears = listOf("1st Year", "2nd Year", "3rd Year", "4th Year", "Postgraduate")
    val taskPriorities = listOf("low", "medium", "high")
    val interestSuggestions = listOf("Music", "Sports", "Robotics", "AI & ML", "Web & Mobile", "Design", "Photography", "Debate", "Volunteering")

    fun bannerKeyForCategory(category: String): String = when (category) {
        "Music" -> "music"
        "Sports" -> "sports"
        "Robotics" -> "robotics"
        "Arts", "Cultural" -> "arts"
        "Literary", "Seminar" -> "literary"
        "Community" -> "community"
        else -> "tech"
    }

    fun statusLabel(status: String): String = when (status) {
        "coming_soon", "upcoming" -> "Coming Soon"
        "in_progress", "ongoing" -> "In Process"
        "completed" -> "Completed"
        "rejected", "cancelled" -> "Rejected"
        "suspended" -> "Suspended"
        "pending" -> "Pending"
        "active" -> "Active"
        else -> status.replaceFirstChar { it.uppercase() }
    }
}
