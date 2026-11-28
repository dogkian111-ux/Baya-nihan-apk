package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties

enum class UserRole(val wire: String, val label: String) {
    CITIZEN("citizen", "Citizen"),
    VOLUNTEER("volunteer", "Volunteer"),
    OFFICIAL("official", "Barangay Official");

    companion object {
        fun fromWire(raw: String?): UserRole =
            entries.firstOrNull { it.wire == raw } ?: CITIZEN
    }
}

enum class RequestCategory(val wire: String, val label: String) {
    FOOD("food", "Food"),
    CLOTHES("clothes", "Clothes"),
    SCHOOL_SUPPLIES("school_supplies", "School Supplies"),
    NECESSITIES("necessities", "Basic Necessities");

    companion object {
        fun fromWire(raw: String?): RequestCategory =
            entries.firstOrNull { it.wire == raw } ?: FOOD
    }
}

enum class RequestStatus(val wire: String, val label: String) {
    OPEN("open", "Open"),
    MATCHED("matched", "Matched"),
    FULFILLED("fulfilled", "Fulfilled");

    companion object {
        fun fromWire(raw: String?): RequestStatus =
            entries.firstOrNull { it.wire == raw } ?: OPEN
    }
}

enum class ReportCategory(val wire: String, val label: String) {
    DAMAGED_ROAD("damaged_road", "Damaged Road"),
    BROKEN_STREETLIGHT("broken_streetlight", "Broken Streetlight"),
    GARBAGE_PROBLEM("garbage_problem", "Garbage Problem"),
    BLOCKED_DRAINAGE("blocked_drainage", "Blocked Drainage");

    companion object {
        fun fromWire(raw: String?): ReportCategory =
            entries.firstOrNull { it.wire == raw } ?: DAMAGED_ROAD
    }
}

enum class VerificationStatus(val wire: String, val label: String) {
    PENDING("pending", "Pending Review"),
    VERIFIED("verified", "Verified"),
    RESOLVED("resolved", "Resolved"),
    REJECTED("rejected", "Flagged / Rejected");

    companion object {
        fun fromWire(raw: String?): VerificationStatus =
            entries.firstOrNull { it.wire == raw } ?: PENDING
    }
}

enum class AlertType(val wire: String, val label: String) {
    FLOOD("flood", "Flood Warning"),
    EARTHQUAKE("earthquake", "Earthquake Alert"),
    FIRE("fire", "Fire Incident"),
    WEATHER("weather", "Severe Weather"),
    ANNOUNCEMENT("announcement", "Official Announcement");

    companion object {
        fun fromWire(raw: String?): AlertType =
            entries.firstOrNull { it.wire == raw } ?: ANNOUNCEMENT
    }
}

enum class AlertSeverity(val wire: String, val label: String) {
    ADVISORY("advisory", "Advisory"),
    WARNING("warning", "Warning"),
    CRITICAL("critical", "Critical");

    companion object {
        fun fromWire(raw: String?): AlertSeverity =
            entries.firstOrNull { it.wire == raw } ?: ADVISORY
    }
}

enum class DonationStatus(val wire: String, val label: String) {
    PLEDGED("pledged", "Pledged"),
    IN_TRANSIT("in_transit", "In Transit"),
    DELIVERED("delivered", "Delivered");

    companion object {
        fun fromWire(raw: String?): DonationStatus =
            entries.firstOrNull { it.wire == raw } ?: PLEDGED
    }
}

enum class DonationCategory(val wire: String, val label: String) {
    FOOD("food", "Food Packs"),
    CLOTHES("clothes", "Clothing"),
    SCHOOL_SUPPLIES("school_supplies", "School Supplies"),
    MEDICAL("medical", "Medical Kits"),
    FUNDS_GOODS("funds_goods", "Relief Goods");

    companion object {
        fun fromWire(raw: String?): DonationCategory =
            entries.firstOrNull { it.wire == raw } ?: FOOD
    }
}

enum class ServiceCenterType(val wire: String, val label: String) {
    BARANGAY_HALL("barangay_hall", "Barangay Office"),
    HEALTH_CENTER("health_center", "Health Center"),
    EVACUATION_CENTER("evacuation_center", "Evacuation Center");

