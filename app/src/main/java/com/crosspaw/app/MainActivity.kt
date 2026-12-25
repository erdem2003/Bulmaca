package com.crosspaw.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import android.graphics.Color
import android.graphics.drawable.Drawable
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.crosspaw.app.presentation.home.HomeScreen
import com.crosspaw.app.presentation.home.preloadHomePictures
import com.crosspaw.app.presentation.splash.SplashScreen

/**
 * Entry point. Flow: system splash, then the animated [SplashScreen], whose closing tiles open onto home.
 * Home shows the level map; the events and shop tabs are empty until their designs are approved.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()  // Android'in sistem Splash Screen özelliğini etkinleştirir. Uygulama açılırken görünen başlangıç ekranını yönetir.
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        ) // Uygulamanın durum çubuğu ve navigasyon çubuğu alanlarına kadar çizim yapabilmesini sağlar.
        setContent { // Compose arayüzünü oluşturuyoruz.
            var splashDone by rememberSaveable { mutableStateOf(false) }  // splashDone adında bir state oluşturur. Başlangıçta false değerindedir. Ekran yeniden oluşturulduğunda durumunu koruyabilir.
            var homeVisible by rememberSaveable { mutableStateOf(false) }
            var homeReady by remember { mutableStateOf(false) }
            Box {
                // Home appears while the splash transition covers the screen, so the tiles open onto it.
                if (homeVisible) HomeScreen(onReady = { homeReady = true })
                if (!splashDone) {
                    val context = LocalContext.current
                    // Keeps the decoded pictures alive until home shows them.
                    var pictures by remember { mutableStateOf(emptyList<Drawable>()) }
                    LaunchedEffect(Unit) { pictures = preloadHomePictures(context) }
                    SplashScreen(
                        homeReady = homeReady,
                        onCovered = { homeVisible = true },
                        onFinished = { splashDone = true },
                    )
                }
            }
        }
    }
}
