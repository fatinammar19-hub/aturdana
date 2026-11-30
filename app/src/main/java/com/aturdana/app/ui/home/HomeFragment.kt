package com.aturdana.app.ui.home

import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.aturdana.app.R
import com.aturdana.app.appContainer
import com.aturdana.app.data.local.TabunganWithSaved
import com.aturdana.app.databinding.FragmentHomeBinding
import com.aturdana.app.ui.saving.SavingDialog
import com.aturdana.app.util.Args
import com.aturdana.app.util.Formatters
import com.aturdana.app.util.UiState
import com.aturdana.app.util.periodLabelRes
import com.aturdana.app.util.collectFlow
import com.aturdana.app.util.hide
import com.aturdana.app.util.showError
import com.aturdana.app.util.showLoading
import com.aturdana.app.util.showMessage

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private val viewModel: HomeViewModel by viewModels()
    private lateinit var adapter: SavingAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = SavingAdapter { item ->
            findNavController().navigate(
                R.id.savingFragment,
                bundleOf(Args.TABUNGAN_ID to item.tabungan.id)
            )
        }
        binding.rvSavings.layoutManager = LinearLayoutManager(requireContext())
        binding.rvSavings.adapter = adapter

        binding.btnAddSaving.setOnClickListener {
            SavingDialog.show(requireContext(), null) { judul, deskripsi, target ->
                viewModel.addSaving(judul, deskripsi, target)
            }
        }

        // Tekan lama kartu persentase: popup grafik 7 hari / 12 bulan.
        binding.cardSummary.setOnLongClickListener {
            HistoryChartDialog.show(requireContext(), viewModel.records.value)
            true
        }

        collectFlow(viewModel.summary) { renderSummary(it) }
        collectFlow(viewModel.savings) { renderSavings(it) }
        collectFlow(viewModel.messages) { showMessage(it) }
    }

    override fun onResume() {
        super.onResume()
        // Preferensi "Munculkan Tabungan di Halaman awal" diatur di tab Saya.
        binding.savingsSection.isVisible = requireContext().appContainer.session.showSavingsOnHome
        viewModel.reloadSettings()
    }

    private fun renderSummary(summary: HomeSummary) {
        binding.tvPercent.text = getString(R.string.percent_format, summary.percent)
        binding.chipStatus.setText(
            when (summary.status) {
                FinanceStatus.NO_DATA -> R.string.status_no_data
                FinanceStatus.SAFE -> R.string.status_safe
                FinanceStatus.WARNING -> R.string.status_warning
                FinanceStatus.DANGER -> R.string.status_danger
            }
        )
        // Warna kartu dan label status mengikuti kondisi: aman (cyan), waspada (oranye), boros (merah).
        val statusColor = ContextCompat.getColor(
            requireContext(),
            when (summary.status) {
                FinanceStatus.NO_DATA, FinanceStatus.SAFE -> R.color.brand_cyan
                FinanceStatus.WARNING -> R.color.status_warning
                FinanceStatus.DANGER -> R.color.status_danger
            }
        )
        binding.cardSummary.setCardBackgroundColor(statusColor)
        (binding.chipStatus.background.mutate() as? GradientDrawable)?.setColor(statusColor)
        binding.ivTrend.rotation = if (summary.percent > 50) 180f else 0f
        binding.tvMonthSummary.text = getString(
            R.string.month_summary,
            Formatters.rupiah(summary.income),
            Formatters.rupiah(summary.expense),
            getString(summary.mode.periodLabelRes())
        )
    }

    private fun renderSavings(state: UiState<List<TabunganWithSaved>>) {
        when (state) {
            is UiState.Loading -> {
                binding.savingsState.showLoading()
                adapter.submitList(emptyList())
            }
            is UiState.Empty -> {
                binding.savingsState.showMessage(getString(R.string.empty_savings))
                adapter.submitList(emptyList())
            }
            is UiState.Error -> {
                adapter.submitList(emptyList())
                binding.savingsState.showError(getString(R.string.error_load_data)) { viewModel.retry() }
            }
            is UiState.Success -> {
                binding.savingsState.hide()
                adapter.submitList(state.data)
            }
        }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