    companion object {
        fun fromWire(raw: String?): ServiceCenterType =
            entries.firstOrNull { it.wire == raw } ?: BARANGAY_HALL
    }
}

@Keep
@IgnoreExtraProperties
data class OfficialRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val title: String = "Barangay Official",
    val barangay: String = "Barangay San Isidro",
    val assignedBy: String = "",
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val barangay: String = "Barangay San Isidro",
    val role: String = UserRole.CITIZEN.wire,
    val volunteerPublic: Boolean = false,
    val volunteerStatus: String = "none",
    val skills: List<String> = emptyList(),
    val availability: String = "Weekends",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = buildMap {
        put("userId", userId)
        put("displayName", displayName)
        put("barangay", barangay)
        put("role", role)
        put("volunteerPublic", volunteerPublic)
        put("volunteerStatus", volunteerStatus)
        put("skills", skills.take(8))
        put("availability", availability)
        latitude?.let { put("latitude", it) }
        longitude?.let { put("longitude", it) }
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class PrivateUserInfo(
    @DocumentId val id: String = "",
    val userId: String = "",
    val phone: String = "",
    val email: String = "",
    val streetAddress: String = "",
    val maskContact: Boolean = true,
    val updatedAt: Timestamp? = null
) {
    fun toWriteMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "phone" to phone.take(30),
        "email" to email.take(120),
        "streetAddress" to streetAddress.take(200),
        "maskContact" to maskContact,
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class HelpRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val category: String = RequestCategory.FOOD.wire,
    val title: String = "",
    val description: String = "",
    val barangay: String = "Barangay San Isidro",
    val photoUri: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val status: String = RequestStatus.OPEN.wire,
    val visibility: String = "community",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = buildMap {
        put("userId", userId)
        put("authorName", authorName.take(80))
        put("category", category)
        put("title", title.take(120))
        put("description", description.take(1000))
        put("barangay", barangay.take(80))
        photoUri?.takeIf { it.isNotBlank() }?.let { put("photoUri", it.take(500)) }
        latitude?.let { put("latitude", it) }
        longitude?.let { put("longitude", it) }
        put("status", RequestStatus.OPEN.wire)
        put("visibility", "community")
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class CommunityReport(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val category: String = ReportCategory.DAMAGED_ROAD.wire,
    val title: String = "",
    val description: String = "",
    val barangay: String = "Barangay San Isidro",
    val photoUri: String? = null,
    val latitude: Double = 14.5995,
    val longitude: Double = 120.9842,
    val verificationStatus: String = VerificationStatus.PENDING.wire,
    val moderationNote: String? = null,
    val moderatedBy: String? = null,
    val visibility: String = "community",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(statusOverride: String = VerificationStatus.PENDING.wire): Map<String, Any> = buildMap {
        put("userId", userId)
        put("authorName", authorName.take(80))
        put("category", category)
        put("title", title.take(120))
        put("description", description.take(1000))
        put("barangay", barangay.take(80))
        photoUri?.takeIf { it.isNotBlank() }?.let { put("photoUri", it.take(500)) }
        put("latitude", latitude)
        put("longitude", longitude)
        put("verificationStatus", statusOverride)
        moderationNote?.takeIf { it.isNotBlank() }?.let { put("moderationNote", it.take(500)) }
        moderatedBy?.takeIf { it.isNotBlank() }?.let { put("moderatedBy", it.take(128)) }
        put("visibility", "community")
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class EmergencyAlert(
    @DocumentId val id: String = "",
    val createdBy: String = "",
    val alertType: String = AlertType.ANNOUNCEMENT.wire,
    val severity: String = AlertSeverity.ADVISORY.wire,
    val title: String = "",
    val message: String = "",
    val affectedArea: String = "",
    val safetyTip: String = "",
    val published: Boolean = true,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
    val localReferenceOnly: Boolean = false
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "createdBy" to createdBy,
        "alertType" to alertType,
        "severity" to severity,
        "title" to title.take(120),
        "message" to message.take(1000),
        "affectedArea" to affectedArea.take(120),
        "safetyTip" to safetyTip.take(400),
        "published" to true,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class LostFoundItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val posterName: String = "",
    val itemType: String = "lost",
    val title: String = "",
    val description: String = "",
    val category: String = "Personal Items",
    val locationName: String = "",
    val photoUri: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val status: String = "active",
    val visibility: String = "community",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = buildMap {
        put("userId", userId)
        put("posterName", posterName.take(80))
        put("itemType", itemType)
        put("title", title.take(120))
        put("description", description.take(1000))
        put("category", category.take(60))
        put("locationName", locationName.take(120))
        photoUri?.takeIf { it.isNotBlank() }?.let { put("photoUri", it.take(500)) }
        latitude?.let { put("latitude", it) }
        longitude?.let { put("longitude", it) }
        put("status", "active")
        put("visibility", "community")
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class SecureMessage(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val recipientId: String = "",
    val itemId: String = "",
    val itemTitle: String = "",
    val message: String = "",
    val read: Boolean = false,
    val createdAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "senderId" to senderId,
        "senderName" to senderName.take(80),
        "recipientId" to recipientId,
        "itemId" to itemId,
        "itemTitle" to itemTitle.take(120),
        "message" to message.take(600),
        "read" to false,
        "createdAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class DonationRecord(
    @DocumentId val id: String = "",
    val donorId: String = "",
    val donorName: String = "",
    val requestId: String? = null,
    val driveTitle: String = "",
    val category: String = DonationCategory.FOOD.wire,
    val itemSummary: String = "",
    val quantity: String = "",
    val dropoffCenter: String = "Barangay San Isidro Hall",
    val status: String = DonationStatus.PLEDGED.wire,
    val visibility: String = "community",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = buildMap {
        put("donorId", donorId)
        put("donorName", donorName.take(80))
        requestId?.takeIf { it.isNotBlank() }?.let { put("requestId", it.take(128)) }
        put("driveTitle", driveTitle.take(120))
        put("category", category)
        put("itemSummary", itemSummary.take(400))
        put("quantity", quantity.take(80))
        put("dropoffCenter", dropoffCenter.take(120))
        put("status", DonationStatus.PLEDGED.wire)
        put("visibility", "community")
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class VolunteerOpportunity(
    @DocumentId val id: String = "",
    val createdBy: String = "",
    val title: String = "",
    val description: String = "",
    val barangay: String = "Barangay San Isidro",
    val scheduleText: String = "",
    val skillsNeeded: String = "",
    val slotsNeeded: Long = 10L,
    val joinedUids: List<String> = emptyList(),
    val active: Boolean = true,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "createdBy" to createdBy,
        "title" to title.take(120),
        "description" to description.take(1000),
        "barangay" to barangay.take(80),
        "scheduleText" to scheduleText.take(120),
        "skillsNeeded" to skillsNeeded.take(120),
        "slotsNeeded" to slotsNeeded.coerceIn(1L, 500L),
        "joinedUids" to joinedUids.take(50),
        "active" to true,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class ServiceCenter(
    @DocumentId val id: String = "",
    val createdBy: String = "",
    val centerType: String = ServiceCenterType.BARANGAY_HALL.wire,
    val name: String = "",
    val address: String = "",
    val hotline: String = "",
    val operatingHours: String = "",
    val capacityText: String = "",
    val latitude: Double = 14.5995,
    val longitude: Double = 120.9842,
    val active: Boolean = true,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "createdBy" to createdBy,
        "centerType" to centerType,
        "name" to name.take(120),
        "address" to address.take(200),
        "hotline" to hotline.take(60),
        "operatingHours" to operatingHours.take(120),
        "capacityText" to capacityText.take(120),
        "latitude" to latitude,
        "longitude" to longitude,
        "active" to true,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class UserNotification(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = "request",
    val relatedId: String? = null,
    val read: Boolean = false,
    val createdAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = buildMap {
        put("title", title.take(120))
        put("body", body.take(500))
        put("category", category)
        relatedId?.takeIf { it.isNotBlank() }?.let { put("relatedId", it.take(128)) }
        put("read", false)
        put("createdAt", FieldValue.serverTimestamp())
    }
}

data class EmergencyHotline(
    val name: String,
    val agency: String,
    val number: String,
    val description: String
)
