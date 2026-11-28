package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BayanihanRepository
import com.example.data.SampleCivicData
import com.example.location.GeoPointData
import com.example.location.LocationHelper
import com.example.model.AlertSeverity
import com.example.model.AlertType
import com.example.model.CommunityReport
import com.example.model.DonationCategory
import com.example.model.DonationRecord
import com.example.model.DonationStatus
import com.example.model.EmergencyAlert
import com.example.model.HelpRequest
import com.example.model.LostFoundItem
import com.example.model.OfficialRecord
import com.example.model.PrivateUserInfo
import com.example.model.ReportCategory
import com.example.model.RequestCategory
import com.example.model.RequestStatus
import com.example.model.SecureMessage
import com.example.model.ServiceCenter
import com.example.model.UserNotification
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.model.VerificationStatus
import com.example.model.VolunteerOpportunity
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class BayanihanViewModel(
    private val repository: BayanihanRepository,
    val currentUserId: String,
    val initialDisplayName: String,
    val initialEmail: String
) : ViewModel() {

    private val _currentLocation = MutableStateFlow(LocationHelper.DEFAULT_BARANGAY_CENTER)
    val currentLocation: StateFlow<GeoPointData> = _currentLocation.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserProfileInitialized(initialDisplayName, initialEmail)
        }
    }

    private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.message ?: "Unable to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val userProfile: StateFlow<UserProfile?> = repository.observeUserProfile(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing profile", firestoreError ?: error)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    val officialRecord: StateFlow<OfficialRecord?> = repository.observeOfficialRecord(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing official record", firestoreError ?: error)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    val isOfficial: StateFlow<Boolean> = combine(officialRecord, userProfile) { record, profile ->
        repository.isBootstrapAdminEmail() || record != null || profile?.role == UserRole.OFFICIAL.wire
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = repository.isBootstrapAdminEmail()
    )

    val privateInfo: StateFlow<PrivateUserInfo?> = repository.observePrivateInfo(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing private info", firestoreError ?: error)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    val helpRequestsState: StateFlow<UiState<List<HelpRequest>>> =
        repository.observeHelpRequests(currentUserId).toUiState("help requests")

    val communityReportsState: StateFlow<UiState<List<CommunityReport>>> =
        repository.observeCommunityReports(currentUserId).toUiState("community reports")

    val emergencyAlertsState: StateFlow<UiState<List<EmergencyAlert>>> =
        repository.observeEmergencyAlerts(currentUserId)
            .map { live ->
                if (live.isEmpty()) SampleCivicData.referenceOfficialAdvisories else live
            }
            .toUiState("emergency alerts")

    val lostFoundState: StateFlow<UiState<List<LostFoundItem>>> =
        repository.observeLostFoundItems(currentUserId).toUiState("lost and found")

    val secureMessagesState: StateFlow<UiState<List<SecureMessage>>> =
        repository.observeSecureMessages(currentUserId).toUiState("secure messages")

    val donationsState: StateFlow<UiState<List<DonationRecord>>> =
        repository.observeDonations(currentUserId).toUiState("donations")

    val volunteersState: StateFlow<UiState<List<UserProfile>>> =
        repository.observeVolunteers(currentUserId).toUiState("volunteers")

    val volunteerOpportunitiesState: StateFlow<UiState<List<VolunteerOpportunity>>> =
        repository.observeVolunteerOpportunities(currentUserId).toUiState("volunteer opportunities")

    val serviceCentersState: StateFlow<UiState<List<ServiceCenter>>> =
        repository.observeServiceCenters(currentUserId)
            .map { live ->
                if (live.isEmpty()) SampleCivicData.referenceServiceCenters else live
            }
            .toUiState("service centers")

    val notificationsState: StateFlow<UiState<List<UserNotification>>> =
        repository.observeNotifications(currentUserId).toUiState("notifications")

    fun updateLiveLocation(geoPoint: GeoPointData) {
        _currentLocation.value = geoPoint
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun postMessage(msg: String) {
        _actionMessage.value = msg
    }

    fun submitHelpRequest(
        category: RequestCategory,
        title: String,
        description: String,
        barangay: String,
        photoUri: String?,
        includeGps: Boolean
    ) {
        val loc = if (includeGps) _currentLocation.value else null
        val author = userProfile.value?.displayName ?: initialDisplayName
        runAction("Help request posted.") {
            repository.createHelpRequest(
                authorName = author,
                category = category,
                title = title,
                description = description,
                barangay = barangay,
                photoUri = photoUri,
                latitude = loc?.latitude,
                longitude = loc?.longitude
            )
        }
    }

    fun updateHelpRequestStatus(requestId: String, status: RequestStatus) {
        runAction("Request marked as ${status.label}.") {
            repository.updateHelpRequestStatus(requestId, status)
        }
    }

    fun submitCommunityReport(
        category: ReportCategory,
        title: String,
        description: String,
        barangay: String,
        photoUri: String?,
        useGps: Boolean
    ) {
        val loc = if (useGps) _currentLocation.value else LocationHelper.DEFAULT_BARANGAY_CENTER
        val author = userProfile.value?.displayName ?: initialDisplayName
        runAction("Report submitted for barangay verification.") {
            repository.createCommunityReport(
                authorName = author,
                category = category,
                title = title,
                description = description,
                barangay = barangay,
                photoUri = photoUri,
                latitude = loc.latitude,
                longitude = loc.longitude
            )
        }
    }

    fun moderateReport(
        report: CommunityReport,
        newStatus: VerificationStatus,
        note: String
    ) {
        runAction("Report marked ${newStatus.label}.") {
            repository.moderateCommunityReport(
                reportId = report.id,
                targetUserId = report.userId,
                reportTitle = report.title,
                newStatus = newStatus,
                moderationNote = note
            )
        }
    }

    fun publishEmergencyAlert(
        alertType: AlertType,
        severity: AlertSeverity,
        title: String,
        message: String,
        affectedArea: String,
        safetyTip: String
    ) {
        runAction("Official emergency alert published.") {
            repository.createEmergencyAlert(
                alertType = alertType,
                severity = severity,
                title = title,
                message = message,
                affectedArea = affectedArea,
                safetyTip = safetyTip
            )
        }
    }

    fun submitLostFoundItem(
        itemType: String,
        title: String,
        description: String,
        category: String,
        locationName: String,
        photoUri: String?,
        includeGps: Boolean
    ) {
        val loc = if (includeGps) _currentLocation.value else null
        val poster = userProfile.value?.displayName ?: initialDisplayName
        runAction("Lost & Found post published.") {
            repository.createLostFoundItem(
                posterName = poster,
                itemType = itemType,
                title = title,
                description = description,
                category = category,
                locationName = locationName,
                photoUri = photoUri,
                latitude = loc?.latitude,
                longitude = loc?.longitude
            )
        }
    }

    fun markLostFoundResolved(itemId: String) {
        runAction("Listing marked as resolved.") {
            repository.markLostFoundResolved(itemId)
        }
    }

    fun sendSecureInquiry(item: LostFoundItem, message: String) {
        val sender = userProfile.value?.displayName ?: initialDisplayName
        runAction("Secure message sent without exposing your contact info.") {
            repository.sendSecureMessage(
                senderName = sender,
                recipientId = item.userId,
                itemId = item.id,
                itemTitle = item.title,
                message = message
            )
        }
    }

    fun markSecureMessageRead(messageId: String) {
        viewModelScope.launch {
            repository.markSecureMessageRead(messageId)
        }
    }

    fun pledgeDonation(
        requestId: String?,
        driveTitle: String,
        category: DonationCategory,
        itemSummary: String,
        quantity: String,
        dropoffCenter: String
    ) {
        val donor = userProfile.value?.displayName ?: initialDisplayName
        runAction("Donation pledge recorded. Thank you for practicing bayanihan!") {
            repository.createDonation(
                donorName = donor,
                requestId = requestId,
                driveTitle = driveTitle,
                category = category,
                itemSummary = itemSummary,
                quantity = quantity,
                dropoffCenter = dropoffCenter
            )
        }
    }

    fun updateDonationStatus(donationId: String, status: DonationStatus) {
        runAction("Donation status updated to ${status.label}.") {
            repository.updateDonationStatus(donationId, status)
        }
    }

    fun toggleVolunteerRegistration(
        displayName: String,
        barangay: String,
        volunteerPublic: Boolean,
        skills: List<String>,
        availability: String
    ) {
        val loc = _currentLocation.value
        runAction(
            if (volunteerPublic) "Volunteer profile is now active in nearby communities."
            else "Profile updated."
        ) {
            repository.updateVolunteerProfile(
                displayName = displayName,
                barangay = barangay,
                volunteerPublic = volunteerPublic,
                volunteerStatus = if (volunteerPublic) "active" else "none",
                skills = skills,
                availability = availability,
                latitude = if (loc.isLiveGps) loc.latitude else null,
                longitude = if (loc.isLiveGps) loc.longitude else null,
                keepOfficialRole = isOfficial.value
            )
        }
    }

    fun savePrivateContactSettings(
        phone: String,
        email: String,
        streetAddress: String,
        maskContact: Boolean
    ) {
        runAction("Protected contact preferences saved.") {
            repository.savePrivateInfo(phone, email, streetAddress, maskContact)
        }
    }

    fun toggleJoinOpportunity(opportunity: VolunteerOpportunity) {
        val joined = currentUserId in opportunity.joinedUids
        runAction(if (joined) "Removed from volunteer drive." else "Joined volunteer drive!") {
            repository.toggleJoinVolunteerOpportunity(opportunity)
        }
    }

    fun appointOfficial(targetUid: String, name: String, title: String, barangay: String) {
        runAction("Barangay official appointed.") {
            repository.appointOfficial(targetUid, name, title, barangay)
        }
    }

    fun markNotificationRead(notifId: String) {
        viewModelScope.launch {
            repository.markNotificationRead(notifId)
        }
    }

    fun seedDemoData() {
        val name = userProfile.value?.displayName ?: initialDisplayName
        runAction("Sample barangay data loaded.") {
            repository.seedDemoData(name, asOfficial = isOfficial.value)
        }
    }

    private fun runAction(successMessage: String, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = block()
            _isBusy.value = false
            result.onSuccess {
                _actionMessage.value = successMessage
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Action could not be completed."
            }
        }
    }

    private companion object {
        const val TAG = "BayanihanVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
