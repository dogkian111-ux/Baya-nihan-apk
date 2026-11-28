package com.example.data

import android.content.Context
import com.example.R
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
import com.example.model.ServiceCenterType
import com.example.model.UserNotification
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.model.VerificationStatus
import com.example.model.VolunteerOpportunity
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class BayanihanRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun <T> Flow<T>.logFirestoreErrors(
        uid: String,
        op: OperationType,
        path: String
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
        throw error
    }

    fun isBootstrapAdminEmail(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && user.email == BOOTSTRAP_ADMIN_EMAIL
    }

    fun observeOfficialRecord(uid: String): Flow<OfficialRecord?> {
        if (uid.isBlank()) return flowOf(null)
        val path = "officials/$uid"
        return db.collection("officials").document(uid)
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(OfficialRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
            }
            .logFirestoreErrors(uid, OperationType.GET, path)
    }

    fun observeUserProfile(uid: String): Flow<UserProfile?> {
        if (uid.isBlank()) return flowOf(null)
        val path = "user_profiles/$uid"
        return db.collection("user_profiles").document(uid)
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
            }
            .logFirestoreErrors(uid, OperationType.GET, path)
    }

    fun observePrivateInfo(uid: String): Flow<PrivateUserInfo?> {
        if (uid.isBlank()) return flowOf(null)
        val path = "users/$uid/private/info"
        return db.collection("users").document(uid).collection("private").document("info")
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(PrivateUserInfo::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
            }
            .logFirestoreErrors(uid, OperationType.GET, path)
    }

    fun observeVolunteers(uid: String): Flow<List<UserProfile>> {
        if (uid.isBlank()) return flowOf(emptyList())
        val path = "user_profiles"
        return db.collection(path)
            .whereEqualTo("volunteerPublic", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(uid, OperationType.LIST, path)
    }

    fun observeHelpRequests(uid: String): Flow<List<HelpRequest>> {
        if (uid.isBlank()) return flowOf(emptyList())
        val path = "help_requests"
        return db.collection(path)
            .whereEqualTo("visibility", "community")
            .snapshots()
            .map { snap ->
                snap.toObjects(HelpRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(uid, OperationType.LIST, path)
    }

    fun observeCommunityReports(uid: String): Flow<List<CommunityReport>> {
        if (uid.isBlank()) return flowOf(emptyList())
        val path = "community_reports"
        return db.collection(path)
            .whereEqualTo("visibility", "community")
            .snapshots()
            .map { snap ->
                snap.toObjects(CommunityReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(uid, OperationType.LIST, path)
    }

    fun observeEmergencyAlerts(uid: String): Flow<List<EmergencyAlert>> {
        if (uid.isBlank()) return flowOf(emptyList())
        val path = "emergency_alerts"
        return db.collection(path)
            .whereEqualTo("published", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(EmergencyAlert::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(uid, OperationType.LIST, path)
    }

    fun observeLostFoundItems(uid: String): Flow<List<LostFoundItem>> {
        if (uid.isBlank()) return flowOf(emptyList())
        val path = "lost_found_items"
        return db.collection(path)
            .whereEqualTo("visibility", "community")
            .snapshots()
            .map { snap ->
                snap.toObjects(LostFoundItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(uid, OperationType.LIST, path)
    }

    fun observeSecureMessages(uid: String): Flow<List<SecureMessage>> {
        if (uid.isBlank()) return flowOf(emptyList())
        val path = "secure_messages"
        val receivedFlow = db.collection(path)
            .whereEqualTo("recipientId", uid)
            .snapshots()
            .map { it.toObjects(SecureMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(uid, OperationType.LIST, path)
        val sentFlow = db.collection(path)
            .whereEqualTo("senderId", uid)
            .snapshots()
            .map { it.toObjects(SecureMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(uid, OperationType.LIST, path)

        return combine(receivedFlow, sentFlow) { received, sent ->
            (received + sent)
                .distinctBy { it.id }
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
    }

    fun observeDonations(uid: String): Flow<List<DonationRecord>> {
        if (uid.isBlank()) return flowOf(emptyList())
        val path = "donations"
        return db.collection(path)
            .whereEqualTo("visibility", "community")
            .snapshots()
            .map { snap ->
                snap.toObjects(DonationRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(uid, OperationType.LIST, path)
    }

    fun observeVolunteerOpportunities(uid: String): Flow<List<VolunteerOpportunity>> {
        if (uid.isBlank()) return flowOf(emptyList())
        val path = "volunteer_opportunities"
        return db.collection(path)
            .whereEqualTo("active", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(VolunteerOpportunity::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(uid, OperationType.LIST, path)
    }

    fun observeServiceCenters(uid: String): Flow<List<ServiceCenter>> {
        if (uid.isBlank()) return flowOf(emptyList())
        val path = "service_centers"
        return db.collection(path)
            .whereEqualTo("active", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(ServiceCenter::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.name }
            }
            .logFirestoreErrors(uid, OperationType.LIST, path)
    }

    fun observeNotifications(uid: String): Flow<List<UserNotification>> {
        if (uid.isBlank()) return flowOf(emptyList())
        val path = "users/$uid/notifications"
        return db.collection("users").document(uid).collection("notifications")
            .snapshots()
            .map { snap ->
                snap.toObjects(UserNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(uid, OperationType.LIST, path)
    }

    suspend fun ensureUserProfileInitialized(
        displayName: String,
        email: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val profilePath = "user_profiles/$uid"
        return try {
            val docRef = db.collection("user_profiles").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val safeName = displayName.ifBlank { "Community Member" }.take(80)
                val initialRole = if (isBootstrapAdminEmail()) UserRole.OFFICIAL.wire else UserRole.CITIZEN.wire
                val profile = UserProfile(
                    userId = uid,
                    displayName = safeName,
                    barangay = "Barangay San Isidro",
                    role = initialRole,
                    volunteerPublic = false,
                    volunteerStatus = "none",
                    skills = emptyList(),
                    availability = "Weekends"
                )
                docRef.set(profile.toCreateMap()).await()
            }
            val privRef = db.collection("users").document(uid).collection("private").document("info")
            if (!privRef.get().await().exists()) {
                val priv = PrivateUserInfo(
                    userId = uid,
                    phone = "",
                    email = email.take(120),
                    streetAddress = "",
                    maskContact = true
                )
                privRef.set(priv.toWriteMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, profilePath)
            Result.failure(e)
        }
    }

    suspend fun updateVolunteerProfile(
        displayName: String,
        barangay: String,
        volunteerPublic: Boolean,
        volunteerStatus: String,
        skills: List<String>,
        availability: String,
        latitude: Double?,
        longitude: Double?,
        keepOfficialRole: Boolean
    ): Result<Unit> {
        var docPath = "user_profiles"
        return try {
            val uid = requireUserId()
            require(displayName.trim().isNotEmpty()) { "Display name is required" }
            require(barangay.trim().isNotEmpty()) { "Barangay is required" }
            docPath = "user_profiles/$uid"
            val nextRole = when {
                keepOfficialRole -> UserRole.OFFICIAL.wire
                volunteerPublic -> UserRole.VOLUNTEER.wire
                else -> UserRole.CITIZEN.wire
            }
            val updates = buildMap<String, Any> {
                put("displayName", displayName.trim().take(80))
                put("barangay", barangay.trim().take(80))
                put("role", nextRole)
                put("volunteerPublic", volunteerPublic)
                put("volunteerStatus", volunteerStatus)
                put("skills", skills.map { it.trim().take(40) }.filter { it.isNotEmpty() }.take(8))
                put("availability", availability.trim().take(100))
                latitude?.let { put("latitude", it) }
                longitude?.let { put("longitude", it) }
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("user_profiles").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun savePrivateInfo(
        phone: String,
        email: String,
        streetAddress: String,
        maskContact: Boolean
    ): Result<Unit> {
        var docPath = "users/private"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid/private/info"
            val docRef = db.collection("users").document(uid).collection("private").document("info")
            val payload = PrivateUserInfo(
                userId = uid,
                phone = phone.trim(),
                email = email.trim(),
                streetAddress = streetAddress.trim(),
                maskContact = maskContact
            ).toWriteMap()
            if (docRef.get().await().exists()) {
                docRef.update(payload.filterKeys { it != "userId" }).await()
            } else {
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createHelpRequest(
        authorName: String,
        category: RequestCategory,
        title: String,
        description: String,
        barangay: String,
        photoUri: String?,
        latitude: Double?,
        longitude: Double?
    ): Result<Unit> {
        var docPath = "help_requests"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            val cleanDesc = description.trim()
            require(cleanTitle.length >= 3) { "Title must be at least 3 characters." }
            require(cleanDesc.length >= 5) { "Description must be at least 5 characters." }
            val ref = db.collection("help_requests").document()
            docPath = ref.path
            val item = HelpRequest(
                userId = uid,
                authorName = authorName.ifBlank { "Resident" },
                category = category.wire,
                title = cleanTitle,
                description = cleanDesc,
                barangay = barangay.ifBlank { "Barangay San Isidro" },
                photoUri = photoUri,
                latitude = latitude,
                longitude = longitude
            )
            ref.set(item.toCreateMap()).await()
            addPersonalNotification(
                uid = uid,
                title = "Help Request Submitted",
                body = "\"$cleanTitle\" is now open for volunteers and donors.",
                category = "request",
                relatedId = ref.id
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateHelpRequestStatus(requestId: String, newStatus: RequestStatus): Result<Unit> {
        val docPath = "help_requests/$requestId"
        return try {
            requireUserId()
            require(requestId.isNotBlank())
            db.collection("help_requests").document(requestId).update(
                mapOf(
                    "status" to newStatus.wire,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createCommunityReport(
        authorName: String,
        category: ReportCategory,
        title: String,
        description: String,
        barangay: String,
        photoUri: String?,
        latitude: Double,
        longitude: Double
    ): Result<Unit> {
        var docPath = "community_reports"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            val cleanDesc = description.trim()
            require(cleanTitle.length >= 3) { "Report title must be at least 3 characters." }
            require(cleanDesc.length >= 5) { "Report description must be at least 5 characters." }
            val ref = db.collection("community_reports").document()
            docPath = ref.path
            val report = CommunityReport(
                userId = uid,
                authorName = authorName.ifBlank { "Resident" },
                category = category.wire,
                title = cleanTitle,
                description = cleanDesc,
                barangay = barangay.ifBlank { "Barangay San Isidro" },
                photoUri = photoUri,
                latitude = latitude,
                longitude = longitude,
                verificationStatus = VerificationStatus.PENDING.wire
            )
            ref.set(report.toCreateMap(VerificationStatus.PENDING.wire)).await()
            addPersonalNotification(
                uid = uid,
                title = "Community Report Received",
                body = "\"$cleanTitle\" is queued for Barangay Official verification.",
                category = "report",
                relatedId = ref.id
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun moderateCommunityReport(
        reportId: String,
        targetUserId: String,
        reportTitle: String,
        newStatus: VerificationStatus,
        moderationNote: String
    ): Result<Unit> {
        val docPath = "community_reports/$reportId"
        return try {
            val uid = requireUserId()
            require(reportId.isNotBlank())
            val note = moderationNote.trim().ifBlank { "Reviewed by Barangay Official" }.take(500)
            db.collection("community_reports").document(reportId).update(
                mapOf(
                    "verificationStatus" to newStatus.wire,
                    "moderationNote" to note,
                    "moderatedBy" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (targetUserId.isNotBlank()) {
                addPersonalNotification(
                    uid = targetUserId,
                    title = "Report ${newStatus.label}",
                    body = "\"$reportTitle\" status updated to ${newStatus.label}. Note: $note",
                    category = "report",
                    relatedId = reportId
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createEmergencyAlert(
        alertType: AlertType,
        severity: AlertSeverity,
        title: String,
        message: String,
        affectedArea: String,
        safetyTip: String
    ): Result<Unit> {
        var docPath = "emergency_alerts"
        return try {
            val uid = requireUserId()
            require(title.trim().length >= 3) { "Alert title must be at least 3 characters." }
            require(message.trim().length >= 5) { "Alert message must be at least 5 characters." }
            require(affectedArea.trim().isNotEmpty()) { "Affected area is required." }
            val ref = db.collection("emergency_alerts").document()
            docPath = ref.path
            val alert = EmergencyAlert(
                createdBy = uid,
                alertType = alertType.wire,
                severity = severity.wire,
                title = title.trim(),
                message = message.trim(),
                affectedArea = affectedArea.trim(),
                safetyTip = safetyTip.trim()
            )
            ref.set(alert.toCreateMap()).await()
            addPersonalNotification(
                uid = uid,
                title = "Alert Published: ${title.trim()}",
                body = "${severity.label} alert issued for ${affectedArea.trim()}.",
                category = "emergency",
                relatedId = ref.id
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createLostFoundItem(
        posterName: String,
        itemType: String,
        title: String,
        description: String,
        category: String,
        locationName: String,
        photoUri: String?,
        latitude: Double?,
        longitude: Double?
    ): Result<Unit> {
        var docPath = "lost_found_items"
        return try {
            val uid = requireUserId()
            require(title.trim().length >= 3) { "Item title must be at least 3 characters." }
            require(description.trim().length >= 5) { "Description must be at least 5 characters." }
            require(locationName.trim().isNotEmpty()) { "Location is required." }
            val ref = db.collection("lost_found_items").document()
            docPath = ref.path
            val item = LostFoundItem(
                userId = uid,
                posterName = posterName.ifBlank { "Community Member" },
                itemType = if (itemType == "found") "found" else "lost",
                title = title.trim(),
                description = description.trim(),
                category = category.ifBlank { "Personal Items" },
                locationName = locationName.trim(),
                photoUri = photoUri,
                latitude = latitude,
                longitude = longitude
            )
            ref.set(item.toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markLostFoundResolved(itemId: String): Result<Unit> {
        val docPath = "lost_found_items/$itemId"
        return try {
            requireUserId()
            db.collection("lost_found_items").document(itemId).update(
                mapOf(
                    "status" to "resolved",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun sendSecureMessage(
        senderName: String,
        recipientId: String,
        itemId: String,
        itemTitle: String,
        message: String
    ): Result<Unit> {
        var docPath = "secure_messages"
        return try {
            val uid = requireUserId()
            require(recipientId != uid) { "You cannot send a secure relay message to yourself." }
            val cleanMsg = message.trim()
            require(cleanMsg.length >= 2) { "Message must be at least 2 characters." }
            val ref = db.collection("secure_messages").document()
            docPath = ref.path
            val msg = SecureMessage(
                senderId = uid,
                senderName = senderName.ifBlank { "Neighbor" },
                recipientId = recipientId,
                itemId = itemId,
                itemTitle = itemTitle,
                message = cleanMsg
            )
            ref.set(msg.toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markSecureMessageRead(messageId: String): Result<Unit> {
        val docPath = "secure_messages/$messageId"
        return try {
            requireUserId()
            db.collection("secure_messages").document(messageId).update("read", true).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createDonation(
        donorName: String,
        requestId: String?,
        driveTitle: String,
        category: DonationCategory,
        itemSummary: String,
        quantity: String,
        dropoffCenter: String
    ): Result<Unit> {
        var docPath = "donations"
        return try {
            val uid = requireUserId()
            require(driveTitle.trim().length >= 3) { "Drive title must be at least 3 characters." }
            require(itemSummary.trim().length >= 3) { "Item details must be at least 3 characters." }
            require(quantity.trim().isNotEmpty()) { "Quantity is required." }
            val ref = db.collection("donations").document()
            docPath = ref.path
            val donation = DonationRecord(
                donorId = uid,
                donorName = donorName.ifBlank { "Community Donor" },
                requestId = requestId,
                driveTitle = driveTitle.trim(),
                category = category.wire,
                itemSummary = itemSummary.trim(),
                quantity = quantity.trim(),
                dropoffCenter = dropoffCenter.ifBlank { "Barangay San Isidro Hall" }
            )
            ref.set(donation.toCreateMap()).await()
            addPersonalNotification(
                uid = uid,
                title = "Donation Pledged",
                body = "${quantity.trim()} • ${itemSummary.trim()} pledged to ${dropoffCenter.trim()}.",
                category = "donation",
                relatedId = ref.id
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateDonationStatus(donationId: String, newStatus: DonationStatus): Result<Unit> {
        val docPath = "donations/$donationId"
        return try {
            requireUserId()
            db.collection("donations").document(donationId).update(
                mapOf(
                    "status" to newStatus.wire,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleJoinVolunteerOpportunity(opportunity: VolunteerOpportunity): Result<Unit> {
        val docPath = "volunteer_opportunities/${opportunity.id}"
        return try {
            val uid = requireUserId()
            val updatedList = if (uid in opportunity.joinedUids) {
                opportunity.joinedUids - uid
            } else {
                (opportunity.joinedUids + uid).distinct().take(50)
            }
            db.collection("volunteer_opportunities").document(opportunity.id).update(
                mapOf(
                    "joinedUids" to updatedList,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun appointOfficial(
        targetUserId: String,
        displayName: String,
        title: String,
        barangay: String
    ): Result<Unit> {
        val docPath = "officials/$targetUserId"
        return try {
            val adminUid = requireUserId()
            require(targetUserId.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) { "Invalid UID format." }
            db.collection("officials").document(targetUserId).set(
                mapOf(
                    "userId" to targetUserId,
                    "displayName" to displayName.trim().take(80),
                    "title" to title.trim().take(80),
                    "barangay" to barangay.trim().take(80),
                    "assignedBy" to adminUid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notifId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val docPath = "users/$uid/notifications/$notifId"
        return try {
            db.collection("users").document(uid).collection("notifications").document(notifId)
                .update("read", true).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun seedDemoData(displayName: String, asOfficial: Boolean): Result<Unit> {
        var docPath = "help_requests"
        return try {
            val uid = requireUserId()
            val safeName = displayName.ifBlank { "Juan Dela Cruz" }.take(80)

            // 1. Citizen-owned sample records (always permitted under user ownership rules)
            val batch = db.batch()
            val req1 = db.collection("help_requests").document()
            docPath = req1.path
            batch.set(
                req1,
                HelpRequest(
                    userId = uid,
                    authorName = safeName,
                    category = RequestCategory.FOOD.wire,
                    title = "Emergency Rice & Drinking Water Pack",
                    description = "Household of five near Mabini Creek needs clean drinking water and basic food rations following overnight heavy rain.",
                    barangay = "Barangay San Isidro",
                    latitude = 14.5998,
                    longitude = 120.9835
                ).toCreateMap()
            )

            val req2 = db.collection("help_requests").document()
            batch.set(
                req2,
                HelpRequest(
                    userId = uid,
                    authorName = safeName,
                    category = RequestCategory.SCHOOL_SUPPLIES.wire,
                    title = "Grade 4 Notebooks & Raincoats",
                    description = "Requesting notebooks, pencils, and two children's raincoats for San Isidro Elementary students.",
                    barangay = "Barangay San Isidro",
                    latitude = 14.6009,
                    longitude = 120.9852
                ).toCreateMap()
            )

            val repPending = db.collection("community_reports").document()
            batch.set(
                repPending,
                CommunityReport(
                    userId = uid,
                    authorName = safeName,
                    category = ReportCategory.BLOCKED_DRAINAGE.wire,
                    title = "Clogged Storm Drain at Rizal Corner",
                    description = "Leaves and plastic debris blocking drainage grate, causing ankle-deep water during rain.",
                    barangay = "Barangay San Isidro",
                    latitude = 14.5988,
                    longitude = 120.9850,
                    verificationStatus = VerificationStatus.PENDING.wire
                ).toCreateMap(VerificationStatus.PENDING.wire)
            )

            val lostItem = db.collection("lost_found_items").document()
            batch.set(
                lostItem,
                LostFoundItem(
                    userId = uid,
                    posterName = safeName,
                    itemType = "found",
                    title = "Found Blue School Bag & Umbrella",
                    description = "Found left on the bench beside the Barangay Covered Court around 3:30 PM. Turned over to the tanod outpost.",
                    category = "Bags & Gear",
                    locationName = "San Isidro Covered Court",
                    latitude = 14.6014,
                    longitude = 120.9826
                ).toCreateMap()
            )

            val donation = db.collection("donations").document()
            batch.set(
                donation,
                DonationRecord(
                    donorId = uid,
                    donorName = safeName,
                    driveTitle = "Barangay Monsoon Relief Drive",
                    category = DonationCategory.FOOD.wire,
                    itemSummary = "10 packs canned sardines, 10kg rice, hygiene kits",
                    quantity = "10 family packs",
                    dropoffCenter = "Barangay San Isidro Hall"
                ).toCreateMap()
            )

            // 2. Official-only sample announcements, verified reports, service centers, and volunteer drives
            if (asOfficial) {
                val repVerified = db.collection("community_reports").document()
                batch.set(
                    repVerified,
                    CommunityReport(
                        userId = uid,
                        authorName = safeName,
                        category = ReportCategory.BROKEN_STREETLIGHT.wire,
                        title = "Streetlight Outage on Bonifacio Bridge",
                        description = "Two solar streetlamps flickering near pedestrian walkway; public works repair scheduled.",
                        barangay = "Barangay San Isidro",
                        latitude = 14.6012,
                        longitude = 120.9839,
                        verificationStatus = VerificationStatus.VERIFIED.wire,
                        moderationNote = "Verified by Brgy. Engineering Team. Repair crew dispatched.",
                        moderatedBy = uid
                    ).toCreateMap(VerificationStatus.VERIFIED.wire)
                )

                val alert1 = db.collection("emergency_alerts").document()
                batch.set(
                    alert1,
                    EmergencyAlert(
                        createdBy = uid,
                        alertType = AlertType.FLOOD.wire,
                        severity = AlertSeverity.WARNING.wire,
                        title = "San Isidro Creek Yellow Flood Alert",
                        message = "Water level has reached 1.8m due to upstream rainfall. Residents in Purok 2 and Purok 4 should prepare for possible evacuation.",
                        affectedArea = "Purok 2, Purok 4 & Riverside",
                        safetyTip = "Keep emergency kits ready, charge phones, and proceed to San Isidro Covered Court if siren sounds."
                    ).toCreateMap()
                )

                val alert2 = db.collection("emergency_alerts").document()
                batch.set(
                    alert2,
                    EmergencyAlert(
                        createdBy = uid,
                        alertType = AlertType.ANNOUNCEMENT.wire,
                        severity = AlertSeverity.ADVISORY.wire,
                        title = "Free Barangay Medical Mission This Saturday",
                        message = "Check-ups, dengue awareness, and childhood vitamins available from 8:00 AM to 1:00 PM at the Rural Health Center.",
                        affectedArea = "All Puroks, Brgy. San Isidro",
                        safetyTip = "Bring your Barangay ID or immunization booklet."
                    ).toCreateMap()
                )

                SampleCivicData.referenceServiceCenters.forEach { center ->
                    val centerRef = db.collection("service_centers").document()
                    batch.set(
                        centerRef,
                        center.copy(createdBy = uid).toCreateMap()
                    )
                }

                val opp1 = db.collection("volunteer_opportunities").document()
                batch.set(
                    opp1,
                    VolunteerOpportunity(
                        createdBy = uid,
                        title = "Saturday Creek & Drainage Clean-Up",
                        description = "Help clear storm drains and sort recyclables before peak monsoon rains.",
                        barangay = "Barangay San Isidro",
                        scheduleText = "Saturday • 6:30 AM – 10:30 AM",
                        skillsNeeded = "General Labor, First Aid, Logistics",
                        slotsNeeded = 25L,
                        joinedUids = emptyList()
                    ).toCreateMap()
                )

                val opp2 = db.collection("volunteer_opportunities").document()
                batch.set(
                    opp2,
                    VolunteerOpportunity(
                        createdBy = uid,
                        title = "Relief Goods Repacking & Distribution",
                        description = "Assemble 200 family food packs at Barangay Hall for senior citizens and affected families.",
                        barangay = "Barangay San Isidro",
                        scheduleText = "Sunday • 1:00 PM – 5:00 PM",
                        skillsNeeded = "Packing, Inventory, Bike/Trike Delivery",
                        slotsNeeded = 15L,
                        joinedUids = emptyList()
                    ).toCreateMap()
                )
            }

            val notifRef = db.collection("users").document(uid).collection("notifications").document()
            batch.set(
                notifRef,
                UserNotification(
                    title = "Welcome to Bayanihan Connect",
                    body = "Sample community data has been loaded to your barangay workspace.",
                    category = "announcement".let { "request" }
                ).toCreateMap()
            )

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun addPersonalNotification(
        uid: String,
        title: String,
        body: String,
        category: String,
        relatedId: String? = null
    ) {
        try {
            db.collection("users").document(uid).collection("notifications").document()
                .set(
                    UserNotification(
                        title = title,
                        body = body,
                        category = category,
                        relatedId = relatedId
                    ).toCreateMap()
                ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$uid/notifications")
        }
    }

    companion object {
        const val BOOTSTRAP_ADMIN_EMAIL = "dogkian111@gmail.com"
    }
}
