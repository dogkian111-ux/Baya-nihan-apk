package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Diversity3
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NightShelter
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.SampleCivicData
import com.example.model.EmergencyAlert
import com.example.model.SecureMessage
import com.example.model.ServiceCenter
import com.example.model.ServiceCenterType
import com.example.model.UserProfile
import com.example.model.VolunteerOpportunity
import com.example.ui.components.CivicEmptyStateCard
import com.example.ui.components.EmergencyAlertCard
import com.example.ui.components.StatusPillChip
import com.example.ui.components.formatTimestampShort
import com.example.ui.theme.AlertRed
import com.example.ui.theme.CivicTeal
import com.example.ui.theme.CivicTealContainer
import com.example.ui.theme.ForestGreenPrimary
import com.example.ui.theme.OnCivicTealContainer
import com.example.viewmodel.UiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun VolunteerFinderScreen(
    currentUserId: String,
    volunteersState: UiState<List<UserProfile>>,
    opportunitiesState: UiState<List<VolunteerOpportunity>>,
    onToggleJoinOpportunity: (VolunteerOpportunity) -> Unit,
    onOpenVolunteerRegistration: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var searchQuery by remember { mutableStateOf("") }

    val volunteers = (volunteersState as? UiState.Success)?.data.orEmpty()
        .filter {
            searchQuery.isBlank() ||
                it.displayName.contains(searchQuery, ignoreCase = true) ||
                it.barangay.contains(searchQuery, ignoreCase = true) ||
                it.skills.any { skill -> skill.contains(searchQuery, ignoreCase = true) }
        }
    val opportunities = (opportunitiesState as? UiState.Success)?.data.orEmpty()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Volunteer Finder") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        },
        modifier = Modifier.systemBarsPadding()
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text("Search volunteers by skill or barangay") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Volunteer Opportunities", style = MaterialTheme.typography.titleMedium)
                        OutlinedButton(onClick = onOpenVolunteerRegistration, shape = RoundedCornerShape(10.dp)) {
                            Text("Register as Volunteer")
                        }
                    }
                }

                if (opportunities.isEmpty()) {
                    item {
                        CivicEmptyStateCard(
                            icon = Icons.Filled.Diversity3,
                            title = "No Scheduled Drives Yet",
                            subtitle = "Barangay officials post community cleanups and relief packing shifts here."
                        )
                    }
                } else {
                    items(opportunities, key = { it.id }) { opp ->
                        val joined = currentUserId in opp.joinedUids
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    StatusPillChip(
                                        label = opp.barangay,
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    StatusPillChip(
                                        label = "${opp.joinedUids.size}/${opp.slotsNeeded} joined",
                                        containerColor = CivicTealContainer,
                                        contentColor = OnCivicTealContainer
                                    )
                                }
                                Text(opp.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                Text(opp.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                    Text("${opp.scheduleText} • Skills: ${opp.skillsNeeded}", style = MaterialTheme.typography.bodySmall)
                                }
                                Button(
                                    onClick = { onToggleJoinOpportunity(opp) },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(if (joined) "Leave Drive" else "Join Volunteer Drive")
                                }
                            }
                        }
                    }
                }

                item {
                    Text("Nearby Community Volunteers (${volunteers.size})", style = MaterialTheme.typography.titleMedium)
                }

                if (volunteers.isEmpty()) {
                    item {
                        CivicEmptyStateCard(
                            icon = Icons.Filled.Person,
                            title = "Be the First Volunteer Listed",
                            subtitle = "Enable \"List me in Volunteer Finder\" in your Profile tab so nearby neighbors can reach out for community help.",
                            actionLabel = "Go to Profile",
                            onAction = onOpenVolunteerRegistration
                        )
                    }
                } else {
                    items(volunteers, key = { it.id }) { vol ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Filled.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(vol.displayName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                        Text("${vol.barangay} • ${vol.availability}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    StatusPillChip(
                                        label = "Active",
                                        containerColor = CivicTealContainer,
                                        contentColor = OnCivicTealContainer
                                    )
                                }
                                if (vol.skills.isNotEmpty()) {
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        vol.skills.forEach { skill ->
                                            StatusPillChip(
                                                label = skill,
                                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GovernmentServicesScreen(
    centersState: UiState<List<ServiceCenter>>,
    alertsState: UiState<List<EmergencyAlert>>,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val centers = (centersState as? UiState.Success)?.data.orEmpty()
    val alerts = (alertsState as? UiState.Success)?.data.orEmpty()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Government Services & Directory") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        },
        modifier = Modifier.systemBarsPadding()
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Text("Barangay Offices, Health & Evacuation Centers", style = MaterialTheme.typography.titleMedium)
                }
                items(centers, key = { it.id }) { center ->
                    val type = ServiceCenterType.fromWire(center.centerType)
                    val (icon, tint) = when (type) {
                        ServiceCenterType.EVACUATION_CENTER -> Icons.Filled.NightShelter to AlertRed
                        ServiceCenterType.HEALTH_CENTER -> Icons.Filled.LocalHospital to CivicTeal
                        ServiceCenterType.BARANGAY_HALL -> Icons.Filled.AccountBalance to ForestGreenPrimary
                    }
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StatusPillChip(
                                label = type.label,
                                containerColor = tint.copy(alpha = 0.14f),
                                contentColor = tint,
                                icon = icon
                            )
                            Text(center.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            Text(center.address, style = MaterialTheme.typography.bodyMedium)
                            Text("${center.operatingHours} • ${center.capacityText}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            OutlinedButton(
                                onClick = {
                                    val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${center.hotline}"))
                                    runCatching { context.startActivity(dialIntent) }
                                },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Call ${center.hotline}")
                            }
                        }
                    }
                }

                item {
                    Text("Emergency Contact Directory", style = MaterialTheme.typography.titleMedium)
                }
                items(SampleCivicData.emergencyHotlines, key = { it.number }) { hotline ->
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(hotline.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text(hotline.agency, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                Text(hotline.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Button(
                                onClick = {
                                    val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${hotline.number}"))
                                    runCatching { context.startActivity(dialIntent) }
                                },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(hotline.number)
                            }
                        }
                    }
                }

                if (alerts.isNotEmpty()) {
                    item {
                        Text("Public Service Announcements", style = MaterialTheme.typography.titleMedium)
                    }
                    items(alerts, key = { "gov_alert_${it.id}" }) { alert ->
                        EmergencyAlertCard(alert = alert)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SecureInboxScreen(
    currentUserId: String,
    messagesState: UiState<List<SecureMessage>>,
    onMarkRead: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val messages = (messagesState as? UiState.Success)?.data.orEmpty()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Lost & Found Secure Relay") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        },
        modifier = Modifier.systemBarsPadding()
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = "Personal phone numbers and emails are never shared in this relay.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
                if (messages.isEmpty()) {
                    item {
                        CivicEmptyStateCard(
                            icon = Icons.Filled.Lock,
                            title = "No Secure Messages Yet",
                            subtitle = "Messages you send or receive about Lost & Found items appear here."
                        )
                    }
                } else {
                    items(messages, key = { it.id }) { msg ->
                        val isIncoming = msg.recipientId == currentUserId
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    StatusPillChip(
                                        label = if (isIncoming) "Received from ${msg.senderName}" else "Sent Inquiry",
                                        containerColor = if (isIncoming) CivicTealContainer else MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = if (isIncoming) OnCivicTealContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(formatTimestampShort(msg.createdAt), style = MaterialTheme.typography.labelSmall)
                                }
                                Text(msg.itemTitle, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text(msg.message, style = MaterialTheme.typography.bodyMedium)
                                if (isIncoming && !msg.read) {
                                    OutlinedButton(onClick = { onMarkRead(msg.id) }) {
                                        Text("Mark as Read")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
