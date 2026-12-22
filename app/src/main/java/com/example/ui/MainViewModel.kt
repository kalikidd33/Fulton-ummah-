package com.example.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CharityPledge
import com.example.data.CharityProject
import com.example.data.ChatMessage
import com.example.data.CommunityEvent
import com.example.data.CommunityProfile
import com.example.data.Conversation
import com.example.data.DailyPrayerSchedule
import com.example.data.DirectoryPlace
import com.example.data.ForumPost
import com.example.data.ForumReply
import com.example.data.FultonRepository
import com.example.data.PrayerMethod
import com.example.data.PrivateSettings
import com.example.data.SeedData
import com.example.data.UiState
import com.example.notifications.NotificationHelper
import com.example.notifications.PrayerTimeCalculator
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(
    private val repository: FultonRepository,
    val currentUserId: String,
    initialDisplayName: String,
    initialEmail: String,
    private val appContext: Context
) : ViewModel() {

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    private val _mutedPrayers = MutableStateFlow(NotificationHelper.loadMutedPrayers(appContext))
    val mutedPrayers: StateFlow<Set<String>> = _mutedPrayers.asStateFlow()

    private val _nowMillis = MutableStateFlow(System.currentTimeMillis())
    val nowMillis: StateFlow<Long> = _nowMillis.asStateFlow()

    private val _likedPostIds = MutableStateFlow<Set<String>>(emptySet())
    val likedPostIds: StateFlow<Set<String>> = _likedPostIds.asStateFlow()

    private val _rsvpedEventIds = MutableStateFlow<Set<String>>(emptySet())
    val rsvpedEventIds: StateFlow<Set<String>> = _rsvpedEventIds.asStateFlow()

    private val _activeConversation = MutableStateFlow<Conversation?>(null)
    val activeConversation: StateFlow<Conversation?> = _activeConversation.asStateFlow()

    private val _activeForumPostId = MutableStateFlow<String?>(null)

    private var knownEventIds: Set<String>? = null

    val profilesState: StateFlow<UiState<List<CommunityProfile>>> =
        repository.observeCommunityProfiles(currentUserId).toUiState("profiles")

    val privateSettings: StateFlow<PrivateSettings?> =
        repository.observePrivateSettings(currentUserId)
            .catch { error ->
                unwrapAndRethrowPureCancellation(error, "privateSettings")
                emit(null)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val communityRoomsState: StateFlow<UiState<List<Conversation>>> =
        repository.observeCommunityRooms(currentUserId).toUiState("communityRooms")

    val directRoomsState: StateFlow<UiState<List<Conversation>>> =
        repository.observeDirectConversations(currentUserId).toUiState("directRooms")

    val forumPostsState: StateFlow<UiState<List<ForumPost>>> =
        repository.observeForumPosts(currentUserId).toUiState("forumPosts")

    val eventsState: StateFlow<UiState<List<CommunityEvent>>> =
        repository.observeEvents(currentUserId).toUiState("events")

    val userDirectoryPlacesState: StateFlow<UiState<List<DirectoryPlace>>> =
        repository.observeDirectoryPlaces(currentUserId).toUiState("directoryPlaces")

    val combinedDirectoryPlaces: StateFlow<List<DirectoryPlace>> =
        userDirectoryPlacesState.map { state ->
            val community = if (state is UiState.Success) state.data else emptyList()
            SeedData.curatedDirectoryPlaces + community
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), SeedData.curatedDirectoryPlaces)

    val charityProjectsState: StateFlow<UiState<List<CharityProject>>> =
        repository.observeCharityProjects(currentUserId).toUiState("charityProjects")

    val userPledgesState: StateFlow<UiState<List<CharityPledge>>> =
        repository.observeUserPledges(currentUserId).toUiState("pledges")

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val activeMessagesState: StateFlow<UiState<List<ChatMessage>>> =
        _activeConversation.flatMapLatest { conv ->
            if (conv == null) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeMessages(conv, currentUserId).toUiStateFlow("messages")
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Success(emptyList()))

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val activeRepliesState: StateFlow<UiState<List<ForumReply>>> =
        _activeForumPostId.flatMapLatest { postId ->
            if (postId.isNullOrBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeForumReplies(postId, currentUserId).toUiStateFlow("replies")
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Success(emptyList()))

    val prayerSchedule: StateFlow<DailyPrayerSchedule> = combine(
        _nowMillis,
        privateSettings
    ) { now, settings ->
        val method = PrayerMethod.fromId(settings?.prayerMethod ?: PrayerMethod.ISNA.id)
        val hanafi = settings?.asrHanafi ?: false
        PrayerTimeCalculator.calculateSchedule(now, method, hanafi)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        PrayerTimeCalculator.calculateSchedule()
    )

    val currentUserProfile: StateFlow<CommunityProfile?> =
        profilesState.map { state ->
            (state as? UiState.Success)?.data?.firstOrNull { it.userId == currentUserId }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    init {
        viewModelScope.launch {
            repository.ensureUserProfileExists(currentUserId, initialDisplayName, initialEmail)
            repository.ensureCommunitySeeded(currentUserId, initialDisplayName)
        }
        // Live 1-second prayer countdown ticker
        viewModelScope.launch {
            while (true) {
                _nowMillis.value = System.currentTimeMillis()
                delay(1000L)
            }
        }
        // Watch settings to keep AlarmManager prayer reminders synced
        viewModelScope.launch {
            combine(privateSettings, _mutedPrayers) { settings, muted ->
                settings to muted
            }.collect { (settings, muted) ->
                if (settings != null) {
                    val method = PrayerMethod.fromId(settings.prayerMethod)
                    NotificationHelper.savePreferences(
                        appContext,
                        method,
                        settings.asrHanafi,
                        settings.leadMinutes.toInt(),
                        settings.notifyPrayers,
                        settings.notifyEvents,
                        muted
                    )
                    NotificationHelper.scheduleDailyPrayerAlarms(
                        appContext,
                        method,
                        settings.asrHanafi,
                        settings.leadMinutes.toInt(),
                        settings.notifyPrayers,
                        muted
                    )
                }
            }
        }
        // Detect new Fulton community events in real time and notify
        viewModelScope.launch {
            eventsState.collect { state ->
                if (state is UiState.Success) {
                    val currentIds = state.data.map { it.id }.toSet()
                    val previous = knownEventIds
                    if (previous != null) {
                        val added = state.data.filter { it.id !in previous && it.creatorId != currentUserId }
                        added.forEach { event ->
                            NotificationHelper.showCommunityEventNotification(appContext, event)
                        }
                    }
                    knownEventIds = currentIds
                    // Hydrate RSVP state
                    state.data.forEach { event ->
                        if (repository.hasRsvpedEvent(event.id, currentUserId)) {
                            _rsvpedEventIds.value = _rsvpedEventIds.value + event.id
                        }
                    }
                }
            }
        }
        // Hydrate liked forum post state
        viewModelScope.launch {
            forumPostsState.collect { state ->
                if (state is UiState.Success) {
                    state.data.forEach { post ->
                        if (repository.hasLikedPost(post.id, currentUserId)) {
                            _likedPostIds.value = _likedPostIds.value + post.id
                        }
                    }
                }
            }
        }
    }

    private fun currentDisplayName(): String =
        currentUserProfile.value?.displayName?.ifBlank { "Fulton Neighbor" } ?: "Fulton Neighbor"

    private fun currentRole(): String =
        currentUserProfile.value?.communityRole?.ifBlank { "Member" } ?: "Member"

    fun openConversation(conversation: Conversation?) {
        _activeConversation.value = conversation
    }

    fun openForumPost(postId: String?) {
        _activeForumPostId.value = postId
    }

    fun toggleMutePrayer(prayerName: String) {
        val current = _mutedPrayers.value.toMutableSet()
        if (current.contains(prayerName)) {
            current.remove(prayerName)
            toast("Reminder turned on for $prayerName")
        } else {
            current.add(prayerName)
            toast("Reminder muted for $prayerName")
        }
        _mutedPrayers.value = current
    }

    fun sendChatMessage(conversation: Conversation, text: String) {
        viewModelScope.launch {
            val result = repository.sendMessage(conversation, currentDisplayName(), text)
            if (result.isFailure) {
                toast(result.exceptionOrNull()?.message ?: "Could not send message.")
            }
        }
    }

    fun startDirectMessage(peer: CommunityProfile, onReady: (Conversation) -> Unit) {
        viewModelScope.launch {
            val result = repository.openOrCreateDirectConversation(currentUserId, currentDisplayName(), peer)
            result.onSuccess { conv ->
                _activeConversation.value = conv
                onReady(conv)
            }.onFailure { err ->
                toast(err.message ?: "Could not start direct chat.")
            }
        }
    }

    fun createForumPost(category: String, title: String, body: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            val result = repository.createForumPost(currentDisplayName(), currentRole(), category, title, body)
            result.onSuccess {
                toast("Topic posted to the community forum!")
                onSuccess()
            }.onFailure { err ->
                toast(err.message ?: "Could not publish topic.")
            }
        }
    }

    fun addForumReply(postId: String, body: String) {
        viewModelScope.launch {
            val result = repository.addForumReply(postId, currentDisplayName(), currentRole(), body)
            result.onFailure { err ->
                toast(err.message ?: "Could not post reply.")
            }
        }
    }

    fun toggleLikePost(postId: String) {
        viewModelScope.launch {
            val result = repository.toggleForumLike(postId)
            result.onSuccess { nowLiked ->
                _likedPostIds.value = if (nowLiked) {
                    _likedPostIds.value + postId
                } else {
                    _likedPostIds.value - postId
                }
            }.onFailure { err ->
                toast(err.message ?: "Could not update like.")
            }
        }
    }

    fun createEvent(
        title: String,
        category: String,
        location: String,
        eventDateText: String,
        eventTimeText: String,
        eventEpochMillis: Long,
        description: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.createCommunityEvent(
                currentDisplayName(), title, category, location,
                eventDateText, eventTimeText, eventEpochMillis, description
            )
            result.onSuccess {
                toast("Fulton community event posted!")
                onSuccess()
            }.onFailure { err ->
                toast(err.message ?: "Could not create event.")
            }
        }
    }

    fun toggleRsvp(event: CommunityEvent) {
        viewModelScope.launch {
            val result = repository.toggleEventRsvp(event.id, currentDisplayName())
            result.onSuccess { nowGoing ->
                if (nowGoing) {
                    _rsvpedEventIds.value = _rsvpedEventIds.value + event.id
                    NotificationHelper.scheduleEventReminder(appContext, event)
                    toast("RSVP confirmed! Reminder scheduled.")
                } else {
                    _rsvpedEventIds.value = _rsvpedEventIds.value - event.id
                    toast("RSVP removed.")
                }
            }.onFailure { err ->
                toast(err.message ?: "Could not update RSVP.")
            }
        }
    }

    fun addDirectoryPlace(
        name: String,
        placeType: String,
        halalTag: String,
        area: String,
        address: String,
        phone: String,
        website: String,
        hours: String,
        notes: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.addDirectoryPlace(
                name, placeType, halalTag, area, address, phone, website, hours, notes
            )
            result.onSuccess {
                toast("Listing added to the directory!")
                onSuccess()
            }.onFailure { err ->
                toast(err.message ?: "Could not add listing.")
            }
        }
    }

    fun submitPledge(
        project: CharityProject,
        amountDollars: Int,
        note: String,
        anonymous: Boolean,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.submitPledge(currentUserId, project, amountDollars, note, anonymous)
            result.onSuccess {
                toast("JazakAllah Khair! Pledge of \$$amountDollars recorded.")
                onSuccess()
            }.onFailure { err ->
                toast(err.message ?: "Could not record pledge.")
            }
        }
    }

    fun createCharityProject(
        title: String,
        organizer: String,
        category: String,
        summary: String,
        goalDollars: Int,
        contactPhone: String,
        contactEmail: String,
        officialUrl: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.createCharityProject(
                title, organizer, category, summary, goalDollars, contactPhone, contactEmail, officialUrl
            )
            result.onSuccess {
                toast("Charity project shared with the community.")
                onSuccess()
            }.onFailure { err ->
                toast(err.message ?: "Could not publish project.")
            }
        }
    }

    fun saveProfile(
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
        leadMinutes: Int,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.updateProfileAndSettings(
                currentUserId, displayName, communityRole, area, profession, bio,
                interests, acceptingDms, email, phone, notifyPrayers, notifyEvents,
                prayerMethod, asrHanafi, leadMinutes
            )
            result.onSuccess {
                toast("Profile and notification preferences saved.")
                onSuccess()
            }.onFailure { err ->
                toast(err.message ?: "Could not save profile.")
            }
        }
    }

    fun savePrayerSettingsQuick(
        notifyPrayers: Boolean,
        notifyEvents: Boolean,
        prayerMethod: PrayerMethod,
        asrHanafi: Boolean,
        leadMinutes: Int
    ) {
        viewModelScope.launch {
            val result = repository.updateNotificationPrefsOnly(
                currentUserId, notifyPrayers, notifyEvents, prayerMethod, asrHanafi, leadMinutes
            )
            result.onSuccess {
                toast("Prayer alert preferences updated.")
            }.onFailure { err ->
                toast(err.message ?: "Could not update preferences.")
            }
        }
    }

    fun toast(msg: String) {
        _toastMessage.tryEmit(msg)
    }

    private fun <T> Flow<T>.toUiStateFlow(label: String): Flow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val message = unwrapAndRethrowPureCancellation(error, label)
                emit(UiState.Error(message))
            }

    private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
        toUiStateFlow(label).stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    private fun unwrapAndRethrowPureCancellation(error: Throwable, label: String): String {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Stream error on $label", rootError)
        return rootError.message ?: "Unable to load $label right now."
    }

    private companion object {
        const val TAG = "MainViewModel"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
