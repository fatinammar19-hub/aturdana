package com.aturdana.app.ui.riwayat

import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.aturdana.app.R
import com.aturdana.app.data.local.Keuangan
import com.aturdana.app.databinding.ItemHistoryBinding
import com.aturdana.app.databinding.ItemMonthHeaderBinding
import com.aturdana.app.util.DateHelper
import com.aturdana.app.util.Formatters
import com.aturdana.app.util.TipeKeuangan

class HistoryAdapter(
    private val onClick: (Keuangan) -> Unit
) : ListAdapter<HistoryRow, RecyclerView.ViewHolder>(Diff) {

    override fun getItemViewType(position: Int): Int =
        if (getItem(position) is HistoryRow.Header) TYPE_HEADER else TYPE_ITEM

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == TYPE_HEADER) {
            HeaderHolder(ItemMonthHeaderBinding.inflate(inflater, parent, false))
        } else {
            ItemHolder(ItemHistoryBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val row = getItem(position)) {
            is HistoryRow.Header -> (holder as HeaderHolder).bind(row)
            is HistoryRow.Item -> (holder as ItemHolder).bind(row.keuangan)
        }
    }

    class HeaderHolder(private val binding: ItemMonthHeaderBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(row: HistoryRow.Header) {
            val sameMonth = DateHelper.monthStart() == row.monthStart
            binding.tvMonth.text = if (sameMonth) {
                binding.root.context.getString(R.string.history_this_month)
            } else {
                Formatters.monthYear(row.monthStart)
            }
        }
    }

    inner class ItemHolder(private val binding: ItemHistoryBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(k: Keuangan) {
            val context = binding.root.context
            val expense = k.tipe == TipeKeuangan.EXPENSE
            val mainColor = ContextCompat.getColor(context, if (expense) R.color.danger_red else R.color.white)
            val subColor = ContextCompat.getColor(context, if (expense) R.color.text_secondary else R.color.white)
            val chipColor = ContextCompat.getColor(context, if (expense) R.color.danger_red else R.color.brand_cyan)

            binding.cardRoot.setCardBackgroundColor(
                ContextCompat.getColor(context, if (expense) R.color.expense_card_bg else R.color.brand_cyan)
            )
            binding.cardRoot.strokeColor = ContextCompat.getColor(
                context, if (expense) R.color.expense_card_stroke else R.color.brand_cyan
            )

            binding.tvDate.text = Formatters.date(k.tanggal)
            binding.tvDate.setTextColor(chipColor)
            binding.tvDetail.setTextColor(chipColor)
            binding.tvDetail.compoundDrawableTintList = ColorStateList.valueOf(chipColor)

            // Bingkai pill mengikuti warna kartu (cyan / merah).
            val strokeWidth = context.resources.displayMetrics.density.toInt().coerceAtLeast(1)
            listOf<View>(binding.tvDate, binding.tvDetail, binding.ivSaving).forEach { pill ->
                (pill.background.mutate() as? GradientDrawable)?.setStroke(strokeWidth, chipColor)
            }
            binding.ivSaving.visibility = if (k.tipe == TipeKeuangan.SAVING) View.VISIBLE else View.GONE

            binding.tvTitle.text = k.judul
            binding.tvTitle.setTextColor(mainColor)

            val sign = when (k.tipe) {
                TipeKeuangan.INCOME -> "+ "
                TipeKeuangan.EXPENSE -> "- "
                else -> ""
            }
            binding.tvAmount.text = sign + Formatters.rupiah(k.jumlah)
            binding.tvAmount.setTextColor(mainColor)

            val desc = if (k.deskripsi.isBlank()) k.jenis else k.deskripsi
            binding.tvDesc.text = desc
            binding.tvDesc.setTextColor(subColor)

            binding.cardRoot.setOnClickListener { onClick(k) }
            binding.tvDetail.setOnClickListener { onClick(k) }
        }
    }

    private object Diff : DiffUtil.ItemCallback<HistoryRow>() {
        override fun areItemsTheSame(old: HistoryRow, new: HistoryRow): Boolean = when {
            old is HistoryRow.Header && new is HistoryRow.Header -> old.monthStart == new.monthStart
            old is HistoryRow.Item && new is HistoryRow.Item -> old.keuangan.id == new.keuangan.id
            else -> false
        }

        override fun areContentsTheSame(old: HistoryRow, new: HistoryRow): Boolean = old == new
    }

    private companion object {
        const val TYPE_HEADER = 0
        const val TYPE_ITEM = 1
    }
}
