package com.aturdana.app.ui.keuangan

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.aturdana.app.R
import com.aturdana.app.data.local.Keuangan
import com.aturdana.app.databinding.FragmentDetailBinding
import com.aturdana.app.util.Args
import com.aturdana.app.util.Formatters
import com.aturdana.app.util.ImageUtil
import com.aturdana.app.util.TipeKeuangan
import com.aturdana.app.util.UiState
import com.aturdana.app.util.collectFlow
import com.aturdana.app.util.hide
import com.aturdana.app.util.showError
import com.aturdana.app.util.showLoading
import com.aturdana.app.util.showMessage
import com.aturdana.app.util.tipeLabelRes
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

/** Halaman detail satu catatan (Read) dengan tombol Edit dan Hapus (Delete + konfirmasi). */
class DetailFragment : Fragment() {

    private var _binding: FragmentDetailBinding? = null
    private val binding get() = _binding!!
    private val viewModel: DetailViewModel by viewModels()
    private var shownPhotoPath: String? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnEdit.setOnClickListener {
            findNavController().navigate(R.id.formFragment, bundleOf(Args.KEUANGAN_ID to viewModel.keuanganId))
        }
        binding.btnDelete.setOnClickListener { confirmDelete() }

        collectFlow(viewModel.state) { render(it) }
        collectFlow(viewModel.messages) { showMessage(it) }
    }

    private fun render(state: UiState<Keuangan>) {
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
                // Data sudah dihapus (atau tidak ditemukan): kembali sekali saja.
                if (findNavController().currentDestination?.id == R.id.detailFragment) {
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

    private fun bind(k: Keuangan) {
        val amountColor = if (k.tipe == TipeKeuangan.EXPENSE) R.color.danger_red else R.color.brand_cyan
        binding.tvDate.text = Formatters.date(k.tanggal)
        binding.tvJudul.text = k.judul
        binding.tvAmount.text = Formatters.rupiah(k.jumlah)
        binding.tvAmount.setTextColor(ContextCompat.getColor(requireContext(), amountColor))
        binding.tvTipe.setText(tipeLabelRes(k.tipe))
        binding.tvJenis.text = k.jenis
        binding.tvTanggal.text = Formatters.date(k.tanggal)
        binding.tvPengingat.setText(if (k.pengingat) R.string.reminder_on else R.string.reminder_off)
        binding.tvDeskripsi.text = k.deskripsi.ifBlank { getString(R.string.no_description) }
        bindPhoto(k.fotoPath)
    }

    private fun bindPhoto(path: String?) {
        binding.photoGroup.isVisible = path != null
        if (path == null) {
            shownPhotoPath = null
            return
        }
        if (path == shownPhotoPath) return
        shownPhotoPath = path
        viewLifecycleOwner.lifecycleScope.launch {
            val bitmap = ImageUtil.load(path)
            _binding?.ivFoto?.setImageBitmap(bitmap)
        }
    }

    private fun confirmDelete() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.dialog_delete_title)
            .setMessage(R.string.dialog_delete_message)
            .setPositiveButton(R.string.delete) { _, _ -> viewModel.delete() }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
