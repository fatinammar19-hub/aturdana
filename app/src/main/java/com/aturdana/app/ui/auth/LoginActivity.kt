package com.aturdana.app.ui.auth

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.inputmethod.EditorInfo
import android.content.DialogInterface
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.aturdana.app.R
import com.aturdana.app.appContainer
import com.aturdana.app.databinding.ActivityLoginBinding
import com.aturdana.app.databinding.DialogForgotPasswordBinding
import com.aturdana.app.ui.main.MainActivity
import com.aturdana.app.util.brandText
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private val viewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Sesi tersimpan: langsung masuk tanpa login ulang.
        val container = appContainer
        if (container.session.isLoggedIn) {
            if (container.authRepository.isFirebaseSignedIn) {
                openMain()
                return
            }
            container.session.logout() // sesi lokal basi: akun Firebase sudah keluar
        }

        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.tvBrand.text = brandText()

        binding.btnLogin.setOnClickListener { attemptLogin() }
        binding.tvForgot.setOnClickListener { showForgotPasswordDialog() }
        binding.tvRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
        binding.etPassword.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptLogin()
                true
            } else {
                false
            }
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect { render(it) }
            }
        }
    }

    private fun attemptLogin() {
        binding.tilUsername.error = null
        binding.tilPassword.error = null
        val email = binding.etUsername.text?.toString().orEmpty().trim()
        val password = binding.etPassword.text?.toString().orEmpty()

        var valid = true
        if (email.isEmpty()) {
            binding.tilUsername.error = getString(R.string.error_email_empty)
            valid = false
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilUsername.error = getString(R.string.error_email_format)
            valid = false
        }
        if (password.isEmpty()) {
            binding.tilPassword.error = getString(R.string.error_password_empty)
            valid = false
        }
        if (valid) viewModel.login(email, password)
    }

    private fun showForgotPasswordDialog() {
        val b = DialogForgotPasswordBinding.inflate(layoutInflater)
        b.etEmail.setText(binding.etUsername.text?.toString().orEmpty().trim())

        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(R.string.forgot_password_title)
            .setMessage(R.string.forgot_password_message)
            .setView(b.root)
            .setPositiveButton(R.string.forgot_password_send, null)
            .setNegativeButton(R.string.cancel, null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener {
                b.tilEmail.error = null
                val email = b.etEmail.text?.toString().orEmpty().trim()
                if (email.isEmpty()) {
                    b.tilEmail.error = getString(R.string.error_email_empty)
                    return@setOnClickListener
                }
                if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                    b.tilEmail.error = getString(R.string.error_email_format)
                    return@setOnClickListener
                }
                lifecycleScope.launch {
                    val errorRes = viewModel.sendPasswordReset(email)
                    if (errorRes == null) {
                        dialog.dismiss()
                        Snackbar.make(binding.root, R.string.reset_link_sent, Snackbar.LENGTH_LONG).show()
                    } else {
                        b.tilEmail.error = getString(errorRes)
                    }
                }
            }
        }
        dialog.show()
    }

    private fun render(state: AuthState) {
        val loading = state is AuthState.Loading
        binding.progress.isVisible = loading
        binding.btnLogin.isEnabled = !loading
        binding.btnLogin.text = if (loading) "" else getString(R.string.login)

        when (state) {
            is AuthState.Error -> {
                binding.tvError.isVisible = true
                binding.tvError.setText(state.messageRes)
            }
            AuthState.Success -> openMain()
            else -> binding.tvError.isVisible = false
        }
    }

    private fun openMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
