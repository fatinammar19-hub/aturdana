package com.aturdana.app.ui.main

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import com.aturdana.app.R
import com.aturdana.app.appContainer
import com.aturdana.app.databinding.ActivityMainBinding
import com.aturdana.app.ui.auth.LoginActivity
import com.aturdana.app.util.brandText
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val container = appContainer
        if (!container.session.isLoggedIn) {
            goToLogin()
            return
        }

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val navHost = supportFragmentManager.findFragmentById(binding.navHost.id) as NavHostFragment
        val navController = navHost.navController
        binding.bottomNav.setupWithNavController(navController)
        binding.tvBrand.text = brandText()

        // Tombol kembali muncul di halaman selain 4 tab utama (Detail, Form, Tabungan).
        val topLevel = setOf(R.id.homeFragment, R.id.keuanganFragment, R.id.riwayatFragment, R.id.profileFragment)
        navController.addOnDestinationChangedListener { _, destination, _ ->
            binding.btnBack.isVisible = destination.id !in topLevel
        }
        binding.btnBack.setOnClickListener { onBackPressedDispatcher.onBackPressed() }

        // Jika akun Firebase sudah keluar atau profil lokal hilang, paksa login ulang.
        lifecycleScope.launch {
            if (!container.authRepository.isSessionValid(container.session.userId)) {
                container.authRepository.logout()
                container.session.logout()
                goToLogin()
            }
        }
    }

    private fun goToLogin() {
        startActivity(
            Intent(this, LoginActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        )
        finish()
    }
}
