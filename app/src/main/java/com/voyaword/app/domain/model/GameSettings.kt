package com.voyaword.app.domain.model

/** What the player chose in the settings window. The language is kept apart, see AppLanguage. */
data class GameSettings(
    val music: Boolean = true,
    val effects: Boolean = true,
    /** True for the see-through keyboard, false for the light one. */
    val glassKeyboard: Boolean = false,
    /** The explanations on the first puzzle were read. */
    val coachDone: Boolean = false,
)
