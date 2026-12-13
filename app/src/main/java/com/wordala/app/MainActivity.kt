package com.wordala.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.wordala.app.presentation.home.HomePlaceholder
import com.wordala.app.presentation.splash.SplashScreen

/**
 * Entry point. Flow: system splash, in-app [SplashScreen] with loading bar, then home.
 * Home is a placeholder until its Figma design (03 · Ana Ekran) is approved.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            var splashDone by rememberSaveable { mutableStateOf(false) }
            if (splashDone) {
                HomePlaceholder()
            } else {
                SplashScreen(onFinished = { splashDone = true })
            }
        }
    }
}
