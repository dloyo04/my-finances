package com.nomoney.android.feedback

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class FeedbackPixelPathTest {
    @Test fun `failure draws both diagonals instead of a confirmation`() {
        val check = feedbackPixelPath(false)
        val cross = feedbackPixelPath(true)
        assertNotEquals(check, cross)
        assertTrue(cross.containsAll(listOf(0 to 0, 6 to 6, 0 to 6, 6 to 0)))
        for (path in listOf(check, cross)) {
            assertEquals(path.size, path.toSet().size)
            assertTrue(path.all { (x, y) -> x in 0..6 && y in 0..6 })
        }
    }
}
