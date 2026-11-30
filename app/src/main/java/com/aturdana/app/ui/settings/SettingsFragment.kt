package com.aturdana.app.ui.settings

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.aturdana.app.R
import com.aturdana.app.appContainer
import com.aturdana.app.databinding.FragmentSettingsBinding
import com.aturdana.app.util.NotificationPermissionRequester
import com.aturdana.app.util.PercentResetMode
import com.aturdana.app.util.collectFlow
import com.aturdana.app.util.showMessage
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat

/** Pengaturan: waktu notifikasi, pengingat kondisi keuangan, reset persentase, dan reset riwayat. */
class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!
    private val viewModel: SettingsViewModel by viewModels()
    private var rendering = false

    private val session get() = requireContext().appContainer.session

    private val notifPermission = NotificationPermissionRequester(this) { granted ->
        if (granted) {
            session.notificationsEnabled = true
            viewModel.setPercentReminder(true)
        } else {
            renderPercentReminderSwitch(false)
            showMessage(R.string.notif_permission_denied)
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnReminderTime.setOnClickListener { showTimePicker() }
        binding.cgPercentMode.setOnCheckedStateChangeListener { _, _ -> onPercentModeChanged() }
        binding.cgPeriod.setOnCheckedStateChangeListener { _, _ -> onPercentModeChanged() }
        binding.btnResetPercent.setOnClickListener { confirmResetPercent() }
        binding.rowResetHistory.setOnClickListener { confirmResetHistory() }

        renderReminderTime()
        renderPercentReminderSwitch(session.percentReminderEnabled(session.userId))
        renderPercentMode(session.percentSettings(session.userId).mode)

        collectFlow(viewModel.messages) { showMessage(it) }
    }

    // ----- Waktu notifikasi -----
    private fun renderReminderTime() {
        binding.btnReminderTime.text = getString(R.string.time_format, session.reminderHour, session.reminderMinute)
    }

    private fun showTimePicker() {
        val picker = MaterialTimePicker.Builder()
            .setTimeFormat(TimeFormat.CLOCK_24H)
            .setHour(session.reminderHour)
            .setMinute(session.reminderMinute)
            .setTitleText(R.string.settings_pick_time)
            .build()
        picker.addOnPositiveButtonClickListener {
            viewModel.setReminderTime(picker.hour, picker.minute)
            renderReminderTime()
        }
        picker.show(childFragmentManager, "time_picker")
    }

    // ----- Pengingat kondisi keuangan -----
    /** Mengatur switch tanpa memicu listener, lalu memasang listener perubahan oleh pengguna. */
    private fun renderPercentReminderSwitch(checked: Boolean) {
        val switch = _binding?.swPercentReminder ?: return
        switch.setOnCheckedChangeListener(null)
        switch.isChecked = checked
        switch.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) notifPermission.request() else viewModel.setPercentReminder(false)
        }
    }

    // ----- Reset persentase -----
    private fun renderPercentMode(mode: PercentResetMode) {
        rendering = true
        binding.cgPercentMode.check(if (mode == PercentResetMode.MANUAL) R.id.chipModeManual else R.id.chipModeAuto)
        binding.cgPeriod.check(
            when (mode) {
                PercentResetMode.DAILY -> R.id.chipDaily
                PercentResetMode.WEEKLY -> R.id.chipWeekly
                else -> R.id.chipMonthly
            }
        )
        rendering = false
        renderPercentInfo(mode)
    }

    private fun selectedMode(): PercentResetMode {
        if (binding.cgPercentMode.checkedChipId == R.id.chipModeManual) return PercentResetMode.MANUAL
        return when (binding.cgPeriod.checkedChipId) {
            R.id.chipDaily -> PercentResetMode.DAILY
            R.id.chipWeekly -> PercentResetMode.WEEKLY
            else -> PercentResetMode.MONTHLY
        }
    }

    private fun onPercentModeChanged() {
        if (rendering) return
        val mode = selectedMode()
        viewModel.setPercentMode(mode)
        renderPercentInfo(mode)
    }

    private fun renderPercentInfo(mode: PercentResetMode) {
        binding.periodSection.isVisible = mode != PercentResetMode.MANUAL
        binding.tvPercentInfo.setText(
            when (mode) {
                PercentResetMode.MANUAL -> R.string.percent_info_manual
                PercentResetMode.DAILY -> R.string.percent_info_daily
                PercentResetMode.WEEKLY -> R.string.percent_info_weekly
                PercentResetMode.MONTHLY -> R.string.percent_info_monthly
            }
        )
    }

    private fun confirmResetPercent() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.dialog_percent_reset_title)
            .setMessage(R.string.dialog_percent_reset_message)
            .setPositiveButton(R.string.reset) { _, _ -> viewModel.resetPercentNow() }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    // ----- Reset riwayat (dipindahkan dari Profil) -----
    private fun confirmResetHistory() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.dialog_reset_title)
            .setMessage(R.string.dialog_reset_message)
            .setPositiveButton(R.string.reset) { _, _ ->
                viewModel.resetHistory { showMessage(R.string.history_reset_done) }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
