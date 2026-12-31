package com.isaacthevibecoder.focusdiscipline.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/** The phone's own font, in a small set of sizes and weights. */
val FdxTypography: Typography = Typography().let { base ->
    fun TextStyle.set(size: Int, line: Int, weight: FontWeight, spacing: TextUnit = 0.sp) =
        copy(
            fontSize = size.sp,
            lineHeight = line.sp,
            fontWeight = weight,
            letterSpacing = spacing,
        )

    base.copy(
        displayMedium = base.displayMedium.set(44, 48, FontWeight.Bold, (-1).sp),
        headlineMedium = base.headlineMedium.set(30, 36, FontWeight.Bold, (-0.5).sp),
        headlineSmall = base.headlineSmall.set(24, 30, FontWeight.Bold),
        titleLarge = base.titleLarge.set(20, 26, FontWeight.Bold),
        titleMedium = base.titleMedium.set(16, 22, FontWeight.SemiBold),
        titleSmall = base.titleSmall.set(14, 20, FontWeight.SemiBold),
        bodyLarge = base.bodyLarge.set(16, 24, FontWeight.Normal),
        bodyMedium = base.bodyMedium.set(14, 20, FontWeight.Normal),
        bodySmall = base.bodySmall.set(12, 16, FontWeight.Normal, 0.2.sp),
        labelLarge = base.labelLarge.set(14, 20, FontWeight.Bold, 0.4.sp),
        labelMedium = base.labelMedium.set(12, 16, FontWeight.Bold, 1.2.sp),
        labelSmall = base.labelSmall.set(11, 14, FontWeight.Bold, 0.4.sp),
    )
}
