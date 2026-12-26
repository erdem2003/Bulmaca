package com.voyaword.app.presentation.game.components

import androidx.compose.ui.graphics.Color

/** Colors of the puzzle screen (approved "Şehir üstte, saydam kutular" design). */
object GameColors {
    val Background = Color(0xFF0B4FD6)
    val Ink = Color(0xFF0A2F9E)
    val Accent = Color(0xFF0B6CF5)
    val Muted = Color(0xFF4A6FC0)
    val Plate = Color(0xF2FFFFFF)

    val Letter = listOf(Color.White, Color(0xFFF6FAFF))
    val LetterLip = Color(0xFFC3D8F8)
    val Word = listOf(Color(0xFFD3E8FF), Color(0xFFB9DBFF))
    val WordLip = Color(0xFF8FBDF2)
    val ActiveRing = Color(0xFFFF7A1A)
    val Solved = listOf(Color(0xFFFFE978), Color(0xFFFFC91F))
    val SolvedLip = Color(0xFFE09A00)
    val Wrong = listOf(Color(0xFFFFE3E6), Color(0xFFFFC9CF))
    val WrongLip = Color(0xFFF08B98)
    val WrongInk = Color(0xFFD11F3A)
    val Revealed = listOf(Color(0xFFE2FBE9), Color(0xFFBFF2CF))
    val RevealedLip = Color(0xFF7FD49B)
    val RevealedInk = Color(0xFF0F7A3A)

    val Clue = Color(0xD90C46C8)
    val ClueDone = Color(0x990C46C8)
    val ClueEdge = Color(0x47FFFFFF)
    val ClueSelected = Color(0xFF0C36AB)
    val ClueRing = Color(0xFFFFC91F)
    val Empty = Color(0x26FFFFFF)
    val EmptyEdge = Color(0x4DFFFFFF)
    val Arrow = Color(0xFFFFC91F)

    val Panel = Color(0x3DFFFFFF)
    val PanelEdge = Color(0x8CFFFFFF)
    val Badge = Color(0xFFFF7A1A)
}

/** Look of the letter keyboard. The keys keep their place and size; only the colors differ. */
enum class KeyboardStyle(
    val panel: Color,
    val key: Color,
    val keyPressed: Color,
    val deleteKey: Color,
    val edge: Color,
    val ink: Color,
    val deleteInk: Color,
    val deleteCross: Color,
    val hasShadow: Boolean,
) {
    LIGHT(
        panel = Color(0xFFF3F8FF),
        key = Color.White,
        keyPressed = Color(0xFFCFE2FF),
        deleteKey = Color(0xFFDBE9FF),
        edge = Color.Transparent,
        ink = Color(0xFF1D3F9A),
        deleteInk = Color(0xFF3D7FF0),
        deleteCross = Color.White,
        hasShadow = true,
    ),
    GLASS(
        panel = Color.Transparent,
        key = Color(0x33FFFFFF),
        keyPressed = Color(0x99FFFFFF),
        deleteKey = Color(0x57FFFFFF),
        edge = Color(0x57FFFFFF),
        ink = Color.White,
        deleteInk = Color.White,
        deleteCross = Color(0xFF0B4FD6),
        hasShadow = false,
    ),
}
