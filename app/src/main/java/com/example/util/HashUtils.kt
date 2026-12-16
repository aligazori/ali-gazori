package com.example.util

import java.security.MessageDigest

object HashUtils {
  fun computePostHash(authorName: String, caption: String): String {
    val cleanAuthor = authorName.trim().replace(Regex("\\s+"), " ")
    val cleanCaptionPrefix = caption.trim().replace(Regex("\\s+"), " ").take(100)
    val payload = "$cleanAuthor\n$cleanCaptionPrefix"
    val bytes = MessageDigest.getInstance("SHA-256").digest(payload.toByteArray(Charsets.UTF_8))
    return bytes.joinToString("") { "%02x".format(it) }
  }
}
