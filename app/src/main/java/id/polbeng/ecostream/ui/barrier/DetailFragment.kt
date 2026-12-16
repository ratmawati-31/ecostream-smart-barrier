package id.polbeng.ecostream.ui.barrier

import android.content.Intent
import android.graphics.Color
import android.graphics.DashPathEffect
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.github.mikephil.charting.components.LimitLine
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.ValueFormatter
import id.polbeng.ecostream.R
import id.polbeng.ecostream.databinding.FragmentDetailBinding
import id.polbeng.ecostream.model.BarrierDetail
import id.polbeng.ecostream.model.Telemetry
import id.polbeng.ecostream.repo.EcoRepository
import id.polbeng.ecostream.util.TokenManager
import kotlinx.coroutines.launch
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale

class DetailFragment : Fragment() {

    private var _binding: FragmentDetailBinding? = null
    private val binding get() = _binding!!

    private var labels: List<String> = emptyList()
    private var hasOpenAlert: Boolean = false
    private var currentLat: Double = 1.48275
    private var currentLon: Double = 102.1384
    private var photoBytes: ByteArray? = null
    private var photoName: String = ""
    private var photoMime: String = "image/jpeg"

    private val pickPhoto = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null || _binding == null) return@registerForActivityResult
        val cr = requireContext().contentResolver
        val name = queryDisplayName(uri) ?: "evac.jpg"
        val bytes = runCatching { cr.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
        if (bytes == null) {
            Toast.makeText(requireContext(), "Gagal membaca foto terpilih", Toast.LENGTH_LONG).show()
            return@registerForActivityResult
        }
        photoBytes = bytes
        photoName = name
        photoMime = cr.getType(uri) ?: "image/jpeg"
        binding.ivEvacPhoto.setImageURI(uri)
        binding.ivEvacPhoto.visibility = View.VISIBLE
        binding.tvPhotoName.text = name
        binding.tvPhotoStatus.text = "✓ Foto dipilih — akan diunggah bersama laporan"
    }

    private var cameraUri: Uri? = null

    private val takePhoto = registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (!success || _binding == null) return@registerForActivityResult
        if (cameraUri == null) {
            Toast.makeText(requireContext(), "Foto kamera tidak terbaca — silakan ambil ulang foto", Toast.LENGTH_LONG).show()
            return@registerForActivityResult
        }
        val bytes = runCatching {
            requireContext().contentResolver.openInputStream(cameraUri!!)?.use { it.readBytes() }
        }.getOrNull()
        if (bytes == null) {
            Toast.makeText(requireContext(), "Gagal membaca foto kamera", Toast.LENGTH_LONG).show()
            return@registerForActivityResult
        }
        photoBytes = bytes
        photoName = "evac_${System.currentTimeMillis()}.jpg"
        photoMime = "image/jpeg"
        binding.ivEvacPhoto.setImageURI(cameraUri)
        binding.ivEvacPhoto.visibility = View.VISIBLE
        binding.tvPhotoName.text = photoName
        binding.tvPhotoStatus.text = "✓ Foto diambil — akan diunggah bersama laporan"
    }

    private fun showPhotoSourceDialog() {
        val options = arrayOf("Ambil Foto (Kamera)", "Pilih dari Galeri")
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Pilih Sumber Foto")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> launchCamera()
                    1 -> pickPhoto.launch("image/*")
                }
            }
            .show()
    }

    private fun launchCamera() {
        val photoDir = File(requireContext().cacheDir, "photos").apply { mkdirs() }
        val file = File(photoDir, "evac_${System.currentTimeMillis()}.jpg")
        cameraUri = FileProvider.getUriForFile(
            requireContext(),
            "${requireContext().packageName}.fileprovider",
            file
        )
        takePhoto.launch(cameraUri!!)
    }

    private fun queryDisplayName(uri: Uri): String? {
        requireContext().contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) return c.getString(idx)
            }
        }
        return null
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("cameraUri", cameraUri?.toString())
    }

    private val deviceId: String by lazy {
        requireArguments().getString("deviceId") ?: ""
    }

    private val viewModel: DetailViewModel by viewModels {
        DetailViewModel.factory(EcoRepository(TokenManager.from(requireContext())))
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        savedInstanceState?.getString("cameraUri")?.let { cameraUri = Uri.parse(it) }
        setupChart()
        setupMap()

        binding.btnEvacuate.setOnClickListener { submit() }
        binding.layoutPhotoBox.setOnClickListener { showPhotoSourceDialog() }
        binding.btnOpenMaps.setOnClickListener {
            val url = "https://www.google.com/maps/search/?api=1&query=$currentLat,$currentLon"
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
        binding.btnStartEvacForm.setOnClickListener {
            binding.layoutEvacCard.post {
                (binding.root as? androidx.core.widget.NestedScrollView)
                    ?.smoothScrollTo(0, binding.layoutEvacCard.top)
                binding.etWeight.requestFocus()
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.state.collect { state ->
                        when (state) {
                            is DetailViewModel.DetailState.Success ->
                                bind(state.barrier, state.telemetry, state.hasOpenAlert, state.alertId)
                            is DetailViewModel.DetailState.Error ->
                                Toast.makeText(requireContext(), state.message, Toast.LENGTH_LONG).show()
                            DetailViewModel.DetailState.Loading -> Unit
                        }
                    }
                }
                launch {
                    viewModel.submit.collect { s ->
                        if (s is DetailViewModel.SubmitState.Sending) {
                            binding.btnEvacuate.isEnabled = false
                            binding.btnEvacuate.text = "Mengirim..."
                        } else {
                            binding.btnEvacuate.isEnabled = true
                            binding.btnEvacuate.text = "Kirim Evakuasi"
                        }
                        when (s) {
                            is DetailViewModel.SubmitState.Sent -> {
                                Toast.makeText(requireContext(), "Evakuasi terkirim", Toast.LENGTH_LONG).show()
                                clearForm()
                                viewModel.resetSubmit()
                            }
                            is DetailViewModel.SubmitState.Failed ->
                                Toast.makeText(requireContext(), s.message, Toast.LENGTH_LONG).show()
                            else -> Unit
                        }
                    }
                }
            }
        }
        viewModel.load(deviceId)
    }

    override fun onResume() {
        super.onResume()
        if (_binding != null) binding.mapPreview.onResume()
    }

    override fun onPause() {
        if (_binding != null) binding.mapPreview.onPause()
        super.onPause()
    }

    override fun onDestroyView() {
        if (_binding != null) binding.mapPreview.onDetach()
        super.onDestroyView()
        _binding = null
    }

    private fun setupMap() {
        binding.mapPreview.apply {
            setTileSource(org.osmdroid.tileprovider.tilesource.TileSourceFactory.MAPNIK)
            setMultiTouchControls(false)
            isHorizontalMapRepetitionEnabled = false
            isVerticalMapRepetitionEnabled = false
            controller.setZoom(16.0)
            controller.setCenter(GeoPoint(currentLat, currentLon))
        }
    }

    private fun updateMap(barrier: BarrierDetail) {
        val center = GeoPoint(barrier.latitude, barrier.longitude)
        currentLat = barrier.latitude
        currentLon = barrier.longitude
        binding.mapPreview.overlays.clear()

        // Geofence circle with better visibility
        val zone = Polygon(binding.mapPreview)
        zone.points = Polygon.pointsAsCircle(center, (barrier.geofence_radius_m.takeIf { it > 0 } ?: 25).toDouble())
        zone.fillPaint.alpha = 70  // Increased from 45 for better visibility
        zone.fillPaint.color = statusColor(barrier.capacity_status)
        zone.outlinePaint.color = statusColor(barrier.capacity_status)
        zone.outlinePaint.strokeWidth = 3f  // Increased from 2f
        zone.outlinePaint.pathEffect = DashPathEffect(floatArrayOf(10f, 10f), 0f)
        binding.mapPreview.overlays.add(zone)

        // Marker with custom pin
        val marker = Marker(binding.mapPreview)
        marker.position = center
        marker.title = barrier.device_id
        marker.snippet = "${barrier.location_name ?: ""} • ${barrier.capacity_percent}%"
        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
        marker.icon = androidx.core.content.ContextCompat.getDrawable(
            requireContext(),
            R.drawable.ic_map_pin
        )
        binding.mapPreview.overlays.add(marker)

        binding.mapPreview.controller.setCenter(center)
        binding.mapPreview.invalidate()
    }

    private fun setupChart() {
        binding.chartTelemetry.apply {
            description.isEnabled = false
            setTouchEnabled(true)
            setDragEnabled(true)
            setScaleEnabled(false)
            setPinchZoom(false)
            setDrawGridBackground(false)
            axisRight.isEnabled = false
            axisLeft.apply {
                axisMinimum = 0f
                axisMaximum = 100f
                textColor = ecoColor(R.color.eco_on_surface_secondary)
                gridColor = ecoColor(R.color.eco_border)
                removeAllLimitLines()
                addLimitLine(LimitLine(60f, "WARNING 60%").apply {
                    lineColor = ecoColor(R.color.eco_status_warning)
                    lineWidth = 1.5f
                    enableDashedLine(6f, 4f, 0f)
                    textColor = ecoColor(R.color.eco_on_warning_container)
                    textSize = 9f
                })
                addLimitLine(LimitLine(80f, "CRITICAL 80%").apply {
                    lineColor = ecoColor(R.color.eco_status_critical)
                    lineWidth = 1.5f
                    enableDashedLine(6f, 4f, 0f)
                    textColor = ecoColor(R.color.eco_on_error_container)
                    textSize = 9f
                })
            }
            xAxis.apply {
                position = XAxis.XAxisPosition.BOTTOM
                textColor = ecoColor(R.color.eco_on_surface_secondary)
                granularity = 1f
                valueFormatter = object : ValueFormatter() {
                    override fun getAxisLabel(value: Float, axis: com.github.mikephil.charting.components.AxisBase?): String =
                        labels.getOrNull(value.toInt()) ?: ""
                }
            }
            legend.isEnabled = false
        }
    }

    private fun bind(barrier: BarrierDetail, telemetry: List<Telemetry>, openAlert: Boolean, alertId: String? = null) {
        hasOpenAlert = openAlert
        binding.tvDeviceId.text = barrier.device_id
        binding.tvStatus.text = barrier.capacity_status
        binding.tvStatus.setTextColor(statusColor(barrier.capacity_status))
        binding.tvCapacity.text =
            "${barrier.location_name ?: "Barrier IoT"} • Kapasitas: ${barrier.capacity_percent}% • ${barrier.connection_status}"

        fun comma(v: Double, digits: Int = 1): String =
            String.format("%.${digits}f", v).replace('.', ',')

        val capColor = statusColor(barrier.capacity_status)
        binding.tvMetricCap.text = "${comma(barrier.capacity_percent)}%"
        binding.tvMetricCap.setTextColor(capColor)
        binding.tvMetricDist.text =
            "Jarak: ${barrier.trashDistanceCm?.let { comma(it) } ?: "—"} cm"
        binding.tvMetricWeight.text = "${comma(barrier.weight_kg ?: 0.0, 2)} kg"
        binding.tvMetricBatt.text =
            "${barrier.battery_percent ?: "—"}% (${barrier.batteryVoltage?.let { comma(it, 2) } ?: "—"}V)"
        binding.tvMetricDrift.text = "${comma(barrier.driftDistanceM ?: 0.0, 2)} m"

        binding.tvAlertId.text = if (alertId != null) "Alert OPEN: $alertId" else "Tidak ada alert OPEN untuk unit ini"
        binding.tvAlertId.setTextColor(if (alertId != null) ecoColor(R.color.eco_on_success_container) else ecoColor(R.color.eco_on_error_container))
        binding.tvPhotoName.text = "evac_${barrier.device_id.lowercase()}.jpg"
        binding.tvPhotoGeo.text =
            "Geotag: ${comma(barrier.latitude, 5)}, ${comma(barrier.longitude, 5)} • Zona K3 Darat"

        updateMap(barrier)

        if (binding.etBefore.text.isNullOrBlank()) {
            binding.etBefore.setText(barrier.capacity_percent.toString())
        }

        labels = telemetry.map { t ->
            runCatching {
                val inFmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault())
                val outFmt = SimpleDateFormat("HH:mm", Locale.getDefault())
                outFmt.format(inFmt.parse(t.recorded_at)!!)
            }.getOrDefault("")
        }

        val entries = telemetry.mapIndexed { i, t ->
            Entry(i.toFloat(), t.capacity_percent.toFloat())
        }
        val set = LineDataSet(entries, "Kapasitas (%)").apply {
            color = ecoColor(R.color.eco_primary)
            setDrawCircles(false)
            lineWidth = 2.5f
            mode = LineDataSet.Mode.CUBIC_BEZIER
            setDrawValues(false)
        }
        binding.chartTelemetry.data = LineData(set)
        binding.chartTelemetry.invalidate()

        if (!openAlert) {
            binding.btnEvacuate.isEnabled = false
            binding.btnEvacuate.text = "Tidak ada alert OPEN"
        }
    }

    private fun submit() {
        val weight = binding.etWeight.text?.toString()?.toDoubleOrNull()
        val before = binding.etBefore.text?.toString()?.toDoubleOrNull()
        val after = binding.etAfter.text?.toString()?.toDoubleOrNull()

        if (weight == null || before == null || after == null) {
            Toast.makeText(requireContext(), "Isi berat, kapasitas sebelum, dan sesudah", Toast.LENGTH_SHORT).show()
            return
        }
        viewModel.submitEvacuation(
            deviceId = deviceId,
            weight = weight,
            before = before,
            after = after,
            notes = binding.etNotes.text?.toString().orEmpty(),
            photoBytes = photoBytes,
            photoName = photoName,
            photoMime = photoMime
        )
    }

    private fun clearForm() {
        binding.etWeight.setText("")
        binding.etAfter.setText("")
        binding.etNotes.setText("")
        photoBytes = null
        photoName = ""
        binding.ivEvacPhoto.visibility = View.GONE
        binding.tvPhotoName.text = "evac_${deviceId.lowercase()}.jpg"
        binding.tvPhotoStatus.text = "Ketuk kotak ini untuk memilih foto bukti"
    }

    private fun ecoColor(resId: Int): Int = ContextCompat.getColor(requireContext(), resId)

    private fun statusColor(s: String): Int = when (s) {
        "NORMAL" -> ecoColor(R.color.eco_status_normal)
        "WARNING" -> ecoColor(R.color.eco_status_warning)
        else -> ecoColor(R.color.eco_status_critical)
    }
}
