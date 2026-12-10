package com.example.lab1.utils

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

// [Date Utils 1] Dátum- és időkezelő segédfüggvények: megjelenítés (HH:mm, nap) és a backend ISO UTC formátuma
//     közötti átalakítás.
object DateTimeUtils {

    // [Date Utils 2] A backendnek küldött ISO UTC formátum (yyyy-MM-ddTHH:mm:ss.SSSZ).
    private val isoUtcFormatter =
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
    // [Date Utils 3] A yyyy-MM-dd dátum formátum (lekérdezés és dátumválasztó).
    private val dateFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    // [Date Utils 4] A megjelenített dátum (pl. Mon, 25 Oct).
    private val displayDateFormatter = SimpleDateFormat("EEE, d MMM", Locale.getDefault())
    // [Date Utils 5] A megjelenített idő HH:mm formátumban.
    private val timeFormatter = SimpleDateFormat("HH:mm", Locale.getDefault())

    // [Home Screen 10] A mai dátum yyyy-MM-dd formában: ezt kapja a schedule lekérdezés.
    fun todayDate(): String = dateFormatter.format(Date())

    // [Date Utils 6] A pillanatnyi idő HH:mm formában (a schedule űrlap alapértéke).
    fun currentTime(): String = timeFormatter.format(Date())

    // [Date Utils 7] A yyyy-MM-dd szövegből megjeleníthető dátum.
    fun formatDisplayDate(date: String): String {
        val parsed = runCatching { dateFormatter.parse(date) }.getOrNull() ?: return date
        return displayDateFormatter.format(parsed)
    }

    // [Date Utils 8] Kezdés - vég kiírás; ha nincs vég, az időtartamból számolja.
    fun formatScheduleTime(
        scheduleStart: String?,
        scheduleEnd: String?,
        durationMinutes: Int?
    ): String {
        val start = parseIso(scheduleStart) ?: return "Time not set"
        val end = parseIso(scheduleEnd) ?: durationMinutes?.let { minutes ->
            Calendar.getInstance().apply {
                time = start
                add(Calendar.MINUTE, minutes)
            }.time
        }
        val startText = timeFormatter.format(start)
        val endText = end?.let { timeFormatter.format(it) }
        return if (endText != null) "$startText - $endText" else startText
    }

    // [Date Utils 9] ISO időbélyegből helyi HH:mm.
    fun formatTime(iso: String?): String {
        val parsed = parseIso(iso) ?: return ""
        return timeFormatter.format(parsed)
    }

    // ISO időbélyegből a (helyi időzóna szerinti) yyyy-MM-dd dátum
    // [Date Utils 10] ISO időbélyegből a helyi időzóna szerinti yyyy-MM-dd dátum.
    fun formatDate(iso: String?): String? {
        val parsed = parseIso(iso) ?: return null
        return dateFormatter.format(parsed)
    }

    // [Create Schedule 30] Helyi időzóna szerinti dátum+idő -> UTC ISO szöveg (yyyy-MM-ddTHH:mm:ss.SSSZ).
    fun buildIsoDateTime(date: String, time: String): String {
        val localFormatter = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).apply {
            timeZone = TimeZone.getDefault()
        }
        val selected = localFormatter.parse("$date $time") ?: Date()
        return isoUtcFormatter.format(selected)
    }

    // [Create Schedule 31] Egy ISO időbélyeghez perceket ad: így kapjuk a végidőt (kezdés + időtartam).
    fun addMinutesToIso(iso: String, minutes: Int): String? {
        val start = parseIso(iso) ?: return null
        val end = Calendar.getInstance().apply {
            time = start
            add(Calendar.MINUTE, minutes)
        }.time
        return isoUtcFormatter.format(end)
    }

    // [Date Utils 11] Többféle ISO formátumot is megpróbál értelmezni (Z, eltolás, ezredmásodperc nélkül), mert a
    //     backend formátuma változhat.
    private fun parseIso(value: String?): Date? {
        if (value.isNullOrBlank()) return null
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSS",
            "yyyy-MM-dd'T'HH:mm:ss"
        )
        for (pattern in patterns) {
            val parsed = runCatching {
                SimpleDateFormat(pattern, Locale.US).apply {
                    if (pattern.endsWith("'Z'")) {
                        timeZone = TimeZone.getTimeZone("UTC")
                    }
                }.parse(value)
            }.getOrNull()
            if (parsed != null) return parsed
        }
        return null
    }
}
