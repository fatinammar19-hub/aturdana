package com.aturdana.app.ui.saving

import android.content.Context
import android.content.DialogInterface
import android.view.LayoutInflater
import com.aturdana.app.R
import com.aturdana.app.data.local.Tabungan
import com.aturdana.app.databinding.DialogSavingBinding
import com.aturdana.app.util.Formatters
import com.aturdana.app.util.attachRupiahFormatter
import com.aturdana.app.util.rupiahValue
import com.google.android.material.dialog.MaterialAlertDialogBuilder

/** Dialog tambah / ubah target tabungan, lengkap dengan validasi input. */
object SavingDialog {

    fun show(
        context: Context,
        existing: Tabungan?,
        onSubmit: (judul: String, deskripsi: String, target: Long) -> Unit
    ) {
        val b = DialogSavingBinding.inflate(LayoutInflater.from(context))
        if (existing != null) {
            b.etJudul.setText(existing.judul)
            b.etDeskripsi.setText(existing.deskripsi)
            b.etTarget.setText(Formatters.number(existing.target))
        }
        b.etTarget.attachRupiahFormatter()

        val dialog = MaterialAlertDialogBuilder(context)
            .setTitle(if (existing == null) R.string.dialog_add_saving_title else R.string.dialog_edit_saving_title)
            .setView(b.root)
            .setPositiveButton(R.string.save, null)
            .setNegativeButton(R.string.cancel, null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener {
                b.tilJudul.error = null
                b.tilTarget.error = null
                val judul = b.etJudul.text?.toString().orEmpty().trim()
                val deskripsi = b.etDeskripsi.text?.toString().orEmpty().trim()
                val target = b.etTarget.rupiahValue()

                var valid = true
                if (judul.isEmpty()) {
                    b.tilJudul.error = context.getString(R.string.error_title_empty)
                    valid = false
                }
                if (target <= 0L) {
                    b.tilTarget.error = context.getString(R.string.error_target_invalid)
                    valid = false
                }
                if (valid) {
                    onSubmit(judul, deskripsi, target)
                    dialog.dismiss()
                }
            }
        }
        dialog.show()
    }
}
