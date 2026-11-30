package com.aturdana.app.util

object TipeKeuangan {
    const val INCOME = "INCOME"
    const val EXPENSE = "EXPENSE"
    const val SAVING = "SAVING"
    val all = listOf(INCOME, EXPENSE, SAVING)
}

object Args {
    const val KEUANGAN_ID = "keuanganId"
    const val TABUNGAN_ID = "tabunganId"
}
