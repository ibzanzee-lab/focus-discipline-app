package com.isaacthevibecoder.focusdiscipline.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/** One grid for every screen. */
object Dimens {
    /** Left and right edge of everything. */
    val margin = 20.dp
    val topBar = 72.dp

    /** Between sections. */
    val section = 24.dp

    /** Between items in a section. */
    val item = 12.dp

    /** Inside panels. */
    val inner = 16.dp

    /** Height of every button. */
    val control = 52.dp
    val icon = 24.dp
    val bottomBar = 64.dp
}

val ControlShape = RoundedCornerShape(8.dp)

val FdxShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(4.dp),
    medium = ControlShape,
    large = ControlShape,
    extraLarge = RoundedCornerShape(12.dp),
)
