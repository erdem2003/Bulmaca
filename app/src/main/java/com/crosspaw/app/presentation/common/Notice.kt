package com.crosspaw.app.presentation.common

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private val NoticeBackground = Color(0xEB1E0F46)
private const val NOTICE_MS = 1_800L

/** Short message that fades out by itself; [onShown] is called when it is gone. */
@Composable
fun Notice(text: String?, onShown: () -> Unit, modifier: Modifier = Modifier) {
    // Keeps the last text while fading out.
    var last by remember { mutableStateOf("") }
    LaunchedEffect(text) {
        if (text != null) {
            last = text
            delay(NOTICE_MS)
            onShown()
        }
    }
    AnimatedVisibility(visible = text != null, enter = fadeIn(), exit = fadeOut(), modifier = modifier) {
        val shape = RoundedCornerShape(16.dp)
        Text(
            text = text ?: last,
            color = Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .semantics { liveRegion = LiveRegionMode.Polite }
                .background(NoticeBackground, shape)
                .border(2.dp, Color.White, shape)
                .padding(horizontal = 16.dp, vertical = 9.dp),
        )
    }
}
