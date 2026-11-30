package com.aturdana.app.ui.riwayat

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.widget.SearchView
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.aturdana.app.R
import com.aturdana.app.databinding.DialogFilterBinding
import com.aturdana.app.databinding.FragmentRiwayatBinding
import com.aturdana.app.util.Args
import com.aturdana.app.util.TipeKeuangan
import com.aturdana.app.util.UiState
import com.aturdana.app.util.collectFlow
import com.aturdana.app.util.hide
import com.aturdana.app.util.showError
import com.aturdana.app.util.showMessage
import com.aturdana.app.util.showLoading
import com.google.android.material.dialog.MaterialAlertDialogBuilder

/** Daftar riwayat (RecyclerView) dengan pencarian, filter tipe, dan pengurutan. */
class RiwayatFragment : Fragment() {

    private var _binding: FragmentRiwayatBinding? = null
    private val binding get() = _binding!!
    private val viewModel: RiwayatViewModel by viewModels()
    private lateinit var adapter: HistoryAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentRiwayatBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = HistoryAdapter { item ->
            val savingId = item.tabunganId
            if (item.tipe == TipeKeuangan.SAVING && savingId != null) {
                // Catatan bertipe Tabungan membuka halaman Tabungan (sesuai desain Figma).
                findNavController().navigate(R.id.savingFragment, bundleOf(Args.TABUNGAN_ID to savingId))
            } else {
                findNavController().navigate(R.id.detailFragment, bundleOf(Args.KEUANGAN_ID to item.id))
            }
        }
        binding.rvHistory.layoutManager = LinearLayoutManager(requireContext())
        binding.rvHistory.adapter = adapter

        // Pulihkan teks pencarian dari ViewModel (mis. setelah layar diputar).
        val savedQuery = viewModel.query.value
        if (savedQuery.isNotEmpty()) binding.searchView.setQuery(savedQuery, false)
        binding.searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                binding.searchView.clearFocus()
                return true
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                viewModel.setQuery(newText.orEmpty())
                return true
            }
        })
        binding.btnFilter.setOnClickListener { showFilterDialog() }

        collectFlow(viewModel.state) { render(it) }
    }

    private fun render(state: UiState<HistoryUi>) {
        when (state) {
            is UiState.Loading -> {
                binding.rvHistory.isVisible = false
                binding.stateView.showLoading()
            }
            is UiState.Error -> {
                binding.rvHistory.isVisible = false
                binding.stateView.showError(getString(R.string.error_load_data)) { viewModel.retry() }
            }
            is UiState.Empty -> Unit
            is UiState.Success -> {
                val ui = state.data
                adapter.submitList(ui.rows)
                binding.rvHistory.isVisible = ui.rows.isNotEmpty()
                when {
                    !ui.hasAnyData ->
                        binding.stateView.showMessage(getString(R.string.empty_history))
                    ui.rows.isEmpty() ->
                        binding.stateView.showMessage(getString(R.string.search_not_found))
                    else -> binding.stateView.hide()
                }
            }
        }
    }

    private fun showFilterDialog() {
        val b = DialogFilterBinding.inflate(layoutInflater)
        val current = viewModel.filter.value
        b.cgType.check(
            when (current.tipe) {
                TipeKeuangan.INCOME -> R.id.chipIncome
                TipeKeuangan.EXPENSE -> R.id.chipExpense
                TipeKeuangan.SAVING -> R.id.chipSaving
                else -> R.id.chipAll
            }
        )
        b.cgSort.check(
            when (current.sort) {
                SortOrder.NEWEST -> R.id.chipNewest
                SortOrder.OLDEST -> R.id.chipOldest
                SortOrder.HIGHEST -> R.id.chipHighest
                SortOrder.LOWEST -> R.id.chipLowest
            }
        )
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.filter)
            .setView(b.root)
            .setPositiveButton(R.string.apply) { _, _ ->
                val tipe = when (b.cgType.checkedChipId) {
                    R.id.chipIncome -> TipeKeuangan.INCOME
                    R.id.chipExpense -> TipeKeuangan.EXPENSE
                    R.id.chipSaving -> TipeKeuangan.SAVING
                    else -> null
                }
                val sort = when (b.cgSort.checkedChipId) {
                    R.id.chipOldest -> SortOrder.OLDEST
                    R.id.chipHighest -> SortOrder.HIGHEST
                    R.id.chipLowest -> SortOrder.LOWEST
                    else -> SortOrder.NEWEST
                }
                viewModel.setFilter(RiwayatFilter(tipe, sort))
            }
            .setNeutralButton(R.string.reset) { _, _ -> viewModel.setFilter(RiwayatFilter()) }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
