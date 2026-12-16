package id.polbeng.ecostream.model

import com.google.gson.annotations.SerializedName

data class LoginRequest(val email: String, val password: String)

data class AuthResponse(
    val access_token: String,
    val token_type: String? = null,
    val expires_in_sec: Int = 0,
    val user: User
)

data class User(
    val user_id: String,
    val email: String,
    val full_name: String,
    val role: String,
    val phone_number: String? = null
)

data class BarrierListResponse(val count: Int = 0, val data: List<Barrier> = emptyList())

data class Barrier(
    val device_id: String,
    val location_name: String? = null,
    val river_segment: String? = null,
    @SerializedName("lat_home") val latHome: Double = 0.0,
    @SerializedName("lon_home") val lonHome: Double = 0.0,
    @SerializedName("current_latitude") val currentLatitude: Double? = null,
    @SerializedName("current_longitude") val currentLongitude: Double? = null,
    val capacity_percent: Double = 0.0,
    val capacity_status: String = "NORMAL",
    val connection_status: String = "OFFLINE",
    val geofence_radius_m: Int = 0,
    val weight_kg: Double? = null,
    val battery_percent: Int? = null,
    @SerializedName("battery_voltage") val batteryVoltage: Double? = null,
    @SerializedName("drift_distance_m") val driftDistanceM: Double? = null,
    @SerializedName("trash_distance_cm") val trashDistanceCm: Double? = null,
    val open_alert_count: Int = 0
) {
    val latitude: Double get() = currentLatitude ?: latHome
    val longitude: Double get() = currentLongitude ?: lonHome
}

data class BarrierDetailResponse(val data: Barrier? = null)

typealias BarrierDetail = Barrier

data class TelemetryResponse(val data: List<Telemetry> = emptyList())

data class Telemetry(
    val device_id: String,
    val recorded_at: String,
    val capacity_percent: Double = 0.0,
    val capacity_status: String? = null,
    val weight_kg: Double = 0.0,
    val trash_distance_cm: Double = 0.0,
    val battery_percent: Int = 0
)

data class AlertListResponse(val count: Int = 0, val data: List<Alert> = emptyList())

data class Alert(
    val alert_id: String,
    val device_id: String,
    val triggered_at: String? = null,
    val alert_type: String? = null,
    val severity: String? = null,
    val trigger_value: String? = null,
    val action_required: String? = null,
    val location_name: String? = null,
    val status: String = "OPEN",
    val created_at: String? = null
)

data class AlertPatchRequest(val status: String)

data class UploadResponse(
    val success: Boolean = false,
    val url: String = "",
    val filename: String = "",
    val size: Long = 0
)

data class AlertPatchResponse(val data: Alert? = null)

data class EvacuationRequest(
    val device_id: String,
    val alert_id: String,
    val collected_weight_kg: Double,
    val before_capacity_pct: Double,
    val after_capacity_pct: Double,
    val photo_url: String,
    val notes: String
)

data class EvacuationResponse(
    val report_id: Int = 0,
    val device_id: String = "",
    val alert_id: String? = null,
    val collected_weight_kg: Double = 0.0,
    val before_capacity_pct: Double? = null,
    val after_capacity_pct: Double? = null,
    val photo_url: String = "",
    val notes: String? = null,
    val officer_name: String? = null
)

data class EvacuationListResponse(
    val data: List<EvacuationResponse> = emptyList(),
    val total_weight_kg: Double = 0.0
)

data class CommandRequest(val command: String)

data class CommandResponse(
    val mqtt_topic: String = "",
    val qos: Int = 0,
    val payload: String = ""
)
