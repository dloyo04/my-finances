package com.nomoney.android.feedback

/** Traversal order draws the mark one pixel at a time. */
internal fun feedbackPixelPath(error: Boolean): List<Pair<Int, Int>> =
    if (error) {
        (0..6).map { it to it } + (0..6).filter { it != 3 }.map { 6 - it to it }
    } else {
        listOf(0 to 3, 1 to 4, 2 to 5, 3 to 4, 4 to 3, 5 to 2, 6 to 1)
    }
