package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.preferences.AccountIds
import com.example.data.preferences.AppSettings
import com.example.service.AutomationPhase
import com.example.service.AutomationRuntimeState
import com.example.ui.AppLanguages
import com.example.ui.AppStrings
import com.example.ui.TodayStats
import com.example.ui.theme.SlateNavy800
import com.example.ui.theme.SlateNavy900

@Composable
fun DashboardScreen(
  strings: AppStrings,
  settings: AppSettings,
  runtimeState: AutomationRuntimeState,
  isAccessibilityEnabled: Boolean,
  isLinkedInInstalled: Boolean,
  todayDoneCount: Int,
  accountStats: TodayStats,
  onSelectAccount: (String) -> Unit,
  onToggleLanguage: (String) -> Unit,
  onToggleAutomation: () -> Unit,
  onToggleDebugMode: (Boolean) -> Unit,
  onOpenAccessibilitySettings: () -> Unit,
  onOpenLinkedIn: () -> Unit,
  onNavigateToSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val scrollState = rememberScrollState()

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .verticalScroll(scrollState)
        .padding(horizontal = 16.dp, vertical = 12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(
      modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Top Brand Header + Quick Language Switch + Status Pill
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "LinkPulse",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = strings.appSubtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            onClick = {
              val nextLang =
                if (settings.appLanguage == AppLanguages.FA) AppLanguages.EN else AppLanguages.FA
              onToggleLanguage(nextLang)
            },
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.heightIn(min = 48.dp).testTag("language_quick_toggle"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Default.Language,
                contentDescription = strings.languageSectionTitle,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.primary,
              )
              Text(
                text = if (strings.isPersian) "EN" else "فا",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }

          Surface(
            shape = RoundedCornerShape(50),
            color =
              if (isAccessibilityEnabled) {
                MaterialTheme.colorScheme.secondaryContainer
              } else {
                MaterialTheme.colorScheme.tertiaryContainer
              },
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              Icon(
                imageVector =
                  if (isAccessibilityEnabled) Icons.Default.CheckCircle
                  else Icons.Default.AccessibilityNew,
                contentDescription = null,
                modifier = Modifier.size(15.dp),
                tint =
                  if (isAccessibilityEnabled) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                  } else {
                    MaterialTheme.colorScheme.onTertiaryContainer
                  },
              )
              Text(
                text = if (isAccessibilityEnabled) strings.serviceReady else strings.setupNeeded,
                style = MaterialTheme.typography.labelMedium,
                color =
                  if (isAccessibilityEnabled) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                  } else {
                    MaterialTheme.colorScheme.onTertiaryContainer
                  },
              )
            }
          }
        }
      }

      // Accessibility Permission Banner
      AccessibilityStatusBanner(
        strings = strings,
        isEnabled = isAccessibilityEnabled,
        isConnected = runtimeState.isServiceConnected,
        onOpenSettings = onOpenAccessibilitySettings,
      )

      // Account Selector
      Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = strings.activeProfile,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            AccountIds.ALL.forEach { accountId ->
              val selected = settings.selectedAccount == accountId
              val tag =
                if (accountId == AccountIds.ACCOUNT_1) "account_1_chip" else "account_2_chip"
              val displayLabel =
                if (accountId == AccountIds.ACCOUNT_1) strings.account1 else strings.account2
              FilterChip(
                selected = selected,
                onClick = { onSelectAccount(accountId) },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag(tag),
                label = {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Icon(
                      imageVector = Icons.Default.Person,
                      contentDescription = null,
                      modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                      text = displayLabel,
                      style = MaterialTheme.typography.labelLarge,
                    )
                  }
                },
                colors =
                  FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                  ),
              )
            }
          }
        }
      }

      // Hero Start / Stop Automation Control Card
      AutomationControlCard(
        strings = strings,
        runtimeState = runtimeState,
        isDebugMode = settings.isDebugMode,
        isLinkedInInstalled = isLinkedInInstalled,
        hasApiKey = settings.geminiApiKey.isNotBlank(),
        onToggleAutomation = onToggleAutomation,
        onOpenLinkedIn = onOpenLinkedIn,
        onNavigateToSettings = onNavigateToSettings,
      )

      // Daily Quota & Action Counter Card
      val accountLabel =
        if (settings.selectedAccount == AccountIds.ACCOUNT_1) strings.account1 else strings.account2
      DailyQuotaCard(
        strings = strings,
        accountLabel = accountLabel,
        todayDoneCount = todayDoneCount,
        dailyLimit = settings.dailyActionLimit,
        stats = accountStats,
      )

      // Debug / UI Inspector Mode Card
      DebugModeCard(
        strings = strings,
        isDebugMode = settings.isDebugMode,
        onToggleDebugMode = onToggleDebugMode,
      )

      Spacer(Modifier.height(8.dp))
    }
  }
}

