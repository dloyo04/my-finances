package com.nomoney.android.widget

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

enum class WidgetSaveResult { SAVED, ALREADY_SAVED, REJECTED }

class WidgetSaveAttempt(
    private val id: String,
    private val contains: suspend (String) -> Boolean,
) {
    suspend fun submit(save: suspend () -> Boolean): WidgetSaveResult = lock.withLock {
        when {
            contains(id) -> WidgetSaveResult.ALREADY_SAVED
            save() -> WidgetSaveResult.SAVED
            else -> WidgetSaveResult.REJECTED
        }
    }

    private companion object {
        // A recreated activity may retry before its predecessor has finished committing.
        val lock = Mutex()
    }
}
