package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class PrayerMethod(val id: String, val label: String, val fajrAngle: Double, val ishaAngle: Double, val ishaFixedMinutes: Int? = null) {
    ISNA("ISNA", "ISNA (North America)", 15.0, 15.0),
    MWL("MWL", "Muslim World League", 18.0, 17.0),
    EGYPT("EGYPT", "Egyptian Authority", 19.5, 17.5),
    UMM_AL_QURA("UMM_AL_QURA", "Umm al-Qura", 18.5, 0.0, 90);

    companion object {
        fun fromId(raw: String): PrayerMethod = entries.firstOrNull { it.id == raw } ?: ISNA
    }
}

enum class PrayerName(val displayName: String, val arabicName: String, val notifyByDefault: Boolean) {
    FAJR("Fajr", "الفجر", true),
    SUNRISE("Sunrise", "الشروق", false),
    DHUHR("Dhuhr", "الظهر", true),
    ASR("Asr", "العصر", true),
    MAGHRIB("Maghrib", "المغرب", true),
    ISHA("Isha", "العشاء", true)
}

data class PrayerTimeEntry(
    val prayer: PrayerName,
    val formattedTime: String,
    val epochMillis: Long,
    val passed: Boolean,
    val nextPrayer: Boolean
)

data class DailyPrayerSchedule(
    val locationLabel: String,
    val coordinatesLabel: String,
    val hijriDate: String,
    val gregorianDate: String,
    val qiblaBearingDegrees: Double,
    val method: PrayerMethod,
    val entries: List<PrayerTimeEntry>,
    val nextEntry: PrayerTimeEntry
)

data class LeaderContact(
    val id: String,
    val name: String,
    val title: String,
    val organization: String,
    val area: String,
    val phone: String,
    val email: String,
    val website: String,
    val availability: String,
    val focusAreas: List<String>
)

@Keep
@IgnoreExtraProperties
data class CommunityProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val visibility: String = "community",
    val displayName: String = "",
    val communityRole: String = "Member",
    val area: String = "Fulton, MO",
    val profession: String = "",
    val bio: String = "",
    val interests: List<String> = emptyList(),
    val acceptingDms: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PrivateSettings(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val phone: String = "",
    val notifyPrayers: Boolean = true,
    val notifyEvents: Boolean = true,
    val prayerMethod: String = "ISNA",
    val asrHanafi: Boolean = false,
    val leadMinutes: Long = 10L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val title: String = "",
    val roomType: String = "community",
    val description: String = "",
    val memberUids: List<String> = emptyList(),
    val memberNames: List<String> = emptyList(),
    val creatorId: String = "",
    val lastMessageText: String = "",
    val lastSenderId: String = "",
    val lastSenderName: String = "",
    @ServerTimestamp val lastMessageAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val roomType: String = "community",
    val memberUids: List<String> = emptyList(),
    val senderId: String = "",
    val senderName: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ForumPost(
    @DocumentId val id: String = "",
    val visibility: String = "community",
    val authorId: String = "",
    val authorName: String = "",
    val authorRole: String = "Member",
    val category: String = "General",
    val title: String = "",
    val body: String = "",
    val likeCount: Long = 0L,
    val replyCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ForumReply(
    @DocumentId val id: String = "",
    val postId: String = "",
    val visibility: String = "community",
    val authorId: String = "",
    val authorName: String = "",
    val authorRole: String = "Member",
    val body: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CommunityEvent(
    @DocumentId val id: String = "",
    val visibility: String = "community",
    val creatorId: String = "",
    val creatorName: String = "",
    val title: String = "",
    val category: String = "Community",
    val location: String = "",
    val eventDateText: String = "",
    val eventTimeText: String = "",
    val eventEpochMillis: Long = 0L,
    val description: String = "",
    val rsvpCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DirectoryPlace(
    @DocumentId val id: String = "",
    val visibility: String = "community",
    val creatorId: String = "",
    val name: String = "",
    val placeType: String = "restaurant",
    val halalTag: String = "Halal Options",
    val area: String = "Fulton, MO",
    val address: String = "",
    val phone: String = "",
    val website: String = "",
    val hours: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CharityProject(
    @DocumentId val id: String = "",
    val visibility: String = "community",
    val creatorId: String = "",
    val title: String = "",
    val organizer: String = "",
    val category: String = "Local Relief",
    val summary: String = "",
    val goalCents: Long = 100000L,
    val pledgedCents: Long = 0L,
    val pledgeCount: Long = 0L,
    val contactPhone: String = "",
    val contactEmail: String = "",
    val officialUrl: String = "",
    val status: String = "active",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CharityPledge(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectId: String = "",
    val projectTitle: String = "",
    val amountCents: Long = 0L,
    val note: String = "",
    val anonymous: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class RoomTemplate(
    val id: String,
    val title: String,
    val description: String,
    val welcomeMessage: String
)

data class EventTemplate(
    val id: String,
    val title: String,
    val category: String,
    val location: String,
    val daysFromNow: Int,
    val hour: Int,
    val minute: Int,
    val description: String
)

data class CharityTemplate(
    val id: String,
    val title: String,
    val organizer: String,
    val category: String,
    val summary: String,
    val goalCents: Long,
    val contactPhone: String,
    val contactEmail: String,
    val officialUrl: String
)

data class ForumTemplate(
    val id: String,
    val category: String,
    val title: String,
    val body: String
)
