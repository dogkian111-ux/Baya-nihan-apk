package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AlertSeverity
import com.example.model.AlertType
import com.example.model.CommunityReport
import com.example.model.DonationRecord
import com.example.model.DonationStatus
import com.example.model.HelpRequest
import com.example.model.ReportCategory
import com.example.model.RequestStatus
import com.example.model.VerificationStatus
import com.example.ui.components.CivicEmptyStateCard
import com.example.ui.components.StatusPillChip
import com.example.ui.components.VerificationBadge
import com.example.ui.components.formatTimestampShort
import com.example.ui.theme.AlertRed
import com.example.ui.theme.CivicTeal
import com.example.viewmodel.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    reportsState: UiState<List<CommunityReport>>,
    requestsState: UiState<List<HelpRequest>>,
    donationsState: UiState<List<DonationRecord>>,
    onModerateReport: (CommunityReport, VerificationStatus, String) -> Unit,
    onPublishAlert: (AlertType, AlertSeverity, String, String, String, String) -> Unit,
    onUpdateHelpStatus: (String, RequestStatus) -> Unit,
    onUpdateDonationStatus: (String, DonationStatus) -> Unit,
    onAppointOfficial: (String, String, String, String) -> Unit,
    onSeedDemoData: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val reports = (reportsState as? UiState.Success)?.data.orEmpty()
    val requests = (requestsState as? UiState.Success)?.data.orEmpty()
    val donations = (donationsState as? UiState.Success)?.data.orEmpty()

    val pendingReports = reports.filter { it.verificationStatus == VerificationStatus.PENDING.wire }
    val openRequests = requests.filter { it.status != RequestStatus.FULFILLED.wire }
    val activeDonations = donations.filter { it.status != DonationStatus.DELIVERED.wire }

    var alertType by remember { mutableStateOf(AlertType.FLOOD) }
    var alertSeverity by remember { mutableStateOf(AlertSeverity.WARNING) }
    var alertTitle by remember { mutableStateOf("") }
    var alertMessage by remember { mutableStateOf("") }
    var affectedArea by remember { mutableStateOf("Barangay San Isidro") }
    var safetyTip by remember { mutableStateOf("") }

    var officialUid by remember { mutableStateOf("") }
    var officialName by remember { mutableStateOf("") }
    var officialTitle by remember { mutableStateOf("Barangay Kagawad") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.AdminPanelSettings, contentDescription = null)
                        Text("Barangay Admin Dashboard")
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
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
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Overview Metrics + Seed Official Demo Data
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
                            Text("Command Center Overview", style = MaterialTheme.typography.titleMedium)
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                AdminMetricCard(pendingReports.size, "Pending Reports", Modifier.weight(1f))
                                AdminMetricCard(openRequests.size, "Open Requests", Modifier.weight(1f))
                                AdminMetricCard(activeDonations.size, "Active Pledges", Modifier.weight(1f))
                            }
                            OutlinedButton(
                                onClick = onSeedDemoData,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Seed Official Alerts, Centers & Drives")
                            }
                        }
                    }
                }

                // 2. Moderation Queue for Pending Community Reports
                item {
                    Text("Report Moderation Queue (${pendingReports.size})", style = MaterialTheme.typography.titleMedium)
                }
                if (pendingReports.isEmpty()) {
                    item {
                        CivicEmptyStateCard(
                            icon = Icons.Filled.Verified,
                            title = "All Reports Moderated",
                            subtitle = "New citizen infrastructure reports appear here as Pending until verified, resolved, or rejected."
                        )
                    }
                } else {
                    items(pendingReports, key = { it.id }) { report ->
                        var modNote by remember(report.id) { mutableStateOf("") }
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
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StatusPillChip(
                                        label = ReportCategory.fromWire(report.category).label,
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    VerificationBadge(VerificationStatus.fromWire(report.verificationStatus))
                                }
                                Text(
                                    text = report.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = report.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Submitted by ${report.authorName} • ${report.barangay} • ${formatTimestampShort(report.createdAt)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedTextField(
                                    value = modNote,
                                    onValueChange = { modNote = it },
                                    label = { Text("Moderation Note (optional)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Button(
                                        onClick = { onModerateReport(report, VerificationStatus.VERIFIED, modNote) },
                                        colors = ButtonDefaults.buttonColors(containerColor = CivicTeal),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Filled.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Verify")
                                    }
                                    OutlinedButton(
                                        onClick = { onModerateReport(report, VerificationStatus.RESOLVED, modNote) },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Resolve")
                                    }
                                    OutlinedButton(
                                        onClick = { onModerateReport(report, VerificationStatus.REJECTED, modNote) },
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AlertRed),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(Icons.Filled.Close, contentDescription = "Reject", modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. Issue Official Emergency Alert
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
                                Icon(Icons.Filled.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text("Publish Official Emergency Alert", style = MaterialTheme.typography.titleMedium)
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(AlertType.entries) { t ->
                                    FilterChip(
                                        selected = alertType == t,
                                        onClick = { alertType = t },
                                        label = { Text(t.label) }
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                AlertSeverity.entries.forEach { sev ->
                                    FilterChip(
                                        selected = alertSeverity == sev,
                                        onClick = { alertSeverity = sev },
                                        label = { Text(sev.label) }
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = alertTitle,
                                onValueChange = { alertTitle = it },
                                label = { Text("Alert Headline") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = alertMessage,
                                onValueChange = { alertMessage = it },
                                label = { Text("Official Instructions & Details") },
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = affectedArea,
                                onValueChange = { affectedArea = it },
                                label = { Text("Affected Area / Puroks") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = safetyTip,
                                onValueChange = { safetyTip = it },
                                label = { Text("Safety Tip (optional)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    onPublishAlert(alertType, alertSeverity, alertTitle, alertMessage, affectedArea, safetyTip)
                                    alertTitle = ""
                                    alertMessage = ""
                                    safetyTip = ""
                                },
                                enabled = alertTitle.trim().length >= 3 && alertMessage.trim().length >= 5 && affectedArea.isNotBlank(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Broadcast Official Alert")
                            }
                        }
                    }
                }

                // 4. Open Help Requests & Donations Status Control
                if (openRequests.isNotEmpty()) {
                    item {
                        Text("Active Aid Requests (${openRequests.size})", style = MaterialTheme.typography.titleMedium)
                    }
                    items(openRequests.take(5), key = { "adm_req_${it.id}" }) { req ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(req.title, style = MaterialTheme.typography.titleSmall)
                                    Text("${req.authorName} • ${RequestStatus.fromWire(req.status).label}", style = MaterialTheme.typography.bodySmall)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (req.status == RequestStatus.OPEN.wire) {
                                        OutlinedButton(onClick = { onUpdateHelpStatus(req.id, RequestStatus.MATCHED) }) {
                                            Text("Match")
                                        }
                                    }
                                    Button(onClick = { onUpdateHelpStatus(req.id, RequestStatus.FULFILLED) }) {
                                        Text("Fulfill")
                                    }
                                }
                            }
                        }
                    }
                }

                if (activeDonations.isNotEmpty()) {
                    item {
                        Text("Donation Tracking (${activeDonations.size})", style = MaterialTheme.typography.titleMedium)
                    }
                    items(activeDonations.take(5), key = { "adm_don_${it.id}" }) { don ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(don.driveTitle, style = MaterialTheme.typography.titleSmall)
                                    Text("${don.quantity} • ${DonationStatus.fromWire(don.status).label}", style = MaterialTheme.typography.bodySmall)
                                }
                                Button(onClick = { onUpdateDonationStatus(don.id, DonationStatus.DELIVERED) }) {
                                    Text("Delivered")
                                }
                            }
                        }
                    }
                }

                // 5. Appoint Barangay Official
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
                            Text("Appoint Barangay Official", style = MaterialTheme.typography.titleMedium)
                            OutlinedTextField(
                                value = officialUid,
                                onValueChange = { officialUid = it },
                                label = { Text("User Firebase UID") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = officialName,
                                onValueChange = { officialName = it },
                                label = { Text("Full Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = officialTitle,
                                onValueChange = { officialTitle = it },
                                label = { Text("Title / Committee") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedButton(
                                onClick = {
                                    onAppointOfficial(officialUid.trim(), officialName.trim(), officialTitle.trim(), "Barangay San Isidro")
                                    officialUid = ""
                                    officialName = ""
                                },
                                enabled = officialUid.isNotBlank() && officialName.isNotBlank(),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Grant Official Permissions")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminMetricCard(value: Int, label: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}
