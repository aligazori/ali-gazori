package com.example.ui

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.text.TextUtils
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.LinkPulseApp
import com.example.data.local.DebugLog
import com.example.data.local.PostStatus
import com.example.data.local.ProcessedPost
import com.example.data.preferences.AccountIds
import com.example.data.preferences.AppSettings
import com.example.service.AutomationPhase
import com.example.service.AutomationRuntimeState
import com.example.service.AutomationStateHolder
import com.example.service.LinkedInAutomationService
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class HistoryFilter(val label: String) {
  ALL("All"),
  ACCOUNT_1(AccountIds.ACCOUNT_1),
  ACCOUNT_2(AccountIds.ACCOUNT_2),
  DEBUG_LOGS("Debug Logs"),
}

data class TodayStats(
  val doneCount: Int = 0,
  val skippedCount: Int = 0,
  val errorCount: Int = 0,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
  private val app = application as LinkPulseApp
  private val settingsRepo = app.settingsRepository
  private val engagementRepo = app.engagementRepository
  private val geminiClient = app.geminiCommentClient

  val settings: StateFlow<AppSettings> =
    settingsRepo.settingsFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = AppSettings(),
    )

  val runtimeState: StateFlow<AutomationRuntimeState> = AutomationStateHolder.state

  private val _isAccessibilityEnabled = MutableStateFlow(checkAccessibilityEnabled())
  val isAccessibilityEnabled: StateFlow<Boolean> = _isAccessibilityEnabled.asStateFlow()

  private val _isLinkedInInstalled = MutableStateFlow(checkLinkedInInstalled())
  val isLinkedInInstalled: StateFlow<Boolean> = _isLinkedInInstalled.asStateFlow()

  private val _historyFilter = MutableStateFlow(HistoryFilter.ALL)
  val historyFilter: StateFlow<HistoryFilter> = _historyFilter.asStateFlow()

  val allPosts: StateFlow<List<ProcessedPost>> =
    engagementRepo
      .observeAllPosts()
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
      )

  val debugLogs: StateFlow<List<DebugLog>> =
    engagementRepo
      .observeDebugLogs()
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
      )

  @OptIn(ExperimentalCoroutinesApi::class)
  val selectedAccountTodayDone: StateFlow<Int> =
    settings
      .flatMapLatest { current -> engagementRepo.observeTodayDoneCount(current.selectedAccount) }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0,
      )

  val selectedAccountStats: StateFlow<TodayStats> =
    combine(allPosts, settings) { posts, currentSettings ->
        val accountPosts = posts.filter { it.accountId == currentSettings.selectedAccount }
        TodayStats(
          doneCount = accountPosts.count { it.status == PostStatus.DONE },
          skippedCount = accountPosts.count { it.status == PostStatus.SKIPPED },
          errorCount = accountPosts.count { it.status == PostStatus.ERROR },
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TodayStats(),
      )

  private val _apiTestStatus = MutableStateFlow<String?>(null)
  val apiTestStatus: StateFlow<String?> = _apiTestStatus.asStateFlow()

  private val _isTestingApi = MutableStateFlow(false)
  val isTestingApi: StateFlow<Boolean> = _isTestingApi.asStateFlow()

  fun refreshSystemStatus() {
    _isAccessibilityEnabled.value = checkAccessibilityEnabled()
    _isLinkedInInstalled.value = checkLinkedInInstalled()
  }

  fun selectAccount(accountId: String) {
    viewModelScope.launch { settingsRepo.setSelectedAccount(accountId) }
  }

  fun setAppLanguage(languageCode: String) {
    viewModelScope.launch { settingsRepo.setAppLanguage(languageCode) }
  }

  fun toggleDebugMode(enabled: Boolean) {
    viewModelScope.launch {
      settingsRepo.setDebugMode(enabled)
      if (runtimeState.value.isRunning) {
        AutomationStateHolder.setRunning(running = true, isDebugMode = enabled)
      }
    }
  }

  fun toggleAutomation(): String? {
    val strings = stringsFor(settings.value.appLanguage)
    val currentRunning = runtimeState.value.isRunning
    if (currentRunning) {
      AutomationStateHolder.setRunning(running = false)
      return null
    }

    refreshSystemStatus()
    if (!isAccessibilityEnabled.value) {
      return strings.enableAccessibilityFirst
    }

    val currentSettings = settings.value
    if (!currentSettings.isDebugMode && currentSettings.geminiApiKey.isBlank()) {
      return strings.addApiKeyFirst
    }

    if (
      !currentSettings.isDebugMode &&
        selectedAccountTodayDone.value >= currentSettings.dailyActionLimit
    ) {
      val accountLabel =
        if (currentSettings.selectedAccount == AccountIds.ACCOUNT_1) {
          strings.account1
        } else {
          strings.account2
        }
      AutomationStateHolder.updatePhase(
        phase = AutomationPhase.LIMIT_REACHED,
        message = strings.dailyLimitReachedMsg.format(accountLabel),
        keepRunning = false,
      )
      return strings.dailyLimitReachedMsg.format(accountLabel)
    }

    AutomationStateHolder.setRunning(
      running = true,
      isDebugMode = currentSettings.isDebugMode,
    )
    return null
  }

  fun setHistoryFilter(filter: HistoryFilter) {
    _historyFilter.value = filter
  }

  fun saveSettings(
    apiKey: String,
    dailyLimit: Int,
    minDelay: Int,
    maxDelay: Int,
    tonePrompt: String,
  ) {
    viewModelScope.launch {
      settingsRepo.setGeminiApiKey(apiKey)
      settingsRepo.setDailyActionLimit(dailyLimit)
      settingsRepo.setDelayRange(minDelay, maxDelay)
      settingsRepo.setCustomTonePrompt(tonePrompt)
    }
  }

  fun testGeminiApiKey(apiKey: String) {
    viewModelScope.launch {
      _isTestingApi.value = true
      _apiTestStatus.value = "Testing Gemini API connection..."
      val result = geminiClient.testApiKey(apiKey)
      _apiTestStatus.value =
        result.fold(
          onSuccess = { msg -> "OK: $msg" },
          onFailure = { err -> "Error: ${err.message ?: "Connection failed"}" },
        )
      _isTestingApi.value = false
    }
  }

  fun clearApiTestStatus() {
    _apiTestStatus.value = null
  }

  fun clearAllPosts() {
    viewModelScope.launch { engagementRepo.clearPosts() }
  }

  fun clearDebugLogs() {
    viewModelScope.launch { engagementRepo.clearDebugLogs() }
  }

  fun openAccessibilitySettings(context: Context) {
    val intent =
      Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    context.startActivity(intent)
  }

  fun launchLinkedIn(context: Context): Boolean {
    val intent =
      context.packageManager.getLaunchIntentForPackage(LinkedInAutomationService.LINKEDIN_PACKAGE)
    return if (intent != null) {
      intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      context.startActivity(intent)
      true
    } else {
      false
    }
  }

  private fun checkAccessibilityEnabled(): Boolean {
    val context = getApplication<Application>()
    val enabled =
      Settings.Secure.getInt(
        context.contentResolver,
        Settings.Secure.ACCESSIBILITY_ENABLED,
        0,
      ) == 1
    if (!enabled) return false

    val expectedComponent =
      ComponentName(context, LinkedInAutomationService::class.java).flattenToString()
    val enabledServices =
      Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
      ) ?: return false

    val splitter = TextUtils.SimpleStringSplitter(':')
    splitter.setString(enabledServices)
    while (splitter.hasNext()) {
      val component = splitter.next()
      if (component.equals(expectedComponent, ignoreCase = true)) {
        return true
      }
    }
    return false
  }

  private fun checkLinkedInInstalled(): Boolean {
    val pm = getApplication<Application>().packageManager
    return runCatching {
        pm.getPackageInfo(LinkedInAutomationService.LINKEDIN_PACKAGE, 0)
        true
      }
      .getOrDefault(false)
  }
}
