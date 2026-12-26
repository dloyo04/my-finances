package com.nomoney.ui.loading

import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.sqrt

/** Radially staggered pulse; phase is continuous over each full cycle. */
internal fun matrixPulseIntensity(phase: Float, row: Int, column: Int): Float {
    val radius = sqrt((row * row + column * column).toFloat())
    val unwrapped = phase - radius * .12f
    val wrapped = unwrapped - floor(unwrapped)
    val delta = wrapped - .57f
    val distance = delta - floor(delta + .5f)
    return exp(-(distance / .16f) * (distance / .16f)).coerceIn(0f, 1f)
}
