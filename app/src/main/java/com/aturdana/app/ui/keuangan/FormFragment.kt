package com.aturdana.app.ui.keuangan

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.aturdana.app.R
import com.aturdana.app.appContainer
import com.aturdana.app.data.local.Keuangan
import com.aturdana.app.databinding.FragmentFormBinding
import com.aturdana.app.util.DateHelper
import com.aturdana.app.util.Formatters
import com.aturdana.app.util.ImageUtil
import com.aturdana.app.util.NotificationPermissionRequester
import com.aturdana.app.util.TipeKeuangan
import com.aturdana.app.util.attachRupiahFormatter
import com.aturdana.app.util.collectFlow
import com.aturdana.app.util.rupiahValue
import com.aturdana.app.util.showMessage
import com.aturdana.app.util.tipeLabelRes
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

/** Form tambah / ubah catatan keuangan (Create & Update). */
class FormFragment : Fragment() {

    private var _binding: FragmentFormBinding? = null
    private val binding get() = _binding!!
    private val viewModel: FormViewModel by viewModels()

    private val notifPermission = NotificationPermissionRequester(this) { granted ->
        if (granted) {
            requireContext().appContainer.session.notificationsEnabled = true
            viewModel.pengingat = true
        } else {
            viewModel.pengingat = false
            renderReminderSwitch()
            showMessage(R.string.notif_permission_denied)
        }
    }

