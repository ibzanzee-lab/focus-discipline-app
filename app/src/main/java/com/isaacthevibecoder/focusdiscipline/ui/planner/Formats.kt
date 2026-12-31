package com.isaacthevibecoder.focusdiscipline.ui.planner

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

fun formatDate(date: LocalDate): String =
    date.format(DateTimeFormatter.ofPattern("EEE, d MMM"))

fun formatShortDate(date: LocalDate): String =
    date.format(DateTimeFormatter.ofPattern("d MMM"))

/** Follows the phone's 12-hour or 24-hour setting. */
@Composable
fun formatTime(time: LocalTime): String {
    val pattern = if (DateFormat.is24HourFormat(LocalContext.current)) "HH:mm" else "h:mm a"
    return time.format(DateTimeFormatter.ofPattern(pattern))
}

fun formatWeekday(date: LocalDate): String =
    date.format(DateTimeFormatter.ofPattern("EEE"))
