package com.dorsu.baoncoach

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.dorsu.baoncoach.ui.BaonCoachApp
import com.dorsu.baoncoach.ui.theme.BaonCoachTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Edge-to-edge with Scaffold/system-bar padding in BaonCoachApp:
        // content respects the status/navigation safe areas (Guidelines §5.1).
        enableEdgeToEdge()
        setContent {
            BaonCoachTheme {
                BaonCoachApp()
            }
        }
    }
}
