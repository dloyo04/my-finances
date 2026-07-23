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
 *
 * [defaultSurfaceStyle] was promoted internal -> public so `core/ui-glass`'s
 * degradation fallback can reach the base tier without naming
 * [TranslucentSurfaceStyle] directly. This assertion is the proof that the
 * visibility change left its resolved value unchanged.
 */
class BiyuyoThemeTest {
    @Test
    fun `LocalSurfaceStyle default factory resolves to TranslucentSurfaceStyle`() {
        assertSame(TranslucentSurfaceStyle, defaultSurfaceStyle())
    }
}