@Composable
private fun AccessibilityStatusBanner(
  strings: AppStrings,
  isEnabled: Boolean,
  isConnected: Boolean,
  onOpenSettings: () -> Unit,
) {
  val containerColor =
    if (isEnabled) {
      MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
    } else {
      MaterialTheme.colorScheme.tertiaryContainer
    }
  val contentColor =
    if (isEnabled) {
      MaterialTheme.colorScheme.onSecondaryContainer
    } else {
      MaterialTheme.colorScheme.onTertiaryContainer
    }

  Surface(
    shape = MaterialTheme.shapes.medium,
    color = containerColor,
    border = BorderStroke(1.dp, contentColor.copy(alpha = 0.25f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Icon(
        imageVector =
          if (isEnabled) Icons.Default.CheckCircle else Icons.Default.Warning,
        contentDescription =
          if (isEnabled) strings.serviceReady else strings.setupNeeded,
        tint = contentColor,
        modifier = Modifier.size(24.dp),
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text =
            when {
              isEnabled && isConnected -> strings.accessibilityConnected
              isEnabled -> strings.accessibilityStandby
              else -> strings.accessibilityRequired
            },
          style = MaterialTheme.typography.titleSmall,
          color = contentColor,
        )
        Text(
          text =
            if (isEnabled) strings.accessibilityEnabledDesc
            else strings.accessibilityDisabledDesc,
          style = MaterialTheme.typography.bodySmall,
          color = contentColor.copy(alpha = 0.9f),
        )
      }
      OutlinedButton(
        onClick = onOpenSettings,
        modifier = Modifier.heightIn(min = 48.dp).testTag("accessibility_settings_button"),
        border = BorderStroke(1.dp, contentColor.copy(alpha = 0.5f)),
      ) {
        Text(
          text = if (isEnabled) strings.manage else strings.enable,
          color = contentColor,
          style = MaterialTheme.typography.labelLarge,
        )
      }
    }
  }
}

@Composable
private fun AutomationControlCard(
  strings: AppStrings,
  runtimeState: AutomationRuntimeState,
  isDebugMode: Boolean,
  isLinkedInInstalled: Boolean,
  hasApiKey: Boolean,
  onToggleAutomation: () -> Unit,
  onOpenLinkedIn: () -> Unit,
  onNavigateToSettings: () -> Unit,
) {
  val infiniteTransition = rememberInfiniteTransition(label = "pulse")
  val pulseAlpha by
    infiniteTransition.animateFloat(
      initialValue = 0.35f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
      label = "pulse_alpha",
    )

  val dotColor by
    animateColorAsState(
      targetValue =
        when {
          !runtimeState.isRunning && runtimeState.phase == AutomationPhase.ERROR ->
            MaterialTheme.colorScheme.error
          !runtimeState.isRunning && runtimeState.phase == AutomationPhase.LIMIT_REACHED ->
            MaterialTheme.colorScheme.tertiary
          runtimeState.isRunning && isDebugMode -> MaterialTheme.colorScheme.tertiary
          runtimeState.isRunning -> MaterialTheme.colorScheme.secondary
          else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
        },
      label = "status_dot",
    )

  Card(
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .background(
            brush = Brush.linearGradient(colors = listOf(SlateNavy900, SlateNavy800)),
            shape = MaterialTheme.shapes.large,
          )
          .padding(20.dp),
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Box(
              modifier =
                Modifier.size(12.dp)
                  .alpha(if (runtimeState.isRunning) pulseAlpha else 1f)
                  .clip(CircleShape)
                  .background(dotColor),
            )
            Text(
              text =
                when {
                  runtimeState.isRunning && isDebugMode -> strings.uiInspectorLive
                  runtimeState.isRunning -> strings.automationActive
                  runtimeState.phase == AutomationPhase.LIMIT_REACHED -> strings.dailyLimitPaused
                  else -> strings.standby
                },
              style = MaterialTheme.typography.labelMedium,
              color = Color.White.copy(alpha = 0.9f),
            )
          }

          runtimeState.countdownSecondsRemaining?.let { seconds ->
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = Color.White.copy(alpha = 0.14f),
            ) {
              Text(
                text = "$seconds${strings.delaySuffix}",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
          }
        }

        Text(
          text = runtimeState.statusMessage,
          style = MaterialTheme.typography.titleMedium,
          color = Color.White,
        )

        AnimatedVisibility(visible = !hasApiKey && !isDebugMode) {
          Surface(
            onClick = onNavigateToSettings,
            shape = MaterialTheme.shapes.small,
            color = Color.White.copy(alpha = 0.12f),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = strings.tapToAddApiKey,
                tint = Color(0xFFFBBF24),
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = strings.tapToAddApiKey,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFFDE68A),
              )
            }
          }
        }

        Button(
          onClick = onToggleAutomation,
          modifier = Modifier.fillMaxWidth().height(56.dp).testTag("start_stop_button"),
          shape = MaterialTheme.shapes.medium,
          colors =
            ButtonDefaults.buttonColors(
              containerColor =
                if (runtimeState.isRunning) {
                  MaterialTheme.colorScheme.error
                } else {
                  MaterialTheme.colorScheme.primary
                },
              contentColor = Color.White,
            ),
        ) {
          Icon(
            imageVector =
              if (runtimeState.isRunning) Icons.Default.Stop else Icons.Default.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(24.dp),
          )
          Spacer(Modifier.width(8.dp))
          Text(
            text =
              when {
                runtimeState.isRunning -> strings.stopAutomation
                isDebugMode -> strings.startDebugInspector
                else -> strings.startAutomation
              },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }

        OutlinedButton(
          onClick = onOpenLinkedIn,
          modifier =
            Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("open_linkedin_button"),
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(8.dp))
          Text(
            text =
              if (isLinkedInInstalled) strings.openLinkedInFeed else strings.linkedInNotInstalled,
            style = MaterialTheme.typography.labelLarge,
          )
        }
      }
    }
  }
}

