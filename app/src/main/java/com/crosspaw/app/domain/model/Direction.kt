package com.crosspaw.app.domain.model

/** The direction in which a word's letters run. */
enum class Direction(val rowStep: Int, val columnStep: Int) {
    RIGHT(rowStep = 0, columnStep = 1),
    DOWN(rowStep = 1, columnStep = 0),
}
