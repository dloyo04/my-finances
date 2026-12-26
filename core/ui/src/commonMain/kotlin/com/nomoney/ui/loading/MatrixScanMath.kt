package com.nomoney.ui.loading

import kotlin.math.exp

internal fun scannerDocumentDot(column: Int, row: Int): Boolean =
    column in 0..10 && row in 0..9 && (column == 0 || column == 10 || row == 0 || row == 9 ||
        (column in 2..8 && (row == 2 || row == 4 || row == 6)))

internal fun scannerHeadRow(phase: Float): Float = phase.coerceIn(0f, 1f) * 9f

internal fun scannerIntensity(phase: Float, row: Int): Float {
    val distance = (row - scannerHeadRow(phase)) / .8f
    return .35f + .55f * exp(-distance * distance)
}

internal const val matrixProgressColumns = 25

internal fun matrixProgressColumnFraction(progress: Float, column: Int): Float =
    ((if (progress.isFinite()) progress.coerceIn(0f, 1f) else 0f) * matrixProgressColumns - column).coerceIn(0f, 1f)
