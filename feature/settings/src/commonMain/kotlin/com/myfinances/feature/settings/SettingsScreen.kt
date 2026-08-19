package com.myfinances.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.Coin
import com.adamglin.phosphoricons.regular.Fingerprint
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.dimension.BiyuyoOpacity
import com.myfinances.money.CurrencyDefinition
import com.myfinances.ui.badge.StatusBadge
import com.myfinances.ui.card.GroupedCard
import com.myfinances.ui.detail.DetailRow
import com.myfinances.ui.form.FormSectionLabel
import com.myfinances.ui.icon.BiyuyoIcon
import com.myfinances.ui.mascot.BiyuyoEmote
import com.myfinances.ui.mascot.BiyuyoMascot

/**
 * The settings screen.
 *
 * Deliberately NOT a second copy of the "Más" menu. The reference file is
 * titled "Más" and repeats the same nine management destinations the bottom
 * sheet already offers; this screen keeps only what exists nowhere else — the
 * base currency, the security row, and which version is installed. Two menus
 * with the same contents is a redundancy, not a feature.
 *
 * Dumb: a pure function of [state], with no ViewModel lookup inside it. The
 * container half is [SettingsRoute].
 */
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    modifier: Modifier = Modifier,
) {
    val colors = BiyuyoTheme.colors
    val typography = BiyuyoTheme.typography
    val spacing = BiyuyoTheme.spacing

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(spacing.lg),
        verticalArrangement = Arrangement.spacedBy(spacing.lg),
    ) {
        BasicText(
            text = SettingsLabels.TITLE,
            style = typography.headline.copy(color = colors.onSurface),
        )

        BaseCurrencyCard(state.baseCurrency)

        Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
            FormSectionLabel(text = SettingsLabels.SECURITY_SECTION)
            SecurityRow()
        }

        AppInfo(version = state.appVersion)
    }
}

@Composable
private fun BaseCurrencyCard(currency: CurrencyDefinition) {
    val colors = BiyuyoTheme.colors

    GroupedCard {
        DetailRow(
            label = SettingsLabels.BASE_CURRENCY_LABEL,
            value = "${currency.code} · ${currency.displayName}",
            showDivider = false,
            leading = {
                BiyuyoIcon(
                    icon = PhosphorIcons.Regular.Coin,
                    contentDescription = null,
                    tint = colors.primary,
                )
            },
            // Display-only, with NO caret and no click: the row states a fact
            // the user cannot change, and an affordance here would promise an
            // action the domain refuses.
            trailing = {
                StatusBadge(
                    text = SettingsLabels.BASE_CURRENCY_FIXED,
                    colors = BiyuyoTheme.semanticColors.adjustment,
                )
            },
        )
    }
}

@Composable
private fun SecurityRow() {
    val colors = BiyuyoTheme.colors

    GroupedCard {
        // Faded and inert as a whole. `:shared:security` is an empty
        // placeholder — build script only, no source — so there is nothing to
        // switch on. A row that looked operable would misreport the product's
        // security, which is the one thing a settings screen must not do.
        Column(modifier = Modifier.alpha(BiyuyoOpacity.disabled)) {
            DetailRow(
                label = SettingsLabels.SECURITY_TITLE,
                value = SettingsLabels.SECURITY_SUBTITLE,
                showDivider = false,
                leading = {
                    BiyuyoIcon(
                        icon = PhosphorIcons.Regular.Fingerprint,
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                    )
                },
                trailing = {
                    StatusBadge(
                        text = SettingsLabels.SECURITY_COMING_SOON,
                        colors = BiyuyoTheme.semanticColors.adjustment,
                    )
                },
            )
        }
    }
}

@Composable
private fun AppInfo(version: String) {
    val colors = BiyuyoTheme.colors
    val typography = BiyuyoTheme.typography
    val spacing = BiyuyoTheme.spacing

    Column(
        modifier = Modifier.fillMaxWidth().padding(top = spacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        BiyuyoMascot(
            emote = BiyuyoEmote.Resting,
            contentDescription = SettingsLabels.MASCOT_DESCRIPTION,
        )
        BasicText(
            text = "${SettingsLabels.APP_NAME} $version",
            style = typography.body.copy(
                color = colors.onSurfaceVariant,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            ),
        )
        BasicText(
            text = SettingsLabels.TAGLINE,
            style = typography.caption.copy(color = colors.onSurface3, textAlign = TextAlign.Center),
        )
    }
}
