package com.example.service

import android.graphics.Rect
import android.view.accessibility.AccessibilityNodeInfo

data class ExtractedFeedPost(
  val authorName: String,
  val captionText: String,
  val likeButton: AccessibilityNodeInfo?,
  val isAlreadyLiked: Boolean,
  val commentButton: AccessibilityNodeInfo?,
  val bounds: Rect,
)

data class UiTreeCaptureResult(
  val nodeCount: Int,
  val summary: String,
  val dump: String,
)

object LinkedInUiParser {

  private const val MAX_DEBUG_DEPTH = 28
  private const val MAX_DEBUG_NODES = 600

  fun captureUiTree(root: AccessibilityNodeInfo?, packageName: String): UiTreeCaptureResult {
    if (root == null) {
      return UiTreeCaptureResult(
        nodeCount = 0,
        summary = "No active window root available",
        dump = "No active AccessibilityNodeInfo root available for $packageName.",
      )
    }

    val sb = StringBuilder()
    var count = 0
    val detectedButtons = mutableListOf<String>()

    fun traverse(node: AccessibilityNodeInfo?, depth: Int) {
      if (node == null || depth > MAX_DEBUG_DEPTH || count >= MAX_DEBUG_NODES) return
      count++

      val bounds = Rect()
      node.getBoundsInScreen(bounds)
      val indent = "  ".repeat(depth)
      val cls = node.className?.toString()?.substringAfterLast('.') ?: "Unknown"
      val viewId = node.viewIdResourceName ?: "-"
      val text = node.text?.toString()?.replace("\n", "\\n")?.take(160)
      val desc = node.contentDescription?.toString()?.replace("\n", "\\n")?.take(160)

      val flags = buildList {
        if (node.isClickable) add("clickable")
        if (node.isScrollable) add("scrollable")
        if (node.isEditable) add("editable")
        if (node.isSelected) add("selected")
      }

      sb.append(indent)
        .append("[$cls]")
        .append(" id=$viewId")
        .append(
          " bounds=(${bounds.left},${bounds.top},${bounds.right},${bounds.bottom})"
        )
      if (!text.isNullOrBlank()) sb.append(" text=\"$text\"")
      if (!desc.isNullOrBlank()) sb.append(" desc=\"$desc\"")
      if (flags.isNotEmpty()) sb.append(" flags=${flags.joinToString(",")}")
      sb.append('\n')

      if (node.isClickable && (!text.isNullOrBlank() || !desc.isNullOrBlank())) {
        val label = (text ?: desc ?: "").take(28)
        if (detectedButtons.size < 6) detectedButtons.add(label)
      }

      for (i in 0 until node.childCount) {
        traverse(node.getChild(i), depth + 1)
      }
    }

    traverse(root, 0)

    val summary =
      if (detectedButtons.isEmpty()) {
        "Captured $count UI nodes in $packageName"
      } else {
        "Captured $count nodes • Clickables: ${detectedButtons.joinToString(", ")}"
      }

    return UiTreeCaptureResult(
      nodeCount = count,
      summary = summary,
      dump = sb.toString().trimEnd(),
    )
  }

  fun extractVisiblePosts(root: AccessibilityNodeInfo?): List<ExtractedFeedPost> {
    if (root == null) return emptyList()

    // Locate a scrollable feed list first (RecyclerView / ListView)
    val scrollableFeed = findBestScrollableContainer(root)
    val candidateContainers =
      if (scrollableFeed != null && scrollableFeed.childCount > 0) {
        (0 until scrollableFeed.childCount).mapNotNull { scrollableFeed.getChild(it) }
      } else {
        // Fallback: find enclosing card containers around "Like" / "Comment" buttons
        findContainersAroundSocialActions(root)
      }

    val results = mutableListOf<ExtractedFeedPost>()
    for (container in candidateContainers) {
      val parsed = parsePostContainer(container)
      if (parsed != null) {
        results.add(parsed)
      }
    }
    return results
  }

  fun findBestScrollableContainer(root: AccessibilityNodeInfo?): AccessibilityNodeInfo? {
    if (root == null) return null
    val queue = ArrayDeque<AccessibilityNodeInfo>()
    queue.add(root)
    var bestNode: AccessibilityNodeInfo? = null
    var bestArea = 0

    while (queue.isNotEmpty()) {
      val node = queue.removeFirst()
      if (node.isScrollable && node.childCount > 1) {
        val rect = Rect()
        node.getBoundsInScreen(rect)
        val area = rect.width().coerceAtLeast(0) * rect.height().coerceAtLeast(0)
        if (area > bestArea) {
          bestArea = area
          bestNode = node
        }
      }
      for (i in 0 until node.childCount) {
        node.getChild(i)?.let { queue.add(it) }
      }
    }
    return bestNode
  }

