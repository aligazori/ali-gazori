package com.example.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Bundle
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.example.LinkPulseApp
import com.example.data.local.DebugLog
import com.example.data.local.PostStatus
import com.example.data.local.ProcessedPost
import com.example.util.HashUtils
import kotlin.random.Random
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class LinkedInAutomationService : AccessibilityService() {

  companion object {
    const val LINKEDIN_PACKAGE = "com.linkedin.android"
    private const val DEBUG_CAPTURE_DEBOUNCE_MS = 4000L
    private const val SCROLL_SETTLE_MS = 1800L
  }

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
  private var activeProcessingJob: Job? = null
  private var lastDebugCaptureTime = 0L
  private var lastDebugDumpHash = ""

  private val app: LinkPulseApp
    get() = application as LinkPulseApp

  override fun onServiceConnected() {
    super.onServiceConnected()
    AutomationStateHolder.setServiceConnected(true)

    // Cancel any in-flight delay/interaction immediately if user presses Stop
    serviceScope.launch {
      AutomationStateHolder.state
        .map { it.isRunning }
        .distinctUntilChanged()
        .collect { running ->
          if (!running) {
            activeProcessingJob?.cancel()
            activeProcessingJob = null
          }
        }
    }
  }

  override fun onAccessibilityEvent(event: AccessibilityEvent?) {
    if (event == null) return
    val pkg = event.packageName?.toString() ?: return
    if (pkg != LINKEDIN_PACKAGE) return

    val runtimeState = AutomationStateHolder.state.value
    if (!runtimeState.isRunning) return

    // Avoid overlapping processing loops
    if (activeProcessingJob?.isActive == true) return

    activeProcessingJob =
      serviceScope.launch {
        try {
          processLinkedInScreen()
        } catch (_: CancellationException) {
          // Normal cancellation when user stops automation
        } catch (t: Throwable) {
          AutomationStateHolder.updatePhase(
            phase = AutomationPhase.ERROR,
            message = "Recovered from UI error: ${t.message ?: "Unknown"}",
            keepRunning = true,
          )
        }
      }
  }

  override fun onInterrupt() {
    activeProcessingJob?.cancel()
    AutomationStateHolder.updatePhase(
      phase = AutomationPhase.STOPPED,
      message = "Accessibility service interrupted",
      keepRunning = false,
    )
  }

  override fun onDestroy() {
    super.onDestroy()
    AutomationStateHolder.setServiceConnected(false)
    AutomationStateHolder.setRunning(false)
    serviceScope.cancel()
  }

  private suspend fun processLinkedInScreen() {
    val settings = app.settingsRepository.getCurrentSettings()

    // 1. Built-in Debug / UI Inspector Mode
    if (settings.isDebugMode) {
      val now = System.currentTimeMillis()
      if (now - lastDebugCaptureTime < DEBUG_CAPTURE_DEBOUNCE_MS) return

      val root = rootInActiveWindow ?: return
      val capture = LinkedInUiParser.captureUiTree(root, LINKEDIN_PACKAGE)
      if (capture.nodeCount == 0) return

      val dumpHash = HashUtils.computePostHash(settings.selectedAccount, capture.dump.take(300))
      if (dumpHash == lastDebugDumpHash && now - lastDebugCaptureTime < 10_000L) return

      lastDebugCaptureTime = now
      lastDebugDumpHash = dumpHash

      app.engagementRepository.saveDebugLog(
        DebugLog(
          accountId = settings.selectedAccount,
          packageName = LINKEDIN_PACKAGE,
          nodeCount = capture.nodeCount,
          summary = capture.summary,
          treeDump = capture.dump,
          timestamp = now,
        )
      )
      AutomationStateHolder.updatePhase(
        phase = AutomationPhase.DEBUG_INSPECTING,
        message = "Debug Inspector saved ${capture.nodeCount} nodes to History/Logs",
        keepRunning = true,
      )
      return
    }

    // 2. Enforce daily action limit for active account
    val todayCount = app.engagementRepository.getTodayDoneCount(settings.selectedAccount)
    if (todayCount >= settings.dailyActionLimit) {
      AutomationStateHolder.updatePhase(
        phase = AutomationPhase.LIMIT_REACHED,
        message =
          "Daily limit reached ($todayCount / ${settings.dailyActionLimit}) for ${settings.selectedAccount}. Automation paused.",
        keepRunning = false,
      )
      return
    }

    // 3. Validate Gemini API key before attempting engagement
    if (settings.geminiApiKey.isBlank()) {
      AutomationStateHolder.updatePhase(
        phase = AutomationPhase.ERROR,
        message = "Gemini API key missing. Add your key in Settings to start.",
        keepRunning = false,
      )
      return
    }

    // 4. Read visible LinkedIn feed posts
    val root = rootInActiveWindow
    if (root == null) {
      AutomationStateHolder.updatePhase(
        phase = AutomationPhase.MONITORING,
        message = "Waiting for LinkedIn window...",
        keepRunning = true,
      )
      return
    }

    val posts = LinkedInUiParser.extractVisiblePosts(root)
    if (posts.isEmpty()) {
      AutomationStateHolder.updatePhase(
        phase = AutomationPhase.MONITORING,
        message = "Scanning feed for posts...",
        keepRunning = true,
      )
      performHumanScroll(root)
      delay(SCROLL_SETTLE_MS)
      return
    }

    // 5. Find first unprocessed post for the selected account
    var targetPost: ExtractedFeedPost? = null
    var targetHash = ""

    for (candidate in posts) {
      val hash = HashUtils.computePostHash(candidate.authorName, candidate.captionText)
      val alreadyProcessed =
        app.engagementRepository.isPostProcessed(settings.selectedAccount, hash)
      if (!alreadyProcessed) {
        targetPost = candidate
        targetHash = hash
        break
      }
    }

    if (targetPost == null) {
      AutomationStateHolder.updatePhase(
        phase = AutomationPhase.MONITORING,
        message = "Visible posts already processed for ${settings.selectedAccount} — scrolling...",
        keepRunning = true,
      )
      performHumanScroll(root)
      delay(SCROLL_SETTLE_MS)
      return
    }

    // 6. Generate context-aware comment via Gemini API
    AutomationStateHolder.updatePhase(
      phase = AutomationPhase.GENERATING_COMMENT,
      message = "Drafting comment for ${targetPost.authorName}...",
      activeAuthor = targetPost.authorName,
      keepRunning = true,
    )

    val commentResult =
      app.geminiCommentClient.generateComment(
        apiKey = settings.geminiApiKey,
        authorName = targetPost.authorName,
        postCaption = targetPost.captionText,
        customInstructions = settings.customTonePrompt,
      )

    val generatedComment =
      commentResult.getOrElse { err ->
        app.engagementRepository.saveProcessedPost(
          ProcessedPost(
            accountId = settings.selectedAccount,
            postHash = targetHash,
            authorName = targetPost.authorName,
            captionPreview = targetPost.captionText.take(140),
            liked = false,
            commentText = "Gemini error: ${err.message ?: "Request failed"}",
            status = PostStatus.ERROR,
          )
        )
        AutomationStateHolder.updatePhase(
          phase = AutomationPhase.ERROR,
          message = "Gemini error: ${err.message ?: "Request failed"}",
          keepRunning = true,
        )
        delay(2500L)
        performHumanScroll(rootInActiveWindow)
        delay(SCROLL_SETTLE_MS)
        return
      }

    // 7. Randomized human-like delay with live countdown
    val minSec = settings.minDelaySeconds.coerceAtLeast(5)
    val maxSec = settings.maxDelaySeconds.coerceAtLeast(minSec)
    val delaySeconds =
      if (minSec == maxSec) minSec else Random.nextInt(minSec, maxSec + 1)

    for (remaining in delaySeconds downTo 1) {
      if (!AutomationStateHolder.state.value.isRunning) return
      AutomationStateHolder.updatePhase(
        phase = AutomationPhase.HUMAN_DELAY,
        message = "Human delay before engaging ${targetPost.authorName}",
        countdownSeconds = remaining,
        activeAuthor = targetPost.authorName,
        keepRunning = true,
      )
      delay(1000L)
    }

    if (!AutomationStateHolder.state.value.isRunning) return

    // 8. Re-acquire fresh AccessibilityNodeInfo after the delay
    val freshRoot = rootInActiveWindow
    val freshPost =
      freshRoot?.let {
        LinkedInUiParser.extractVisiblePosts(it).firstOrNull { post ->
          HashUtils.computePostHash(post.authorName, post.captionText) == targetHash
        }
      }

    if (freshPost == null) {
      app.engagementRepository.saveProcessedPost(
        ProcessedPost(
          accountId = settings.selectedAccount,
          postHash = targetHash,
          authorName = targetPost.authorName,
          captionPreview = targetPost.captionText.take(140),
          liked = false,
          commentText = "Post scrolled off screen before engagement",
          status = PostStatus.SKIPPED,
        )
      )
      AutomationStateHolder.updatePhase(
        phase = AutomationPhase.MONITORING,
        message = "Post moved off screen — skipped cleanly",
        keepRunning = true,
      )
      return
    }

    // 9. Click Like & Post Comment gracefully
    AutomationStateHolder.updatePhase(
      phase = AutomationPhase.ENGAGING,
      message = "Liking & commenting on ${freshPost.authorName}'s post...",
      activeAuthor = freshPost.authorName,
      keepRunning = true,
    )

    var liked = freshPost.isAlreadyLiked
    if (!liked && freshPost.likeButton != null) {
      liked = clickNode(freshPost.likeButton)
      delay(Random.nextLong(1100L, 1900L))
    }

    val commentButton = freshPost.commentButton
    if (commentButton == null || !clickNode(commentButton)) {
      app.engagementRepository.saveProcessedPost(
        ProcessedPost(
          accountId = settings.selectedAccount,
          postHash = targetHash,
          authorName = freshPost.authorName,
          captionPreview = freshPost.captionText.take(140),
          liked = liked,
          commentText = "Comment button unavailable for this post",
          status = PostStatus.ERROR,
        )
      )
      performHumanScroll(rootInActiveWindow)
      delay(SCROLL_SETTLE_MS)
      return
    }

    // Wait for LinkedIn's comment sheet / composer to open
    delay(Random.nextLong(1600L, 2400L))

    val composerRoot = rootInActiveWindow
    val inputNode = LinkedInUiParser.findCommentInputNode(composerRoot)
    if (inputNode == null) {
      app.engagementRepository.saveProcessedPost(
        ProcessedPost(
          accountId = settings.selectedAccount,
          postHash = targetHash,
          authorName = freshPost.authorName,
          captionPreview = freshPost.captionText.take(140),
          liked = liked,
          commentText = "Comment input field not found",
          status = PostStatus.ERROR,
        )
      )
      performGlobalAction(GLOBAL_ACTION_BACK)
      delay(1200L)
      performHumanScroll(rootInActiveWindow)
      delay(SCROLL_SETTLE_MS)
      return
    }

    val setTextArgs =
      Bundle().apply {
        putCharSequence(
          AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,
          generatedComment,
        )
      }
    inputNode.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
    val textSet = inputNode.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, setTextArgs)
    delay(Random.nextLong(1100L, 1800L))

    val submitRoot = rootInActiveWindow
    val submitBtn = LinkedInUiParser.findPostCommentSubmitButton(submitRoot)
    val submitted = textSet && submitBtn != null && clickNode(submitBtn)

    if (!submitted) {
      app.engagementRepository.saveProcessedPost(
        ProcessedPost(
          accountId = settings.selectedAccount,
          postHash = targetHash,
          authorName = freshPost.authorName,
          captionPreview = freshPost.captionText.take(140),
          liked = liked,
          commentText = "Failed to locate Post button ($generatedComment)",
          status = PostStatus.ERROR,
        )
      )
      performGlobalAction(GLOBAL_ACTION_BACK)
      delay(1200L)
      performHumanScroll(rootInActiveWindow)
      delay(SCROLL_SETTLE_MS)
      return
    }

    // 10. Persist successful engagement
    app.engagementRepository.saveProcessedPost(
      ProcessedPost(
        accountId = settings.selectedAccount,
        postHash = targetHash,
        authorName = freshPost.authorName,
        captionPreview = freshPost.captionText.take(140),
        liked = liked,
        commentText = generatedComment,
        status = PostStatus.DONE,
      )
    )

    val updatedTodayCount = app.engagementRepository.getTodayDoneCount(settings.selectedAccount)
    if (updatedTodayCount >= settings.dailyActionLimit) {
      AutomationStateHolder.updatePhase(
        phase = AutomationPhase.LIMIT_REACHED,
        message =
          "Daily limit reached ($updatedTodayCount / ${settings.dailyActionLimit}) for ${settings.selectedAccount}. Automation paused.",
        keepRunning = false,
      )
      return
    }

    delay(Random.nextLong(1500L, 2500L))
    // Dismiss comment sheet if still open over feed, then scroll to next post
    if (LinkedInUiParser.findCommentInputNode(rootInActiveWindow) != null) {
      performGlobalAction(GLOBAL_ACTION_BACK)
      delay(1000L)
    }
    performHumanScroll(rootInActiveWindow)
    delay(SCROLL_SETTLE_MS)
  }

  private fun clickNode(node: AccessibilityNodeInfo): Boolean {
    if (node.isClickable && node.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
      return true
    }
    var parent = node.parent
    var hops = 0
    while (parent != null && hops < 4) {
      if (parent.isClickable && parent.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
        return true
      }
      parent = parent.parent
      hops++
    }
    return false
  }

  private fun performHumanScroll(root: AccessibilityNodeInfo?) {
    val scrollable = LinkedInUiParser.findBestScrollableContainer(root)
    if (scrollable != null && scrollable.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)) {
      return
    }
    // Fallback swipe gesture
    val dm = resources.displayMetrics
    val startX = dm.widthPixels * 0.5f
    val startY = dm.heightPixels * 0.72f
    val endY = dm.heightPixels * 0.28f
    val path =
      Path().apply {
        moveTo(startX, startY)
        lineTo(startX + Random.nextInt(-18, 19), endY)
      }
    val gesture =
      GestureDescription.Builder()
        .addStroke(GestureDescription.StrokeDescription(path, 0L, Random.nextLong(380L, 540L)))
        .build()
    dispatchGesture(gesture, null, null)
  }
}
