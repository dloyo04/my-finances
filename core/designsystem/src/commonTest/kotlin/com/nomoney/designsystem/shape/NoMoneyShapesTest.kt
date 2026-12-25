package com.nomoney.designsystem.shape

import androidx.compose.ui.unit.dp
import com.nomoney.designsystem.dimension.nomoneyRadii
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class NoMoneyShapesTest {

    /**
     * A calibrated radius must curve exactly the way the token shapes do, so a
     * one-off surface never reintroduces the circular-arc corner the token set
     * exists to avoid.
     */
    @Test
    fun `a calibrated shape curves exactly like the token shape of the same radius`() {
        assertEquals(nomoneyShapes().accountCard, continuousRoundedShape(nomoneyRadii.accountCard))
    }

    @Test
    fun `the form card shape curves like a continuous rectangle of the form card radius`() {
        assertEquals(continuousRoundedShape(nomoneyRadii.formCard), nomoneyShapes().formCard)
    }

    @Test
    fun `the form card shape is not the larger card shape`() {
        assertNotEquals(nomoneyShapes().card, nomoneyShapes().formCard)
    }

    @Test
    fun `a calibrated shape keeps the radius it was given`() {
        assertNotEquals(nomoneyShapes().accountCard, continuousRoundedShape(nomoneyRadii.accountCard + 2.dp))
    }
}
