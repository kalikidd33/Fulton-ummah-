package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CharityPledge
import com.example.data.CommunityProfile
import com.example.data.PrayerMethod
import com.example.data.PrivateSettings
import com.example.data.SeedData
import com.example.data.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MonogramAvatar
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    profile: CommunityProfile?,
    settings: PrivateSettings?,
    pledgesState: UiState<List<CharityPledge>>,
    fallbackDisplayName: String,
    fallbackEmail: String,
    myPostCount: Int,
    myRsvpCount: Int,
    onSaveProfile: (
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
    ) -> Unit,
    onSignOut: () -> Unit
) {
    var displayName by remember { mutableStateOf(fallbackDisplayName) }
    var communityRole by remember { mutableStateOf("Member") }
    var area by remember { mutableStateOf("Fulton, MO") }
    var profession by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf("") }
    var interests by remember { mutableStateOf<List<String>>(emptyList()) }
    var acceptingDms by remember { mutableStateOf(true) }

    var email by remember { mutableStateOf(fallbackEmail) }
    var phone by remember { mutableStateOf("") }
    var notifyPrayers by remember { mutableStateOf(true) }
    var notifyEvents by remember { mutableStateOf(true) }
    var prayerMethod by remember { mutableStateOf(PrayerMethod.ISNA) }
    var asrHanafi by remember { mutableStateOf(false) }
    var leadMinutes by remember { mutableIntStateOf(10) }

    var initialized by remember { mutableStateOf(false) }
    LaunchedEffect(profile, settings) {
        if (!initialized && (profile != null || settings != null)) {
            if (profile != null) {
                displayName = profile.displayName.ifBlank { fallbackDisplayName }
                communityRole = profile.communityRole.ifBlank { "Member" }
                area = profile.area.ifBlank { "Fulton, MO" }
                profession = profile.profession
                bio = profile.bio
                interests = profile.interests
                acceptingDms = profile.acceptingDms
            }
            if (settings != null) {
                email = settings.email.ifBlank { fallbackEmail }
                phone = settings.phone
                notifyPrayers = settings.notifyPrayers
                notifyEvents = settings.notifyEvents
                prayerMethod = PrayerMethod.fromId(settings.prayerMethod)
                asrHanafi = settings.asrHanafi
                leadMinutes = settings.leadMinutes.toInt()
            }
            initialized = true
        }
    }

    val pledgeList = (pledgesState as? UiState.Success)?.data ?: emptyList()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // --- HEADER CARD ---
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MonogramAvatar(name = displayName.ifBlank { "F" }, size = 60.dp)
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = displayName.ifBlank { "Fulton Neighbor" },
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "$communityRole • $area",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        ProfileStatColumn("$myPostCount", "Forum Posts")
                        ProfileStatColumn("$myRsvpCount", "Event RSVPs")
                        ProfileStatColumn("${pledgeList.size}", "Pledges")
                    }
                }
            }
        }

        // --- PUBLIC NETWORKING PROFILE ---
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionHeader(
                        title = "Community Networking Card",
                        subtitle = "Shown to signed-in Fulton Muslims in the Network tab"
                    )
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { if (it.length <= 60) displayName = it },
                        label = { Text("Display Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("profile_name_input")
                    )
                    Text("Community Role", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SeedData.communityRoles.forEach { role ->
                            FilterChip(
                                selected = communityRole == role,
                                onClick = { communityRole = role },
                                label = { Text(role) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = area,
                            onValueChange = { if (it.length <= 80) area = it },
                            label = { Text("Area / Campus") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = profession,
                            onValueChange = { if (it.length <= 80) profession = it },
                            label = { Text("Work / Major") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = bio,
                        onValueChange = { if (it.length <= 400) bio = it },
                        label = { Text("Short Intro") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Interests", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        SeedData.interestOptions.forEach { interest ->
                            val selected = interests.contains(interest)
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    interests = if (selected) interests - interest else (interests + interest).take(10)
                                },
                                label = { Text(interest) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Allow Direct Messages", style = MaterialTheme.typography.titleSmall)
                            Text("Let Fulton neighbors start a 1-on-1 chat", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = acceptingDms, onCheckedChange = { acceptingDms = it })
                    }
                }
            }
        }

        // --- PRIVATE CONTACT & NOTIFICATION PREFS ---
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                        Text("Private Contact & Alerts", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        "Stored privately for your account only — never exposed in the public directory.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = email,
                        onValueChange = { if (it.length <= 160) email = it },
                        label = { Text("Email (Private)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { if (it.length <= 40) phone = it },
                        label = { Text("Phone (Private)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Prayer Time Notifications", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = notifyPrayers, onCheckedChange = { notifyPrayers = it })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Community Event Alerts", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = notifyEvents, onCheckedChange = { notifyEvents = it })
                    }
                    Button(
                        onClick = {
                            onSaveProfile(
                                displayName, communityRole, area, profession, bio,
                                interests, acceptingDms, email, phone,
                                notifyPrayers, notifyEvents, prayerMethod, asrHanafi, leadMinutes
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_profile_button")
                    ) {
                        Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Save Profile & Preferences")
                    }
                }
            }
        }

        // --- MY PLEDGES HISTORY ---
        item {
            SectionHeader(
                title = "My Charity Pledges",
                subtitle = "Private record of your sadaqah commitments"
            )
        }

        if (pledgeList.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.VolunteerActivism,
                    title = "No pledges recorded yet",
                    description = "Visit the Charity tab to support local Fulton food boxes, mosque upkeep, or student funds."
                )
            }
        } else {
            val moneyFmt = NumberFormat.getCurrencyInstance(Locale.US).apply { maximumFractionDigits = 0 }
            items(pledgeList, key = { it.id }) { pledge ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(pledge.projectTitle, style = MaterialTheme.typography.titleSmall)
                            if (pledge.note.isNotBlank()) {
                                Text(pledge.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (pledge.anonymous) {
                                Spacer(modifier = Modifier.height(4.dp))
                                StatusPill("Private")
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = moneyFmt.format(pledge.amountCents / 100.0),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // --- SIGN OUT ---
        item {
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sign Out")
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun ProfileStatColumn(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
        )
    }
}
