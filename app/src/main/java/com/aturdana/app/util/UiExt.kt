package com.aturdana.app.util

import android.text.Editable
import android.text.SpannableString
import android.text.Spanned
import android.text.style.RelativeSizeSpan
import android.text.Selection
import android.text.TextWatcher
import android.widget.EditText
import androidx.annotation.StringRes
import androidx.core.view.isVisible
import com.aturdana.app.R
import com.aturdana.app.data.repository.AuthError
import com.aturdana.app.databinding.LayoutStateBinding

@StringRes
fun tipeLabelRes(tipe: String): Int = when (tipe) {
    TipeKeuangan.INCOME -> R.string.type_income
    TipeKeuangan.EXPENSE -> R.string.type_expense
    else -> R.string.type_saving
}

/** Format teks nama brand "AturDana" dengan penekanan visual pada huruf 'A' dan 'D'. */
fun brandText(): CharSequence {
    val spannable = SpannableString("AturDana")
    spannable.setSpan(RelativeSizeSpan(1.15f), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    spannable.setSpan(RelativeSizeSpan(1.15f), 4, 5, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    return spannable
}

@StringRes
fun PercentResetMode.periodLabelRes(): Int = when (this) {
    PercentResetMode.DAILY -> R.string.period_label_day
    PercentResetMode.WEEKLY -> R.string.period_label_week
    PercentResetMode.MONTHLY -> R.string.period_label_month
    PercentResetMode.MANUAL -> R.string.period_label_manual
}

@StringRes
fun AuthError.messageRes(): Int = when (this) {
    AuthError.EMAIL_TAKEN -> R.string.error_email_taken
    AuthError.WRONG_CREDENTIALS -> R.string.error_wrong_credentials
    AuthError.INVALID_EMAIL -> R.string.error_email_format
    AuthError.WEAK_PASSWORD -> R.string.error_weak_password
    AuthError.NETWORK -> R.string.error_network
    AuthError.TOO_MANY_REQUESTS -> R.string.error_too_many_requests
    AuthError.NOT_CONFIGURED -> R.string.error_firebase_not_configured
    AuthError.UNKNOWN -> R.string.error_generic
}

// ----- Helper tampilan loading / empty / error (layout_state.xml) -----

fun LayoutStateBinding.showLoading() {
    root.isVisible = true
    progress.isVisible = true
    tvMessage.isVisible = false
    btnRetry.isVisible = false
}

fun LayoutStateBinding.showMessage(message: String) {
    root.isVisible = true
    progress.isVisible = false
    tvMessage.isVisible = true
    tvMessage.text = message
    btnRetry.isVisible = false
}

fun LayoutStateBinding.showError(message: String, onRetry: () -> Unit) {
    showMessage(message)
    btnRetry.isVisible = true
    btnRetry.setOnClickListener { onRetry() }
}

fun LayoutStateBinding.hide() {
    root.isVisible = false
}

// ----- Input rupiah dengan pemisah ribuan -----

class RupiahTextWatcher : TextWatcher {
    private var editing = false

    override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
    override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit

    override fun afterTextChanged(s: Editable?) {
        if (editing || s == null) return
        editing = true
        val digits = s.toString().filter { it.isDigit() }.trimStart('0').take(12)
        val formatted = if (digits.isEmpty()) "" else Formatters.number(digits.toLong())
        if (formatted != s.toString()) {
            s.replace(0, s.length, formatted)
        }
        Selection.setSelection(s, s.length)
        editing = false
    }
}

fun EditText.attachRupiahFormatter() = addTextChangedListener(RupiahTextWatcher())

/** Nilai angka dari teks berformat (mis. "13.000" -> 13000). 0 bila kosong. */
fun EditText.rupiahValue(): Long =
    text?.toString().orEmpty().filter { it.isDigit() }.toLongOrNull() ?: 0L
