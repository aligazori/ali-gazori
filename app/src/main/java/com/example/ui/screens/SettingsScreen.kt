package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.preferences.AppSettings
import com.example.ui.AppLanguages
import com.example.ui.AppStrings
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
  strings: AppStrings,
  settings: AppSettings,
  apiTestStatus: String?,
  isTestingApi: Boolean,
  onSelectLanguage: (String) -> Unit,
  onSaveSettings: (String, Int, Int, Int, String) -> Unit,
  onTestApiKey: (String) -> Unit,
  onClearApiTestStatus: () -> Unit,
  onShowFeedback: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var apiKey by remember(settings.geminiApiKey) { mutableStateOf(settings.geminiApiKey) }
  var showKey by remember { mutableStateOf(false) }
  var dailyLimit by remember(settings.dailyActionLimit) { mutableIntStateOf(settings.dailyActionLimit) }
  var minDelay by remember(settings.minDelaySeconds) { mutableFloatStateOf(settings.minDelaySeconds.toFloat()) }
  var maxDelay by remember(settings.maxDelaySeconds) { mutableFloatStateOf(settings.maxDelaySeconds.toFloat()) }
  var tonePrompt by remember(settings.customTonePrompt) { mutableStateOf(settings.customTonePrompt) }

  LaunchedEffect(apiKey) {
    if (apiTestStatus != null) onClearApiTestStatus()
  }

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(
      modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Column {
        Text(
          text = strings.settingsTitle,
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
          text = strings.settingsSubtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      // App Language Selector Card
      Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Default.Language,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = strings.languageSectionTitle,
              style = MaterialTheme.typography.titleMedium,
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            FilterChip(
              selected = settings.appLanguage == AppLanguages.EN,
              onClick = { onSelectLanguage(AppLanguages.EN) },
              modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("lang_en_chip"),
              label = { Text(strings.languageEnglish) },
            )
            FilterChip(
              selected = settings.appLanguage == AppLanguages.FA,
              onClick = { onSelectLanguage(AppLanguages.FA) },
              modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("lang_fa_chip"),
              label = { Text(strings.languagePersian) },
            )
          }
        }
      }

      // Gemini API Key Card
      Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Default.Key,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = strings.geminiApiKeyTitle,
              style = MaterialTheme.typography.titleMedium,
            )
          }

          OutlinedTextField(
            value = apiKey,
            onValueChange = { apiKey = it },
            label = { Text(strings.apiKeyLabel) },
            placeholder = { Text("AIza...") },
            singleLine = true,
            visualTransformation =
              if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
              IconButton(onClick = { showKey = !showKey }) {
                Icon(
                  imageVector =
                    if (showKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                  contentDescription = if (showKey) strings.hideApiKey else strings.showApiKey,
                )
              }
            },
            modifier = Modifier.fillMaxWidth().testTag("api_key_input"),
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            OutlinedButton(
              onClick = { onTestApiKey(apiKey) },
              enabled = !isTestingApi && apiKey.isNotBlank(),
              modifier = Modifier.heightIn(min = 48.dp).testTag("test_api_key_button"),
            ) {
              if (isTestingApi) {
                CircularProgressIndicator(
                  modifier = Modifier.size(16.dp),
                  strokeWidth = 2.dp,
                )
                Spacer(Modifier.width(8.dp))
              }
              Text(if (isTestingApi) strings.testing else strings.testApiKey)
            }

            Text(
              text = "gemini-2.5-flash",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          AnimatedVisibility(visible = apiTestStatus != null) {
            val isOk = apiTestStatus?.startsWith("OK:") == true
            Surface(
              shape = MaterialTheme.shapes.small,
              color =
                if (isOk) {
                  MaterialTheme.colorScheme.secondaryContainer
                } else {
                  MaterialTheme.colorScheme.errorContainer
                },
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = apiTestStatus.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color =
                  if (isOk) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                  } else {
                    MaterialTheme.colorScheme.onErrorContainer
                  },
                modifier = Modifier.padding(10.dp),
              )
            }
          }
        }
      }

      // Daily Limit & Human-like Delay Card
      Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Default.Schedule,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = strings.rateLimitsTitle,
              style = MaterialTheme.typography.titleMedium,
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = strings.dailyActionLimitTitle,
                style = MaterialTheme.typography.titleSmall,
              )
              Text(
                text = strings.dailyActionLimitDesc,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
              IconButton(
                onClick = { if (dailyLimit > 1) dailyLimit -= 1 },
                modifier = Modifier.testTag("daily_limit_minus"),
              ) {
                Icon(Icons.Default.Remove, contentDescription = strings.decreaseDailyLimit)
              }
              Text(
                text = dailyLimit.toString(),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 8.dp),
              )
              IconButton(
                onClick = { if (dailyLimit < 100) dailyLimit += 1 },
                modifier = Modifier.testTag("daily_limit_plus"),
              ) {
                Icon(Icons.Default.Add, contentDescription = strings.increaseDailyLimit)
              }
            }
          }

          Slider(
            value = dailyLimit.toFloat(),
            onValueChange = { dailyLimit = it.roundToInt().coerceIn(1, 100) },
            valueRange = 1f..50f,
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = strings.randomizedDelayRange,
              style = MaterialTheme.typography.titleSmall,
            )
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = MaterialTheme.colorScheme.primaryContainer,
            ) {
              Text(
                text =
                  "${minDelay.roundToInt()}${strings.secondsUnit} – ${maxDelay.roundToInt()}${strings.secondsUnit}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
          }

          RangeSlider(
            value = minDelay..maxDelay,
            onValueChange = { range ->
              val start = range.start.roundToInt().coerceIn(10, 230)
              val end = range.endInclusive.roundToInt().coerceIn(start + 5, 240)
              minDelay = start.toFloat()
              maxDelay = end.toFloat()
            },
            valueRange = 10f..240f,
            modifier = Modifier.testTag("delay_range_slider"),
          )
        }
      }

      // Custom Tone / Prompt Card
      Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Default.Tune,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = strings.toneSectionTitle,
              style = MaterialTheme.typography.titleMedium,
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            AssistChip(
              onClick = { tonePrompt = AppSettings.DEFAULT_TONE_PROMPT },
              label = { Text(strings.presetDefault) },
              modifier = Modifier.heightIn(min = 48.dp),
            )
            AssistChip(
              onClick = { tonePrompt = strings.presetExecutivePrompt },
              label = { Text(strings.presetExecutive) },
              modifier = Modifier.heightIn(min = 48.dp),
            )
            AssistChip(
              onClick = { tonePrompt = strings.presetQuestionPrompt },
              label = { Text(strings.presetQuestion) },
              modifier = Modifier.heightIn(min = 48.dp),
            )
          }

          OutlinedTextField(
            value = tonePrompt,
            onValueChange = { tonePrompt = it },
            label = { Text(strings.systemPromptLabel) },
            minLines = 4,
            maxLines = 7,
            modifier = Modifier.fillMaxWidth().testTag("tone_prompt_input"),
          )
        }
      }

      Button(
        onClick = {
          onSaveSettings(
            apiKey,
            dailyLimit,
            minDelay.roundToInt(),
            maxDelay.roundToInt(),
            tonePrompt,
          )
          onShowFeedback(strings.settingsSaved)
        },
        modifier = Modifier.fillMaxWidth().height(54.dp).testTag("save_settings_button"),
        shape = MaterialTheme.shapes.medium,
      ) {
        Icon(
          imageVector = Icons.Default.Check,
          contentDescription = null,
          modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
          text = strings.saveConfiguration,
          style = MaterialTheme.typography.titleMedium,
        )
      }

      Spacer(Modifier.height(12.dp))
    }
  }
}
