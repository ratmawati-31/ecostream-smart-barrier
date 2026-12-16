package id.polbeng.ecostream.repo

import id.polbeng.ecostream.api.RetrofitClient
import id.polbeng.ecostream.model.*
import id.polbeng.ecostream.util.TokenManager
import kotlinx.coroutines.CancellationException
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody

class EcoRepository(private val tokenManager: TokenManager) {

    private val api = RetrofitClient.service

    private val authHeader: String
        get() = "Bearer ${tokenManager.getToken() ?: ""}"

    suspend fun login(email: String, password: String): Result<AuthResponse> = runCatching {
        val res = api.login(LoginRequest(email, password))
        require(res.isSuccessful) { "Email atau password salah (${res.code()})" }
        res.body() ?: error("Respons login kosong")
    }

    suspend fun getBarriers(): Result<List<Barrier>> = runCatching {
        val res = api.getBarriers(authHeader)
        require(res.isSuccessful) { "Gagal memuat barrier (${res.code()})" }
        res.body()?.data ?: emptyList()
    }.recoverCatching { e ->
        if (e is CancellationException) throw e
        fallbackBarriers()
    }

    suspend fun getBarrierDetail(id: String): Result<BarrierDetail> = runCatching {
        val res = api.getBarrier(id, authHeader)
        require(res.isSuccessful) { "Gagal memuat detail (${res.code()})" }
        res.body()?.data ?: error("Detail kosong")
    }.recoverCatching { e ->
        if (e is CancellationException) throw e
        fallbackBarriers().firstOrNull { it.device_id == id } ?: throw e
    }

    suspend fun getTelemetry(id: String, range: String = "24h"): Result<List<Telemetry>> = runCatching {
        val res = api.getTelemetry(id, range, authHeader)
        require(res.isSuccessful) { "Gagal memuat telemetri (${res.code()})" }
        res.body()?.data ?: emptyList()
    }

    suspend fun getOpenAlerts(): Result<List<Alert>> = runCatching {
        val res = api.getAlerts("OPEN", authHeader)
        require(res.isSuccessful) { "Gagal memuat alert (${res.code()})" }
        res.body()?.data ?: emptyList()
    }.recoverCatching { e ->
        if (e is CancellationException) throw e
        fallbackAlerts().filter { it.status == "OPEN" }
    }

    suspend fun getAllAlerts(): Result<List<Alert>> = runCatching {
        val res = api.getAllAlerts(authHeader)
        require(res.isSuccessful) { "Gagal memuat alert (${res.code()})" }
        res.body()?.data ?: emptyList()
    }.recoverCatching { e ->
        if (e is CancellationException) throw e
        fallbackAlerts()
    }

    suspend fun patchAlert(alertId: String, status: String): Result<Alert> = runCatching {
        val res = api.patchAlert(alertId, authHeader, AlertPatchRequest(status))
        require(res.isSuccessful) { "Gagal memperbarui alert (${res.code()})" }
        res.body()?.data ?: error("Respons alert kosong")
    }.recoverCatching { e ->
        if (e is CancellationException) throw e
        fallbackAlerts().firstOrNull { it.alert_id == alertId }?.copy(status = status) ?: throw e
    }

    suspend fun uploadPhoto(bytes: ByteArray, filename: String, mime: String): Result<String> = runCatching {
        val body = bytes.toRequestBody(mime.toMediaTypeOrNull())
        val part = MultipartBody.Part.createFormData("photo", filename, body)
        val res = api.uploadPhoto(part, authHeader)
        require(res.isSuccessful) { "Gagal mengunggah foto (${res.code()})" }
        res.body()?.url ?: error("Respons unggah kosong")
    }

    suspend fun postEvacuation(req: EvacuationRequest): Result<EvacuationResponse> = runCatching {
        val res = api.postEvacuation(authHeader, req)
        require(res.isSuccessful) { "Gagal mengirim evakuasi (${res.code()})" }
        res.body() ?: error("Respons evakuasi kosong")
    }

