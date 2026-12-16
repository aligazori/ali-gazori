package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ProcessedPostDao {
  @Query("SELECT * FROM processed_posts ORDER BY timestamp DESC")
  fun observeAllPosts(): Flow<List<ProcessedPost>>

  @Query("SELECT * FROM processed_posts WHERE accountId = :accountId ORDER BY timestamp DESC")
  fun observePostsByAccount(accountId: String): Flow<List<ProcessedPost>>

  @Query(
    "SELECT COUNT(*) FROM processed_posts " +
      "WHERE accountId = :accountId AND status = 'DONE' AND timestamp >= :startOfDayMillis"
  )
  fun observeTodayDoneCount(accountId: String, startOfDayMillis: Long): Flow<Int>

  @Query(
    "SELECT COUNT(*) FROM processed_posts " +
      "WHERE accountId = :accountId AND status = 'DONE' AND timestamp >= :startOfDayMillis"
  )
  suspend fun getTodayDoneCount(accountId: String, startOfDayMillis: Long): Int

  @Query(
    "SELECT EXISTS(SELECT 1 FROM processed_posts WHERE accountId = :accountId AND postHash = :postHash)"
  )
  suspend fun existsForAccount(accountId: String, postHash: String): Boolean

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(post: ProcessedPost)

  @Query("DELETE FROM processed_posts")
  suspend fun clearAll()
}
