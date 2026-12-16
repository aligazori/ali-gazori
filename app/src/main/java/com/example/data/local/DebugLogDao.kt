package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DebugLogDao {
  @Query("SELECT * FROM debug_logs ORDER BY timestamp DESC")
  fun observeAllLogs(): Flow<List<DebugLog>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(log: DebugLog)

  @Query("DELETE FROM debug_logs WHERE id = :id")
  suspend fun deleteById(id: Long)

  @Query("DELETE FROM debug_logs")
  suspend fun clearAll()
}
