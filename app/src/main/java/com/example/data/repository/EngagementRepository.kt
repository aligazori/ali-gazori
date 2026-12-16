package com.example.data.repository

import com.example.data.local.DebugLog
import com.example.data.local.DebugLogDao
import com.example.data.local.ProcessedPost
import com.example.data.local.ProcessedPostDao
import java.util.Calendar
import kotlinx.coroutines.flow.Flow

class EngagementRepository(
  private val processedPostDao: ProcessedPostDao,
  private val debugLogDao: DebugLogDao,
) {
  fun observeAllPosts(): Flow<List<ProcessedPost>> = processedPostDao.observeAllPosts()

  fun observePostsByAccount(accountId: String): Flow<List<ProcessedPost>> =
    processedPostDao.observePostsByAccount(accountId)

  fun observeTodayDoneCount(accountId: String): Flow<Int> =
    processedPostDao.observeTodayDoneCount(accountId, startOfTodayMillis())

  suspend fun getTodayDoneCount(accountId: String): Int =
    processedPostDao.getTodayDoneCount(accountId, startOfTodayMillis())

  suspend fun isPostProcessed(accountId: String, postHash: String): Boolean =
    processedPostDao.existsForAccount(accountId, postHash)

  suspend fun saveProcessedPost(post: ProcessedPost) {
    processedPostDao.upsert(post)
  }

  suspend fun clearPosts() {
    processedPostDao.clearAll()
  }

  fun observeDebugLogs(): Flow<List<DebugLog>> = debugLogDao.observeAllLogs()

  suspend fun saveDebugLog(log: DebugLog) {
    debugLogDao.insert(log)
  }

  suspend fun deleteDebugLog(id: Long) {
    debugLogDao.deleteById(id)
  }

  suspend fun clearDebugLogs() {
    debugLogDao.clearAll()
  }

  private fun startOfTodayMillis(): Long {
    val calendar = Calendar.getInstance()
    calendar.set(Calendar.HOUR_OF_DAY, 0)
    calendar.set(Calendar.MINUTE, 0)
    calendar.set(Calendar.SECOND, 0)
    calendar.set(Calendar.MILLISECOND, 0)
    return calendar.timeInMillis
  }
}
