package com.myfinances.ui.chart

import kotlin.test.Test
import kotlin.test.assertEquals

class DonutSharePercentTest {

    @Test
    fun `a slice's share is its value divided by the total`() {
        assertEquals(25, donutSharePercent(value = 1f, total = 4f))
    }

    @Test
    fun `shares round to the nearest whole percent`() {
        assertEquals(33, donutSharePercent(value = 1f, total = 3f))
    }

    @Test
    fun `a non-positive total returns zero instead of dividing by zero`() {
        assertEquals(0, donutSharePercent(value = 5f, total = 0f))
    }
}
