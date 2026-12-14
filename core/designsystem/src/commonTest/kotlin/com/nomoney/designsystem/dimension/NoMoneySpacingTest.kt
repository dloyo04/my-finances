package com.nomoney.designsystem.dimension

import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

class NoMoneySpacingTest {
    @Test
    fun `spacing scale matches the design token sheet exactly`() {
        assertEquals(
            listOf(4.dp, 8.dp, 12.dp, 16.dp, 24.dp, 32.dp),
            with(nomoneySpacing) { listOf(xs, sm, md, lg, xl, xxl) },
        )
    }
}
