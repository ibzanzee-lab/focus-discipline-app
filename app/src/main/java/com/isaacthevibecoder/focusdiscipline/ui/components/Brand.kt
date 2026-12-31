package com.isaacthevibecoder.focusdiscipline.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.isaacthevibecoder.focusdiscipline.R
import com.isaacthevibecoder.focusdiscipline.ui.theme.Burgundy
import com.isaacthevibecoder.focusdiscipline.ui.theme.Crimson
import com.isaacthevibecoder.focusdiscipline.ui.theme.WarmWhite

/** The forward-step symbol. The leading stroke is always crimson. */
@Composable
fun FdxSymbol(height: Dp, modifier: Modifier = Modifier) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    Box(modifier = modifier.size(width = height * (84f / 80f), height = height)) {
        Layer(R.drawable.fdx_mark_upper, if (dark) WarmWhite else Burgundy)
        Layer(R.drawable.fdx_mark_step, Crimson)
    }
}

@Composable
private fun Layer(drawable: Int, tint: Color) {
    Icon(
        painter = painterResource(drawable),
        contentDescription = null,
        tint = tint,
        modifier = Modifier.fillMaxSize(),
    )
}

/**
 * The compact logo is the symbol and FDX. The full logo adds FOCUS & DISCIPLINE,
 * set to exactly the width of the FDX letters.
 */
@Composable
fun FdxLogo(full: Boolean, modifier: Modifier = Modifier) {
    val description = stringResource(if (full) R.string.logo_full else R.string.logo_compact)
    val ink = MaterialTheme.colorScheme.onBackground
    // Sizes follow the logo files: letters 80 units tall, the full lockup 108.
    val symbolHeight = if (full) 52.dp else 24.dp
    val lettersHeight = if (full) symbolHeight * (80f / 108f) else symbolHeight
    val lettersWidth = lettersHeight * (220f / 80f)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .testTag("brand_logo")
            .semantics(mergeDescendants = true) { contentDescription = description },
    ) {
        FdxSymbol(height = symbolHeight)
        Spacer(Modifier.width(if (full) 14.dp else 10.dp))
        Column {
            Icon(
                painter = painterResource(R.drawable.fdx_wordmark),
                contentDescription = null,
                tint = ink,
                modifier = Modifier.size(width = lettersWidth, height = lettersHeight),
            )
            if (full) {
                Spacer(Modifier.height(symbolHeight * (16f / 108f)))
                Icon(
                    painter = painterResource(R.drawable.fdx_descriptor),
                    contentDescription = null,
                    tint = ink,
                    modifier = Modifier.size(
                        width = lettersWidth,
                        height = symbolHeight * (12f / 108f),
                    ),
                )
            }
        }
    }
}
