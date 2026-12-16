package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.AppLanguages
import java.util.Locale
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "linkpulse_settings")

object AccountIds {
  const val ACCOUNT_1 = "Account 1"
  const val ACCOUNT_2 = "Account 2"
  val ALL = listOf(ACCOUNT_1, ACCOUNT_2)
}

data class AppSettings(
  val selectedAccount: String = AccountIds.ACCOUNT_1,
  val geminiApiKey: String = "",
  val dailyActionLimit: Int = 10,
  val minDelaySeconds: Int = 45,
  val maxDelaySeconds: Int = 120,
  val customTonePrompt: String = DEFAULT_TONE_PROMPT,
  val isDebugMode: Boolean = false,
  val appLanguage: String =
    if (Locale.getDefault().language == AppLanguages.FA) AppLanguages.FA else AppLanguages.EN,
) {
  companion object {
    const val DEFAULT_TONE_PROMPT =
      "Write a short, natural, human-like, context-aware LinkedIn comment (1-2 sentences). " +
        "Avoid generic clichés like 'Great post!' or 'Thanks for sharing!', avoid hashtags, " +
        "and match the language and tone of the original post."
  }
}

class SettingsRepository(private val context: Context) {
  private object Keys {
    val SELECTED_ACCOUNT = stringPreferencesKey("selected_account")
    val GEMINI_API_KEY = stringPreferencesKey("gemini_api_key")
    val DAILY_ACTION_LIMIT = intPreferencesKey("daily_action_limit")
    val MIN_DELAY_SECONDS = intPreferencesKey("min_delay_seconds")
    val MAX_DELAY_SECONDS = intPreferencesKey("max_delay_seconds")
    val CUSTOM_TONE_PROMPT = stringPreferencesKey("custom_tone_prompt")
    val IS_DEBUG_MODE = booleanPreferencesKey("is_debug_mode")
    val APP_LANGUAGE = stringPreferencesKey("app_language")
  }

  private val defaultLanguage =
    if (Locale.getDefault().language == AppLanguages.FA) AppLanguages.FA else AppLanguages.EN

  val settingsFlow: Flow<AppSettings> =
    context.settingsDataStore.data.map { prefs ->
      val minDelay = (prefs[Keys.MIN_DELAY_SECONDS] ?: 45).coerceIn(5, 300)
      val maxDelay = (prefs[Keys.MAX_DELAY_SECONDS] ?: 120).coerceIn(minDelay, 360)
      AppSettings(
        selectedAccount = prefs[Keys.SELECTED_ACCOUNT] ?: AccountIds.ACCOUNT_1,
        geminiApiKey = prefs[Keys.GEMINI_API_KEY] ?: "",
        dailyActionLimit = (prefs[Keys.DAILY_ACTION_LIMIT] ?: 10).coerceIn(1, 200),
        minDelaySeconds = minDelay,
        maxDelaySeconds = maxDelay,
        customTonePrompt = prefs[Keys.CUSTOM_TONE_PROMPT]?.takeIf { it.isNotBlank() }
          ?: AppSettings.DEFAULT_TONE_PROMPT,
        isDebugMode = prefs[Keys.IS_DEBUG_MODE] ?: false,
        appLanguage = prefs[Keys.APP_LANGUAGE] ?: defaultLanguage,
      )
    }

  suspend fun getCurrentSettings(): AppSettings = settingsFlow.first()

  suspend fun setSelectedAccount(accountId: String) {
    context.settingsDataStore.edit { it[Keys.SELECTED_ACCOUNT] = accountId }
  }

  suspend fun setGeminiApiKey(apiKey: String) {
    context.settingsDataStore.edit { it[Keys.GEMINI_API_KEY] = apiKey.trim() }
  }

  suspend fun setDailyActionLimit(limit: Int) {
    context.settingsDataStore.edit { it[Keys.DAILY_ACTION_LIMIT] = limit.coerceIn(1, 200) }
  }

  suspend fun setDelayRange(minSeconds: Int, maxSeconds: Int) {
    val safeMin = minSeconds.coerceIn(5, 300)
    val safeMax = maxSeconds.coerceIn(safeMin, 360)
    context.settingsDataStore.edit {
      it[Keys.MIN_DELAY_SECONDS] = safeMin
      it[Keys.MAX_DELAY_SECONDS] = safeMax
    }
  }

  suspend fun setCustomTonePrompt(prompt: String) {
    context.settingsDataStore.edit {
      it[Keys.CUSTOM_TONE_PROMPT] = prompt.ifBlank { AppSettings.DEFAULT_TONE_PROMPT }
    }
  }

  suspend fun setDebugMode(enabled: Boolean) {
    context.settingsDataStore.edit { it[Keys.IS_DEBUG_MODE] = enabled }
  }

  suspend fun setAppLanguage(languageCode: String) {
    val safe = if (languageCode == AppLanguages.FA) AppLanguages.FA else AppLanguages.EN
    context.settingsDataStore.edit { it[Keys.APP_LANGUAGE] = safe }
  }
}
