package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "debug_logs")
data class DebugLog(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val accountId: String,
  val packageName: String,
  val nodeCount: Int,
  val summary: String,
  val treeDump: String,
  val timestamp: Long = System.currentTimeMillis(),
)
