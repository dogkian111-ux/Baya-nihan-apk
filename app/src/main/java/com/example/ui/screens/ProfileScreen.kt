package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Diversity3
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.CommunityReport
import com.example.model.DonationRecord
import com.example.model.HelpRequest
import com.example.model.PrivateUserInfo
import com.example.model.UserProfile
import com.example.ui.components.StatusPillChip
import com.example.ui.theme.CivicTealContainer
import com.example.ui.theme.OnCivicTealContainer
import com.example.viewmodel.UiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    currentUserId: String,
    initialName: String,
    initialEmail: String,
    userProfile: UserProfile?,
    privateInfo: PrivateUserInfo?,
    isOfficial: Boolean,
    requestsState: UiState<List<HelpRequest>>,
    reportsState: UiState<List<CommunityReport>>,
    donationsState: UiState<List<DonationRecord>>,
    onSaveVolunteerProfile: (String, String, Boolean, List<String>, String) -> Unit,
    onSavePrivateInfo: (String, String, String, Boolean) -> Unit,
    onOpenVolunteerFinder: () -> Unit,
    onOpenAdminDashboard: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var displayName by remember { mutableStateOf(initialName) }
    var barangay by remember { mutableStateOf("Barangay San Isidro") }
    var volunteerPublic by remember { mutableStateOf(false) }
    var availability by remember { mutableStateOf("Weekends") }
    var selectedSkills by remember { mutableStateOf(setOf("Relief Packing")) }

    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf(initialEmail) }
    var streetAddress by remember { mutableStateOf("") }
    var maskContact by remember { mutableStateOf(true) }

    LaunchedEffect(userProfile) {
        userProfile?.let {
            displayName = it.displayName.ifBlank { initialName }
            barangay = it.barangay.ifBlank { "Barangay San Isidro" }
            volunteerPublic = it.volunteerPublic
            availability = it.availability.ifBlank { "Weekends" }
            if (it.skills.isNotEmpty()) selectedSkills = it.skills.toSet()
        }
    }

    LaunchedEffect(privateInfo) {
        privateInfo?.let {
            phone = it.phone
            email = it.email.ifBlank { initialEmail }
            streetAddress = it.streetAddress
            maskContact = it.maskContact
        }
    }

    val myRequestsCount = (requestsState as? UiState.Success)?.data?.count { it.userId == currentUserId } ?: 0
    val myReportsCount = (reportsState as? UiState.Success)?.data?.count { it.userId == currentUserId } ?: 0
    val myDonationsCount = (donationsState as? UiState.Success)?.data?.count { it.donorId == currentUserId } ?: 0

    val allSkillTags = listOf(
        "First Aid",
        "Relief Packing",
        "Search & Rescue",
        "Logistics / Delivery",
        "Tutoring",
        "Medical Support"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Account Identity Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Person,
                                    contentDescription = "User profile",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = displayName.ifBlank { "Community Member" },
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Text(
                                    text = barangay,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier.padding(top = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    StatusPillChip(
                                        label = when {
                                            isOfficial -> "Barangay Official"
                                            volunteerPublic -> "Active Volunteer"
                                            else -> "Citizen"
                                        },
                                        containerColor = CivicTealContainer,
                                        contentColor = OnCivicTealContainer,
                                        icon = Icons.Filled.VerifiedUser
                                    )
                                }
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            SubmissionCounterBox(myRequestsCount, "Requests", Modifier.weight(1f))
                            SubmissionCounterBox(myReportsCount, "Reports", Modifier.weight(1f))
                            SubmissionCounterBox(myDonationsCount, "Donations", Modifier.weight(1f))
                        }
                    }
                }
            }

            // 2. Admin Dashboard Entry (Barangay Officials)
            if (isOfficial) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AdminPanelSettings,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Barangay Admin Dashboard",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Moderate pending reports, issue official alerts, and manage aid.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Button(
                                onClick = onOpenAdminDashboard,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("profile_admin_dashboard_button")
                            ) {
                                Text("Open")
                            }
                        }
                    }
                }
            }

            // 3. Volunteer Registration & Finder Card
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Filled.VolunteerActivism,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Volunteer Profile",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            OutlinedButton(
                                onClick = onOpenVolunteerFinder,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Filled.Diversity3, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Find Nearby", style = MaterialTheme.typography.labelMedium)
                            }
                        }

                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { displayName = it },
                            label = { Text("Public Display Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = barangay,
                            onValueChange = { barangay = it },
                            label = { Text("Barangay / Community") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("List me in Volunteer Finder", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Only your display name, skills, and barangay are visible.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = volunteerPublic,
                                onCheckedChange = { volunteerPublic = it },
                                modifier = Modifier.testTag("volunteer_optin_switch")
                            )
                        }

                        Text("Skills", style = MaterialTheme.typography.labelLarge)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            allSkillTags.forEach { skill ->
                                val selected = skill in selectedSkills
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        selectedSkills = if (selected) selectedSkills - skill else selectedSkills + skill
                                    },
                                    label = { Text(skill) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = availability,
                            onValueChange = { availability = it },
                            label = { Text("Availability") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Button(
                            onClick = {
                                onSaveVolunteerProfile(
                                    displayName,
                                    barangay,
                                    volunteerPublic,
                                    selectedSkills.toList(),
                                    availability
                                )
                            },
                            enabled = displayName.isNotBlank() && barangay.isNotBlank(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("save_volunteer_profile_button")
                        ) {
                            Text("Save Civic & Volunteer Profile")
                        }
                    }
                }
            }

            // 4. Personal Information Protection (Owner-Only PII)
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Protected Personal Information", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            text = "Stored in your private vault (only visible to you). Never published on community feeds or Lost & Found posts.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it },
                            label = { Text("Mobile Number (Private)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = { Text("Email (Private)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = streetAddress,
                            onValueChange = { streetAddress = it },
                            label = { Text("Street / House Address (Private)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Mask contact info in community posts", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = maskContact, onCheckedChange = { maskContact = it })
                        }
                        OutlinedButton(
                            onClick = { onSavePrivateInfo(phone, email, streetAddress, maskContact) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Save Private Contact Details")
                        }
                    }
                }
            }

            // 5. Sign Out
            item {
                OutlinedButton(
                    onClick = onSignOut,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sign Out")
                }
            }
        }
    }
}

@Composable
private fun SubmissionCounterBox(count: Int, label: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
