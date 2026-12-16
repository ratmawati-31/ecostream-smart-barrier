package id.polbeng.ecostream.ui.barrier

import android.content.Context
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
import com.google.gson.Gson
import id.polbeng.ecostream.R
import id.polbeng.ecostream.databinding.FragmentBarrierListBinding
import id.polbeng.ecostream.databinding.ItemBarrierBinding
import id.polbeng.ecostream.model.Barrier
import id.polbeng.ecostream.model.User
import id.polbeng.ecostream.repo.EcoRepository
import id.polbeng.ecostream.util.TokenManager
import kotlinx.coroutines.launch

class BarrierListFragment : Fragment() {

    private var _binding: FragmentBarrierListBinding? = null
    private val binding get() = _binding!!

    private val adapter = BarrierAdapter { barrier ->
        findNavController().navigate(
            R.id.detailFragment,
            bundleOf("deviceId" to barrier.device_id)
        )
    }

    private val viewModel: BarrierListViewModel by viewModels {
        BarrierListViewModel.factory(EcoRepository(TokenManager.from(requireContext())))
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentBarrierListBinding.inflate(inflater, container, false)
        binding.rvBarriers.layoutManager = LinearLayoutManager(requireContext())
        binding.rvBarriers.adapter = adapter
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        TokenManager.from(requireContext()).getUserJson()?.let { json ->
            runCatching { Gson().fromJson(json, User::class.java) }.getOrNull()?.let { user ->
                binding.tvGreetingSub.text = "Halo, ${user.full_name} • Regu Kanal Bengkalis • LIVE 15m"
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect { state ->
                    when (state) {
                        is BarrierListViewModel.BarrierListState.Success -> bindHome(state.barriers)
                        is BarrierListViewModel.BarrierListState.Error ->
                            Toast.makeText(requireContext(), state.message, Toast.LENGTH_LONG).show()
                        BarrierListViewModel.BarrierListState.Loading -> Unit
                    }
                }
            }
        }
        viewModel.load()
    }

    private fun bindHome(barriers: List<Barrier>) {
        adapter.submit(barriers)

        val critical = barriers.count { it.capacity_status == "CRITICAL" }
        val warning = barriers.count { it.capacity_status == "WARNING" }
        val online = barriers.count { it.connection_status == "ONLINE" }
        binding.tvKpiCritical.text = critical.toString()
        binding.tvKpiWarning.text = warning.toString()
        binding.tvKpiOnline.text = "$online/${barriers.size}"

        val priority = barriers.filter { it.capacity_status == "CRITICAL" }
            .maxByOrNull { it.capacity_percent }
        if (priority != null) {
            binding.layoutPriority.visibility = View.VISIBLE
            binding.tvPriorityTitle.text =
                "${priority.location_name ?: priority.device_id} — " +
                    "${priority.capacity_percent.toString().replace('.', ',')}% " +
                    "(${String.format("%.1f", priority.weight_kg ?: 0.0).replace('.', ',')} kg)"
            binding.tvPriorityBody.text =
                "Melewati ambang kritis ≥ 80%. Ketuk untuk navigasi tepi darat →"
            binding.layoutPriority.setOnClickListener {
                findNavController().navigate(
                    R.id.detailFragment,
                    bundleOf("deviceId" to priority.device_id)
                )
            }
        } else {
            binding.layoutPriority.visibility = View.GONE
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding.rvBarriers.adapter = null
        _binding = null
    }

    private class BarrierAdapter(private val onClick: (Barrier) -> Unit) :
        RecyclerView.Adapter<BarrierAdapter.VH>() {

        private val items = mutableListOf<Barrier>()

        fun submit(list: List<Barrier>) {
            items.clear()
            items.addAll(list)
            notifyDataSetChanged()
        }

        inner class VH(val binding: ItemBarrierBinding) : RecyclerView.ViewHolder(binding.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
            VH(ItemBarrierBinding.inflate(LayoutInflater.from(parent.context), parent, false))

        override fun onBindViewHolder(holder: VH, position: Int) {
            val b = items[position]
            val ctx = holder.binding.root.context
            val color = statusColor(ctx, b.capacity_status)
            holder.binding.viewAccent.setBackgroundColor(color)
            holder.binding.tvDeviceId.text = b.device_id
            holder.binding.tvStatus.text = b.capacity_status
            holder.binding.tvStatus.setTextColor(color)
            holder.binding.tvStatus.backgroundTintList = ColorStateList.valueOf(
                when (b.capacity_status) {
                    "NORMAL" -> ContextCompat.getColor(ctx, R.color.eco_success_container)
                    "WARNING" -> ContextCompat.getColor(ctx, R.color.eco_warning_container)
                    else -> ContextCompat.getColor(ctx, R.color.eco_error_container)
                }
            )
            holder.binding.tvLocation.text = b.location_name ?: b.device_id
            holder.binding.pbCapacity.progress = b.capacity_percent.toInt().coerceIn(0, 100)
            holder.binding.pbCapacity.progressTintList = ColorStateList.valueOf(color)
            holder.binding.tvMetrics.text =
                "Isi: ${b.capacity_percent}% • Beban: ${String.format("%.1f", b.weight_kg ?: 0.0)} kg • Batt: ${b.battery_percent ?: "—"}%"
            holder.binding.tvCapacity.text = b.connection_status
            holder.binding.root.setOnClickListener { onClick(b) }
        }

        override fun getItemCount(): Int = items.size

        private fun statusColor(ctx: Context, s: String): Int = when (s) {
            "NORMAL" -> ContextCompat.getColor(ctx, R.color.eco_status_normal)
            "WARNING" -> ContextCompat.getColor(ctx, R.color.eco_status_warning)
            else -> ContextCompat.getColor(ctx, R.color.eco_status_critical)
        }
    }
}
