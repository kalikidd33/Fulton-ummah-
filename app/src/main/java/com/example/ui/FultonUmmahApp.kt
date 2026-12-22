package com.example.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTimeFilled
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.performSignOut
import com.example.data.Conversation
import com.example.data.ForumPost
import com.example.data.FultonRepository
import com.example.data.UiState
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatRoomScreen
import com.example.ui.screens.CommunityChatScreen
import com.example.ui.screens.DirectoryScreen
import com.example.ui.screens.DonationsScreen
import com.example.ui.screens.ForumDetailScreen
import com.example.ui.screens.HomePrayerScreen
import com.example.ui.screens.ProfileScreen
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class AppTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    PRAYER("Prayer", Icons.Filled.AccessTimeFilled, Icons.Outlined.AccessTime, "nav_prayer"),
    CONNECT("Connect", Icons.Filled.Forum, Icons.Outlined.Forum, "nav_connect"),
    DIRECTORY("Directory", Icons.Filled.LocationOn, Icons.Outlined.LocationOn, "nav_directory"),
    CHARITY("Charity", Icons.Filled.VolunteerActivism, Icons.Outlined.VolunteerActivism, "nav_charity"),
    PROFILE("Profile", Icons.Filled.Person, Icons.Outlined.Person, "nav_profile")
}

@Composable
fun FultonUmmahRoot() {
    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedAppShell(
                currentUserId = user.uid,
                displayName = user.displayName ?: "Fulton Neighbor",
                email = user.email ?: ""
            )
        }
    }
}

