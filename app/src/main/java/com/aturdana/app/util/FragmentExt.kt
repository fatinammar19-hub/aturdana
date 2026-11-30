package com.aturdana.app.util

import android.Manifest
import android.os.Build
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.aturdana.app.R
import com.aturdana.app.notification.NotificationHelper
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

/** Mengumpulkan Flow hanya saat tampilan fragment aktif (STARTED). */
fun <T> Fragment.collectFlow(flow: Flow<T>, collector: (T) -> Unit) {
    viewLifecycleOwner.lifecycleScope.launch {
        viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            flow.collect { collector(it) }
        }
    }
}

fun Fragment.showMessage(@StringRes messageRes: Int) {
    val root = view ?: return
    val anchor: View? = activity?.findViewById(R.id.bottomNav)
    Snackbar.make(root, messageRes, Snackbar.LENGTH_LONG).setAnchorView(anchor).show()
}

/**
 * Meminta izin notifikasi saat runtime (Android 13+). Harus dibuat sebagai properti fragment
 * (sebelum fragment STARTED). [onResult] menerima true bila izin diberikan.
 */
class NotificationPermissionRequester(
    private val fragment: Fragment,
    private val onResult: (Boolean) -> Unit
) {
    private val launcher = fragment.registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> onResult(granted) }

    fun request() {
        if (NotificationHelper.hasPermission(fragment.requireContext())) {
            onResult(true)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            onResult(true)
        }
    }
}
