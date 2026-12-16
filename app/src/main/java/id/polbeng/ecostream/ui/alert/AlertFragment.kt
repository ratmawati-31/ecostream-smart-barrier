package id.polbeng.ecostream.ui.alert

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import id.polbeng.ecostream.R
import id.polbeng.ecostream.databinding.FragmentAlertsBinding
import id.polbeng.ecostream.databinding.ItemAlertBinding
import id.polbeng.ecostream.model.Alert
import id.polbeng.ecostream.repo.EcoRepository
import id.polbeng.ecostream.util.TokenManager
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

class AlertFragment : Fragment() {

    private var _binding: FragmentAlertsBinding? = null
    private val binding get() = _binding!!

    private val viewModel: AlertViewModel by viewModels {
        AlertViewModel.factory(EcoRepository(TokenManager.from(requireContext())))
    }

    private val adapter = AlertAdapter(
        onAction = { alert ->
            when (alert.status) {
                "OPEN" -> viewModel.acknowledge(alert)
                "ACKNOWLEDGED" -> findNavController().navigate(
                    R.id.detailFragment,
                    bundleOf("deviceId" to alert.device_id)
                )
                else -> findNavController().navigate(
                    R.id.detailFragment,
                    bundleOf("deviceId" to alert.device_id)
                )
            }
        }
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAlertsBinding.inflate(inflater, container, false)
        binding.rvAlerts.layoutManager = LinearLayoutManager(requireContext())
        binding.rvAlerts.adapter = adapter
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect { state ->
                    when (state) {
                        is AlertViewModel.AlertState.Success -> adapter.submit(state.alerts)
                        is AlertViewModel.AlertState.Error ->
                            Toast.makeText(requireContext(), state.message, Toast.LENGTH_LONG).show()
                        AlertViewModel.AlertState.Loading -> Unit
                    }
                }
            }
        }
        viewModel.load()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding.rvAlerts.adapter = null
        _binding = null
    }

    private class AlertAdapter(private val onAction: (Alert) -> Unit) :
        RecyclerView.Adapter<AlertAdapter.VH>() {

        private val items = mutableListOf<Alert>()

        fun submit(list: List<Alert>) {
            items.clear()
            items.addAll(list)
            notifyDataSetChanged()
        }

        inner class VH(val binding: ItemAlertBinding) : RecyclerView.ViewHolder(binding.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
            VH(ItemAlertBinding.inflate(LayoutInflater.from(parent.context), parent, false))

        override fun onBindViewHolder(holder: VH, position: Int) {
            val a = items[position]
            val time = a.triggered_at?.let { raw ->
                runCatching {
                    SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault()).parse(raw)?.let {
                        SimpleDateFormat("dd MMM, HH.mm", Locale("id", "ID")).format(it)
                    }
                }.getOrNull()
            } ?: ""
            holder.binding.tvAlertId.text = if (time.isNotEmpty()) "${a.alert_id} • $time" else a.alert_id
            holder.binding.tvAlertDevice.text = "${a.location_name ?: a.device_id} (${a.device_id})"
            holder.binding.tvAlertTrigger.text = "${a.alert_type ?: "ALERT"} — ${a.trigger_value ?: ""}"
            holder.binding.tvAlertStatus.text = a.status
            val (bg, fg) = when (a.status) {
                "OPEN" -> ContextCompat.getColor(holder.binding.root.context, R.color.eco_error_container) to
                        ContextCompat.getColor(holder.binding.root.context, R.color.eco_on_error_container)
                "ACKNOWLEDGED" -> ContextCompat.getColor(holder.binding.root.context, R.color.eco_warning_container) to
                        ContextCompat.getColor(holder.binding.root.context, R.color.eco_on_warning_container)
                else -> ContextCompat.getColor(holder.binding.root.context, R.color.eco_success_container) to
                        ContextCompat.getColor(holder.binding.root.context, R.color.eco_on_success_container)
            }
            holder.binding.tvAlertStatus.backgroundTintList = ColorStateList.valueOf(bg)
            holder.binding.tvAlertStatus.setTextColor(fg)
            holder.binding.btnAlertAction.text = when (a.status) {
                "OPEN" -> "✓ Acknowledge & Menuju Lokasi"
                "ACKNOWLEDGED" -> "Isi Laporan Evakuasi K3 →"
                else -> "Lihat Detail Unit"
            }
            holder.binding.btnAlertAction.setOnClickListener { onAction(a) }
        }

        override fun getItemCount(): Int = items.size
    }
}