  fun findCommentInputNode(root: AccessibilityNodeInfo?): AccessibilityNodeInfo? {
    if (root == null) return null
    val allNodes = flattenNodes(root)
    return allNodes.firstOrNull { node ->
      node.isEditable ||
        node.className?.toString()?.contains("EditText", ignoreCase = true) == true ||
        node.viewIdResourceName?.contains("comment_edit", ignoreCase = true) == true ||
        node.viewIdResourceName?.contains("reply_box", ignoreCase = true) == true ||
        node.hintText?.toString()?.contains("comment", ignoreCase = true) == true
    }
  }

  fun findPostCommentSubmitButton(root: AccessibilityNodeInfo?): AccessibilityNodeInfo? {
    if (root == null) return null
    val allNodes = flattenNodes(root)
    // Prefer explicit resource IDs first, then "Post" / "Send" clickable button
    return allNodes.firstOrNull { node ->
      node.isClickable &&
        node.isEnabled &&
        (node.viewIdResourceName?.contains("post_button", ignoreCase = true) == true ||
          node.viewIdResourceName?.contains("comment_submit", ignoreCase = true) == true ||
          node.viewIdResourceName?.contains("send_button", ignoreCase = true) == true)
    }
      ?: allNodes.firstOrNull { node ->
        if (!node.isClickable || !node.isEnabled) return@firstOrNull false
        val label =
          (node.text?.toString() ?: node.contentDescription?.toString() ?: "").trim().lowercase()
        label == "post" ||
          label == "send" ||
          label == "comment" ||
          label == "reply" ||
          label == "ارسال" ||
          label == "پست" ||
          label == "ثبت" ||
          label == "پاسخ"
      }
  }

  private fun findContainersAroundSocialActions(
    root: AccessibilityNodeInfo
  ): List<AccessibilityNodeInfo> {
    val allNodes = flattenNodes(root)
    val commentButtons =
      allNodes.filter { node ->
        val desc = node.contentDescription?.toString()?.lowercase() ?: ""
        val txt = node.text?.toString()?.lowercase() ?: ""
        val id = node.viewIdResourceName?.lowercase() ?: ""
        (node.isClickable &&
          (txt == "comment" ||
            txt == "نظر" ||
            txt == "دیدگاه" ||
            desc.startsWith("comment") ||
            desc.startsWith("نظر"))) ||
          id.contains("social_actions_comment") ||
          id.contains("comment_button")
      }

    val containers = linkedSetOf<AccessibilityNodeInfo>()
    for (btn in commentButtons) {
      var parent = btn.parent
      var steps = 0
      while (parent != null && steps < 6) {
        val rect = Rect()
        parent.getBoundsInScreen(rect)
        if (rect.height() > 250 && rect.width() > 300) {
          containers.add(parent)
          break
        }
        parent = parent.parent
        steps++
      }
    }
    return containers.toList()
  }

  private fun parsePostContainer(container: AccessibilityNodeInfo): ExtractedFeedPost? {
    val rect = Rect()
    container.getBoundsInScreen(rect)
    if (rect.height() < 160 || rect.width() < 200) return null

    val nodes = flattenNodes(container)
    if (nodes.isEmpty()) return null

    // Ignore sponsored / promoted posts
    val isPromoted =
      nodes.any {
        val t = it.text?.toString()?.trim()?.lowercase()
        t == "promoted" || t == "sponsored" || t == "تبلیغ" || t == "اسپانسر"
      }
    if (isPromoted) return null

    val likeNode = findLikeButton(nodes)
    val commentNode = findCommentButton(nodes)
    if (likeNode == null && commentNode == null) return null

    val isAlreadyLiked = isLikeNodeAlreadyActive(likeNode)

    // Extract author name: look for LinkedIn actor view IDs or top-most medium text
    val authorFromId =
      nodes
        .firstOrNull { node ->
          val id = node.viewIdResourceName?.lowercase() ?: ""
          (id.contains("actor_name") ||
            id.contains("feed_actor") ||
            id.contains("actor_primary_text")) && !node.text.isNullOrBlank()
        }
        ?.text
        ?.toString()
        ?.trim()

    // Extract caption text: look for commentary view IDs or longest descriptive text block
    val captionFromId =
      nodes
        .firstOrNull { node ->
          val id = node.viewIdResourceName?.lowercase() ?: ""
          (id.contains("commentary") ||
            id.contains("feed_update_text") ||
            id.contains("update_text") ||
            id.contains("caption")) && !node.text.isNullOrBlank()
        }
        ?.text
        ?.toString()
        ?.trim()

    val textCandidates =
      nodes
        .mapNotNull { node ->
          val raw = node.text?.toString()?.trim() ?: return@mapNotNull null
          if (raw.isBlank() || isActionOrMetaText(raw)) return@mapNotNull null
          val nodeRect = Rect()
          node.getBoundsInScreen(nodeRect)
          Triple(raw, nodeRect.top, node)
        }
        .sortedBy { it.second }

    val caption =
      captionFromId
        ?: textCandidates
          .filter { (text, _, _) -> text.length >= 20 }
          .maxByOrNull { (text, _, _) -> text.length }
          ?.first
        ?: textCandidates.lastOrNull()?.first
        ?: ""

    val author =
      authorFromId
        ?: textCandidates
          .firstOrNull { (text, _, _) ->
            text != caption && text.length in 2..60 && !text.contains("\n")
          }
          ?.first
        ?: "LinkedIn Member"

    if (caption.length < 10) return null

    return ExtractedFeedPost(
      authorName = author,
      captionText = caption,
      likeButton = likeNode,
      isAlreadyLiked = isAlreadyLiked,
      commentButton = commentNode,
      bounds = rect,
    )
  }

