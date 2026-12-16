package com.example.service

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AutomationPhase {
  STOPPED,
  MONITORING,
  GENERATING_COMMENT,
  HUMAN_DELAY,
  ENGAGING,
  DEBUG_INSPECTING,
  LIMIT_REACHED,
  ERROR,
}

data class AutomationRuntimeState(
  val isRunning: Boolean = false,
  val isServiceConnected: Boolean = false,
  val phase: AutomationPhase = AutomationPhase.STOPPED,
  val statusMessage: String = "Automation is paused",
  val countdownSecondsRemaining: Int? = null,
  val activeAuthor: String? = null,
)

object AutomationStateHolder {
  private val _state = MutableStateFlow(AutomationRuntimeState())
  val state: StateFlow<AutomationRuntimeState> = _state.asStateFlow()

  fun setServiceConnected(connected: Boolean) {
    _state.value =
      _state.value.copy(
        isServiceConnected = connected,
        statusMessage =
          if (!connected && _state.value.isRunning) {
            "Accessibility service disconnected"
          } else if (connected && !_state.value.isRunning) {
            "Ready to monitor LinkedIn"
          } else {
            _state.value.statusMessage
          },
      )
  }

  fun setRunning(running: Boolean, isDebugMode: Boolean = false) {
    _state.value =
      if (running) {
        _state.value.copy(
          isRunning = true,
          phase =
            if (isDebugMode) AutomationPhase.DEBUG_INSPECTING else AutomationPhase.MONITORING,
          statusMessage =
            if (isDebugMode) {
              "Debug Inspector active — open LinkedIn to capture UI tree"
            } else {
              "Monitoring LinkedIn feed..."
            },
          countdownSecondsRemaining = null,
          activeAuthor = null,
        )
      } else {
        _state.value.copy(
          isRunning = false,
          phase = AutomationPhase.STOPPED,
          statusMessage = "Automation stopped",
          countdownSecondsRemaining = null,
          activeAuthor = null,
        )
      }
  }

  fun updatePhase(
    phase: AutomationPhase,
    message: String,
    countdownSeconds: Int? = null,
    activeAuthor: String? = null,
    keepRunning: Boolean = true,
  ) {
    _state.value =
      _state.value.copy(
        isRunning = keepRunning,
        phase = phase,
        statusMessage = message,
        countdownSecondsRemaining = countdownSeconds,
        activeAuthor = activeAuthor,
      )
  }
}
