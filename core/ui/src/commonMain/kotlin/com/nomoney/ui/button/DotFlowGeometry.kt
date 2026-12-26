package com.nomoney.ui.button

/** A path sample keeps its identity while density changes, including on release. */
internal fun dotFlowFraction(index: Int, count: Int, progress: Float, inserted: Boolean): Float {
    require(count > 0 && index in 0 until count)
    val p = progress.coerceIn(0f, 1f)
    val offset = 0.19f * p + if (inserted) 0.5f * p else 0f
    return (index + offset) / count
}

/** A newly lit dot starts at its existing neighbour instead of popping into a new slot. */
internal fun dotFlowInsertedAlpha(progress: Float): Float {
    val p = progress.coerceIn(0f, 1f)
    return p * p * (3f - 2f * p)
}
