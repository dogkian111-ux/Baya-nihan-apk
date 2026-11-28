package com.example.ui.screens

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FindInPage
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MarkEmailUnread
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.location.GeoPointData
import com.example.model.CommunityReport
import com.example.model.DonationCategory
import com.example.model.DonationRecord
import com.example.model.DonationStatus
import com.example.model.HelpRequest
import com.example.model.LostFoundItem
import com.example.model.ReportCategory
import com.example.model.RequestCategory
import com.example.model.RequestStatus
import com.example.model.VerificationStatus
import com.example.ui.components.CivicEmptyStateCard
import com.example.ui.components.GpsAttachmentRow
import com.example.ui.components.PhotoPickerAttachmentRow
import com.example.ui.components.StatusPillChip
import com.example.ui.components.VerificationBadge
import com.example.ui.components.formatTimestampShort
import com.example.ui.theme.CivicTeal
import com.example.ui.theme.CivicTealContainer
import com.example.ui.theme.OnCivicTealContainer
import com.example.ui.theme.OnWarningAmberContainer
import com.example.ui.theme.WarningAmberContainer
import com.example.viewmodel.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RequestsHubScreen(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    currentUserId: String,
    isOfficial: Boolean,
    defaultBarangay: String,
    currentLocation: GeoPointData,
    onLocationUpdated: (GeoPointData) -> Unit,
    requestsState: UiState<List<HelpRequest>>,
    reportsState: UiState<List<CommunityReport>>,
    donationsState: UiState<List<DonationRecord>>,
    lostFoundState: UiState<List<LostFoundItem>>,
    unreadMessageCount: Int,
    onSubmitHelpRequest: (RequestCategory, String, String, String, String?, Boolean) -> Unit,
    onUpdateHelpStatus: (String, RequestStatus) -> Unit,
    onSubmitReport: (ReportCategory, String, String, String, String?, Boolean) -> Unit,
    onModerateReport: (CommunityReport, VerificationStatus, String) -> Unit,
    onPledgeDonation: (String?, String, DonationCategory, String, String, String) -> Unit,
    onUpdateDonationStatus: (String, DonationStatus) -> Unit,
    onSubmitLostFound: (String, String, String, String, String, String?, Boolean) -> Unit,
    onResolveLostFound: (String) -> Unit,
    onSendSecureInquiry: (LostFoundItem, String) -> Unit,
    onOpenSecureInbox: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var linkedDonationRequest by remember { mutableStateOf<HelpRequest?>(null) }
    var contactTargetItem by remember { mutableStateOf<LostFoundItem?>(null) }
    var moderateTargetReport by remember { mutableStateOf<CommunityReport?>(null) }

    val tabs = listOf("Help Requests", "Reports", "Donations", "Lost & Found")

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .align(Alignment.TopCenter)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Community Action Hub",
                            style = MaterialTheme.typography.titleLarge
                        )
                        if (selectedTab == 3) {
                            OutlinedButton(
                                onClick = onOpenSecureInbox,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.testTag("open_secure_inbox_button")
                            ) {
                                Icon(
                                    Icons.Filled.MarkEmailUnread,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    if (unreadMessageCount > 0) "Inbox ($unreadMessageCount)" else "Inbox",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    ScrollableTabRow(
                        selectedTabIndex = selectedTab.coerceIn(0, 3),
                        edgePadding = 12.dp,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        tabs.forEachIndexed { index, title ->
                            Tab(
                                selected = selectedTab == index,
                                onClick = { onSelectTab(index) },
                                text = {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                },
                                modifier = Modifier.testTag("requests_subtab_$index")
                            )
                        }
                    }
                }
            }

            when (selectedTab) {
                0 -> HelpRequestsList(
                    state = requestsState,
                    currentUserId = currentUserId,
                    isOfficial = isOfficial,
                    onMarkFulfilled = { onUpdateHelpStatus(it.id, RequestStatus.FULFILLED) },
                    onPledgeForRequest = {
                        linkedDonationRequest = it
                        showCreateDialog = true
                        onSelectTab(2)
                    },
                    onCreate = { showCreateDialog = true }
                )
                1 -> CommunityReportsList(
                    state = reportsState,
                    isOfficial = isOfficial,
                    onModerate = { moderateTargetReport = it },
                    onCreate = { showCreateDialog = true }
                )
                2 -> DonationsList(
                    state = donationsState,
                    currentUserId = currentUserId,
                    isOfficial = isOfficial,
                    onUpdateStatus = onUpdateDonationStatus,
                    onCreate = {
                        linkedDonationRequest = null
                        showCreateDialog = true
                    }
                )
                else -> LostFoundList(
                    state = lostFoundState,
                    currentUserId = currentUserId,
                    onResolve = { onResolveLostFound(it.id) },
                    onContactSecurely = { contactTargetItem = it },
                    onCreate = { showCreateDialog = true }
                )
            }
        }

        FloatingActionButton(
            onClick = {
                linkedDonationRequest = null
                showCreateDialog = true
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("requests_hub_add_fab")
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Create new entry")
        }
    }

    if (showCreateDialog) {
        when (selectedTab) {
            0 -> CreateHelpRequestDialog(
                defaultBarangay = defaultBarangay,
                currentLocation = currentLocation,
                onLocationUpdated = onLocationUpdated,
                onDismiss = { showCreateDialog = false },
                onSubmit = { cat, title, desc, brgy, photo, gps ->
                    onSubmitHelpRequest(cat, title, desc, brgy, photo, gps)
                    showCreateDialog = false
                }
            )
            1 -> CreateReportDialog(
                defaultBarangay = defaultBarangay,
                currentLocation = currentLocation,
                onLocationUpdated = onLocationUpdated,
                onDismiss = { showCreateDialog = false },
                onSubmit = { cat, title, desc, brgy, photo, gps ->
                    onSubmitReport(cat, title, desc, brgy, photo, gps)
                    showCreateDialog = false
                }
            )
            2 -> CreateDonationDialog(
                linkedRequest = linkedDonationRequest,
                onDismiss = {
                    linkedDonationRequest = null
                    showCreateDialog = false
                },
                onSubmit = { drive, cat, summary, qty, dropoff ->
                    onPledgeDonation(linkedDonationRequest?.id, drive, cat, summary, qty, dropoff)
                    linkedDonationRequest = null
                    showCreateDialog = false
                }
            )
            else -> CreateLostFoundDialog(
                defaultBarangay = defaultBarangay,
                currentLocation = currentLocation,
                onLocationUpdated = onLocationUpdated,
                onDismiss = { showCreateDialog = false },
                onSubmit = { type, title, desc, cat, locName, photo, gps ->
                    onSubmitLostFound(type, title, desc, cat, locName, photo, gps)
                    showCreateDialog = false
                }
            )
        }
    }

    contactTargetItem?.let { item ->
        SecureContactDialog(
            item = item,
            onDismiss = { contactTargetItem = null },
            onSend = { message ->
                onSendSecureInquiry(item, message)
                contactTargetItem = null
            }
        )
    }

    moderateTargetReport?.let { report ->
        ModerateReportDialog(
            report = report,
            onDismiss = { moderateTargetReport = null },
            onModerate = { status, note ->
                onModerateReport(report, status, note)
                moderateTargetReport = null
            }
        )
    }
}

