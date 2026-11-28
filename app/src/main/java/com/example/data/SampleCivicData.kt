package com.example.data

import com.example.model.AlertSeverity
import com.example.model.AlertType
import com.example.model.EmergencyAlert
import com.example.model.EmergencyHotline
import com.example.model.ServiceCenter
import com.example.model.ServiceCenterType

object SampleCivicData {
    val emergencyHotlines = listOf(
        EmergencyHotline(
            name = "National Emergency Hotline",
            agency = "DILG / Emergency 911",
            number = "911",
            description = "24/7 police, fire, and medical emergency dispatch nationwide."
        ),
        EmergencyHotline(
            name = "NDRRMC Operations Center",
            agency = "Disaster Risk Reduction",
            number = "0289115061",
            description = "Typhoon, flood, earthquake, and rescue coordination."
        ),
        EmergencyHotline(
            name = "Philippine Red Cross",
            agency = "Humanitarian & Ambulance",
            number = "143",
            description = "Emergency ambulance, blood services, and relief assistance."
        ),
        EmergencyHotline(
            name = "Bureau of Fire Protection",
            agency = "BFP Fire & Rescue",
            number = "0284260219",
            description = "Fire suppression and urban search and rescue."
        ),
        EmergencyHotline(
            name = "Barangay San Isidro Desk",
            agency = "24/7 Barangay Tanod & Rescue",
            number = "09175550191",
            description = "Local barangay peace, order, and immediate community aid."
        )
    )

    val referenceServiceCenters = listOf(
        ServiceCenter(
            id = "ref_barangay_hall",
            createdBy = "system_reference",
            centerType = ServiceCenterType.BARANGAY_HALL.wire,
            name = "Barangay San Isidro Hall",
            address = "108 Mabini Ave., Brgy. San Isidro",
            hotline = "09175550191",
            operatingHours = "Mon–Sat 8:00 AM – 5:00 PM (Desk 24/7)",
            capacityText = "Civic Desk & Relief Hub",
            latitude = 14.6002,
            longitude = 120.9845,
            active = true
        ),
        ServiceCenter(
            id = "ref_health_center",
            createdBy = "system_reference",
            centerType = ServiceCenterType.HEALTH_CENTER.wire,
            name = "San Isidro Rural Health Center",
            address = "24 Rizal Extension, Brgy. San Isidro",
            hotline = "0289112233",
            operatingHours = "Mon–Fri 7:30 AM – 4:30 PM",
            capacityText = "Primary Care & Maternal Clinic",
            latitude = 14.5984,
            longitude = 120.9862,
            active = true
        ),
        ServiceCenter(
            id = "ref_evacuation_center",
            createdBy = "system_reference",
            centerType = ServiceCenterType.EVACUATION_CENTER.wire,
            name = "San Isidro Covered Court & Evac Center",
            address = "55 Bonifacio St., Brgy. San Isidro",
            hotline = "09175550143",
            operatingHours = "Open 24/7 during Alert Levels",
            capacityText = "320 Families • Backup Generator & Clean Water",
            latitude = 14.6016,
            longitude = 120.9824,
            active = true
        )
    )

    val referenceOfficialAdvisories = listOf(
        EmergencyAlert(
            id = "ref_advisory_weather",
            createdBy = "system_reference",
            alertType = AlertType.WEATHER.wire,
            severity = AlertSeverity.ADVISORY.wire,
            title = "Habagat Rainfall Advisory",
            message = "Moderate to occasional heavy rains expected this afternoon. Keep drainage paths clear and monitor official barangay advisories.",
            affectedArea = "Low-lying Puroks 2 & 4, Brgy. San Isidro",
            safetyTip = "Prepare an emergency go-bag with flashlight, medicines, water, and sealed IDs.",
            published = true,
            localReferenceOnly = true
        )
    )
}
