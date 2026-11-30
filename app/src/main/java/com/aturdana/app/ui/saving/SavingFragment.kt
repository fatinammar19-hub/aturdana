package com.aturdana.app.ui.saving

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.aturdana.app.R
import com.aturdana.app.appContainer
import com.aturdana.app.databinding.FragmentSavingBinding
import com.aturdana.app.util.Formatters
import com.aturdana.app.util.NotificationPermissionRequester
import com.aturdana.app.util.UiState
import com.aturdana.app.util.attachRupiahFormatter
import com.aturdana.app.util.collectFlow
import com.aturdana.app.util.hide
import com.aturdana.app.util.rupiahValue
import com.aturdana.app.util.showError
import com.aturdana.app.util.showLoading
import com.aturdana.app.util.showMessage
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class SavingFragment : Fragment() {

    private var _binding: FragmentSavingBinding? = null
    private val binding get() = _binding!!
    private val viewModel: SavingViewModel by viewModels()
    private var lastUi: SavingUi? = null

    private val notifPermission = NotificationPermissionRequester(this) { granted ->
        if (granted) {
            requireContext().appContainer.session.notificationsEnabled = true
            viewModel.setReminder(true)
        } else {
            bindReminderSwitch(false)
            showMessage(R.string.notif_permission_denied)
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentSavingBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.etSetor.attachRupiahFormatter()
        binding.btnTabung.setOnClickListener { submitDeposit() }
        binding.btnEdit.setOnClickListener {
            val saving = lastUi?.saving ?: return@setOnClickListener
            SavingDialog.show(requireContext(), saving) { judul, deskripsi, target ->
                viewModel.update(judul, deskripsi, target)
            }
        }
        binding.btnDelete.setOnClickListener { confirmDelete() }

        collectFlow(viewModel.state) { render(it) }
        collectFlow(viewModel.messages) { showMessage(it) }
    }

    private fun render(state: UiState<SavingUi>) {
        when (state) {
            is UiState.Loading -> {
                binding.content.isVisible = false
                binding.stateView.showLoading()
            }
            is UiState.Error -> {
                binding.content.isVisible = false
                binding.stateView.showError(getString(R.string.error_load_data)) {
                    findNavController().popBackStack()
                }
            }
            is UiState.Empty -> {
                // Tabungan sudah dihapus: kembali ke halaman sebelumnya.
                if (findNavController().currentDestination?.id == R.id.savingFragment) {
                    findNavController().popBackStack()
                }
            }
            is UiState.Success -> {
                binding.stateView.hide()
                binding.content.isVisible = true
                bind(state.data)
            }
        }
    }

    private fun bind(ui: SavingUi) {
        lastUi = ui
        binding.tvTitle.text = ui.saving.judul
        binding.tvDesc.text = ui.saving.deskripsi
        binding.tvDesc.isVisible = ui.saving.deskripsi.isNotBlank()
        binding.tvSaved.text = Formatters.rupiah(ui.saved)
        binding.tvTarget.text = getString(R.string.saving_target_format, Formatters.rupiah(ui.saving.target))
        binding.progressSaving.setProgressCompat(ui.percent, false)
        binding.tvPercent.text = getString(R.string.percent_format, ui.percent)
        binding.chart.setData(ui.week, resources.getStringArray(R.array.days_short).toList())
        bindReminderSwitch(ui.saving.pengingat)
    }

    /** Mengatur switch tanpa memicu listener, lalu memasang listener perubahan oleh pengguna. */
    private fun bindReminderSwitch(checked: Boolean) {
        val switch = _binding?.swReminder ?: return
        switch.setOnCheckedChangeListener(null)
        switch.isChecked = checked
        switch.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) notifPermission.request() else viewModel.setReminder(false)
        }
    }

    private fun submitDeposit() {
        binding.tilSetor.error = null
        val amount = binding.etSetor.rupiahValue()
        if (amount <= 0L) {
            binding.tilSetor.error = getString(R.string.error_amount_invalid)
            return
        }
        viewModel.deposit(amount, binding.cbFromFinance.isChecked)
        binding.etSetor.setText("")
    }

    private fun confirmDelete() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.dialog_delete_saving_title)
            .setMessage(R.string.dialog_delete_saving_message)
            .setPositiveButton(R.string.delete) { _, _ -> viewModel.delete() }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
