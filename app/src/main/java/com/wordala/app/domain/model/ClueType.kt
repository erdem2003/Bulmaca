package com.wordala.app.domain.model

/** What kind of clue text a word has. [TR_MEANING] is the default when JSON omits it. */
enum class ClueType {
    TR_MEANING,
    EN_DEFINITION,
    EN_SYNONYM,
    ;

    companion object {
        val DEFAULT = TR_MEANING
    }
}
