package com.myfinances.designsystem.dimension

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp

/**
 * The smallest phone this app targets.
 *
 * A screen that fits here fits everywhere, which is why every screenshot test
 * frames its capture at this size: a golden sized to its own content shows a
 * layout no device ever renders, and anything below the fold is silently
 * "visible".
 *
 * It lives in the design system rather than in each test because it describes
 * the DEVICE, not the test — the same fact drives layout decisions in review
 * and in code. Seven screenshot tests across four feature modules had each
 * declared their own private copy of the same two numbers, and they could not
 * share one: a module's test source set is private to that module, so there was
 * no other home for it to have.
 */
val smallestPhoneViewport: DpSize = DpSize(width = 360.dp, height = 640.dp)

/**
 * The taller frame used by screens whose content genuinely does not fit
 * [smallestPhoneViewport] — a transaction's detail and its edit form.
 *
 * Deliberately its own value rather than a bigger default: capturing every
 * screen at the tallest size would hide exactly the overflow that
 * [smallestPhoneViewport] exists to reveal. Two call sites wanted it, which is
 * what makes it a shared value rather than a per-file constant.
 */
val tallPhoneViewport: DpSize = DpSize(width = 360.dp, height = 720.dp)
