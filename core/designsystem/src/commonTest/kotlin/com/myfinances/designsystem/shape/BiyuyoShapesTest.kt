package com.myfinances.designsystem.shape

import androidx.compose.ui.unit.dp
import com.myfinances.designsystem.dimension.biyuyoRadii
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class BiyuyoShapesTest {

    /**
     * A calibrated radius must curve exactly the way the token shapes do, so a
     * one-off surface never reintroduces the circular-arc corner the token set
     * exists to avoid.
     */
    @Test
    fun `a calibrated shape curves exactly like the token shape of the same radius`() {
        assertEquals(biyuyoShapes().accountCard, continuousRoundedShape(biyuyoRadii.accountCard))
    }

    @Test
    fun `the form card shape curves like a continuous rectangle of the form card radius`() {
        assertEquals(continuousRoundedShape(biyuyoRadii.formCard), biyuyoShapes().formCard)
    }

    @Test
    fun `the form card shape is not the larger card shape`() {
        assertNotEquals(biyuyoShapes().card, biyuyoShapes().formCard)
    }

    @Test
    fun `a calibrated shape keeps the radius it was given`() {
        assertNotEquals(biyuyoShapes().accountCard, continuousRoundedShape(biyuyoRadii.accountCard + 2.dp))
    }
}
