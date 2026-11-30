package com.aturdana.app.ui.profile

import android.content.DialogInterface
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatDelegate
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.aturdana.app.R
import com.aturdana.app.appContainer
import com.aturdana.app.data.repository.AuthResult
import com.aturdana.app.databinding.DialogEditProfileBinding
import com.aturdana.app.databinding.FragmentProfileBinding
import com.aturdana.app.ui.auth.LoginActivity
import com.aturdana.app.util.NotificationPermissionRequester
import com.aturdana.app.util.collectFlow
import com.aturdana.app.util.messageRes
import com.aturdana.app.util.showMessage
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!
    private val viewModel: ProfileViewModel by viewModels()

    private val notifPermission = NotificationPermissionRequester(this) { granted ->
        requireContext().appContainer.session.notificationsEnabled = granted
        renderSwitches()
        if (!granted) showMessage(R.string.notif_permission_denied)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.rowEditProfile.setOnClickListener { showEditProfileDialog() }
        binding.rowSettings.setOnClickListener { findNavController().navigate(R.id.settingsFragment) }
        binding.btnLogout.setOnClickListener { logout() }

        collectFlow(viewModel.user) { user ->
            binding.tvName.text = user?.username.orEmpty()
            binding.tvEmail.text = user?.email.orEmpty()
        }
    }

    override fun onResume() {
        super.onResume()
        renderSwitches()
    }

    /** Memasang nilai switch dari preferensi tanpa memicu listener. */
    private fun renderSwitches() {
        val b = _binding ?: return
        val session = requireContext().appContainer.session

        b.swNotif.setOnCheckedChangeListener(null)
        b.swNotif.isChecked = session.notificationsEnabled &&
            com.aturdana.app.notification.NotificationHelper.hasPermission(requireContext())
        b.swNotif.setOnCheckedChangeListener { _, checked ->
            if (checked) {
                notifPermission.request()
            } else {
                session.notificationsEnabled = false
            }
        }

        b.swDarkMode.setOnCheckedChangeListener(null)
        b.swDarkMode.isChecked = session.darkMode
        b.swDarkMode.setOnCheckedChangeListener { _, checked ->
            session.darkMode = checked
            // Mengganti mode membuat activity dibuat ulang; pilihan tersimpan dan dipakai saat aplikasi dibuka lagi.
            AppCompatDelegate.setDefaultNightMode(
                if (checked) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
            )
        }

        b.swShowSavings.setOnCheckedChangeListener(null)
        b.swShowSavings.isChecked = session.showSavingsOnHome
        b.swShowSavings.setOnCheckedChangeListener { _, checked ->
            session.showSavingsOnHome = checked
        }
    }

    private fun showEditProfileDialog() {
        val user = viewModel.user.value ?: return
        val b = DialogEditProfileBinding.inflate(layoutInflater)
        b.etUsername.setText(user.username)
        b.etEmail.setText(user.email)
        b.tilEmail.isEnabled = false
        b.tilEmail.helperText = getString(R.string.email_cannot_change)

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.edit_profile)
            .setView(b.root)
            .setPositiveButton(R.string.save, null)
            .setNegativeButton(R.string.cancel, null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener {
                b.tilUsername.error = null
                b.tilEmail.error = null
                val username = b.etUsername.text?.toString().orEmpty().trim()

                if (username.length < 3 || username.length > 20 || !USERNAME_REGEX.matches(username)) {
                    b.tilUsername.error = getString(R.string.error_username_format)
                    return@setOnClickListener
                }

                viewLifecycleOwner.lifecycleScope.launch {
                    when (val result = viewModel.updateProfile(username)) {
                        is AuthResult.Success -> {
                            dialog.dismiss()
                            showMessage(R.string.profile_updated)
                        }
                        is AuthResult.Failure -> b.tilUsername.error = getString(result.error.messageRes())
                    }
                }
            }
        }
        dialog.show()
    }

    private fun logout() {
        val container = requireContext().appContainer
        container.authRepository.logout() // keluar dari Firebase
        container.session.logout()
        startActivity(
            Intent(requireContext(), LoginActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        )
        requireActivity().finish()
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    private companion object {
        val USERNAME_REGEX = Regex("^[A-Za-z0-9_.]+$")
    }
}