@Composable
private fun AuthenticatedAppShell(
    currentUserId: String,
    displayName: String,
    email: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val vm: MainViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MainViewModel(
                    repository = FultonRepository(db, Firebase.auth),
                    currentUserId = currentUserId,
                    initialDisplayName = displayName,
                    initialEmail = email,
                    appContext = app.applicationContext
                )
            }
        }
    )

    val notificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            vm.toast("Notifications enabled for Fulton prayer & event alerts.")
        } else {
            vm.toast("Notifications stay off until enabled in system settings.")
        }
    }

    val requestNotificationPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(vm) {
        vm.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val schedule by vm.prayerSchedule.collectAsStateWithLifecycle()
    val nowMillis by vm.nowMillis.collectAsStateWithLifecycle()
    val settings by vm.privateSettings.collectAsStateWithLifecycle()
    val mutedPrayers by vm.mutedPrayers.collectAsStateWithLifecycle()
    val eventsState by vm.eventsState.collectAsStateWithLifecycle()
    val rsvpedEventIds by vm.rsvpedEventIds.collectAsStateWithLifecycle()
    val communityRoomsState by vm.communityRoomsState.collectAsStateWithLifecycle()
    val directRoomsState by vm.directRoomsState.collectAsStateWithLifecycle()
    val forumPostsState by vm.forumPostsState.collectAsStateWithLifecycle()
    val likedPostIds by vm.likedPostIds.collectAsStateWithLifecycle()
    val directoryPlaces by vm.combinedDirectoryPlaces.collectAsStateWithLifecycle()
    val profilesState by vm.profilesState.collectAsStateWithLifecycle()
    val charityProjectsState by vm.charityProjectsState.collectAsStateWithLifecycle()
    val userPledgesState by vm.userPledgesState.collectAsStateWithLifecycle()
    val currentUserProfile by vm.currentUserProfile.collectAsStateWithLifecycle()
    val activeMessagesState by vm.activeMessagesState.collectAsStateWithLifecycle()
    val activeRepliesState by vm.activeRepliesState.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(AppTab.PRAYER) }
    var connectInitialSubTab by remember { mutableIntStateOf(0) }
    var directoryInitialSubTab by remember { mutableIntStateOf(0) }
    var activeConversation by remember { mutableStateOf<Conversation?>(null) }
    var activeForumPost by remember { mutableStateOf<ForumPost?>(null) }

    val myPostCount = (forumPostsState as? UiState.Success)?.data?.count { it.authorId == currentUserId } ?: 0

    // Keep open forum post object fresh when likes/replies update
    val liveActivePost = activeForumPost?.let { opened ->
        (forumPostsState as? UiState.Success)?.data?.firstOrNull { it.id == opened.id } ?: opened
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        val mainContent: @Composable () -> Unit = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding(),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(modifier = Modifier.widthIn(max = 780.dp).fillMaxSize()) {
                    when {
                        activeConversation != null -> {
                            val conv = activeConversation!!
                            ChatRoomScreen(
                                conversation = conv,
                                currentUserId = currentUserId,
                                messagesState = activeMessagesState,
                                onSendMessage = { text -> vm.sendChatMessage(conv, text) },
                                onBack = {
                                    activeConversation = null
                                    vm.openConversation(null)
                                }
                            )
                        }

                        liveActivePost != null -> {
                            ForumDetailScreen(
                                post = liveActivePost,
                                liked = likedPostIds.contains(liveActivePost.id),
                                repliesState = activeRepliesState,
                                onToggleLike = { vm.toggleLikePost(liveActivePost.id) },
                                onAddReply = { body -> vm.addForumReply(liveActivePost.id, body) },
                                onBack = {
                                    activeForumPost = null
                                    vm.openForumPost(null)
                                }
                            )
                        }

                        else -> {
                            AnimatedContent(
                                targetState = currentTab,
                                transitionSpec = { fadeIn() togetherWith fadeOut() },
                                label = "tab_content"
                            ) { tab ->
                                when (tab) {
                                    AppTab.PRAYER -> HomePrayerScreen(
                                        schedule = schedule,
                                        nowMillis = nowMillis,
                                        settings = settings,
                                        mutedPrayers = mutedPrayers,
                                        eventsState = eventsState,
                                        rsvpedEventIds = rsvpedEventIds,
                                        onToggleMutePrayer = vm::toggleMutePrayer,
                                        onRequestNotificationPermission = requestNotificationPermission,
                                        onSaveQuickSettings = vm::savePrayerSettingsQuick,
                                        onToggleRsvp = vm::toggleRsvp,
                                        onCreateEvent = vm::createEvent,
                                        onToast = vm::toast
                                    )

                                    AppTab.CONNECT -> CommunityChatScreen(
                                        currentUserId = currentUserId,
                                        communityRoomsState = communityRoomsState,
                                        directRoomsState = directRoomsState,
                                        forumPostsState = forumPostsState,
                                        likedPostIds = likedPostIds,
                                        initialTab = connectInitialSubTab,
                                        onOpenConversation = { conv ->
                                            vm.openConversation(conv)
                                            activeConversation = conv
                                        },
                                        onOpenForumPost = { post ->
                                            vm.openForumPost(post.id)
                                            activeForumPost = post
                                        },
                                        onToggleLikePost = vm::toggleLikePost,
                                        onCreateForumPost = vm::createForumPost,
                                        onJumpToNetwork = {
                                            directoryInitialSubTab = 2
                                            currentTab = AppTab.DIRECTORY
                                        }
                                    )

                                    AppTab.DIRECTORY -> DirectoryScreen(
                                        currentUserId = currentUserId,
                                        places = directoryPlaces,
                                        profilesState = profilesState,
                                        initialTab = directoryInitialSubTab,
                                        onAddPlace = vm::addDirectoryPlace,
                                        onMessageMember = { member ->
                                            vm.startDirectMessage(member) { conv ->
                                                connectInitialSubTab = 0
                                                currentTab = AppTab.CONNECT
                                                activeConversation = conv
                                            }
                                        }
                                    )

                                    AppTab.CHARITY -> DonationsScreen(
                                        projectsState = charityProjectsState,
                                        onSubmitPledge = vm::submitPledge,
                                        onCreateProject = vm::createCharityProject
                                    )

                                    AppTab.PROFILE -> ProfileScreen(
                                        profile = currentUserProfile,
                                        settings = settings,
                                        pledgesState = userPledgesState,
                                        fallbackDisplayName = displayName,
                                        fallbackEmail = email,
                                        myPostCount = myPostCount,
                                        myRsvpCount = rsvpedEventIds.size,
                                        onSaveProfile = { dName, role, area, prof, bio, ints, dms, mail, ph, nP, nE, method, hanafi, lead ->
                                            vm.saveProfile(
                                                dName, role, area, prof, bio, ints, dms, mail, ph,
                                                nP, nE, method, hanafi, lead
                                            ) {}
                                        },
                                        onSignOut = {
                                            performSignOut(credentialManager, scope)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        val hideChrome = activeConversation != null || liveActivePost != null

        if (useRail) {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (!hideChrome) {
                        NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                            AppTab.entries.forEach { tab ->
                                NavigationRailItem(
                                    selected = currentTab == tab,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (currentTab == tab) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    modifier = Modifier.testTag(tab.tag)
                                )
                            }
                        }
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        mainContent()
                    }
                }
            }
        } else {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    if (!hideChrome) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            windowInsets = WindowInsets.navigationBars,
                            tonalElevation = 2.dp
                        ) {
                            AppTab.entries.forEach { tab ->
                                NavigationBarItem(
                                    selected = currentTab == tab,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (currentTab == tab) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label, maxLines = 1) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                    ),
                                    modifier = Modifier.testTag(tab.tag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    mainContent()
                }
            }
        }
    }
}
