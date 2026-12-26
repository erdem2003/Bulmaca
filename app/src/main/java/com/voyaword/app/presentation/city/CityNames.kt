package com.voyaword.app.presentation.city

import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.core.os.ConfigurationCompat
import com.voyaword.app.R
import java.util.Locale

/** Upper case by the rules of the interface language ("Nairobi" is "NAİROBİ" in Turkish). For labels only. */
@Composable
internal fun String.uppercaseFor(): String {
    val locale = ConfigurationCompat.getLocales(LocalConfiguration.current)[0] ?: Locale.ENGLISH
    return uppercase(locale)
}

/** "Flying to Rome!" in the interface language; Turkish adds its ending to the city name. */
internal fun Resources.flightTitle(city: City): String {
    val name = getString(city.title)
    val turkish = ConfigurationCompat.getLocales(configuration)[0]?.language == "tr"
    return getString(R.string.flight_title, if (turkish) turkishDative(name) else name)
}

/** "A card from Istanbul!" in the language of the app. */
internal fun Resources.postcardTitle(city: City): String {
    val name = getString(city.title)
    val turkish = ConfigurationCompat.getLocales(configuration)[0]?.language == "tr"
    return getString(R.string.postcard_title, if (turkish) turkishAblative(name) else name)
}