    // Kamera memakai FileProvider (tanpa izin CAMERA); galeri memakai Photo Picker (tanpa izin).
    private val takePicture =
        registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
            if (success) viewModel.importCameraPhoto()
        }
    private val pickImage =
        registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) viewModel.importPhoto(uri)
        }
    private var shownPhotoPath: String? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentFormBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.etAmount.attachRupiahFormatter()
        binding.tvHeader.setText(if (viewModel.isEdit) R.string.header_edit else R.string.header_add)
        binding.btnCancel.setOnClickListener { findNavController().popBackStack() }
        binding.btnSave.setOnClickListener { validateAndSave() }
        binding.btnPhoto.setOnClickListener { showPhotoSourceDialog() }
        binding.btnRemovePhoto.setOnClickListener { viewModel.removePhoto() }

        // Dropdown tidak menyimpan state sendiri; nilainya dipulihkan dari ViewModel.
        binding.actvTipe.isSaveEnabled = false
        binding.actvJenis.isSaveEnabled = false
        setupTipeDropdown()
        setupDatePicker()
        binding.swReminder.setOnCheckedChangeListener { _, checked ->
            if (checked) notifPermission.request() else viewModel.pengingat = false
        }

        renderState()

        collectFlow(viewModel.foto) { renderPhoto(it) }
        collectFlow(viewModel.existing) { record ->
            if (record != null && !viewModel.initialized) populate(record)
        }
        collectFlow(viewModel.events) { event ->
            when (event) {
                FormEvent.Saved -> {
                    showMessage(R.string.saved_success)
                    findNavController().popBackStack()
                }
                is FormEvent.Error -> showMessage(event.messageRes)
            }
        }
    }

    private fun showPhotoSourceDialog() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.photo_source_title)
            .setItems(arrayOf(getString(R.string.photo_camera), getString(R.string.photo_gallery))) { _, which ->
                if (which == 0) {
                    launchCamera()
                } else {
                    pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
            }
            .show()
    }

    private fun launchCamera() {
        try {
            val context = requireContext()
            val uri = FileProvider.getUriForFile(
                context, context.packageName + ".fileprovider", ImageUtil.cameraTempFile(context)
            )
            takePicture.launch(uri)
        } catch (e: Exception) {
            // Perangkat tanpa aplikasi kamera: aplikasi tetap berjalan normal.
            showMessage(R.string.error_no_camera)
        }
    }

    private fun renderPhoto(path: String?) {
        binding.btnPhoto.setText(if (path == null) R.string.add_photo else R.string.change_photo)
        binding.ivPhotoPreview.visibility = if (path == null) View.GONE else View.VISIBLE
        binding.btnRemovePhoto.visibility = if (path == null) View.GONE else View.VISIBLE
        if (path == null) {
            shownPhotoPath = null
            binding.ivPhotoPreview.setImageDrawable(null)
        } else if (path != shownPhotoPath) {
            shownPhotoPath = path
            viewLifecycleOwner.lifecycleScope.launch {
                val bitmap = ImageUtil.load(path)
                _binding?.ivPhotoPreview?.setImageBitmap(bitmap)
            }
        }
    }

    private fun setupTipeDropdown() {
        val labels = TipeKeuangan.all.map { getString(tipeLabelRes(it)) }
        binding.actvTipe.setAdapter(
            ArrayAdapter(requireContext(), R.layout.item_dropdown, labels)
        )
        binding.actvTipe.setOnItemClickListener { _, _, position, _ ->
            viewModel.tipe = TipeKeuangan.all[position]
            viewModel.jenis = null
            binding.tilTipe.error = null
            binding.actvJenis.setText("", false)
            setupJenisDropdown()
            renderTipeState()
        }
    }

    private fun jenisOptions(): List<String> = when (viewModel.tipe) {
        TipeKeuangan.INCOME -> resources.getStringArray(R.array.categories_income).toList()
        TipeKeuangan.EXPENSE -> resources.getStringArray(R.array.categories_expense).toList()
        else -> emptyList()
    }

    private fun setupJenisDropdown() {
        val options = jenisOptions()
        binding.actvJenis.setAdapter(
            ArrayAdapter(requireContext(), R.layout.item_dropdown, options)
        )
        binding.actvJenis.setOnItemClickListener { _, _, position, _ ->
            viewModel.jenis = options[position]
            binding.tilJenis.error = null
        }
    }

    private fun setupDatePicker() {
        val open = View.OnClickListener {
            val picker = MaterialDatePicker.Builder.datePicker()
                .setTitleText(R.string.pick_date)
                .setSelection(DateHelper.localToPicker(viewModel.tanggal))
                .build()
            picker.addOnPositiveButtonClickListener { utc ->
                viewModel.tanggal = DateHelper.pickerToLocal(utc)
                binding.tilTanggal.error = null
                binding.etTanggal.setText(Formatters.date(viewModel.tanggal))
            }
            picker.show(childFragmentManager, "date_picker")
        }
        binding.etTanggal.setOnClickListener(open)
        binding.tilTanggal.setEndIconOnClickListener(open)
    }

    /** Menampilkan nilai yang tersimpan di ViewModel ke komponen UI. */
    private fun renderState() {
        binding.actvTipe.setText(viewModel.tipe?.let { getString(tipeLabelRes(it)) }.orEmpty(), false)
        setupJenisDropdown()
        binding.actvJenis.setText(viewModel.jenis.orEmpty(), false)
        renderTipeState()
        binding.etTanggal.setText(Formatters.date(viewModel.tanggal))
        renderReminderSwitch()
    }

    /** Tipe Tabungan: kolom "Jenis keuangan" dinonaktifkan dan jumlah menjadi target tabungan. */
    private fun renderTipeState() {
        val isSaving = viewModel.tipe == TipeKeuangan.SAVING
        if (isSaving) {
            viewModel.jenis = null
            binding.actvJenis.setText("", false)
            binding.tilJenis.error = null
        }
        binding.tilJenis.isEnabled = !isSaving
        binding.actvJenis.isEnabled = !isSaving
        binding.tvAmountCaption.visibility = if (isSaving) View.VISIBLE else View.GONE
        binding.photoSection.visibility = if (isSaving) View.GONE else View.VISIBLE
    }

    private fun renderReminderSwitch() {
        val switch = _binding?.swReminder ?: return
        // Hindari memicu listener (yang meminta izin) saat mengatur nilai lewat kode.
        switch.setOnCheckedChangeListener(null)
        switch.isChecked = viewModel.pengingat
        switch.setOnCheckedChangeListener { _, checked ->
            if (checked) notifPermission.request() else viewModel.pengingat = false
        }
    }

    private fun populate(record: Keuangan) {
        viewModel.applyExisting(record)
        binding.etAmount.setText(Formatters.number(record.jumlah))
        binding.etJudul.setText(record.judul)
        binding.etDeskripsi.setText(record.deskripsi)
        renderState()
    }

    private fun validateAndSave() {
        binding.tilJudul.error = null
        binding.tilTipe.error = null
        binding.tilJenis.error = null
        binding.tilTanggal.error = null
        binding.tvAmountError.visibility = View.GONE

        val amount = binding.etAmount.rupiahValue()
        val judul = binding.etJudul.text?.toString().orEmpty().trim()
        val deskripsi = binding.etDeskripsi.text?.toString().orEmpty().trim()

        var valid = true
        if (amount <= 0L) {
            binding.tvAmountError.setText(R.string.error_amount_invalid)
            binding.tvAmountError.visibility = View.VISIBLE
            valid = false
        }
        if (judul.isEmpty()) {
            binding.tilJudul.error = getString(R.string.error_title_empty)
            valid = false
        }
        if (viewModel.tipe == null) {
            binding.tilTipe.error = getString(R.string.error_type_empty)
            valid = false
        }
        if (viewModel.tipe != TipeKeuangan.SAVING && viewModel.jenis.isNullOrEmpty()) {
            binding.tilJenis.error = getString(R.string.error_category_empty)
            valid = false
        }
        if (viewModel.pengingat && viewModel.tanggal < DateHelper.startOfDay()) {
            binding.tilTanggal.error = getString(R.string.error_reminder_past_date)
            valid = false
        }
        if (valid) viewModel.save(judul, amount, deskripsi)
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
