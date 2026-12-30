package com.isaacthevibecoder.focusdiscipline

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.isaacthevibecoder.focusdiscipline.ui.navigation.FocusDisciplineApp
import com.isaacthevibecoder.focusdiscipline.ui.theme.FocusDisciplineTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FocusDisciplineTheme {
                FocusDisciplineApp()
            }
        }
    }
}
