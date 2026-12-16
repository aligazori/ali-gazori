package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.DebugLog
import com.example.data.local.PostStatus
import com.example.data.local.ProcessedPost
import com.example.data.preferences.AccountIds
import com.example.ui.AppStrings
import com.example.ui.HistoryFilter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private sealed interface HistoryFeedItem {
  val sortTimestamp: Long
  val uniqueKey: String

  data class PostItem(val post: ProcessedPost) : HistoryFeedItem {
    override val sortTimestamp: Long = post.timestamp
    override val uniqueKey: String = "post_${post.id}"
  }

  data class DebugItem(val log: DebugLog) : HistoryFeedItem {
    override val sortTimestamp: Long = log.timestamp
    override val uniqueKey: String = "debug_${log.id}"
  }
}

@Composable
fun HistoryScreen(
  strings: AppStrings,
  posts: List<ProcessedPost>,
  debugLogs: List<DebugLog>,
  activeFilter: HistoryFilter,
  onSelectFilter: (HistoryFilter) -> Unit,
  onClearPosts: () -> Unit,
  onClearDebugLogs: () -> Unit,
  onShowFeedback: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val clipboardManager = LocalClipboardManager.current

  val filteredItems: List<HistoryFeedItem> =
    remember(posts, debugLogs, activeFilter) {
      when (activeFilter) {
        HistoryFilter.ALL ->
          (posts.map { HistoryFeedItem.PostItem(it) } +
            debugLogs.map { HistoryFeedItem.DebugItem(it) })
            .sortedByDescending { it.sortTimestamp }
        HistoryFilter.ACCOUNT_1 ->
          posts
            .filter { it.accountId == HistoryFilter.ACCOUNT_1.label }
            .map { HistoryFeedItem.PostItem(it) }
        HistoryFilter.ACCOUNT_2 ->
          posts
            .filter { it.accountId == HistoryFilter.ACCOUNT_2.label }
            .map { HistoryFeedItem.PostItem(it) }
        HistoryFilter.DEBUG_LOGS -> debugLogs.map { HistoryFeedItem.DebugItem(it) }
      }
    }

  Column(
    modifier = modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(modifier = Modifier.widthIn(max = 720.dp).fillMaxSize()) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = strings.historyTitle,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = strings.historySubtitleFormat.format(posts.size, debugLogs.size),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          if (debugLogs.isNotEmpty()) {
            OutlinedButton(
              onClick = {
                val latest = debugLogs.first()
                clipboardManager.setText(AnnotatedString(formatDebugLogForClipboard(latest)))
                onShowFeedback(strings.copiedLatestDebug)
              },
              modifier = Modifier.heightIn(min = 48.dp).testTag("copy_latest_debug_button"),
            ) {
              Icon(
                imageVector = Icons.Default.ContentCopy,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text(strings.copyDebugLog)
            }
          }

          if (filteredItems.isNotEmpty()) {
            IconButton(
              onClick = {
                if (activeFilter == HistoryFilter.DEBUG_LOGS) {
                  onClearDebugLogs()
                  onShowFeedback(strings.debugLogsCleared)
                } else {
                  onClearPosts()
                  if (activeFilter == HistoryFilter.ALL) onClearDebugLogs()
                  onShowFeedback(strings.historyCleared)
                }
              },
              modifier = Modifier.testTag("clear_logs_button"),
            ) {
              Icon(
                imageVector = Icons.Default.DeleteSweep,
                contentDescription = strings.clearLogsContentDesc,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      Spacer(Modifier.height(10.dp))

      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        HistoryFilter.entries.forEach { filter ->
          val baseLabel =
            when (filter) {
              HistoryFilter.ALL -> strings.filterAll
              HistoryFilter.ACCOUNT_1 -> strings.account1
              HistoryFilter.ACCOUNT_2 -> strings.account2
              HistoryFilter.DEBUG_LOGS -> strings.filterDebugLogs
            }
          FilterChip(
            selected = activeFilter == filter,
            onClick = { onSelectFilter(filter) },
            modifier = Modifier.heightIn(min = 48.dp).testTag("filter_${filter.name.lowercase()}"),
            label = {
              val suffix =
                if (filter == HistoryFilter.DEBUG_LOGS && debugLogs.isNotEmpty()) {
                  " (${debugLogs.size})"
                } else {
                  ""
                }
              Text("$baseLabel$suffix")
            },
          )
        }
      }

      Spacer(Modifier.height(10.dp))

      if (filteredItems.isEmpty()) {
        EmptyHistoryView(strings = strings, filter = activeFilter)
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize().testTag("history_list"),
          contentPadding = PaddingValues(bottom = 16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          items(items = filteredItems, key = { it.uniqueKey }) { item ->
            when (item) {
              is HistoryFeedItem.PostItem ->
                ProcessedPostCard(strings = strings, post = item.post)
              is HistoryFeedItem.DebugItem ->
                DebugLogCard(
                  strings = strings,
                  log = item.log,
                  onCopy = {
                    clipboardManager.setText(AnnotatedString(formatDebugLogForClipboard(item.log)))
                    onShowFeedback(strings.copiedDebugItemFormat.format(item.log.id))
                  },
                )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ProcessedPostCard(strings: AppStrings, post: ProcessedPost) {
  val statusColors =
    when (post.status) {
      PostStatus.DONE ->
        MaterialTheme.colorScheme.secondaryContainer to
          MaterialTheme.colorScheme.onSecondaryContainer
      PostStatus.SKIPPED ->
        MaterialTheme.colorScheme.tertiaryContainer to
          MaterialTheme.colorScheme.onTertiaryContainer
      else ->
        MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
    }
  val accountDisplay =
    if (post.accountId == AccountIds.ACCOUNT_1) strings.account1 else strings.account2

  Card(
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = post.authorName,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "$accountDisplay • ${formatTimestamp(post.timestamp)} • #${post.postHash.take(8)}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (post.liked) {
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = MaterialTheme.colorScheme.primaryContainer,
            ) {
              Icon(
                imageVector = Icons.Default.ThumbUp,
                contentDescription = "Liked",
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(6.dp).size(14.dp),
              )
            }
          }
          Surface(
            shape = RoundedCornerShape(6.dp),
            color = statusColors.first,
          ) {
            Text(
              text = post.status,
              style = MaterialTheme.typography.labelMedium,
              color = statusColors.second,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
        }
      }

      if (post.captionPreview.isNotBlank()) {
        Text(
          text = post.captionPreview,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }

      if (post.commentText.isNotBlank()) {
        Surface(
          shape = MaterialTheme.shapes.small,
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = post.commentText,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(10.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun DebugLogCard(
  strings: AppStrings,
  log: DebugLog,
  onCopy: () -> Unit,
) {
  var expanded by remember { mutableStateOf(false) }
  val accountDisplay =
    if (log.accountId == AccountIds.ACCOUNT_1) strings.account1 else strings.account2

  Card(
    shape = MaterialTheme.shapes.medium,
    colors =
      CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.28f),
      ),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Default.BugReport,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.size(20.dp),
          )
          Column {
            Text(
              text = strings.uiInspectorNodesFormat.format(log.nodeCount),
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "$accountDisplay • ${formatTimestamp(log.timestamp)}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        Button(
          onClick = onCopy,
          modifier = Modifier.heightIn(min = 48.dp).testTag("copy_debug_log_button"),
        ) {
          Icon(
            imageVector = Icons.Default.ContentCopy,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text(strings.copyDebugLog)
        }
      }

      Text(
        text = log.summary,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      // Keep UI tree dump LTR monospace even when app is in Persian RTL
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Surface(
          shape = MaterialTheme.shapes.small,
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(10.dp)) {
            val previewText =
              if (expanded) log.treeDump else log.treeDump.lines().take(10).joinToString("\n")
            Box(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
              Text(
                text = previewText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
            if (log.treeDump.lines().size > 10) {
              TextButton(
                onClick = { expanded = !expanded },
                modifier = Modifier.align(Alignment.End).heightIn(min = 48.dp),
              ) {
                Icon(
                  imageVector =
                    if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(if (expanded) strings.collapseTree else strings.showFullTree)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun EmptyHistoryView(strings: AppStrings, filter: HistoryFilter) {
  Column(
    modifier = Modifier.fillMaxSize().padding(24.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Image(
      painter = painterResource(id = R.drawable.img_empty_logs_1797431002046),
      contentDescription = strings.noProcessedPostsTitle,
      contentScale = ContentScale.Crop,
      modifier =
        Modifier.widthIn(max = 260.dp)
          .fillMaxWidth(0.75f)
          .height(170.dp)
          .clip(MaterialTheme.shapes.large),
    )
    Spacer(Modifier.height(16.dp))
    Text(
      text =
        if (filter == HistoryFilter.DEBUG_LOGS) {
          strings.noDebugCapturesTitle
        } else {
          strings.noProcessedPostsTitle
        },
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.onBackground,
      textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(6.dp))
    Text(
      text =
        if (filter == HistoryFilter.DEBUG_LOGS) {
          strings.noDebugCapturesTip
        } else {
          strings.noProcessedPostsTip
        },
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
    )
  }
}

private fun formatTimestamp(millis: Long): String {
  val formatter = SimpleDateFormat("MMM d, HH:mm:ss", Locale.getDefault())
  return formatter.format(Date(millis))
}

private fun formatDebugLogForClipboard(log: DebugLog): String {
  return buildString {
    appendLine("=== LinkPulse UI Inspector Capture ===")
    appendLine("Account: ${log.accountId}")
    appendLine("Package: ${log.packageName}")
    appendLine("Timestamp: ${formatTimestamp(log.timestamp)}")
    appendLine("Nodes: ${log.nodeCount}")
    appendLine("Summary: ${log.summary}")
    appendLine("--------------------------------------")
    appendLine(log.treeDump)
  }
}
