package com.example

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.crash.StudioCrashlytics
import com.example.firebase.configureAppCheck
import com.example.ui.TexparkRootApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check before ViewModels/Firebase calls
        configureAppCheck(this, intent)

        // STEP 2: Enable edge-to-edge with dark initial bars and mount UI immediately
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            TexparkRootApp()
        }

        // STEP 3: Apply Crashlytics metadata after mounting Compose tree
        StudioCrashlytics.init(this)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        configureAppCheck(this, intent)
    }
}
