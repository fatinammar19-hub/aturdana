package com.aturdana.app.ui.home

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.aturdana.app.R
import com.aturdana.app.data.local.TabunganWithSaved
import com.aturdana.app.databinding.ItemSavingBinding
import com.aturdana.app.util.Formatters

class SavingAdapter(
    private val onClick: (TabunganWithSaved) -> Unit
) : ListAdapter<TabunganWithSaved, SavingAdapter.ViewHolder>(Diff) {

    inner class ViewHolder(private val binding: ItemSavingBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: TabunganWithSaved) {
            val saving = item.tabungan
            val percent = if (saving.target > 0) {
                (item.terkumpul * 100 / saving.target).coerceIn(0L, 100L).toInt()
            } else {
                0
            }
            val context = binding.root.context
            binding.tvDate.text = Formatters.date(saving.tanggal)
            binding.tvTitle.text = saving.judul
            binding.tvDesc.text = saving.deskripsi
            binding.tvDesc.visibility = if (saving.deskripsi.isBlank()) View.GONE else View.VISIBLE
            binding.tvAmounts.text = context.getString(
                R.string.saving_amounts, Formatters.rupiah(item.terkumpul), Formatters.rupiah(saving.target)
            )
            binding.progress.setProgressCompat(percent, false)
            binding.tvPercent.text = context.getString(R.string.percent_format, percent)

            // Ketuk atau tekan lama membuka halaman tabungan.
            binding.cardSaving.setOnClickListener { onClick(item) }
            binding.cardSaving.setOnLongClickListener {
                onClick(item)
                true
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder =
        ViewHolder(ItemSavingBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) = holder.bind(getItem(position))

    private object Diff : DiffUtil.ItemCallback<TabunganWithSaved>() {
        override fun areItemsTheSame(old: TabunganWithSaved, new: TabunganWithSaved) =
            old.tabungan.id == new.tabungan.id

        override fun areContentsTheSame(old: TabunganWithSaved, new: TabunganWithSaved) = old == new
    }
}