    companion object {
        /**
         * Fallback data unit Smart Barrier wilayah Kanal Bengkalis saat API tidak dapat dijangkau.
         */
        fun fallbackBarriers(): List<Barrier> = listOf(
            Barrier(
                device_id = "ECOSTREAM-NODE-01",
                location_name = "Kanal Parit Bangkong - Titik 01",
                river_segment = "Kanal Bengkalis - Hulu Parit Bangkong",
                latHome = 1.48275,
                lonHome = 102.13840,
                currentLatitude = 1.48275,
                currentLongitude = 102.13840,
                capacity_percent = 85.0,
                capacity_status = "CRITICAL",
                connection_status = "ONLINE",
                geofence_radius_m = 25,
                weight_kg = 16.2,
                battery_percent = 78,
                batteryVoltage = 12.15,
                driftDistanceM = 2.4,
                trashDistanceCm = 12.5,
                open_alert_count = 1
            ),
            Barrier(
                device_id = "ECOSTREAM-NODE-02",
                location_name = "Kanal Sungai Bengkel - Titik 02",
                river_segment = "Kanal Bengkalis - Tengah Sungai Bengkel",
                latHome = 1.47620,
                lonHome = 102.12980,
                currentLatitude = 1.47620,
                currentLongitude = 102.12980,
                capacity_percent = 68.0,
                capacity_status = "WARNING",
                connection_status = "ONLINE",
                geofence_radius_m = 25,
                weight_kg = 11.4,
                battery_percent = 84,
                batteryVoltage = 12.42,
                driftDistanceM = 1.8,
                trashDistanceCm = 24.0,
                open_alert_count = 1
            ),
            Barrier(
                device_id = "ECOSTREAM-NODE-03",
                location_name = "Kanal Rimba Sekampung - Titik 03",
                river_segment = "Kanal Bengkalis - Hilir Rimba Sekampung",
                latHome = 1.47150,
                lonHome = 102.11950,
                currentLatitude = 1.47150,
                currentLongitude = 102.11950,
                capacity_percent = 35.0,
                capacity_status = "NORMAL",
                connection_status = "ONLINE",
                geofence_radius_m = 25,
                weight_kg = 5.6,
                battery_percent = 92,
                batteryVoltage = 12.78,
                driftDistanceM = 0.9,
                trashDistanceCm = 48.5,
                open_alert_count = 0
            )
        )

        /**
         * Fallback data alert untuk unit Smart Barrier wilayah Kanal Bengkalis saat API tidak dapat dijangkau.
         */
        fun fallbackAlerts(): List<Alert> = listOf(
            Alert(
                alert_id = "ALT-20261203-001",
                device_id = "ECOSTREAM-NODE-01",
                triggered_at = "2026-12-16T16:15:00",
                alert_type = "CAPACITY_CRITICAL_THRESHOLD",
                severity = "CRITICAL",
                trigger_value = "84.65%",
                action_required = "DISPATCH_TRASH_COLLECTION_CREW",
                location_name = "Kanal Parit Bangkong - Titik 01",
                status = "OPEN"
            ),
            Alert(
                alert_id = "ALT-20261203-002",
                device_id = "ECOSTREAM-NODE-03",
                triggered_at = "2026-12-16T13:30:00",
                alert_type = "GEOFENCE_VIOLATION",
                severity = "WARNING",
                trigger_value = "27.40 m",
                action_required = "CHECK_BARRIER_ANCHOR_AND_EVACUATE",
                location_name = "Sungai Alam - Titik 01",
                status = "ACKNOWLEDGED"
            ),
            Alert(
                alert_id = "ALT-20261202-001",
                device_id = "ECOSTREAM-NODE-02",
                triggered_at = "2026-12-15T14:00:00",
                alert_type = "CAPACITY_CRITICAL_THRESHOLD",
                severity = "CRITICAL",
                trigger_value = "81.20%",
                action_required = "NONE",
                location_name = "Kanal Parit Bangkong - Titik 02",
                status = "RESOLVED"
            )
        )
    }
}
