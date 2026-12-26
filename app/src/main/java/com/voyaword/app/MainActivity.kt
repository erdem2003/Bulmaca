package com.voyaword.app

import android.content.Context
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.voyaword.app.core.locale.AppLanguage
import com.voyaword.app.presentation.home.HomeScreen
import com.voyaword.app.presentation.home.preloadHomePictures
import com.voyaword.app.presentation.splash.SplashScreen
import com.voyaword.app.presentation.splash.rememberSplashSound

/**
 * Entry point. Flow: system splash, then the animated [SplashScreen], whose closing tiles open onto home.
 * Home shows the city cards.
 */
class MainActivity : ComponentActivity() {
    /** Home is composed; the system splash stays until then. */
    private var homeReady by mutableStateOf(false)

    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(AppLanguage.wrap(newBase))

    override fun onCreate(savedInstanceState: Bundle?) {
        val systemSplash = installSplashScreen()  // Android'in sistem Splash Screen özelliğini etkinleştirir. Uygulama açılırken görünen başlangıç ekranını yönetir.
        super.onCreate(savedInstanceState)
        systemSplash.setKeepOnScreenCondition { !homeReady }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        ) // Uygulamanın durum çubuğu ve navigasyon çubuğu alanlarına kadar çizim yapabilmesini sağlar.
        setContent { // Compose arayüzünü oluşturuyoruz.
            var splashDone by rememberSaveable { mutableStateOf(false) }  // splashDone adında bir state oluşturur. Başlangıçta false değerindedir. Ekran yeniden oluşturulduğunda durumunu koruyabilir.
            var homeShown by rememberSaveable { mutableStateOf(false) }
            // Decoded before home is composed and kept alive, so home finds them ready.
            var pictures by remember { mutableStateOf<List<Drawable>?>(null) }
            val context = LocalContext.current
            LaunchedEffect(Unit) { if (!splashDone) pictures = preloadHomePictures(context) }
            // After the opening scene, which must not stutter.
            LaunchedEffect(splashDone) {
                if (!splashDone) return@LaunchedEffect
                val app = application as VoyawordApp
                app.container.ads.start(this@MainActivity)
                app.appUpdate.offer(this@MainActivity)
            }
            val sound = rememberSplashSound(finished = splashDone)
            Box {
                // Home is prepared before the scene starts, but stays undrawn and unread by
                // accessibility services until the splash tiles cover the screen and open onto it.
                if (splashDone || pictures != null) {
                    HomeScreen(
                        modifier = if (homeShown) Modifier else Modifier.drawWithContent {}.clearAndSetSemantics {},
                        onReady = { homeReady = true },
                    )
                }
                if (!splashDone && sound != null) {
                    SplashScreen(
                        sound = sound,
                        homeReady = homeReady,
                        onCovered = { homeShown = true },
                        onFinished = {
                            splashDone = true
                            pictures = null
                        },
                    )
                }
            }
        }
    }
}