@Composable
private fun HelpRequestsList(
    state: UiState<List<HelpRequest>>,
    currentUserId: String,
    isOfficial: Boolean,
    onMarkFulfilled: (HelpRequest) -> Unit,
    onPledgeForRequest: (HelpRequest) -> Unit,
    onCreate: () -> Unit
) {
    var categoryFilter by remember { mutableStateOf<RequestCategory?>(null) }

    when (state) {
        UiState.Loading -> LoadingCentered()
        is UiState.Error -> ErrorMessageBox(state.message)
        is UiState.Success -> {
            val filtered = state.data.filter { categoryFilter == null || it.category == categoryFilter?.wire }
            LazyColumn(
                contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 88.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = categoryFilter == null,
                                onClick = { categoryFilter = null },
                                label = { Text("All") }
                            )
                        }
                        items(RequestCategory.entries) { cat ->
                            FilterChip(
                                selected = categoryFilter == cat,
                                onClick = { categoryFilter = cat },
                                label = { Text(cat.label) }
                            )
                        }
                    }
                }
                if (filtered.isEmpty()) {
                    item {
                        CivicEmptyStateCard(
                            icon = Icons.Filled.Handshake,
                            title = "No Help Requests Yet",
                            subtitle = "Request food, clothes, school supplies, or basic necessities with optional photos and GPS.",
                            actionLabel = "Post Help Request",
                            onAction = onCreate
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { req ->
                        val status = RequestStatus.fromWire(req.status)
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
                                        label = RequestCategory.fromWire(req.category).label,
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    StatusPillChip(
                                        label = status.label,
                                        containerColor = if (status == RequestStatus.FULFILLED) CivicTealContainer else WarningAmberContainer,
                                        contentColor = if (status == RequestStatus.FULFILLED) OnCivicTealContainer else OnWarningAmberContainer
                                    )
                                }
                                Text(
                                    text = req.title,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = req.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (!req.photoUri.isNullOrBlank()) {
                                    AsyncImage(
                                        model = req.photoUri,
                                        contentDescription = "Help request attachment",
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(150.dp)
                                            .clip(RoundedCornerShape(12.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                                Text(
                                    text = "${req.barangay} • Requested by ${req.authorName} • ${formatTimestampShort(req.createdAt)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (status != RequestStatus.FULFILLED && req.userId != currentUserId) {
                                        Button(
                                            onClick = { onPledgeForRequest(req) },
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Icon(Icons.Filled.Favorite, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Pledge Help")
                                        }
                                    }
                                    if ((req.userId == currentUserId || isOfficial) && status != RequestStatus.FULFILLED) {
                                        OutlinedButton(
                                            onClick = { onMarkFulfilled(req) },
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Mark Fulfilled")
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

@Composable
private fun CommunityReportsList(
    state: UiState<List<CommunityReport>>,
    isOfficial: Boolean,
    onModerate: (CommunityReport) -> Unit,
    onCreate: () -> Unit
) {
    var statusFilter by remember { mutableStateOf<VerificationStatus?>(null) }

    when (state) {
        UiState.Loading -> LoadingCentered()
        is UiState.Error -> ErrorMessageBox(state.message)
        is UiState.Success -> {
            val filtered = state.data.filter { statusFilter == null || it.verificationStatus == statusFilter?.wire }
            LazyColumn(
                contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 88.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Surface(
                        color = WarningAmberContainer.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Moderation Policy: Pending citizen reports are never displayed as official announcements until verified by an authorized Barangay Official.",
                            style = MaterialTheme.typography.bodySmall,
                            color = OnWarningAmberContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = statusFilter == null,
                                onClick = { statusFilter = null },
                                label = { Text("All") }
                            )
                        }
                        items(VerificationStatus.entries) { st ->
                            FilterChip(
                                selected = statusFilter == st,
                                onClick = { statusFilter = st },
                                label = { Text(st.label) }
                            )
                        }
                    }
                }
                if (filtered.isEmpty()) {
                    item {
                        CivicEmptyStateCard(
                            icon = Icons.Filled.ReportProblem,
                            title = "No Community Reports",
                            subtitle = "Report damaged roads, broken streetlights, garbage issues, or blocked drainage with GPS & photos.",
                            actionLabel = "Submit Report",
                            onAction = onCreate
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { rep ->
                        val verStatus = VerificationStatus.fromWire(rep.verificationStatus)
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
                                        label = ReportCategory.fromWire(rep.category).label,
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    VerificationBadge(verStatus)
                                }
                                Text(
                                    text = rep.title,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = rep.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (!rep.photoUri.isNullOrBlank()) {
                                    AsyncImage(
                                        model = rep.photoUri,
                                        contentDescription = "Report photo",
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(150.dp)
                                            .clip(RoundedCornerShape(12.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                                if (!rep.moderationNote.isNullOrBlank()) {
                                    Surface(
                                        color = CivicTealContainer.copy(alpha = 0.6f),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "Barangay Review: ${rep.moderationNote}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = OnCivicTealContainer,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${rep.barangay} • ${formatTimestampShort(rep.createdAt)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (isOfficial) {
                                        OutlinedButton(
                                            onClick = { onModerate(rep) },
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Icon(Icons.Filled.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Moderate")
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

@Composable
private fun DonationsList(
    state: UiState<List<DonationRecord>>,
    currentUserId: String,
    isOfficial: Boolean,
    onUpdateStatus: (String, DonationStatus) -> Unit,
    onCreate: () -> Unit
) {
    when (state) {
        UiState.Loading -> LoadingCentered()
        is UiState.Error -> ErrorMessageBox(state.message)
        is UiState.Success -> {
            LazyColumn(
                contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 88.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (state.data.isEmpty()) {
                    item {
                        CivicEmptyStateCard(
                            icon = Icons.Filled.Favorite,
                            title = "Donation Center",
                            subtitle = "Pledge food packs, clothing, hygiene kits, or school supplies and track delivery status.",
                            actionLabel = "Pledge Donation",
                            onAction = onCreate
                        )
                    }
                } else {
                    items(state.data, key = { it.id }) { donation ->
                        val status = DonationStatus.fromWire(donation.status)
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
                                        label = DonationCategory.fromWire(donation.category).label,
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    StatusPillChip(
                                        label = status.label,
                                        containerColor = if (status == DonationStatus.DELIVERED) CivicTealContainer else WarningAmberContainer,
                                        contentColor = if (status == DonationStatus.DELIVERED) OnCivicTealContainer else OnWarningAmberContainer
                                    )
                                }
                                Text(
                                    text = donation.driveTitle,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "${donation.quantity} • ${donation.itemSummary}",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = "Drop-off: ${donation.dropoffCenter} • Donor: ${donation.donorName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (donation.donorId == currentUserId && status == DonationStatus.PLEDGED) {
                                        OutlinedButton(
                                            onClick = { onUpdateStatus(donation.id, DonationStatus.IN_TRANSIT) },
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text("Mark In Transit")
                                        }
                                    }
                                    if (isOfficial && status != DonationStatus.DELIVERED) {
                                        Button(
                                            onClick = { onUpdateStatus(donation.id, DonationStatus.DELIVERED) },
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text("Confirm Delivered")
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

@Composable
private fun LostFoundList(
    state: UiState<List<LostFoundItem>>,
    currentUserId: String,
    onResolve: (LostFoundItem) -> Unit,
    onContactSecurely: (LostFoundItem) -> Unit,
    onCreate: () -> Unit
) {
    var typeFilter by remember { mutableStateOf<String?>(null) }

    when (state) {
        UiState.Loading -> LoadingCentered()
        is UiState.Error -> ErrorMessageBox(state.message)
        is UiState.Success -> {
            val filtered = state.data.filter { typeFilter == null || it.itemType == typeFilter }
            LazyColumn(
                contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 88.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = typeFilter == null,
                            onClick = { typeFilter = null },
                            label = { Text("All") }
                        )
                        FilterChip(
                            selected = typeFilter == "lost",
                            onClick = { typeFilter = "lost" },
                            label = { Text("Lost") }
                        )
                        FilterChip(
                            selected = typeFilter == "found",
                            onClick = { typeFilter = "found" },
                            label = { Text("Found") }
                        )
                    }
                }
                if (filtered.isEmpty()) {
                    item {
                        CivicEmptyStateCard(
                            icon = Icons.Filled.FindInPage,
                            title = "Lost & Found Board",
                            subtitle = "Post lost belongings or found items. Owners are contacted securely without exposing phone numbers.",
                            actionLabel = "Post Item",
                            onAction = onCreate
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { item ->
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
                                        label = if (item.itemType == "found") "FOUND ITEM" else "LOST ITEM",
                                        containerColor = if (item.itemType == "found") CivicTealContainer else WarningAmberContainer,
                                        contentColor = if (item.itemType == "found") OnCivicTealContainer else OnWarningAmberContainer
                                    )
                                    StatusPillChip(
                                        label = if (item.status == "resolved") "Returned / Resolved" else "Active",
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = item.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (!item.photoUri.isNullOrBlank()) {
                                    AsyncImage(
                                        model = item.photoUri,
                                        contentDescription = "Lost and found item photo",
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(140.dp)
                                            .clip(RoundedCornerShape(12.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.LocationOn,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = CivicTeal
                                    )
                                    Text(
                                        text = "${item.locationName} • Posted by ${item.posterName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (item.userId != currentUserId && item.status == "active") {
                                        Button(
                                            onClick = { onContactSecurely(item) },
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Contact Securely")
                                        }
                                    }
                                    if (item.userId == currentUserId && item.status == "active") {
                                        OutlinedButton(
                                            onClick = { onResolve(item) },
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text("Mark Resolved")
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

@Composable
private fun CreateHelpRequestDialog(
    defaultBarangay: String,
    currentLocation: GeoPointData,
    onLocationUpdated: (GeoPointData) -> Unit,
    onDismiss: () -> Unit,
    onSubmit: (RequestCategory, String, String, String, String?, Boolean) -> Unit
) {
    var category by remember { mutableStateOf(RequestCategory.FOOD) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var barangay by remember { mutableStateOf(defaultBarangay) }
    var photoUri by remember { mutableStateOf<String?>(null) }
    var includeGps by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Request Community Help") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(RequestCategory.entries) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("What do you need?") },
                    placeholder = { Text("e.g., Rice & Drinking Water Pack") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Details (quantity, family size, notes)") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = barangay,
                    onValueChange = { barangay = it },
                    label = { Text("Barangay / Purok") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                PhotoPickerAttachmentRow(
                    selectedPhotoUri = photoUri,
                    onPhotoSelected = { photoUri = it }
                )
                GpsAttachmentRow(
                    currentLocation = currentLocation,
                    includeGps = includeGps,
                    onToggleGps = { includeGps = it },
                    onLocationUpdated = onLocationUpdated
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(category, title, description, barangay, photoUri, includeGps) },
                enabled = title.trim().length >= 3 && description.trim().length >= 5 && barangay.isNotBlank()
            ) {
                Text("Submit Request")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun CreateReportDialog(
    defaultBarangay: String,
    currentLocation: GeoPointData,
    onLocationUpdated: (GeoPointData) -> Unit,
    onDismiss: () -> Unit,
    onSubmit: (ReportCategory, String, String, String, String?, Boolean) -> Unit
) {
    var category by remember { mutableStateOf(ReportCategory.DAMAGED_ROAD) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var barangay by remember { mutableStateOf(defaultBarangay) }
    var photoUri by remember { mutableStateOf<String?>(null) }
    var useGps by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Submit Community Report") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(ReportCategory.entries) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Issue Summary") },
                    placeholder = { Text("e.g., Blocked Drainage at Purok 3") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Describe the hazard & exact landmark") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = barangay,
                    onValueChange = { barangay = it },
                    label = { Text("Barangay") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                PhotoPickerAttachmentRow(
                    selectedPhotoUri = photoUri,
                    onPhotoSelected = { photoUri = it }
                )
                GpsAttachmentRow(
                    currentLocation = currentLocation,
                    includeGps = useGps,
                    onToggleGps = { useGps = it },
                    onLocationUpdated = onLocationUpdated
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(category, title, description, barangay, photoUri, useGps) },
                enabled = title.trim().length >= 3 && description.trim().length >= 5 && barangay.isNotBlank()
            ) {
                Text("Submit for Review")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun CreateDonationDialog(
    linkedRequest: HelpRequest?,
    onDismiss: () -> Unit,
    onSubmit: (String, DonationCategory, String, String, String) -> Unit
) {
    var driveTitle by remember {
        mutableStateOf(
            linkedRequest?.let { "Support: ${it.title}" } ?: "Barangay Relief & Bayanihan Drive"
        )
    }
    var category by remember { mutableStateOf(DonationCategory.FOOD) }
    var itemSummary by remember { mutableStateOf("") }
    var quantity by remember { mutableStateOf("") }
    var dropoffCenter by remember { mutableStateOf("Barangay San Isidro Hall") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pledge a Donation") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(DonationCategory.entries) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = driveTitle,
                    onValueChange = { driveTitle = it },
                    label = { Text("Drive or Request Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = itemSummary,
                    onValueChange = { itemSummary = it },
                    label = { Text("Items to Donate") },
                    placeholder = { Text("e.g., 5kg rice, canned goods, notebooks") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = quantity,
                    onValueChange = { quantity = it },
                    label = { Text("Quantity / Packs") },
                    placeholder = { Text("e.g., 5 boxes") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dropoffCenter,
                    onValueChange = { dropoffCenter = it },
                    label = { Text("Drop-off Center") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(driveTitle, category, itemSummary, quantity, dropoffCenter) },
                enabled = driveTitle.trim().length >= 3 && itemSummary.trim().length >= 3 && quantity.trim().isNotEmpty()
            ) {
                Text("Confirm Pledge")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun CreateLostFoundDialog(
    defaultBarangay: String,
    currentLocation: GeoPointData,
    onLocationUpdated: (GeoPointData) -> Unit,
    onDismiss: () -> Unit,
    onSubmit: (String, String, String, String, String, String?, Boolean) -> Unit
) {
    var itemType by remember { mutableStateOf("lost") }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("ID & Documents") }
    var locationName by remember { mutableStateOf(defaultBarangay) }
    var photoUri by remember { mutableStateOf<String?>(null) }
    var includeGps by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Post Lost or Found Item") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = itemType == "lost",
                        onClick = { itemType = "lost" },
                        label = { Text("Lost Item") }
                    )
                    FilterChip(
                        selected = itemType == "found",
                        onClick = { itemType = "found" },
                        label = { Text("Found Item") }
                    )
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Item Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Category (Wallet, ID, Phone, Bag)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Identifying Details (avoid sensitive ID numbers)") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = locationName,
                    onValueChange = { locationName = it },
                    label = { Text("Last Seen / Found Location") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                PhotoPickerAttachmentRow(
                    selectedPhotoUri = photoUri,
                    onPhotoSelected = { photoUri = it }
                )
                GpsAttachmentRow(
                    currentLocation = currentLocation,
                    includeGps = includeGps,
                    onToggleGps = { includeGps = it },
                    onLocationUpdated = onLocationUpdated
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(itemType, title, description, category, locationName, photoUri, includeGps) },
                enabled = title.trim().length >= 3 && description.trim().length >= 5 && locationName.trim().isNotEmpty()
            ) {
                Text("Publish Post")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun SecureContactDialog(
    item: LostFoundItem,
    onDismiss: () -> Unit,
    onSend: (String) -> Unit
) {
    var message by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Contact ${item.posterName} Securely") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "Privacy Protected: Your personal phone number and email are never shared. Messages travel through the Barangay Lost & Found relay.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Text(
                    text = "Regarding: ${item.title}",
                    style = MaterialTheme.typography.labelLarge
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text("Message (suggest meeting at Barangay Hall)") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSend(message) },
                enabled = message.trim().length >= 2
            ) {
                Text("Send Securely")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun ModerateReportDialog(
    report: CommunityReport,
    onDismiss: () -> Unit,
    onModerate: (VerificationStatus, String) -> Unit
) {
    var selectedStatus by remember { mutableStateOf(VerificationStatus.VERIFIED) }
    var note by remember { mutableStateOf(report.moderationNote ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Barangay Official Moderation") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = report.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(VerificationStatus.entries) { st ->
                        FilterChip(
                            selected = selectedStatus == st,
                            onClick = { selectedStatus = st },
                            label = { Text(st.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Official Verification / Action Note") },
                    placeholder = { Text("e.g., Inspected by Barangay Engineering team") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onModerate(selectedStatus, note) }) {
                Text("Save Status")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun LoadingCentered() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
private fun ErrorMessageBox(message: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        CivicEmptyStateCard(
            icon = Icons.Filled.ReportProblem,
            title = "Unable to Load Data",
            subtitle = message
        )
    }
}
