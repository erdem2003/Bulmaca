package com.voyaword.app.presentation.city

import android.content.Context
import android.content.res.Configuration
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.em
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.voyaword.app.R
import com.voyaword.app.VoyawordApp
import com.voyaword.app.domain.model.Story
import java.util.Locale

private val StoryInk = Color(0xFF1C2B5E)
private val Learned = Color(0xFFFFE27A)
private const val CARD_TILT = -1.5f

/** The story of [city] in the language of the app; the flag tells whether it was looked up yet. */
@Composable
private fun rememberStory(city: City): Pair<Boolean, Story?> {
    val stories = (LocalContext.current.applicationContext as VoyawordApp).container.stories
    val language = LocalConfiguration.current.locales[0].language
    val story by produceState<Pair<Boolean, Story?>>(false to null, city, language) { value = true to stories.load(city.name, language) }
    return story
}

/**
 * A postcard from a finished city (approved "Kartpostal" design): a short English text with the
 * words learned there, which can be heard and translated. A city without a text is passed over.
 */
@Composable
fun PostcardScreen(city: City, onContinue: () -> Unit, modifier: Modifier = Modifier) {
    val (loaded, story) = rememberStory(city)
    BackHandler(onBack = onContinue)
    if (story == null) {
        Box(modifier.fillMaxSize().background(CityColors.Blue))
        LaunchedEffect(loaded) { if (loaded) onContinue() }
        return
    }
    var translated by rememberSaveable { mutableStateOf(false) }
    val reader = rememberReader()
    val context = LocalContext.current
    val englishName = remember(city, context) { context.englishName(city) }
    BoxWithConstraints(modifier.fillMaxSize().background(CityColors.Blue)) {
        val u = remember(maxWidth, maxHeight) { DesignUnits.fit(maxWidth, maxHeight) }
        val left = (maxWidth - u(DesignUnits.WIDTH)) / 2
        val top = (maxHeight - u(DesignUnits.HEIGHT)) / 2
        val lift = navigationLift(maxHeight - top - u(2310), u)
        Image(painterResource(R.drawable.city_background), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        CityText(
            LocalResources.current.postcardTitle(city), u(96), Color.White,
            Modifier.offset(left + u(60), top + u(140)).width(u(960)), TextAlign.Center,
        )
        val shape = RoundedCornerShape(u(48))
        Box(
            Modifier
                .offset(left + u(60), top + u(310))
                .size(u(960), u(1520))
                .rotate(CARD_TILT)
                .shadow(u(36), shape, ambientColor = CityColors.Shadow, spotColor = CityColors.Shadow)
                .background(Color.White, shape),
        ) {
            Image(
                painterResource(city.picture), null,
                Modifier.offset(u(34), u(34)).size(u(892), u(560)).clip(RoundedCornerShape(u(30))), contentScale = ContentScale.Crop,
            )
            CityText(if (translated) stringResource(city.title) else englishName, u(78), CityColors.Ink, Modifier.offset(u(60), u(616)).width(u(600)))
            CityStamp(stringResource(city.title), u(218), Modifier.offset(u(690), u(490)))
            val text = if (translated) AnnotatedString(story.translation.orEmpty()) else remember(story) { story.highlighted() }
            val most = with(LocalDensity.current) { u(54).toSp() }
            BasicText(
                text,
                Modifier.offset(u(60), u(740)).size(u(840), u(740)),
                TextStyle(StoryInk, fontWeight = FontWeight.Medium, lineHeight = 1.4.em),
                autoSize = remember(most) { TextAutoSize.StepBased(minFontSize = most * 0.5f, maxFontSize = most, stepSize = most * 0.03f) },
            )
        }
        Row(Modifier.offset(left + u(110), top + u(1900) - lift).width(u(860)), Arrangement.spacedBy(u(40))) {
            if (reader.ready) {
                CityButton(
                    stringResource(if (reader.speaking) R.string.postcard_stop else R.string.postcard_listen), u,
                    { if (reader.speaking) reader.stop() else reader.read(story.english) },
                    Modifier.weight(1f).height(u(140)), secondary = true, titleSize = 54,
                )
            }
            if (story.translation != null) {
                CityButton(
                    stringResource(if (translated) R.string.postcard_english else R.string.postcard_translation), u, { translated = !translated },
                    Modifier.weight(1f).height(u(140)), secondary = true, titleSize = 54,
                )
            }
        }
        CityButton(
            stringResource(R.string.game_continue).uppercaseFor(), u, onContinue,
            Modifier.offset(left + u(110), top + u(2090) - lift).size(u(860), u(200)), titleSize = 90,
        )
    }
}

private fun Story.highlighted(): AnnotatedString = buildAnnotatedString {
    withStyle(SpanStyle(localeList = LocaleList("en"))) {
        parts.forEach { part ->
            if (part.learned) withStyle(SpanStyle(fontWeight = FontWeight.Black, background = Learned)) { append(part.text) } else append(part.text)
        }
    }
}

private fun Context.englishName(city: City): String =
    createConfigurationContext(Configuration(resources.configuration).apply { setLocale(Locale.ENGLISH) }).getString(city.title)

/** Reads English aloud with the voice of the phone. [ready] stays false on a phone without an English voice. */
private class Reader(context: Context) {
    var ready by mutableStateOf(false)
        private set
    var speaking by mutableStateOf(false)
        private set
    private var engine: TextToSpeech? = null

    init {
        engine = TextToSpeech(context.applicationContext) { status ->
            val voice = engine
            if (status == TextToSpeech.SUCCESS && voice != null) {
                ready = voice.setLanguage(Locale.US) >= TextToSpeech.LANG_AVAILABLE
                voice.setSpeechRate(SLOWER)
                voice.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(id: String?) = Unit
                    override fun onDone(id: String?) { speaking = false }
                    @Deprecated("Deprecated in Java")
                    override fun onError(id: String?) { speaking = false }
                    override fun onStop(id: String?, interrupted: Boolean) { speaking = false }
                })
            }
        }
    }

    fun read(text: String) {
        speaking = engine?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "postcard") == TextToSpeech.SUCCESS
    }

    fun stop() {
        engine?.stop()
        speaking = false
    }

    fun release() {
        engine?.shutdown()
        engine = null
        ready = false
    }

    private companion object {
        /** A little slower than normal speech, for learners. */
        const val SLOWER = 0.85f
    }
}

@Composable
private fun rememberReader(): Reader {
    val context = LocalContext.current
    val reader = remember { Reader(context) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { reader.stop() }
    DisposableEffect(reader) { onDispose { reader.release() } }
    return reader
}
