package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

object PostStatus {
  const val DONE = "DONE"
  const val SKIPPED = "SKIPPED"
  const val ERROR = "ERROR"
}

@Entity(
  tableName = "processed_posts",
  indices = [Index(value = ["accountId", "postHash"], unique = true)],
)
data class ProcessedPost(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val accountId: String,
  val postHash: String,
  val authorName: String,
  val captionPreview: String,
  val liked: Boolean,
  val commentText: String,
  val status: String,
  val timestamp: Long = System.currentTimeMillis(),
)
