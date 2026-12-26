package com.voyaword.app.domain.model

/**
 * One world tour per CEFR level. Tours are independent: each one starts open at its first city.
 * Level files are numbered from [idBase] + 1, so a tour can grow without moving the others.
 *
 * @property levelCount levels shipped so far; cities beyond them are announced but not playable.
 */
enum class Tour(private val idBase: Int, val levelCount: Int) {
    A1(0, 100),
    A2(1000, 10),
    B1(2000, 10),
    B2(3000, 10),
    C1(4000, 10),
    C2(5000, 10),
    ;

    /** File id of the tour's level [number] (from 1). */
    fun levelId(number: Int): Int = idBase + number

    companion object {
        fun ofLevel(levelId: Int): Tour = entries.last { levelId > it.idBase }
    }
}
