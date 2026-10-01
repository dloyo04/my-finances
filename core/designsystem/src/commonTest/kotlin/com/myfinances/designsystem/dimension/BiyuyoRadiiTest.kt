package com.myfinances.designsystem.dimension

import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BiyuyoRadiiTest {
    @Test
    fun `radii tokens match the design token sheet with card resolved to the screen value`() {
        assertEquals(
            listOf(14.dp, 999.dp, 24.dp, 18.dp, 26.dp, 10.dp),
            with(biyuyoRadii) { listOf(input, pill, dock, accountCard, card, segment) },
        )
    }

    @Test
    fun `the form card radius is the measured twenty and sits between the account card and the card`() {
        assertEquals(20.dp, biyuyoRadii.formCard)
        assertTrue(biyuyoRadii.formCard > biyuyoRadii.accountCard)
        assertTrue(biyuyoRadii.formCard < biyuyoRadii.card)
    }
}