  private fun findLikeButton(nodes: List<AccessibilityNodeInfo>): AccessibilityNodeInfo? {
    return nodes.firstOrNull { node ->
      val id = node.viewIdResourceName?.lowercase() ?: ""
      val txt = node.text?.toString()?.trim()?.lowercase() ?: ""
      val desc = node.contentDescription?.toString()?.trim()?.lowercase() ?: ""
      val matchesId =
        id.contains("social_actions_like") ||
          id.contains("like_button") ||
          id.contains("reaction_button")
      val matchesLabel =
        txt == "like" ||
          txt == "unlike" ||
          txt == "لایک" ||
          txt == "پسندیدن" ||
          desc.startsWith("like") ||
          desc.startsWith("react") ||
          desc.startsWith("unlike") ||
          desc.contains("like button") ||
          desc.contains("پسندیدن")
      (node.isClickable && (matchesId || matchesLabel)) || matchesId
    }
  }

  private fun isLikeNodeAlreadyActive(likeNode: AccessibilityNodeInfo?): Boolean {
    if (likeNode == null) return false
    if (likeNode.isSelected || likeNode.isChecked) return true
    val txt = likeNode.text?.toString()?.trim()?.lowercase() ?: ""
    val desc = likeNode.contentDescription?.toString()?.trim()?.lowercase() ?: ""
    return txt == "unlike" ||
      desc.startsWith("unlike") ||
      desc.contains("remove reaction") ||
      desc.contains("reacted") ||
      desc.contains("لغو واکنش")
  }

  private fun findCommentButton(nodes: List<AccessibilityNodeInfo>): AccessibilityNodeInfo? {
    return nodes.firstOrNull { node ->
      val id = node.viewIdResourceName?.lowercase() ?: ""
      val txt = node.text?.toString()?.trim()?.lowercase() ?: ""
      val desc = node.contentDescription?.toString()?.trim()?.lowercase() ?: ""
      val matchesId =
        id.contains("social_actions_comment") ||
          id.contains("comment_button") ||
          id.contains("feed_comment")
      val matchesLabel =
        txt == "comment" ||
          txt == "نظر" ||
          txt == "دیدگاه" ||
          desc == "comment" ||
          desc.startsWith("comment on") ||
          desc.startsWith("نظر")
      (node.isClickable && (matchesId || matchesLabel)) || matchesId
    }
  }

  private fun isActionOrMetaText(text: String): Boolean {
    val lower = text.lowercase()
    return lower in
      setOf(
        "like",
        "comment",
        "repost",
        "send",
        "share",
        "follow",
        "following",
        "connect",
        "see more",
        "...see more",
        "more",
        "promoted",
        "sponsored",
        "لایک",
        "پسندیدن",
        "نظر",
        "دیدگاه",
        "بازنشر",
        "ارسال",
        "دنبال کردن",
        "مشاهده بیشتر",
      ) ||
      Regex("^\\d+[smhdwmo]+\\s*•?.*").matches(lower) ||
      Regex("^\\d+\\s+(likes?|reactions?|comments?|reposts?)$").matches(lower)
  }

  private fun flattenNodes(root: AccessibilityNodeInfo): List<AccessibilityNodeInfo> {
    val list = mutableListOf<AccessibilityNodeInfo>()
    val queue = ArrayDeque<AccessibilityNodeInfo>()
    queue.add(root)
    while (queue.isNotEmpty() && list.size < MAX_DEBUG_NODES) {
      val current = queue.removeFirst()
      list.add(current)
      for (i in 0 until current.childCount) {
        current.getChild(i)?.let { queue.add(it) }
      }
    }
    return list
  }
}
