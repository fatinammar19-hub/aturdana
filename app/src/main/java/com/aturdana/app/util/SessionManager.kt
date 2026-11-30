package com.aturdana.app.util

import android.content.Context
import androidx.core.content.edit

/** Menyimpan sesi login dan preferensi pengguna di SharedPreferences. */
class SessionManager(context: Context) {
    private val prefs = context.getSharedPreferences("aturdana_session", Context.MODE_PRIVATE)

    val userId: Long get() = prefs.getLong(KEY_USER_ID, NO_USER)
    val isLoggedIn: Boolean get() = userId != NO_USER

    fun saveLogin(userId: Long) = prefs.edit { putLong(KEY_USER_ID, userId) }

    fun logout() = prefs.edit { remove(KEY_USER_ID) }

    var notificationsEnabled: Boolean
        get() = prefs.getBoolean(KEY_NOTIF, false)
        set(value) = prefs.edit { putBoolean(KEY_NOTIF, value) }

    var darkMode: Boolean
        get() = prefs.getBoolean(KEY_DARK, false)
        set(value) = prefs.edit { putBoolean(KEY_DARK, value) }

    /** Waktu muncul notifikasi (berlaku untuk semua pengingat); bawaan 08.00. */
    var reminderHour: Int
        get() = prefs.getInt(KEY_REMIND_HOUR, 8)
        set(value) = prefs.edit { putInt(KEY_REMIND_HOUR, value) }

    var reminderMinute: Int
        get() = prefs.getInt(KEY_REMIND_MINUTE, 0)
        set(value) = prefs.edit { putInt(KEY_REMIND_MINUTE, value) }

    // ----- Pengaturan persentase Beranda (per pengguna) -----
    fun percentSettings(userId: Long): PercentSettings {
        val mode = runCatching {
            PercentResetMode.valueOf(prefs.getString("percent_mode_$userId", null).orEmpty())
        }.getOrDefault(PercentResetMode.MONTHLY)
        return PercentSettings(mode, prefs.getLong("percent_baseline_$userId", 0L))
    }

    fun setPercentMode(userId: Long, mode: PercentResetMode) =
        prefs.edit { putString("percent_mode_$userId", mode.name) }

    fun setPercentBaseline(userId: Long, baselineId: Long) =
        prefs.edit { putLong("percent_baseline_$userId", baselineId) }

    /** Pengingat harian kondisi keuangan (hanya saat waspada atau boros). */
    fun percentReminderEnabled(userId: Long): Boolean =
        prefs.getBoolean("percent_reminder_$userId", false)

    fun setPercentReminderEnabled(userId: Long, enabled: Boolean) =
        prefs.edit { putBoolean("percent_reminder_$userId", enabled) }

    var showSavingsOnHome: Boolean
        get() = prefs.getBoolean(KEY_SHOW_SAVINGS, true)
        set(value) = prefs.edit { putBoolean(KEY_SHOW_SAVINGS, value) }

    private companion object {
        const val KEY_USER_ID = "user_id"
        const val KEY_NOTIF = "notifications_enabled"
        const val KEY_DARK = "dark_mode"
        const val KEY_REMIND_HOUR = "reminder_hour"
        const val KEY_REMIND_MINUTE = "reminder_minute"
        const val KEY_SHOW_SAVINGS = "show_savings_on_home"
        const val NO_USER = -1L
    }
}
