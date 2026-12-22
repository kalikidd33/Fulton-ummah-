package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Directions
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Mosque
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CommunityProfile
import com.example.data.DirectoryPlace
import com.example.data.LeaderContact
import com.example.data.SeedData
import com.example.data.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.IntentHelper
import com.example.ui.components.MonogramAvatar
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DirectoryScreen(
    currentUserId: String,
    places: List<DirectoryPlace>,
    profilesState: UiState<List<CommunityProfile>>,
    initialTab: Int = 0,
    onAddPlace: (String, String, String, String, String, String, String, String, String, () -> Unit) -> Unit,
    onMessageMember: (CommunityProfile) -> Unit
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    var placeFilter by remember { mutableStateOf("all") }
    var showAddPlaceSheet by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(
                text = "Local Directory",
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Mosques, halal food, leaders & Muslims near Fulton, MO",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 3),
                    modifier = Modifier.testTag("directory_tab_places")
                ) { Text("Places") }
                SegmentedButton(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 3),
                    modifier = Modifier.testTag("directory_tab_leaders")
                ) { Text("Leaders") }
                SegmentedButton(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    shape = SegmentedButtonDefaults.itemShape(2, 3),
                    modifier = Modifier.testTag("directory_tab_network")
                ) { Text("Network") }
            }
        }

        when (selectedTab) {
            0 -> PlacesDirectoryPane(
                places = places,
                filter = placeFilter,
                onFilterChange = { placeFilter = it },
                onAddClick = { showAddPlaceSheet = true }
            )
            1 -> LeadersDirectoryPane()
            2 -> NetworkDirectoryPane(
                currentUserId = currentUserId,
                profilesState = profilesState,
                onMessageMember = onMessageMember
            )
        }
    }

    if (showAddPlaceSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAddPlaceSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            AddPlaceSheetContent(
                onSubmit = { name, type, tag, area, addr, phone, web, hours, notes ->
                    onAddPlace(name, type, tag, area, addr, phone, web, hours, notes) {
                        showAddPlaceSheet = false
                    }
                }
            )
        }
    }
}

