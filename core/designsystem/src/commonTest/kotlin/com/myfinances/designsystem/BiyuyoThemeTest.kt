package com.myfinances.designsystem

import com.myfinances.designsystem.surface.TranslucentSurfaceStyle
import kotlin.test.Test
import kotlin.test.assertSame

/**
 * `LocalSurfaceStyle.current` itself is unreachable here: `CompositionLocal.current`
 * is `@Composable` (it reads `currentComposer`), and this module has no Compose
 * UI test harness yet. What IS plain-function
 * reachable is [defaultSurfaceStyle], the named factory [LocalSurfaceStyle] is
 * built from — asserting it resolves to [TranslucentSurfaceStyle] proves the
 * constant, not `staticCompositionLocalOf`'s provide/read wiring, which stays
 * visual-only.
 */
class BiyuyoThemeTest {
    @Test
    fun `LocalSurfaceStyle default factory resolves to TranslucentSurfaceStyle`() {
        assertSame(TranslucentSurfaceStyle, defaultSurfaceStyle())
    }
}
