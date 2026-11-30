package com.aturdana.app.ui.auth

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.inputmethod.EditorInfo
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.aturdana.app.R
import com.aturdana.app.databinding.ActivityRegisterBinding
import com.aturdana.app.ui.main.MainActivity
import com.aturdana.app.util.brandText
import kotlinx.coroutines.launch

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private val viewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.tvBrand.text = brandText()

        binding.btnRegister.setOnClickListener { attemptRegister() }
        binding.tvLogin.setOnClickListener { finish() }
        binding.etConfirmPassword.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptRegister()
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

    private fun attemptRegister() {
        binding.tilUsername.error = null
        binding.tilEmail.error = null
        binding.tilPassword.error = null
        binding.tilConfirmPassword.error = null

        val username = binding.etUsername.text?.toString().orEmpty().trim()
        val email = binding.etEmail.text?.toString().orEmpty().trim()
        val password = binding.etPassword.text?.toString().orEmpty()
        val confirm = binding.etConfirmPassword.text?.toString().orEmpty()

        var valid = true
        if (username.isEmpty()) {
            binding.tilUsername.error = getString(R.string.error_username_empty)
            valid = false
        } else if (username.length < 3 || username.length > 20 || !USERNAME_REGEX.matches(username)) {
            binding.tilUsername.error = getString(R.string.error_username_format)
            valid = false
        }
        if (email.isEmpty()) {
            binding.tilEmail.error = getString(R.string.error_email_empty)
            valid = false
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilEmail.error = getString(R.string.error_email_format)
            valid = false
        }
        if (password.isEmpty()) {
            binding.tilPassword.error = getString(R.string.error_password_empty)
            valid = false
        } else if (password.length < 6) {
            binding.tilPassword.error = getString(R.string.error_password_short)
            valid = false
        }
        if (confirm.isEmpty()) {
            binding.tilConfirmPassword.error = getString(R.string.error_confirm_empty)
            valid = false
        } else if (confirm != password) {
            binding.tilConfirmPassword.error = getString(R.string.error_confirm_mismatch)
            valid = false
        }
        if (valid) viewModel.register(username, email, password)
    }

    private fun render(state: AuthState) {
        val loading = state is AuthState.Loading
        binding.progress.isVisible = loading
        binding.btnRegister.isEnabled = !loading
        binding.btnRegister.text = if (loading) "" else getString(R.string.register)

        when (state) {
            is AuthState.Error -> {
                binding.tvError.isVisible = true
                binding.tvError.setText(state.messageRes)
            }
            AuthState.Success -> {
                startActivity(
                    Intent(this, MainActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                )
                finish()
            }
            else -> binding.tvError.isVisible = false
        }
    }

    private companion object {
        val USERNAME_REGEX = Regex("^[A-Za-z0-9_.]+$")
    }
}
