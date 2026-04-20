package com.jarvisframe.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.navigation.compose.rememberNavController
import com.jarvisframe.app.navigation.JarvisNavHost
import com.jarvisframe.core.ui.theme.JarvisTheme
import dagger.hilt.android.AndroidEntryPoint

/**
 * Single-Activity host. All screens are Composables wired through [JarvisNavHost].
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            JarvisTheme {
                val navController = rememberNavController()
                JarvisNavHost(navController = navController)
            }
        }
    }
}
