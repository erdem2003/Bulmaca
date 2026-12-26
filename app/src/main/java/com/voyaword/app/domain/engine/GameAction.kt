package com.voyaword.app.domain.engine

import com.voyaword.app.domain.model.Position

/** Everything the player can do on the board. */
sealed interface GameAction {
    /** Tap on a clue cell; [index] is 0 for the top (or only) clue, 1 for the bottom one. */
    data class SelectClue(val position: Position, val index: Int = 0) : GameAction

    data class SelectCell(val position: Position) : GameAction

    data class InputLetter(val letter: Char) : GameAction

    data object Delete : GameAction

    /** Uses one hint to open a letter of the selected word. */
    data object RevealLetter : GameAction

    /** Marks the filled cells that are wrong. */
    data object Check : GameAction

    /** Empties the board. Hints that were used still count for the stars. */
    data object Restart : GameAction
}