@Composable
private fun DailyQuotaCard(
  strings: AppStrings,
  accountLabel: String,
  todayDoneCount: Int,
  dailyLimit: Int,
  stats: TodayStats,
) {
  val safeLimit = dailyLimit.coerceAtLeast(1)
  val progress = (todayDoneCount.toFloat() / safeLimit.toFloat()).coerceIn(0f, 1f)

  Card(
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
      ) {
        Column {
          Text(
            text = "${strings.todaysActivity} • $accountLabel",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = strings.postsTodayFormat.format(todayDoneCount, dailyLimit),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.testTag("today_counter_text"),
          )
        }
        Text(
          text = "${(progress * 100).toInt()}%",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
        )
      }

      LinearProgressIndicator(
        progress = { progress },
        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
        color =
          if (todayDoneCount >= dailyLimit) {
            MaterialTheme.colorScheme.tertiary
          } else {
            MaterialTheme.colorScheme.primary
          },
        trackColor = MaterialTheme.colorScheme.surfaceVariant,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        StatPill(
          label = strings.done,
          value = stats.doneCount.toString(),
          containerColor = MaterialTheme.colorScheme.secondaryContainer,
          contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
          modifier = Modifier.weight(1f),
        )
        StatPill(
          label = strings.skipped,
          value = stats.skippedCount.toString(),
          containerColor = MaterialTheme.colorScheme.tertiaryContainer,
          contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
          modifier = Modifier.weight(1f),
        )
        StatPill(
          label = strings.errors,
          value = stats.errorCount.toString(),
          containerColor = MaterialTheme.colorScheme.errorContainer,
          contentColor = MaterialTheme.colorScheme.onErrorContainer,
          modifier = Modifier.weight(1f),
        )
      }
    }
  }
}

@Composable
private fun StatPill(
  label: String,
  value: String,
  containerColor: Color,
  contentColor: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = MaterialTheme.shapes.small,
    color = containerColor.copy(alpha = 0.7f),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.titleMedium,
        color = contentColor,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.bodySmall,
        color = contentColor.copy(alpha = 0.85f),
      )
    }
  }
}

@Composable
private fun DebugModeCard(
  strings: AppStrings,
  isDebugMode: Boolean,
  onToggleDebugMode: (Boolean) -> Unit,
) {
  Card(
    shape = MaterialTheme.shapes.medium,
    colors =
      CardDefaults.cardColors(
        containerColor =
          if (isDebugMode) {
            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
          } else {
            MaterialTheme.colorScheme.surface
          },
      ),
    border =
      BorderStroke(
        1.dp,
        if (isDebugMode) {
          MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f)
        } else {
          MaterialTheme.colorScheme.outlineVariant
        },
      ),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color =
          if (isDebugMode) {
            MaterialTheme.colorScheme.tertiaryContainer
          } else {
            MaterialTheme.colorScheme.surfaceVariant
          },
        modifier = Modifier.size(42.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Default.BugReport,
            contentDescription = strings.debugModeTitle,
            tint =
              if (isDebugMode) {
                MaterialTheme.colorScheme.onTertiaryContainer
              } else {
                MaterialTheme.colorScheme.onSurfaceVariant
              },
          )
        }
      }

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = strings.debugModeTitle,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = strings.debugModeDesc,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Switch(
        checked = isDebugMode,
        onCheckedChange = onToggleDebugMode,
        modifier = Modifier.testTag("debug_mode_switch"),
      )
    }
  }
}
