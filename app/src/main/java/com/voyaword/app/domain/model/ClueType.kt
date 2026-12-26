package com.voyaword.app.domain.model

/**
 * What kind of clue text a word has. [TRANSLATION] is the meaning in the player's language (for
 * English players a simple definition) and the default when JSON omits it. The other two are in
 * English for everyone and make later levels harder.
 */
enum class ClueType {
    TRANSLATION,
    EN_DEFINITION,
    EN_SYNONYM,
    ;

    companion object {
        val DEFAULT = TRANSLATION
    }
}
