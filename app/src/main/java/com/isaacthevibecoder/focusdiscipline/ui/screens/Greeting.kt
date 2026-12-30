package com.isaacthevibecoder.focusdiscipline.ui.screens

import androidx.annotation.StringRes
import com.isaacthevibecoder.focusdiscipline.R

/** Picks the Home greeting for an hour of the day (0 to 23). */
@StringRes
fun greetingFor(hour: Int): Int = when (hour) {
    in 5..11 -> R.string.greeting_morning
    in 12..16 -> R.string.greeting_afternoon
    else -> R.string.greeting_evening
}
