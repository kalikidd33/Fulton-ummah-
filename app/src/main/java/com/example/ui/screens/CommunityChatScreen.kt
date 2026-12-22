package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ChatMessage
import com.example.data.Conversation
import com.example.data.ForumPost
import com.example.data.ForumReply
import com.example.data.SeedData
import com.example.data.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MonogramAvatar
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

private fun formatShortTime(ts: Timestamp?): String {
    val date = (ts ?: return "Sending…").toDate()
    return SimpleDateFormat("h:mm a", Locale.US).format(date)
}

private fun formatPostDate(ts: Timestamp?): String {
    val date = (ts ?: return "Just now").toDate()
    return SimpleDateFormat("MMM d • h:mm a", Locale.US).format(date)
}

private fun Conversation.displayTitleFor(currentUid: String): String {
    if (roomType == "community") return title
    val idx = memberUids.indexOfFirst { it != currentUid }
    return if (idx in memberNames.indices) memberNames[idx] else title
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommunityChatScreen(
    currentUserId: String,
    communityRoomsState: UiState<List<Conversation>>,
    directRoomsState: UiState<List<Conversation>>,
    forumPostsState: UiState<List<ForumPost>>,
    likedPostIds: Set<String>,
    initialTab: Int = 0,
    onOpenConversation: (Conversation) -> Unit,
    onOpenForumPost: (ForumPost) -> Unit,
    onToggleLikePost: (String) -> Unit,
    onCreateForumPost: (String, String, String, () -> Unit) -> Unit,
    onJumpToNetwork: () -> Unit
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    var forumCategory by remember { mutableStateOf("All") }
    var showNewPostSheet by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "Connect",
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Live Muslim chats & Fulton community forums",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        icon = { Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.testTag("connect_tab_chats")
                    ) {
                        Text("Live Chats")
                    }
                    SegmentedButton(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        icon = { Icon(Icons.Outlined.Forum, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.testTag("connect_tab_forums")
                    ) {
                        Text("Forums")
                    }
                }
            }

            if (selectedTab == 0) {
                ChatsListPane(
                    currentUserId = currentUserId,
                    communityRoomsState = communityRoomsState,
                    directRoomsState = directRoomsState,
                    onOpenConversation = onOpenConversation,
                    onJumpToNetwork = onJumpToNetwork
                )
            } else {
                ForumsListPane(
                    forumPostsState = forumPostsState,
                    selectedCategory = forumCategory,
                    likedPostIds = likedPostIds,
                    onSelectCategory = { forumCategory = it },
                    onOpenPost = onOpenForumPost,
                    onToggleLike = onToggleLikePost,
                    onCreateClick = { showNewPostSheet = true }
                )
            }
        }

        if (selectedTab == 1) {
            FloatingActionButton(
                onClick = { showNewPostSheet = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("new_forum_post_fab")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "New forum topic")
            }
        }
    }

    if (showNewPostSheet) {
        ModalBottomSheet(
            onDismissRequest = { showNewPostSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            NewForumPostSheet(
                onSubmit = { cat, title, body ->
                    onCreateForumPost(cat, title, body) { showNewPostSheet = false }
                }
            )
        }
    }
}

