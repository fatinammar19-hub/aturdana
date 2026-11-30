package com.aturdana.app.util

import java.util.Calendar
import java.util.TimeZone

object DateHelper {

    fun startOfDay(millis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = millis
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun monthStart(millis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = startOfDay(millis)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        return cal.timeInMillis
    }

    fun nextMonthStart(millis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = monthStart(millis)
        cal.add(Calendar.MONTH, 1)
        return cal.timeInMillis
    }

    fun nextDayStart(millis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = startOfDay(millis)
        cal.add(Calendar.DAY_OF_YEAR, 1)
        return cal.timeInMillis
    }

    /** Awal minggu (Senin). */
    fun weekStart(millis: Long = System.currentTimeMillis()): Long = currentWeekDayStarts(millis)[0]

    fun nextWeekStart(millis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = weekStart(millis)
        cal.add(Calendar.DAY_OF_YEAR, 7)
        return cal.timeInMillis
    }

    /** MaterialDatePicker memakai tengah malam UTC; ubah ke awal hari zona waktu lokal. */
    fun pickerToLocal(utcMillis: Long): Long {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        utc.timeInMillis = utcMillis
        val local = Calendar.getInstance()
        local.clear()
        local.set(utc.get(Calendar.YEAR), utc.get(Calendar.MONTH), utc.get(Calendar.DAY_OF_MONTH))
        return local.timeInMillis
    }

    fun localToPicker(localMillis: Long): Long {
        val local = Calendar.getInstance()
        local.timeInMillis = localMillis
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        utc.clear()
        utc.set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH))
        return utc.timeInMillis
    }

    /** Awal hari untuk Senin..Minggu pada minggu berjalan. */
    fun currentWeekDayStarts(now: Long = System.currentTimeMillis()): List<Long> {
        val cal = Calendar.getInstance()
        cal.timeInMillis = startOfDay(now)
        val indexFromMonday = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7
        cal.add(Calendar.DAY_OF_YEAR, -indexFromMonday)
        return List(7) {
            val value = cal.timeInMillis
            cal.add(Calendar.DAY_OF_YEAR, 1)
            value
        }
    }
}
