package com.nomoney.android.preferences

import android.content.Context
import android.content.SharedPreferences
import com.nomoney.feature.accounts.AccountVisualStyle
import com.nomoney.feature.rates.PagoMovilProfile
import com.nomoney.feature.settings.AppThemeMode
import com.nomoney.feature.settings.FeedbackSoundStyle
import com.nomoney.feature.settings.WidgetPresetItem
import com.nomoney.ledger.domain.Profile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
private data class StoredPagoMovilProfile(
    val id: String,
    val alias: String,
    val bank: String,
    val phone: String,
    val documentId: String,
)

@Serializable
private data class StoredAccountVisual(
    val colorKey: String? = null,
    val monogram: String? = null,
)

/**
 * Lightweight local preferences store for Android-owned UI state:
 * - Theme mode ([AppThemeMode])
 * - Configurable presets / templates ([WidgetPresetItem])
 * - Favorite account ID (default account for Quick Entry & Accounts sorting)
 * - Wallet/Crypto visual tag overrides ([walletAccountIds])
 * - Saved Pago Móvil profiles for 1-tap sharing from Converter
 */
class AppPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _themeMode = MutableStateFlow(readThemeMode(prefs))
    val themeMode: StateFlow<AppThemeMode> = _themeMode.asStateFlow()

    private val _widgetPresets = MutableStateFlow(readPresets(prefs))
    val widgetPresets: StateFlow<List<WidgetPresetItem>> = _widgetPresets.asStateFlow()

    private val _favoriteAccountId = MutableStateFlow(prefs.getString(KEY_FAVORITE_ACCOUNT, null))
    val favoriteAccountId: StateFlow<String?> = _favoriteAccountId.asStateFlow()

    private val _walletAccountIds = MutableStateFlow(
        prefs.getStringSet(KEY_WALLET_ACCOUNTS, emptySet()).orEmpty().toSet(),
    )
    val walletAccountIds: StateFlow<Set<String>> = _walletAccountIds.asStateFlow()

    private val _pagoMovilProfiles = MutableStateFlow(readPagoMovilProfiles(prefs))
    val pagoMovilProfiles: StateFlow<List<PagoMovilProfile>> = _pagoMovilProfiles.asStateFlow()

    private val _activeProfileId = MutableStateFlow(readActiveProfileId(prefs))
    val activeProfileId: StateFlow<String?> = _activeProfileId.asStateFlow()

    private val _accountVisuals = MutableStateFlow(readAccountVisuals(prefs))
    val accountVisuals: StateFlow<Map<String, AccountVisualStyle>> = _accountVisuals.asStateFlow()

    private val _privacyHidden = MutableStateFlow(prefs.getBoolean(KEY_PRIVACY_HIDDEN, false))
    val privacyHidden: StateFlow<Boolean> = _privacyHidden.asStateFlow()

    private val _feedbackSoundStyle = MutableStateFlow(readFeedbackSoundStyle(prefs))
    val feedbackSoundStyle: StateFlow<FeedbackSoundStyle> = _feedbackSoundStyle.asStateFlow()

    private val _systemToneUri = MutableStateFlow(prefs.getString(KEY_SYSTEM_TONE_URI, null))
    val systemToneUri: StateFlow<String?> = _systemToneUri.asStateFlow()

    private val _systemToneName = MutableStateFlow(prefs.getString(KEY_SYSTEM_TONE_NAME, null))
    val systemToneName: StateFlow<String?> = _systemToneName.asStateFlow()

    fun setFeedbackSoundStyle(style: FeedbackSoundStyle) {
        prefs.edit().putString(KEY_FEEDBACK_SOUND_STYLE, style.name).apply()
        _feedbackSoundStyle.value = style
    }

    fun setSystemTone(uri: String?, name: String?) {
        prefs.edit()
            .putString(KEY_SYSTEM_TONE_URI, uri)
            .putString(KEY_SYSTEM_TONE_NAME, name)
            .putString(KEY_FEEDBACK_SOUND_STYLE, if (uri != null) FeedbackSoundStyle.SYSTEM_TONE.name else FeedbackSoundStyle.SILENT.name)
            .apply()
        _systemToneUri.value = uri
        _systemToneName.value = name
        _feedbackSoundStyle.value = if (uri != null) FeedbackSoundStyle.SYSTEM_TONE else FeedbackSoundStyle.SILENT
    }

    fun togglePrivacyHidden() {
        val next = !_privacyHidden.value
        prefs.edit().putBoolean(KEY_PRIVACY_HIDDEN, next).apply()
        _privacyHidden.value = next
    }

    fun setAccountVisual(accountId: String, colorKey: String?, monogram: String?) {
        val cleanMonogram = monogram?.trim()?.uppercase()?.take(4)?.takeIf { it.isNotEmpty() }
        val updated = _accountVisuals.value.toMutableMap()
        if (colorKey == null && cleanMonogram == null) {
            updated.remove(accountId)
        } else {
            updated[accountId] = AccountVisualStyle(colorKey = colorKey, monogram = cleanMonogram)
        }
        val stored = updated.mapValues { (_, v) -> StoredAccountVisual(colorKey = v.colorKey, monogram = v.monogram) }
        val raw = runCatching { json.encodeToString(stored) }.getOrDefault("{}")
        prefs.edit().putString(KEY_ACCOUNT_VISUALS, raw).apply()
        _accountVisuals.value = updated
    }

    fun setActiveProfileId(profileId: String?) {
        prefs.edit().putString(KEY_ACTIVE_PROFILE, profileId ?: ALL_PROFILES_SENTINEL).apply()
        _activeProfileId.value = profileId
    }

    fun setThemeMode(mode: AppThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
        _themeMode.value = mode
    }

    fun updateWidgetPreset(index: Int, preset: WidgetPresetItem) {
        if (index !in 0 until PRESET_COUNT) return
        prefs.edit()
            .putString(presetKey(index, "title"), preset.title)
            .putString(presetKey(index, "amount"), preset.amount)
            .putString(presetKey(index, "currency"), preset.currency)
            .putString(presetKey(index, "category"), preset.category)
            .apply()
        _widgetPresets.value = readPresets(prefs)
    }

    fun toggleFavoriteAccount(accountId: String) {
        val next = if (_favoriteAccountId.value == accountId) null else accountId
        prefs.edit().putString(KEY_FAVORITE_ACCOUNT, next).apply()
        _favoriteAccountId.value = next
    }

    fun setAccountWalletFlag(accountId: String, isWallet: Boolean) {
        val updated = if (isWallet) {
            _walletAccountIds.value + accountId
        } else {
            _walletAccountIds.value - accountId
        }
        prefs.edit().putStringSet(KEY_WALLET_ACCOUNTS, updated).apply()
        _walletAccountIds.value = updated
    }

    fun savePagoMovilProfile(profile: PagoMovilProfile) {
        val updated = _pagoMovilProfiles.value.filterNot { it.id == profile.id } + profile
        persistPagoMovilProfiles(updated)
    }

    fun deletePagoMovilProfile(profileId: String) {
        val updated = _pagoMovilProfiles.value.filterNot { it.id == profileId }
        persistPagoMovilProfiles(updated)
    }

    private fun persistPagoMovilProfiles(profiles: List<PagoMovilProfile>) {
        val stored = profiles.map {
            StoredPagoMovilProfile(
                id = it.id,
                alias = it.alias,
                bank = it.bank,
                phone = it.phone,
                documentId = it.documentId,
            )
        }
        val raw = runCatching { json.encodeToString(stored) }.getOrDefault("[]")
        prefs.edit().putString(KEY_PAGO_MOVIL_PROFILES, raw).apply()
        _pagoMovilProfiles.value = profiles
    }

    companion object {
        private const val PREFS_NAME = "nomoney_app_prefs"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_FAVORITE_ACCOUNT = "favorite_account_id"
        private const val KEY_WALLET_ACCOUNTS = "wallet_account_ids"
        private const val KEY_PAGO_MOVIL_PROFILES = "pago_movil_profiles_json"
        private const val KEY_ACTIVE_PROFILE = "active_profile_id"
        private const val KEY_ACCOUNT_VISUALS = "account_visuals_json"
        private const val KEY_PRIVACY_HIDDEN = "privacy_hidden"
        private const val KEY_FEEDBACK_SOUND_STYLE = "feedback_sound_style"
        private const val KEY_SYSTEM_TONE_URI = "feedback_system_tone_uri"
        private const val KEY_SYSTEM_TONE_NAME = "feedback_system_tone_name"

        private fun readFeedbackSoundStyle(prefs: SharedPreferences): FeedbackSoundStyle {
            val raw = prefs.getString(KEY_FEEDBACK_SOUND_STYLE, null) ?: return FeedbackSoundStyle.NOTHING_CHIME
            return runCatching { FeedbackSoundStyle.valueOf(raw) }.getOrDefault(FeedbackSoundStyle.NOTHING_CHIME)
        }
        private const val ALL_PROFILES_SENTINEL = "__ALL__"
        private const val PRESET_COUNT = 3

        private val json = Json { ignoreUnknownKeys = true }

        val DEFAULT_PRESETS: List<WidgetPresetItem> = listOf(
            WidgetPresetItem(title = "Café", amount = "3.50", currency = "USD", category = "Café"),
            WidgetPresetItem(title = "Almuerzo", amount = "12", currency = "USD", category = "Comida"),
            WidgetPresetItem(title = "Pasaje", amount = "180", currency = "VES", category = "Transporte"),
        )

        fun readWidgetPresets(context: Context): List<WidgetPresetItem> {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return readPresets(prefs)
        }

        private fun readActiveProfileId(prefs: SharedPreferences): String? {
            val raw = prefs.getString(KEY_ACTIVE_PROFILE, null) ?: return Profile.DEFAULT_PROFILE_ID
            return if (raw == ALL_PROFILES_SENTINEL) null else raw
        }

        private fun readThemeMode(prefs: SharedPreferences): AppThemeMode {
            val raw = prefs.getString(KEY_THEME_MODE, null) ?: return AppThemeMode.SYSTEM
            return runCatching { AppThemeMode.valueOf(raw) }.getOrDefault(AppThemeMode.SYSTEM)
        }

        private fun readPresets(prefs: SharedPreferences): List<WidgetPresetItem> =
            List(PRESET_COUNT) { idx ->
                val fallback = DEFAULT_PRESETS[idx]
                WidgetPresetItem(
                    title = prefs.getString(presetKey(idx, "title"), null)?.takeIf { it.isNotBlank() } ?: fallback.title,
                    amount = prefs.getString(presetKey(idx, "amount"), null)?.takeIf { it.isNotBlank() } ?: fallback.amount,
                    currency = prefs.getString(presetKey(idx, "currency"), null)?.takeIf { it.isNotBlank() } ?: fallback.currency,
                    category = prefs.getString(presetKey(idx, "category"), null)?.takeIf { it.isNotBlank() } ?: fallback.category,
                )
            }

        private fun readPagoMovilProfiles(prefs: SharedPreferences): List<PagoMovilProfile> {
            val raw = prefs.getString(KEY_PAGO_MOVIL_PROFILES, null) ?: return emptyList()
            return runCatching {
                json.decodeFromString<List<StoredPagoMovilProfile>>(raw).map {
                    PagoMovilProfile(
                        id = it.id,
                        alias = it.alias,
                        bank = it.bank,
                        phone = it.phone,
                        documentId = it.documentId,
                    )
                }
            }.getOrDefault(emptyList())
        }

        private fun readAccountVisuals(prefs: SharedPreferences): Map<String, AccountVisualStyle> {
            val raw = prefs.getString(KEY_ACCOUNT_VISUALS, null) ?: return emptyMap()
            return runCatching {
                json.decodeFromString<Map<String, StoredAccountVisual>>(raw).mapValues { (_, v) ->
                    AccountVisualStyle(colorKey = v.colorKey, monogram = v.monogram)
                }
            }.getOrDefault(emptyMap())
        }

        private fun presetKey(index: Int, field: String): String = "widget_preset_${index}_$field"
    }
}
