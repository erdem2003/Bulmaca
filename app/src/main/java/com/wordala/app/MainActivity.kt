package com.wordala.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import android.graphics.Color
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.wordala.app.presentation.home.HomeScreen
import com.wordala.app.presentation.splash.SplashScreen

/**
 * Entry point. Flow: system splash, in-app [SplashScreen] with loading bar, then home.
 * Home shows the bottom navigation bar; tab contents are empty until their designs are approved.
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
            if (splashDone) {
                HomeScreen()
            } else {
                SplashScreen(onFinished = { splashDone = true })
            }
        }
    }
}