@Composable
private fun PlacesDirectoryPane(
    places: List<DirectoryPlace>,
    filter: String,
    onFilterChange: (String) -> Unit,
    onAddClick: () -> Unit
) {
    val context = LocalContext.current
    val filtered = if (filter == "all") places else places.filter { it.placeType == filter }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Dual visual highlights strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HighlightBannerTile(
                    title = "Mosques",
                    subtitle = "Columbia & JC",
                    imageRes = R.drawable.img_mosque_directory,
                    modifier = Modifier.weight(1f)
                )
                HighlightBannerTile(
                    title = "Halal Food",
                    subtitle = "Restaurants & Markets",
                    imageRes = R.drawable.img_halal_food,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf("all" to "All", "mosque" to "Mosques", "restaurant" to "Halal Food", "market" to "Markets").forEach { (key, label) ->
                    FilterChip(
                        selected = filter == key,
                        onClick = { onFilterChange(key) },
                        label = { Text(label) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            SectionHeader(
                title = "Mid-Missouri Listings",
                subtitle = "Fulton is ~28 min from Columbia's main halal hub",
                trailing = {
                    Button(
                        onClick = onAddClick,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("add_place_button")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add")
                    }
                }
            )
        }

        items(filtered, key = { it.id }) { place ->
            DirectoryPlaceCard(
                place = place,
                onCall = { IntentHelper.dial(context, place.phone) },
                onDirections = { IntentHelper.openMaps(context, place.address, place.name) },
                onWebsite = { IntentHelper.openUrl(context, place.website) },
                onShare = {
                    IntentHelper.shareText(
                        context,
                        place.name,
                        "${place.name} (${place.halalTag})\n${place.address}\n${place.phone}".trim()
                    )
                }
            )
        }

        item { Spacer(modifier = Modifier.height(14.dp)) }
    }
}

@Composable
private fun HighlightBannerTile(
    title: String,
    subtitle: String,
    imageRes: Int,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.height(104.dp),
        shape = RoundedCornerShape(18.dp),
        shadowElevation = 1.dp
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = imageRes),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color(0xFF0A241C).copy(alpha = 0.82f))
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp)
            ) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.84f))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DirectoryPlaceCard(
    place: DirectoryPlace,
    onCall: () -> Unit,
    onDirections: () -> Unit,
    onWebsite: () -> Unit,
    onShare: () -> Unit
) {
    val icon = when (place.placeType) {
        "mosque" -> Icons.Outlined.Mosque
        "market" -> Icons.Outlined.Storefront
        else -> Icons.Outlined.Restaurant
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    StatusPill(
                        text = place.halalTag.ifBlank { place.placeType.replaceFirstChar { it.uppercase() } },
                        icon = icon,
                        containerColor = if (place.placeType == "mosque") MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = if (place.placeType == "mosque") MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(place.name, style = MaterialTheme.typography.headlineSmall)
                    Text(place.area, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = onShare) {
                    Icon(Icons.Outlined.Share, contentDescription = "Share ${place.name}", modifier = Modifier.size(20.dp))
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.LocationOn, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.width(4.dp))
                Text(place.address, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (place.hours.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(place.hours, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (place.notes.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(place.notes, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            }
            Spacer(modifier = Modifier.height(12.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = onDirections,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Outlined.Directions, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Directions")
                }
                if (place.phone.isNotBlank()) {
                    OutlinedButton(
                        onClick = onCall,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Outlined.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Call")
                    }
                }
                if (place.website.isNotBlank()) {
                    OutlinedButton(
                        onClick = onWebsite,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Outlined.Language, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Website")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LeadersDirectoryPane() {
    val context = LocalContext.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Mosque & Leadership Contacts",
                subtitle = "Official public inquiry lines for Mid-Missouri Islamic centers"
            )
        }
        items(SeedData.officialLeaderContacts, key = { it.id }) { leader ->
            LeaderContactCard(
                leader = leader,
                onCall = { IntentHelper.dial(context, leader.phone) },
                onEmail = { IntentHelper.email(context, leader.email, "Inquiry from Fulton Ummah") },
                onWebsite = { IntentHelper.openUrl(context, leader.website) }
            )
        }
        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LeaderContactCard(
    leader: LeaderContact,
    onCall: () -> Unit,
    onEmail: () -> Unit,
    onWebsite: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MonogramAvatar(name = leader.name, size = 48.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(leader.name, style = MaterialTheme.typography.titleMedium)
                        Icon(Icons.Outlined.VerifiedUser, contentDescription = "Official contact", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    }
                    Text(leader.title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    Text("${leader.organization} • ${leader.area}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                leader.focusAreas.forEach { area ->
                    StatusPill(text = area)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(leader.availability, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (leader.phone.isNotBlank()) {
                    Button(
                        onClick = onCall,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Outlined.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(leader.phone)
                    }
                }
                if (leader.email.isNotBlank()) {
                    OutlinedButton(onClick = onEmail, shape = RoundedCornerShape(12.dp)) {
                        Icon(Icons.Outlined.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Email")
                    }
                }
                if (leader.website.isNotBlank()) {
                    OutlinedButton(onClick = onWebsite, shape = RoundedCornerShape(12.dp)) {
                        Icon(Icons.Outlined.Language, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Website")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NetworkDirectoryPane(
    currentUserId: String,
    profilesState: UiState<List<CommunityProfile>>,
    onMessageMember: (CommunityProfile) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Fulton Muslims Network",
                subtitle = "Connect privately in-app • Email & phone stay protected"
            )
        }
        when (profilesState) {
            is UiState.Loading -> item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> item {
                EmptyStateCard(Icons.Outlined.Groups, "Unable to load members", profilesState.message)
            }
            is UiState.Success -> {
                if (profilesState.data.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.Groups,
                            title = "Community directory is growing",
                            description = "Update your Profile tab so neighbors, students, and families can network with you."
                        )
                    }
                } else {
                    items(profilesState.data, key = { it.userId }) { member ->
                        val isMe = member.userId == currentUserId
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    MonogramAvatar(name = member.displayName, size = 46.dp)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(member.displayName, style = MaterialTheme.typography.titleMedium)
                                            if (isMe) StatusPill("You")
                                        }
                                        val meta = listOf(member.communityRole, member.area, member.profession)
                                            .filter { it.isNotBlank() }
                                            .joinToString(" • ")
                                        Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                                if (member.bio.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(member.bio, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                }
                                if (member.interests.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        member.interests.forEach { interest ->
                                            StatusPill(
                                                text = interest,
                                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                                if (!isMe && member.acceptingDms) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Button(
                                        onClick = { onMessageMember(member) },
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                        modifier = Modifier.testTag("message_member_${member.userId}")
                                    ) {
                                        Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Message")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(14.dp)) }
    }
}

@Composable
private fun AddPlaceSheetContent(
    onSubmit: (String, String, String, String, String, String, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var placeType by remember { mutableStateOf("restaurant") }
    var halalTag by remember { mutableStateOf("Halal Options") }
    var area by remember { mutableStateOf("Fulton, MO") }
    var address by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var website by remember { mutableStateOf("") }
    var hours by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Suggest a Mosque or Halal Spot", style = MaterialTheme.typography.headlineSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("mosque" to "Mosque", "restaurant" to "Restaurant", "market" to "Market").forEach { (k, l) ->
                FilterChip(selected = placeType == k, onClick = { placeType = k }, label = { Text(l) })
            }
        }
        OutlinedTextField(value = name, onValueChange = { name = it; error = null }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = address, onValueChange = { address = it; error = null }, label = { Text("Street Address & City") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = area, onValueChange = { area = it }, label = { Text("Area") }, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(value = halalTag, onValueChange = { halalTag = it }, label = { Text("Tag") }, singleLine = true, modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone (optional)") }, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(value = hours, onValueChange = { hours = it }, label = { Text("Hours") }, singleLine = true, modifier = Modifier.weight(1f))
        }
        OutlinedTextField(value = website, onValueChange = { website = it }, label = { Text("Website (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes (e.g., halal verification tip)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
        if (!error.isNullOrBlank()) {
            Text(error.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        Button(
            onClick = {
                when {
                    name.trim().length < 2 -> error = "Please enter a name."
                    address.trim().length < 3 -> error = "Please enter an address."
                    else -> onSubmit(name, placeType, halalTag, area, address, phone, website, hours, notes)
                }
            },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Text("Add to Directory")
        }
    }
}
