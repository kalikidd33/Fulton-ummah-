package com.example.data

import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

class FultonRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    private val fultonTz: TimeZone = TimeZone.getTimeZone("America/Chicago")

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to continue.")

    private fun logAndRethrowIfNeeded(error: Throwable, op: OperationType, path: String, expectedUid: String?) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val target = firestoreError ?: error
        if (expectedUid == null || auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(target, op, path)
        }
    }

    // --- INITIAL BOOTSTRAP & SEEDING ---

    suspend fun ensureUserProfileExists(
        userId: String,
        displayName: String,
        email: String
    ): Result<Unit> {
        val profilePath = "community_profiles/$userId"
        val settingsPath = "users/$userId/private/settings"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val safeName = displayName.trim().ifBlank { "Fulton Neighbor" }.take(60)
            val profileRef = db.collection("community_profiles").document(userId)
            if (!profileRef.get().await().exists()) {
                profileRef.set(
                    mapOf(
                        "userId" to userId,
                        "visibility" to "community",
                        "displayName" to safeName,
                        "communityRole" to "Member",
                        "area" to "Fulton, MO",
                        "profession" to "",
                        "bio" to "Assalamu Alaikum! Happy to connect with neighbors across Fulton and Mid-Missouri.",
                        "interests" to listOf("Family Meetups"),
                        "acceptingDms" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            val settingsRef = db.collection("users").document(userId)
                .collection("private").document("settings")
            if (!settingsRef.get().await().exists()) {
                settingsRef.set(
                    mapOf(
                        "userId" to userId,
                        "email" to email.take(160),
                        "phone" to "",
                        "notifyPrayers" to true,
                        "notifyEvents" to true,
                        "prayerMethod" to PrayerMethod.ISNA.id,
                        "asrHanafi" to false,
                        "leadMinutes" to 10L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "$profilePath | $settingsPath")
            Result.failure(e)
        }
    }

    suspend fun ensureCommunitySeeded(userId: String, displayName: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val senderName = displayName.trim().ifBlank { "Fulton Neighbor" }.take(80)

            // 1. Seed community chat rooms if empty
            val existingRooms = db.collection("conversations")
                .whereEqualTo("roomType", "community")
                .limit(1)
                .get()
                .await()
            if (existingRooms.isEmpty) {
                val batch = db.batch()
                SeedData.defaultRoomTemplates.forEach { room ->
                    val roomRef = db.collection("conversations").document(room.id)
                    batch.set(
                        roomRef,
                        mapOf(
                            "title" to room.title,
                            "roomType" to "community",
                            "description" to room.description,
                            "memberUids" to emptyList<String>(),
                            "memberNames" to emptyList<String>(),
                            "creatorId" to uid,
                            "lastMessageText" to room.welcomeMessage,
                            "lastSenderId" to uid,
                            "lastSenderName" to senderName,
                            "lastMessageAt" to FieldValue.serverTimestamp(),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()

                val msgBatch = db.batch()
                SeedData.defaultRoomTemplates.forEach { room ->
                    val msgRef = db.collection("conversations")
                        .document(room.id)
                        .collection("messages")
                        .document("welcome_1")
                    msgBatch.set(
                        msgRef,
                        mapOf(
                            "conversationId" to room.id,
                            "roomType" to "community",
                            "memberUids" to emptyList<String>(),
                            "senderId" to uid,
                            "senderName" to senderName,
                            "text" to room.welcomeMessage,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                msgBatch.commit().await()
            }

            // 2. Seed starter forum discussions if empty
            val existingPosts = db.collection("forum_posts")
                .whereEqualTo("visibility", "community")
                .limit(1)
                .get()
                .await()
            if (existingPosts.isEmpty) {
                val batch = db.batch()
                SeedData.defaultForumTemplates.forEach { post ->
                    batch.set(
                        db.collection("forum_posts").document(post.id),
                        mapOf(
                            "visibility" to "community",
                            "authorId" to uid,
                            "authorName" to senderName,
                            "authorRole" to "Organizer",
                            "category" to post.category,
                            "title" to post.title,
                            "body" to post.body,
                            "likeCount" to 0L,
                            "replyCount" to 0L,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }

            // 3. Seed upcoming Fulton events if empty
            val existingEvents = db.collection("community_events")
                .whereEqualTo("visibility", "community")
                .limit(1)
                .get()
                .await()
            if (existingEvents.isEmpty) {
                val dateFmt = SimpleDateFormat("EEE, MMM d", Locale.US).apply { timeZone = fultonTz }
                val timeFmt = SimpleDateFormat("h:mm a", Locale.US).apply { timeZone = fultonTz }
                val batch = db.batch()
                SeedData.defaultEventTemplates.forEach { evt ->
                    val cal = Calendar.getInstance(fultonTz).apply {
                        add(Calendar.DAY_OF_YEAR, evt.daysFromNow)
                        set(Calendar.HOUR_OF_DAY, evt.hour)
                        set(Calendar.MINUTE, evt.minute)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    batch.set(
                        db.collection("community_events").document(evt.id),
                        mapOf(
                            "visibility" to "community",
                            "creatorId" to uid,
                            "creatorName" to senderName,
                            "title" to evt.title,
                            "category" to evt.category,
                            "location" to evt.location,
                            "eventDateText" to dateFmt.format(cal.time),
                            "eventTimeText" to timeFmt.format(cal.time),
                            "eventEpochMillis" to cal.timeInMillis,
                            "description" to evt.description,
                            "rsvpCount" to 0L,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }

            // 4. Seed local charity projects if empty
            val existingCharities = db.collection("charity_projects")
                .whereEqualTo("visibility", "community")
                .limit(1)
                .get()
                .await()
            if (existingCharities.isEmpty) {
                val batch = db.batch()
                SeedData.defaultCharityTemplates.forEach { project ->
                    batch.set(
                        db.collection("charity_projects").document(project.id),
                        mapOf(
                            "visibility" to "community",
                            "creatorId" to uid,
                            "title" to project.title,
                            "organizer" to project.organizer,
                            "category" to project.category,
                            "summary" to project.summary,
                            "goalCents" to project.goalCents,
                            "pledgedCents" to 0L,
                            "pledgeCount" to 0L,
                            "contactPhone" to project.contactPhone,
                            "contactEmail" to project.contactEmail,
                            "officialUrl" to project.officialUrl,
                            "status" to "active",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "community_seed")
            Result.failure(e)
        }
    }

    // --- PROFILES & PRIVATE SETTINGS ---

    fun observeCommunityProfiles(userId: String): Flow<List<CommunityProfile>> =
        db.collection("community_profiles")
            .whereEqualTo("visibility", "community")
            .snapshots()
            .map { snap ->
                snap.toObjects(CommunityProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.displayName.lowercase(Locale.US) }
            }
            .catch { error ->
                logAndRethrowIfNeeded(error, OperationType.LIST, "community_profiles", userId)
                throw error
            }

    fun observePrivateSettings(userId: String): Flow<PrivateSettings?> =
        db.collection("users").document(userId)
            .collection("private").document("settings")
            .snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(PrivateSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
            }
            .catch { error ->
                logAndRethrowIfNeeded(error, OperationType.GET, "users/$userId/private/settings", userId)
                throw error
            }

    suspend fun updateProfileAndSettings(
        userId: String,
        displayName: String,
        communityRole: String,
        area: String,
        profession: String,
        bio: String,
        interests: List<String>,
        acceptingDms: Boolean,
        email: String,
        phone: String,
        notifyPrayers: Boolean,
        notifyEvents: Boolean,
        prayerMethod: PrayerMethod,
        asrHanafi: Boolean,
        leadMinutes: Int
    ): Result<Unit> {
        val path = "community_profiles/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val cleanName = displayName.trim()
            require(cleanName.isNotEmpty() && cleanName.length <= 60) { "Display name must be 1–60 characters." }
            val batch = db.batch()
            val profileRef = db.collection("community_profiles").document(userId)
            batch.update(
                profileRef,
                mapOf(
                    "displayName" to cleanName,
                    "communityRole" to communityRole.take(40),
                    "area" to area.trim().take(80),
                    "profession" to profession.trim().take(80),
                    "bio" to bio.trim().take(400),
                    "interests" to interests.take(10),
                    "acceptingDms" to acceptingDms,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val settingsRef = db.collection("users").document(userId)
                .collection("private").document("settings")
            batch.update(
                settingsRef,
                mapOf(
                    "email" to email.trim().take(160),
                    "phone" to phone.trim().take(40),
                    "notifyPrayers" to notifyPrayers,
                    "notifyEvents" to notifyEvents,
                    "prayerMethod" to prayerMethod.id,
                    "asrHanafi" to asrHanafi,
                    "leadMinutes" to leadMinutes.coerceIn(0, 60).toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateNotificationPrefsOnly(
        userId: String,
        notifyPrayers: Boolean,
        notifyEvents: Boolean,
        prayerMethod: PrayerMethod,
        asrHanafi: Boolean,
        leadMinutes: Int
    ): Result<Unit> {
        val path = "users/$userId/private/settings"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(userId)
                .collection("private").document("settings")
                .update(
                    mapOf(
                        "notifyPrayers" to notifyPrayers,
                        "notifyEvents" to notifyEvents,
                        "prayerMethod" to prayerMethod.id,
                        "asrHanafi" to asrHanafi,
                        "leadMinutes" to leadMinutes.coerceIn(0, 60).toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- CONVERSATIONS & REAL-TIME MESSAGES ---

    fun observeCommunityRooms(userId: String): Flow<List<Conversation>> =
        db.collection("conversations")
            .whereEqualTo("roomType", "community")
            .snapshots()
            .map { snap ->
                snap.toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.lastMessageAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                logAndRethrowIfNeeded(error, OperationType.LIST, "conversations(community)", userId)
                throw error
            }

    fun observeDirectConversations(userId: String): Flow<List<Conversation>> =
        db.collection("conversations")
            .whereEqualTo("roomType", "direct")
            .whereArrayContains("memberUids", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.lastMessageAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                logAndRethrowIfNeeded(error, OperationType.LIST, "conversations(direct)", userId)
                throw error
            }

    fun observeMessages(conversation: Conversation, userId: String): Flow<List<ChatMessage>> {
        val base = db.collection("conversations")
            .document(conversation.id)
            .collection("messages")
        val query = if (conversation.roomType == "community") {
            base.whereEqualTo("roomType", "community")
        } else {
            base.whereEqualTo("roomType", "direct").whereArrayContains("memberUids", userId)
        }
        return query.snapshots()
            .map { snap ->
                snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                logAndRethrowIfNeeded(error, OperationType.LIST, "conversations/${conversation.id}/messages", userId)
                throw error
            }
    }

    suspend fun sendMessage(
        conversation: Conversation,
        senderName: String,
        text: String
    ): Result<Unit> {
        val path = "conversations/${conversation.id}/messages"
        return try {
            val uid = requireUserId()
            val clean = text.trim()
            require(clean.isNotEmpty() && clean.length <= 1500) { "Message must be 1–1500 characters." }
            val safeSender = senderName.trim().ifBlank { "Member" }.take(80)
            val convRef = db.collection("conversations").document(conversation.id)
            val msgRef = convRef.collection("messages").document()
            val batch = db.batch()
            batch.set(
                msgRef,
                mapOf(
                    "conversationId" to conversation.id,
                    "roomType" to conversation.roomType,
                    "memberUids" to if (conversation.roomType == "direct") conversation.memberUids else emptyList<String>(),
                    "senderId" to uid,
                    "senderName" to safeSender,
                    "text" to clean,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                convRef,
                mapOf(
                    "lastMessageText" to clean.take(300),
                    "lastSenderId" to uid,
                    "lastSenderName" to safeSender,
                    "lastMessageAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun openOrCreateDirectConversation(
        myUid: String,
        myName: String,
        peer: CommunityProfile
    ): Result<Conversation> {
        val sortedIds = listOf(myUid, peer.userId).sorted()
        val convId = "dm_${sortedIds[0].take(20)}_${sortedIds[1].take(20)}"
        val path = "conversations/$convId"
        return try {
            val uid = requireUserId()
            check(uid == myUid)
            require(myUid != peer.userId) { "Choose another community member to message." }
            val docRef = db.collection("conversations").document(convId)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (existing != null) return Result.success(existing)
            }
            val memberNames = if (sortedIds[0] == myUid) {
                listOf(myName.take(80), peer.displayName.take(80))
            } else {
                listOf(peer.displayName.take(80), myName.take(80))
            }
            val welcome = "Started a conversation with ${peer.displayName.take(40)}"
            val payload = mapOf(
                "title" to "Direct Message",
                "roomType" to "direct",
                "description" to "",
                "memberUids" to sortedIds,
                "memberNames" to memberNames,
                "creatorId" to uid,
                "lastMessageText" to welcome.take(300),
                "lastSenderId" to uid,
                "lastSenderName" to myName.take(80),
                "lastMessageAt" to FieldValue.serverTimestamp(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(
                Conversation(
                    id = convId,
                    title = "Direct Message",
                    roomType = "direct",
                    memberUids = sortedIds,
                    memberNames = memberNames,
                    creatorId = uid,
                    lastMessageText = welcome
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- ISLAMIC COMMUNITY FORUMS ---

    fun observeForumPosts(userId: String): Flow<List<ForumPost>> =
        db.collection("forum_posts")
            .whereEqualTo("visibility", "community")
            .snapshots()
            .map { snap ->
                snap.toObjects(ForumPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                logAndRethrowIfNeeded(error, OperationType.LIST, "forum_posts", userId)
                throw error
            }

    fun observeForumReplies(postId: String, userId: String): Flow<List<ForumReply>> =
        db.collection("forum_posts").document(postId)
            .collection("replies")
            .whereEqualTo("visibility", "community")
            .snapshots()
            .map { snap ->
                snap.toObjects(ForumReply::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                logAndRethrowIfNeeded(error, OperationType.LIST, "forum_posts/$postId/replies", userId)
                throw error
            }

    suspend fun createForumPost(
        authorName: String,
        authorRole: String,
        category: String,
        title: String,
        body: String
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            val cleanBody = body.trim()
            require(cleanTitle.length in 3..140) { "Title must be 3–140 characters." }
            require(cleanBody.length in 5..4000) { "Post body must be 5–4000 characters." }
            db.collection("forum_posts").document().set(
                mapOf(
                    "visibility" to "community",
                    "authorId" to uid,
                    "authorName" to authorName.trim().ifBlank { "Member" }.take(80),
                    "authorRole" to authorRole.take(40),
                    "category" to category.take(40),
                    "title" to cleanTitle,
                    "body" to cleanBody,
                    "likeCount" to 0L,
                    "replyCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "forum_posts")
            Result.failure(e)
        }
    }

    suspend fun addForumReply(
        postId: String,
        authorName: String,
        authorRole: String,
        body: String
    ): Result<Unit> {
        val path = "forum_posts/$postId/replies"
        return try {
            val uid = requireUserId()
            val cleanBody = body.trim()
            require(cleanBody.isNotEmpty() && cleanBody.length <= 2000) { "Reply must be 1–2000 characters." }
            val postRef = db.collection("forum_posts").document(postId)
            val replyRef = postRef.collection("replies").document()
            val batch = db.batch()
            batch.set(
                replyRef,
                mapOf(
                    "postId" to postId,
                    "visibility" to "community",
                    "authorId" to uid,
                    "authorName" to authorName.trim().ifBlank { "Member" }.take(80),
                    "authorRole" to authorRole.take(40),
                    "body" to cleanBody,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                postRef,
                mapOf(
                    "replyCount" to FieldValue.increment(1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleForumLike(postId: String): Result<Boolean> {
        val path = "forum_posts/$postId/likes"
        return try {
            val uid = requireUserId()
            val postRef = db.collection("forum_posts").document(postId)
            val likeRef = postRef.collection("likes").document(uid)
            val alreadyLiked = likeRef.get().await().exists()
            val batch = db.batch()
            if (alreadyLiked) {
                batch.delete(likeRef)
                batch.update(
                    postRef,
                    mapOf(
                        "likeCount" to FieldValue.increment(-1),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    likeRef,
                    mapOf(
                        "userId" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    postRef,
                    mapOf(
                        "likeCount" to FieldValue.increment(1),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(!alreadyLiked)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun hasLikedPost(postId: String, userId: String): Boolean {
        return try {
            db.collection("forum_posts").document(postId)
                .collection("likes").document(userId)
                .get().await().exists()
        } catch (_: Exception) {
            false
        }
    }

    // --- FULTON COMMUNITY EVENTS ---

    fun observeEvents(userId: String): Flow<List<CommunityEvent>> =
        db.collection("community_events")
            .whereEqualTo("visibility", "community")
            .snapshots()
            .map { snap ->
                snap.toObjects(CommunityEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.eventEpochMillis }
            }
            .catch { error ->
                logAndRethrowIfNeeded(error, OperationType.LIST, "community_events", userId)
                throw error
            }

    suspend fun createCommunityEvent(
        creatorName: String,
        title: String,
        category: String,
        location: String,
        eventDateText: String,
        eventTimeText: String,
        eventEpochMillis: Long,
        description: String
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            require(title.trim().length in 3..120) { "Title must be 3–120 characters." }
            require(location.trim().length in 2..160) { "Location must be 2–160 characters." }
            db.collection("community_events").document().set(
                mapOf(
                    "visibility" to "community",
                    "creatorId" to uid,
                    "creatorName" to creatorName.trim().ifBlank { "Member" }.take(80),
                    "title" to title.trim(),
                    "category" to category.take(40),
                    "location" to location.trim(),
                    "eventDateText" to eventDateText.trim().take(40),
                    "eventTimeText" to eventTimeText.trim().take(40),
                    "eventEpochMillis" to eventEpochMillis.coerceAtLeast(1L),
                    "description" to description.trim().take(1500),
                    "rsvpCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "community_events")
            Result.failure(e)
        }
    }

    suspend fun toggleEventRsvp(eventId: String, displayName: String): Result<Boolean> {
        val path = "community_events/$eventId/rsvps"
        return try {
            val uid = requireUserId()
            val eventRef = db.collection("community_events").document(eventId)
            val rsvpRef = eventRef.collection("rsvps").document(uid)
            val alreadyGoing = rsvpRef.get().await().exists()
            val batch = db.batch()
            if (alreadyGoing) {
                batch.delete(rsvpRef)
                batch.update(
                    eventRef,
                    mapOf(
                        "rsvpCount" to FieldValue.increment(-1),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    rsvpRef,
                    mapOf(
                        "userId" to uid,
                        "displayName" to displayName.trim().ifBlank { "Neighbor" }.take(80),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    eventRef,
                    mapOf(
                        "rsvpCount" to FieldValue.increment(1),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(!alreadyGoing)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun hasRsvpedEvent(eventId: String, userId: String): Boolean {
        return try {
            db.collection("community_events").document(eventId)
                .collection("rsvps").document(userId)
                .get().await().exists()
        } catch (_: Exception) {
            false
        }
    }

    // --- DIRECTORY PLACES ---

    fun observeDirectoryPlaces(userId: String): Flow<List<DirectoryPlace>> =
        db.collection("directory_places")
            .whereEqualTo("visibility", "community")
            .snapshots()
            .map { snap ->
                snap.toObjects(DirectoryPlace::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.name.lowercase(Locale.US) }
            }
            .catch { error ->
                logAndRethrowIfNeeded(error, OperationType.LIST, "directory_places", userId)
                throw error
            }

    suspend fun addDirectoryPlace(
        name: String,
        placeType: String,
        halalTag: String,
        area: String,
        address: String,
        phone: String,
        website: String,
        hours: String,
        notes: String
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            require(name.trim().length in 2..100) { "Place name must be 2–100 characters." }
            require(address.trim().length in 3..180) { "Address must be 3–180 characters." }
            db.collection("directory_places").document().set(
                mapOf(
                    "visibility" to "community",
                    "creatorId" to uid,
                    "name" to name.trim(),
                    "placeType" to if (placeType in listOf("mosque", "restaurant", "market")) placeType else "restaurant",
                    "halalTag" to halalTag.trim().take(50),
                    "area" to area.trim().ifBlank { "Fulton, MO" }.take(60),
                    "address" to address.trim(),
                    "phone" to phone.trim().take(40),
                    "website" to website.trim().take(200),
                    "hours" to hours.trim().take(120),
                    "notes" to notes.trim().take(400),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "directory_places")
            Result.failure(e)
        }
    }

    // --- CHARITY PROJECTS & PLEDGES ---

    fun observeCharityProjects(userId: String): Flow<List<CharityProject>> =
        db.collection("charity_projects")
            .whereEqualTo("visibility", "community")
            .snapshots()
            .map { snap ->
                snap.toObjects(CharityProject::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                logAndRethrowIfNeeded(error, OperationType.LIST, "charity_projects", userId)
                throw error
            }

    fun observeUserPledges(userId: String): Flow<List<CharityPledge>> =
        db.collection("users").document(userId)
            .collection("pledges")
            .snapshots()
            .map { snap ->
                snap.toObjects(CharityPledge::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                logAndRethrowIfNeeded(error, OperationType.LIST, "users/$userId/pledges", userId)
                throw error
            }

    suspend fun submitPledge(
        userId: String,
        project: CharityProject,
        amountDollars: Int,
        note: String,
        anonymous: Boolean
    ): Result<Unit> {
        val path = "charity_projects/${project.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val amountCents = (amountDollars.coerceIn(1, 100000) * 100L)
            val projectRef = db.collection("charity_projects").document(project.id)
            val pledgeRef = db.collection("users").document(userId)
                .collection("pledges").document()
            val batch = db.batch()
            batch.set(
                pledgeRef,
                mapOf(
                    "userId" to uid,
                    "projectId" to project.id,
                    "projectTitle" to project.title.take(120),
                    "amountCents" to amountCents,
                    "note" to note.trim().take(240),
                    "anonymous" to anonymous,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                projectRef,
                mapOf(
                    "pledgedCents" to FieldValue.increment(amountCents),
                    "pledgeCount" to FieldValue.increment(1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun createCharityProject(
        title: String,
        organizer: String,
        category: String,
        summary: String,
        goalDollars: Int,
        contactPhone: String,
        contactEmail: String,
        officialUrl: String
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            require(title.trim().length in 3..120) { "Title must be 3–120 characters." }
            require(organizer.trim().length in 2..100) { "Organizer must be 2–100 characters." }
            require(summary.trim().length in 5..1200) { "Summary must be 5–1200 characters." }
            val goalCents = (goalDollars.coerceIn(1, 10_000_000) * 100L)
            db.collection("charity_projects").document().set(
                mapOf(
                    "visibility" to "community",
                    "creatorId" to uid,
                    "title" to title.trim(),
                    "organizer" to organizer.trim(),
                    "category" to category.take(40),
                    "summary" to summary.trim(),
                    "goalCents" to goalCents,
                    "pledgedCents" to 0L,
                    "pledgeCount" to 0L,
                    "contactPhone" to contactPhone.trim().take(40),
                    "contactEmail" to contactEmail.trim().take(120),
                    "officialUrl" to officialUrl.trim().take(240),
                    "status" to "active",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "charity_projects")
            Result.failure(e)
        }
    }
}
