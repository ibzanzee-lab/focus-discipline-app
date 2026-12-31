package com.isaacthevibecoder.focusdiscipline

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import com.isaacthevibecoder.focusdiscipline.ui.navigation.FdxApp
import com.isaacthevibecoder.focusdiscipline.ui.theme.FdxTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FdxTheme {
                // The splash picture has done its job once the app is drawing.
                LaunchedEffect(Unit) {
                    window.setBackgroundDrawableResource(R.color.window_background)
                }
                FdxApp()
            }
        }
    }
}
