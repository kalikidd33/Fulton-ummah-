package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CommunityEvent
import com.example.data.DailyPrayerSchedule
import com.example.data.PrayerMethod
import com.example.data.PrayerName
import com.example.data.PrayerTimeEntry
import com.example.data.PrivateSettings
import com.example.data.SeedData
import com.example.data.UiState
import com.example.notifications.NotificationHelper
import com.example.notifications.PrayerTimeCalculator
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.IslamicStarDecoration
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.BrassLight
import com.example.ui.theme.EmeraldPrimary
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HomePrayerScreen(
    schedule: DailyPrayerSchedule,
    nowMillis: Long,
    settings: PrivateSettings?,
    mutedPrayers: Set<String>,
    eventsState: UiState<List<CommunityEvent>>,
    rsvpedEventIds: Set<String>,
    onToggleMutePrayer: (String) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onSaveQuickSettings: (Boolean, Boolean, PrayerMethod, Boolean, Int) -> Unit,
    onToggleRsvp: (CommunityEvent) -> Unit,
    onCreateEvent: (String, String, String, String, String, Long, String, () -> Unit) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showCreateEventSheet by remember { mutableStateOf(false) }

    val hasPerm = NotificationHelper.hasNotificationPermission(context)
    val prayersEnabled = settings?.notifyPrayers ?: true
    val eventsEnabled = settings?.notifyEvents ?: true
    val currentMethod = PrayerMethod.fromId(settings?.prayerMethod ?: PrayerMethod.ISNA.id)
    val isHanafi = settings?.asrHanafi ?: false
    val leadMinutes = (settings?.leadMinutes ?: 10L).toInt()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // --- HERO PRAYER COUNTDOWN CARD ---
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                color = EmeraldPrimary,
                shadowElevation = 2.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(226.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_prayer),
                        contentDescription = "Courtyard arch for Fulton prayer schedule",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xFF0A3D30).copy(alpha = 0.90f),
                                        Color(0xFF0F5C48).copy(alpha = 0.72f),
                                        Color(0xFF093126).copy(alpha = 0.88f)
                                    )
                                )
                            )
                    )
                    IslamicStarDecoration(
                        modifier = Modifier
                            .size(140.dp)
                            .align(Alignment.TopEnd)
                            .padding(end = 4.dp, top = 4.dp),
                        color = BrassLight.copy(alpha = 0.30f)
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = schedule.locationLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                                Text(
                                    text = "${schedule.gregorianDate} • ${schedule.hijriDate}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.84f)
                                )
                            }
                            StatusPill(
                                text = "Qibla ${schedule.qiblaBearingDegrees.roundToInt()}° NE",
                                containerColor = Color(0xFF102A22).copy(alpha = 0.65f),
                                contentColor = BrassLight,
                                icon = Icons.Outlined.Explore
                            )
                        }

                        Column {
                            Text(
                                text = "NEXT PRAYER",
                                style = MaterialTheme.typography.labelSmall,
                                color = BrassLight,
                                letterSpacing = 1.2.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.Bottom) {
                                    Text(
                                        text = schedule.nextEntry.prayer.displayName,
                                        style = MaterialTheme.typography.displayMedium,
                                        color = Color.White
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = schedule.nextEntry.prayer.arabicName,
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = BrassLight,
                                        modifier = Modifier.padding(bottom = 3.dp)
                                    )
                                }
                                Text(
                                    text = schedule.nextEntry.formattedTime,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Schedule,
                                    contentDescription = null,
                                    tint = BrassLight,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "In ${PrayerTimeCalculator.formatCountdown(schedule.nextEntry.epochMillis, nowMillis)}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = BrassLight
                                )
                                Text(
                                    text = " • ${schedule.method.id}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.78f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // --- NOTIFICATION QUICK ACTIONS ---
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { showSettingsSheet = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("prayer_settings_button")
                ) {
                    Icon(Icons.Outlined.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Alert Settings")
                }
                Button(
                    onClick = {
                        if (!hasPerm) {
                            onRequestNotificationPermission()
                        } else {
                            NotificationHelper.sendTestPrayerNotification(
                                context,
                                schedule.nextEntry.prayer.displayName,
                                schedule.nextEntry.formattedTime
                            )
                            onToast("Sent test prayer alert for Fulton, MO!")
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("test_prayer_alert_button")
                ) {
                    Icon(Icons.Outlined.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (hasPerm) "Test Alert" else "Enable Alerts")
                }
            }
        }

        // --- TODAY'S PRAYER SCHEDULE ---
        item {
            SectionHeader(
                title = "Today's Schedule",
                subtitle = schedule.coordinatesLabel
            )
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(vertical = 6.dp)) {
                    schedule.entries.forEachIndexed { idx, entry ->
                        PrayerScheduleRow(
                            entry = entry,
                            muted = mutedPrayers.contains(entry.prayer.name) || !prayersEnabled,
                            onToggleMute = {
                                if (!hasPerm) {
                                    onRequestNotificationPermission()
                                }
                                onToggleMutePrayer(entry.prayer.name)
                            }
                        )
                        if (idx < schedule.entries.lastIndex) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .height(1.dp)
                                    .background(MaterialTheme.colorScheme.outlineVariant)
                            )
                        }
                    }
                }
            }
        }

        // --- FULTON COMMUNITY EVENTS ---
        item {
            SectionHeader(
                title = "Fulton Community Events",
                subtitle = "Live announcements & local reminder alerts",
                trailing = {
                    Button(
                        onClick = { showCreateEventSheet = true },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("create_event_button")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Post Event")
                    }
                }
            )
        }

        when (eventsState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }

            is UiState.Error -> {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.CalendarMonth,
                        title = "Unable to load events",
                        description = eventsState.message
                    )
                }
            }

            is UiState.Success -> {
                if (eventsState.data.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.CalendarMonth,
                            title = "No upcoming events yet",
                            description = "Be the first to announce a Jumu'ah carpool, halaqah, or potluck in Fulton."
                        )
                    }
                } else {
                    items(eventsState.data, key = { it.id }) { event ->
                        CommunityEventCard(
                            event = event,
                            isGoing = rsvpedEventIds.contains(event.id),
                            onToggleRsvp = {
                                if (!hasPerm) onRequestNotificationPermission()
                                onToggleRsvp(event)
                            }
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (showSettingsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSettingsSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            PrayerSettingsSheetContent(
                prayersEnabled = prayersEnabled,
                eventsEnabled = eventsEnabled,
                method = currentMethod,
                asrHanafi = isHanafi,
                leadMinutes = leadMinutes,
                onSave = { pOn, eOn, m, hanafi, lead ->
                    if (pOn || eOn) onRequestNotificationPermission()
                    onSaveQuickSettings(pOn, eOn, m, hanafi, lead)
                    showSettingsSheet = false
                }
            )
        }
    }

    if (showCreateEventSheet) {
        ModalBottomSheet(
            onDismissRequest = { showCreateEventSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            CreateEventSheetContent(
                onCreate = { title, cat, loc, dateText, timeText, epoch, desc ->
                    onCreateEvent(title, cat, loc, dateText, timeText, epoch, desc) {
                        showCreateEventSheet = false
                    }
                }
            )
        }
    }
}

@Composable
private fun PrayerScheduleRow(
    entry: PrayerTimeEntry,
    muted: Boolean,
    onToggleMute: () -> Unit
) {
    val bgColor = if (entry.nextPrayer) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    } else {
        Color.Transparent
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(bgColor)
            .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = entry.prayer.displayName,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = if (entry.nextPrayer) FontWeight.Bold else FontWeight.SemiBold
                    ),
                    color = if (entry.passed && !entry.nextPrayer) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
                Text(
                    text = entry.prayer.arabicName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                if (entry.nextPrayer) {
                    StatusPill(
                        text = "Next",
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
        Text(
            text = entry.formattedTime,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = if (entry.nextPrayer) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (entry.nextPrayer) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurface
        )
        if (entry.prayer != PrayerName.SUNRISE) {
            IconButton(
                onClick = onToggleMute,
                modifier = Modifier.testTag("toggle_alarm_${entry.prayer.name.lowercase()}")
            ) {
                Icon(
                    imageVector = if (muted) Icons.Outlined.NotificationsOff else Icons.Rounded.NotificationsActive,
                    contentDescription = if (muted) "Enable ${entry.prayer.displayName} alert" else "Mute ${entry.prayer.displayName} alert",
                    tint = if (muted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        } else {
            Spacer(modifier = Modifier.width(48.dp))
        }
    }
}

@Composable
private fun CommunityEventCard(
    event: CommunityEvent,
    isGoing: Boolean,
    onToggleRsvp: () -> Unit
) {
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
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(
                    text = event.category,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text(
                    text = "${event.eventDateText} • ${event.eventTimeText}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = event.title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Outlined.LocationOn,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = event.location,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (event.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = event.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${event.rsvpCount} attending • Posted by ${event.creatorName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                if (isGoing) {
                    Button(
                        onClick = onToggleRsvp,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier.testTag("rsvp_event_${event.id}")
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Going")
                    }
                } else {
                    OutlinedButton(
                        onClick = onToggleRsvp,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("rsvp_event_${event.id}")
                    ) {
                        Icon(Icons.Rounded.NotificationsNone, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("RSVP & Remind")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PrayerSettingsSheetContent(
    prayersEnabled: Boolean,
    eventsEnabled: Boolean,
    method: PrayerMethod,
    asrHanafi: Boolean,
    leadMinutes: Int,
    onSave: (Boolean, Boolean, PrayerMethod, Boolean, Int) -> Unit
) {
    var pEnabled by remember { mutableStateOf(prayersEnabled) }
    var eEnabled by remember { mutableStateOf(eventsEnabled) }
    var selMethod by remember { mutableStateOf(method) }
    var hanafi by remember { mutableStateOf(asrHanafi) }
    var lead by remember { mutableIntStateOf(leadMinutes) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Prayer & Event Alerts", style = MaterialTheme.typography.headlineSmall)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Daily Prayer Notifications", style = MaterialTheme.typography.titleSmall)
                Text("Scheduled automatically for Fulton, MO", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = pEnabled, onCheckedChange = { pEnabled = it })
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Community Event Alerts", style = MaterialTheme.typography.titleSmall)
                Text("Local alert when new Fulton events are posted", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = eEnabled, onCheckedChange = { eEnabled = it })
        }

        Text("Calculation Method", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PrayerMethod.entries.forEach { m ->
                FilterChip(
                    selected = selMethod == m,
                    onClick = { selMethod = m },
                    label = { Text(m.id) }
                )
            }
        }

        Text("Reminder Lead Time", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(0, 5, 10, 15, 30).forEach { mins ->
                FilterChip(
                    selected = lead == mins,
                    onClick = { lead = mins },
                    label = { Text(if (mins == 0) "At time" else "${mins}m before") }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Hanafi Asr Calculation", style = MaterialTheme.typography.titleSmall)
                Text("Use later Asr shadow ratio", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = hanafi, onCheckedChange = { hanafi = it })
        }

        Button(
            onClick = { onSave(pEnabled, eEnabled, selMethod, hanafi, lead) },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Text("Save Preferences")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateEventSheetContent(
    onCreate: (String, String, String, String, String, Long, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(SeedData.eventCategories.first()) }
    var location by remember { mutableStateOf("Fulton, MO") }
    var daysAhead by remember { mutableIntStateOf(2) }
    var hour24 by remember { mutableIntStateOf(18) }
    var description by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val tz = TimeZone.getTimeZone("America/Chicago")
    val previewCal = remember(daysAhead, hour24) {
        Calendar.getInstance(tz).apply {
            add(Calendar.DAY_OF_YEAR, daysAhead)
            set(Calendar.HOUR_OF_DAY, hour24)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
        }
    }
    val dateFmt = remember { SimpleDateFormat("EEE, MMM d", Locale.US).apply { timeZone = tz } }
    val timeFmt = remember { SimpleDateFormat("h:mm a", Locale.US).apply { timeZone = tz } }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Announce a Fulton Event", style = MaterialTheme.typography.headlineSmall)
        OutlinedTextField(
            value = title,
            onValueChange = { title = it; validationError = null },
            label = { Text("Event Title") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("event_title_input")
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SeedData.eventCategories.forEach { cat ->
                FilterChip(
                    selected = category == cat,
                    onClick = { category = cat },
                    label = { Text(cat) }
                )
            }
        }
        OutlinedTextField(
            value = location,
            onValueChange = { location = it },
            label = { Text("Location (Fulton / Nearby)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Text("When: ${dateFmt.format(previewCal.time)} at ${timeFmt.format(previewCal.time)}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(1 to "Tomorrow", 3 to "3 Days", 7 to "Next Week").forEach { (d, label) ->
                FilterChip(selected = daysAhead == d, onClick = { daysAhead = d }, label = { Text(label) })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(12 to "12 PM", 15 to "3 PM", 18 to "6 PM", 20 to "8 PM").forEach { (h, label) ->
                FilterChip(selected = hour24 == h, onClick = { hour24 = h }, label = { Text(label) })
            }
        }
        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("Details & notes") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth()
        )
        if (!validationError.isNullOrBlank()) {
            Text(validationError.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        Button(
            onClick = {
                if (title.trim().length < 3) {
                    validationError = "Please enter an event title (at least 3 characters)."
                } else {
                    onCreate(
                        title, category, location,
                        dateFmt.format(previewCal.time),
                        timeFmt.format(previewCal.time),
                        previewCal.timeInMillis,
                        description
                    )
                }
            },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("submit_event_button")
        ) {
            Text("Publish Event")
        }
    }
}
