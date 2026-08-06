package com.myfinances.designsystem.color

import androidx.compose.ui.graphics.Color

/**
 * One of the 8 colors an income source can be tagged with — a decorative,
 * user-chosen tag, not a semantic role like [BiyuyoSemanticColors]. [key] is
 * what `sources.domain.IncomeSource.color` actually persists: a plain string,
 * not an index, so the mapping has to round-trip by NAME across app versions,
 * not by list position.
 *
 * [swatch] stays the same value in both themes — `FuenteIngresoEdit.dc.html`
 * renders the picker's own circles and the selected preview's icon tint
 * identically in light and dark, and only the tile it sits ON adapts
 * ([bgLight]/[bgDark]).
 */
data class IncomeSourceColorOption(
    val key: String,
    val swatch: Color,
    val bgLight: Color,
    val bgDark: Color,
)

val incomeSourceColorOptions: List<IncomeSourceColorOption> = listOf(
    IncomeSourceColorOption("green", Color(0xFF1F6F54), Color(0xFFDCF2E7), Color(0xFF163828)),
    IncomeSourceColorOption("red", Color(0xFFB3241A), Color(0xFFFBE4E1), Color(0xFF3A1F1C)),
    IncomeSourceColorOption("amber", Color(0xFFC79118), Color(0xFFF7EFD9), Color(0xFF332711)),
    IncomeSourceColorOption("blue", Color(0xFF2F6FE0), Color(0xFFE1EAFB), Color(0xFF1B2A45)),
    IncomeSourceColorOption("purple", Color(0xFF7D4FC9), Color(0xFFECE2F9), Color(0xFF2C2140)),
    IncomeSourceColorOption("teal", Color(0xFF1C93A8), Color(0xFFDCF0F3), Color(0xFF153337)),
    IncomeSourceColorOption("pink", Color(0xFFC2478A), Color(0xFFF8DFEE), Color(0xFF3A1E30)),
    IncomeSourceColorOption("orange", Color(0xFFD9711B), Color(0xFFFBE6D4), Color(0xFF3A2712)),
)
