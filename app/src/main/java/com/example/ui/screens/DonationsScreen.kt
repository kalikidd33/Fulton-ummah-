package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CharityProject
import com.example.data.SeedData
import com.example.data.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.IntentHelper
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.BrassLight
import java.text.NumberFormat
import java.util.Locale

private fun formatDollars(cents: Long): String {
    val fmt = NumberFormat.getCurrencyInstance(Locale.US)
    fmt.maximumFractionDigits = 0
    return fmt.format(cents / 100.0)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DonationsScreen(
    projectsState: UiState<List<CharityProject>>,
    onSubmitPledge: (CharityProject, Int, String, Boolean, () -> Unit) -> Unit,
    onCreateProject: (String, String, String, String, Int, String, String, String, () -> Unit) -> Unit
) {
    val context = LocalContext.current
    var activePledgeProject by remember { mutableStateOf<CharityProject?>(null) }
    var showProposeSheet by remember { mutableStateOf(false) }

    val totalPledgedCents = (projectsState as? UiState.Success)?.data?.sumOf { it.pledgedCents } ?: 0L
    val totalPledgeCount = (projectsState as? UiState.Success)?.data?.sumOf { it.pledgeCount } ?: 0L

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Local Charity",
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Sadaqah & relief initiatives serving Fulton and Mid-Missouri",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // --- HERO CHARITY BANNER ---
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                shadowElevation = 2.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_charity_banner),
                        contentDescription = "Community food pantry charity drive",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xFF0A2E24).copy(alpha = 0.35f),
                                        Color(0xFF0A2E24).copy(alpha = 0.88f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(18.dp)
                    ) {
                        Text(
                            text = "COMMUNITY PLEDGED",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrassLight
                        )
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = formatDollars(totalPledgedCents),
                                style = MaterialTheme.typography.displayMedium,
                                color = Color.White
                            )
                            Text(
                                text = "$totalPledgeCount pledges recorded",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.82f),
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Record your pledge in-app, then fulfill directly via each organizer's official link or phone line.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.86f)
                        )
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "Active Projects",
                subtitle = "100% transparent community pledge tracking",
                trailing = {
                    Button(
                        onClick = { showProposeSheet = true },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("propose_charity_button")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Propose")
                    }
                }
            )
        }

        when (projectsState) {
            is UiState.Loading -> item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> item {
                EmptyStateCard(Icons.Outlined.VolunteerActivism, "Unable to load projects", projectsState.message)
            }
            is UiState.Success -> {
                if (projectsState.data.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.VolunteerActivism,
                            title = "No active charity drives",
                            description = "Propose a local Fulton relief project or food drive to rally the community."
                        )
                    }
                } else {
                    items(projectsState.data, key = { it.id }) { project ->
                        CharityProjectCard(
                            project = project,
                            onPledgeClick = { activePledgeProject = project },
                            onOpenOfficial = { IntentHelper.openUrl(context, project.officialUrl) },
                            onCallOrganizer = { IntentHelper.dial(context, project.contactPhone) }
                        )
                    }
                }
            }
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
            ) {
                Text(
                    text = "Note: Fulton Ummah does not collect card or bank payments inside the app. Pledges coordinate community support; always fulfill donations directly with the verified local organizer.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(14.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    val pledgeTarget = activePledgeProject
    if (pledgeTarget != null) {
        ModalBottomSheet(
            onDismissRequest = { activePledgeProject = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            PledgeSheetContent(
                project = pledgeTarget,
                onSubmit = { amount, note, anon ->
                    onSubmitPledge(pledgeTarget, amount, note, anon) {
                        activePledgeProject = null
                    }
                }
            )
        }
    }

    if (showProposeSheet) {
        ModalBottomSheet(
            onDismissRequest = { showProposeSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            ProposeCharitySheetContent(
                onSubmit = { title, org, cat, summary, goal, phone, email, url ->
                    onCreateProject(title, org, cat, summary, goal, phone, email, url) {
                        showProposeSheet = false
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CharityProjectCard(
    project: CharityProject,
    onPledgeClick: () -> Unit,
    onOpenOfficial: () -> Unit,
    onCallOrganizer: () -> Unit
) {
    val progress = if (project.goalCents > 0) {
        (project.pledgedCents.toFloat() / project.goalCents.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val pct = (progress * 100).toInt()

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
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
                    text = project.category,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = "$pct% of goal",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(project.title, style = MaterialTheme.typography.headlineSmall)
            Text("Organized by ${project.organizer}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(8.dp))
            Text(project.summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(14.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${formatDollars(project.pledgedCents)} pledged",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Goal ${formatDollars(project.goalCents)} • ${project.pledgeCount} pledges",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = onPledgeClick,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("pledge_project_${project.id}")
                ) {
                    Icon(Icons.Outlined.VolunteerActivism, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Make a Pledge")
                }
                if (project.officialUrl.isNotBlank()) {
                    OutlinedButton(
                        onClick = onOpenOfficial,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Official Site")
                    }
                }
                if (project.contactPhone.isNotBlank()) {
                    OutlinedButton(
                        onClick = onCallOrganizer,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Outlined.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Call")
                    }
                }
            }
        }
    }
}

@Composable
private fun PledgeSheetContent(
    project: CharityProject,
    onSubmit: (Int, String, Boolean) -> Unit
) {
    var amountText by remember { mutableStateOf("25") }
    var note by remember { mutableStateOf("") }
    var anonymous by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Pledge to ${project.title}", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Select an amount to record your commitment toward this community goal.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(10, 25, 50, 100).forEach { preset ->
                FilterChip(
                    selected = amountText == preset.toString(),
                    onClick = { amountText = preset.toString(); error = null },
                    label = { Text("$$preset") }
                )
            }
        }
        OutlinedTextField(
            value = amountText,
            onValueChange = { amountText = it.filter(Char::isDigit); error = null },
            label = { Text("Pledge Amount (USD)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("pledge_amount_input")
        )
        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text("Optional du'a or note") },
            maxLines = 2,
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Keep my pledge private in records", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = anonymous, onCheckedChange = { anonymous = it })
        }
        if (!error.isNullOrBlank()) {
            Text(error.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        Button(
            onClick = {
                val dollars = amountText.toIntOrNull() ?: 0
                if (dollars < 1 || dollars > 100000) {
                    error = "Enter an amount between $1 and $100,000."
                } else {
                    onSubmit(dollars, note, anonymous)
                }
            },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("confirm_pledge_button")
        ) {
            Text("Record Pledge")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProposeCharitySheetContent(
    onSubmit: (String, String, String, String, Int, String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var organizer by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(SeedData.charityCategories.first()) }
    var summary by remember { mutableStateOf("") }
    var goalText by remember { mutableStateOf("1000") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Propose Local Charity Project", style = MaterialTheme.typography.headlineSmall)
        OutlinedTextField(value = title, onValueChange = { title = it; error = null }, label = { Text("Project Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = organizer, onValueChange = { organizer = it; error = null }, label = { Text("Verified Organizer / Masjid") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SeedData.charityCategories.forEach { cat ->
                FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
            }
        }
        OutlinedTextField(value = goalText, onValueChange = { goalText = it.filter(Char::isDigit) }, label = { Text("Goal (USD)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = summary, onValueChange = { summary = it; error = null }, label = { Text("Who this helps & how to fulfill") }, minLines = 2, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Contact Phone") }, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("Official URL") }, singleLine = true, modifier = Modifier.weight(1f))
        }
        if (!error.isNullOrBlank()) {
            Text(error.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        Button(
            onClick = {
                val goal = goalText.toIntOrNull() ?: 0
                when {
                    title.trim().length < 3 -> error = "Enter a project title (3+ characters)."
                    organizer.trim().length < 2 -> error = "Enter an organizer name."
                    summary.trim().length < 5 -> error = "Enter a short summary."
                    goal < 1 -> error = "Enter a valid dollar goal."
                    else -> onSubmit(title, organizer, category, summary, goal, phone, email, url)
                }
            },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Text("Publish Project")
        }
    }
}
