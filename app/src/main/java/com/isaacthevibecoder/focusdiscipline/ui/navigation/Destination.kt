package com.isaacthevibecoder.focusdiscipline.ui.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.isaacthevibecoder.focusdiscipline.R

/** The five main tabs, in the order they appear at the bottom of the screen. */
enum class Destination(
    val route: String,
    @StringRes val label: Int,
    @DrawableRes val icon: Int,
) {
    HOME("home", R.string.tab_home, R.drawable.ic_home),
    PLANNER("planner", R.string.tab_planner, R.drawable.ic_planner),
    FOCUS("focus", R.string.tab_focus, R.drawable.ic_focus),
    PROGRESS("progress", R.string.tab_progress, R.drawable.ic_progress),
    PROFILE("profile", R.string.tab_profile, R.drawable.ic_profile),
}
