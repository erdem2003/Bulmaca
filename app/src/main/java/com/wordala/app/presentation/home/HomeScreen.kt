package com.wordala.app.presentation.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

/** Screen background until the home design (Figma 03 · Ana Ekran) is approved. */
private val HomeBackground = Color(0xFF5133AF)

/**
 * Home: the bottom navigation bar over an empty background. Tab contents come later, once
 * each screen's design is approved.
 */
@Composable
fun HomeScreen(modifier: Modifier = Modifier) {
    var selected by rememberSaveable { mutableStateOf(HomeTab.MAP) }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(HomeBackground),
    ) {
        HomeNavBar(
            selected = selected,
            onSelect = { selected = it },
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter),
        )
    }
}
