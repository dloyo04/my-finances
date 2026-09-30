package com.myfinances.feature.sources

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SourceEditUiStateTest {

    /**
     * The falsifiable shape from the spec: whitespace alone must never enable
     * save, and one real character always must. Neither half alone catches an
     * implementation using `name.isNotEmpty()` without `.trim()`.
     */
    @Test
    fun `save stays disabled while the name is blank or whitespace only`() {
        assertFalse(SourceEditUiState(name = "").canSave)
        assertFalse(SourceEditUiState(name = "   ").canSave)
    }

    @Test
    fun `save becomes enabled once the name carries one real character`() {
        assertTrue(SourceEditUiState(name = "F").canSave)
        assertTrue(SourceEditUiState(name = "  Freelance  ").canSave)
    }

    private fun warningEligibleState() = SourceEditUiState(
        mode = SourceEditMode.Edit,
        sourceId = "source-1",
        hasMovements = true,
        isSeparateContext = false,
        sourceWasSeparate = true,
    )

    @Test
    fun `warns about remerge when all four conditions hold`() {
        assertTrue(warningEligibleState().warnsAboutRemerge)
    }

    /**
     * Each input is flipped to false independently, and the derived flag must
     * flip to false every time — the falsifier against computing this from
     * fewer than all four inputs.
     */
    @Test
    fun `warning disappears when any one condition fails on its own`() {
        assertFalse(warningEligibleState().copy(hasMovements = false).warnsAboutRemerge)
        assertFalse(warningEligibleState().copy(isSeparateContext = true).warnsAboutRemerge)
        assertFalse(warningEligibleState().copy(mode = SourceEditMode.Create).warnsAboutRemerge)
        assertFalse(warningEligibleState().copy(sourceWasSeparate = false).warnsAboutRemerge)
    }
}