@Composable
private fun ChatsListPane(
    currentUserId: String,
    communityRoomsState: UiState<List<Conversation>>,
    directRoomsState: UiState<List<Conversation>>,
    onOpenConversation: (Conversation) -> Unit,
    onJumpToNetwork: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Community Channels",
                subtitle = "Open to all signed-in Fulton & Mid-MO Muslims"
            )
        }

        when (communityRoomsState) {
            is UiState.Loading -> item {
                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> item {
                EmptyStateCard(Icons.Outlined.Groups, "Unable to load channels", communityRoomsState.message)
            }
            is UiState.Success -> {
                items(communityRoomsState.data, key = { it.id }) { room ->
                    ConversationRowCard(
                        title = room.title,
                        subtitle = room.lastMessageText.ifBlank { room.description },
                        timeLabel = formatShortTime(room.lastMessageAt),
                        badge = "Group",
                        isDirect = false,
                        onClick = { onOpenConversation(room) }
                    )
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            SectionHeader(
                title = "Direct Messages",
                subtitle = "Private 1-on-1 conversations",
                trailing = {
                    TextButton(onClick = onJumpToNetwork) {
                        Text("Find Members")
                    }
                }
            )
        }

        when (directRoomsState) {
            is UiState.Loading -> item {
                Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                }
            }
            is UiState.Error -> item {
                EmptyStateCard(Icons.Outlined.Person, "Unable to load messages", directRoomsState.message)
            }
            is UiState.Success -> {
                if (directRoomsState.data.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.ChatBubbleOutline,
                            title = "No private chats yet",
                            description = "Browse the Network tab inside Directory to message a Fulton neighbor or student directly.",
                            action = {
                                Button(onClick = onJumpToNetwork, shape = RoundedCornerShape(12.dp)) {
                                    Text("Browse Fulton Network")
                                }
                            }
                        )
                    }
                } else {
                    items(directRoomsState.data, key = { it.id }) { dm ->
                        ConversationRowCard(
                            title = dm.displayTitleFor(currentUserId),
                            subtitle = dm.lastMessageText,
                            timeLabel = formatShortTime(dm.lastMessageAt),
                            badge = "DM",
                            isDirect = true,
                            onClick = { onOpenConversation(dm) }
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun ConversationRowCard(
    title: String,
    subtitle: String,
    timeLabel: String,
    badge: String,
    isDirect: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("conversation_card_$title"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isDirect) {
                MonogramAvatar(name = title, size = 46.dp)
            } else {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Groups,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = timeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusPill(
                        text = badge,
                        containerColor = if (isDirect) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primaryContainer,
                        contentColor = if (isDirect) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ForumsListPane(
    forumPostsState: UiState<List<ForumPost>>,
    selectedCategory: String,
    likedPostIds: Set<String>,
    onSelectCategory: (String) -> Unit,
    onOpenPost: (ForumPost) -> Unit,
    onToggleLike: (String) -> Unit,
    onCreateClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SeedData.forumCategories.forEach { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { onSelectCategory(cat) },
                    label = { Text(cat) }
                )
            }
        }

        when (forumPostsState) {
            is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            is UiState.Error -> Box(Modifier.padding(16.dp)) {
                EmptyStateCard(Icons.Outlined.Forum, "Unable to load forum", forumPostsState.message)
            }
            is UiState.Success -> {
                val filtered = if (selectedCategory == "All") {
                    forumPostsState.data
                } else {
                    forumPostsState.data.filter { it.category == selectedCategory }
                }
                if (filtered.isEmpty()) {
                    Box(Modifier.padding(16.dp)) {
                        EmptyStateCard(
                            icon = Icons.Outlined.Forum,
                            title = "No topics in $selectedCategory yet",
                            description = "Start a conversation, ask an Islamic question, or organize local volunteers.",
                            action = {
                                Button(onClick = onCreateClick, shape = RoundedCornerShape(12.dp)) {
                                    Text("Start a Topic")
                                }
                            }
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filtered, key = { it.id }) { post ->
                            ForumPostCard(
                                post = post,
                                liked = likedPostIds.contains(post.id),
                                onOpen = { onOpenPost(post) },
                                onToggleLike = { onToggleLike(post.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ForumPostCard(
    post: ForumPost,
    liked: Boolean,
    onOpen: () -> Unit,
    onToggleLike: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .testTag("forum_post_${post.id}"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MonogramAvatar(name = post.authorName, size = 32.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(post.authorName, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                        Text("${post.authorRole} • ${formatPostDate(post.createdAt)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                StatusPill(
                    text = post.category,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(post.title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = post.body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                IconButton(
                    onClick = onToggleLike,
                    modifier = Modifier.testTag("like_post_${post.id}")
                ) {
                    Icon(
                        imageVector = if (liked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = if (liked) "Remove like" else "Like topic",
                        tint = if (liked) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = "${post.likeCount}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Outlined.ChatBubbleOutline,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${post.replyCount} replies",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun ChatRoomScreen(
    conversation: Conversation,
    currentUserId: String,
    messagesState: UiState<List<ChatMessage>>,
    onSendMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var draft by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val messages = (messagesState as? UiState.Success)?.data ?: emptyList()
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to chats")
                }
                Spacer(modifier = Modifier.width(4.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = conversation.displayTitleFor(currentUserId),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (conversation.roomType == "community") "Live Community Channel" else "Private Direct Message",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (messagesState) {
                is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                is UiState.Error -> Box(Modifier.padding(16.dp)) {
                    EmptyStateCard(Icons.Outlined.ChatBubbleOutline, "Unable to load messages", messagesState.message)
                }
                is UiState.Success -> {
                    if (messagesState.data.isEmpty()) {
                        Box(Modifier.padding(24.dp).align(Alignment.Center)) {
                            EmptyStateCard(
                                icon = Icons.Outlined.ChatBubbleOutline,
                                title = "Say Assalamu Alaikum",
                                description = "Start the conversation in ${conversation.displayTitleFor(currentUserId)}."
                            )
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(messagesState.data, key = { it.id }) { msg ->
                                val isMine = msg.senderId == currentUserId
                                MessageBubble(message = msg, isMine = isMine)
                            }
                        }
                    }
                }
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { if (it.length <= 1500) draft = it },
                    placeholder = { Text("Write a message…") },
                    shape = RoundedCornerShape(24.dp),
                    maxLines = 4,
                    modifier = Modifier.weight(1f).testTag("chat_message_input")
                )
                IconButton(
                    onClick = {
                        val trimmed = draft.trim()
                        if (trimmed.isNotEmpty()) {
                            onSendMessage(trimmed)
                            draft = ""
                        }
                    },
                    enabled = draft.isNotBlank(),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            if (draft.isNotBlank()) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant
                        )
                        .testTag("chat_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send message",
                        tint = if (draft.isNotBlank()) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MessageBubble(message: ChatMessage, isMine: Boolean) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
    ) {
        if (!isMine) {
            Text(
                text = message.senderName,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp, bottom = 2.dp)
            )
        }
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isMine) 18.dp else 4.dp,
                bottomEnd = if (isMine) 4.dp else 18.dp
            ),
            color = if (isMine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
            border = if (isMine) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.widthIn(max = 290.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = formatShortTime(message.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isMine) Color.White.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }
    }
}

@Composable
fun ForumDetailScreen(
    post: ForumPost,
    liked: Boolean,
    repliesState: UiState<List<ForumReply>>,
    onToggleLike: () -> Unit,
    onAddReply: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var replyDraft by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("forum_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to forum")
                }
                Text(
                    text = "Discussion Thread",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onToggleLike) {
                    Icon(
                        imageVector = if (liked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Like topic",
                        tint = if (liked) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        StatusPill(
                            text = post.category,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(post.title, style = MaterialTheme.typography.headlineMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "By ${post.authorName} (${post.authorRole}) • ${formatPostDate(post.createdAt)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(post.body, style = MaterialTheme.typography.bodyLarge)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "${post.likeCount} likes • ${post.replyCount} replies",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            item {
                SectionHeader(title = "Replies")
            }

            when (repliesState) {
                is UiState.Loading -> item {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> item {
                    EmptyStateCard(Icons.Outlined.Forum, "Unable to load replies", repliesState.message)
                }
                is UiState.Success -> {
                    if (repliesState.data.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Outlined.ChatBubbleOutline,
                                title = "No replies yet",
                                description = "Share helpful thoughts, references, or a warm greeting below."
                            )
                        }
                    } else {
                        items(repliesState.data, key = { it.id }) { reply ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        MonogramAvatar(name = reply.authorName, size = 28.dp)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "${reply.authorName} • ${reply.authorRole}",
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(reply.body, style = MaterialTheme.typography.bodyMedium)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = formatPostDate(reply.createdAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = replyDraft,
                    onValueChange = { if (it.length <= 2000) replyDraft = it },
                    placeholder = { Text("Add a respectful reply…") },
                    shape = RoundedCornerShape(24.dp),
                    maxLines = 3,
                    modifier = Modifier.weight(1f).testTag("forum_reply_input")
                )
                IconButton(
                    onClick = {
                        val trimmed = replyDraft.trim()
                        if (trimmed.isNotEmpty()) {
                            onAddReply(trimmed)
                            replyDraft = ""
                        }
                    },
                    enabled = replyDraft.isNotBlank(),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            if (replyDraft.isNotBlank()) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant
                        )
                        .testTag("forum_reply_send_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Post reply",
                        tint = if (replyDraft.isNotBlank()) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NewForumPostSheet(onSubmit: (String, String, String) -> Unit) {
    val cats = SeedData.forumCategories.filter { it != "All" }
    var category by remember { mutableStateOf(cats.first()) }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("New Forum Topic", style = MaterialTheme.typography.headlineSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            cats.forEach { cat ->
                FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
            }
        }
        OutlinedTextField(
            value = title,
            onValueChange = { title = it; error = null },
            label = { Text("Topic Title") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("forum_title_input")
        )
        OutlinedTextField(
            value = body,
            onValueChange = { body = it; error = null },
            label = { Text("Share your question, reminder, or local update") },
            minLines = 3,
            maxLines = 6,
            modifier = Modifier.fillMaxWidth().testTag("forum_body_input")
        )
        if (!error.isNullOrBlank()) {
            Text(error.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        Button(
            onClick = {
                when {
                    title.trim().length < 3 -> error = "Title needs at least 3 characters."
                    body.trim().length < 5 -> error = "Please write a brief message (5+ characters)."
                    else -> onSubmit(category, title, body)
                }
            },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("submit_forum_post_button")
        ) {
            Text("Post to Forum")
        }
    }
}
