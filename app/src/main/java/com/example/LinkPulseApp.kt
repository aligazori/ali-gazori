package com.example

import android.app.Application
import com.example.data.local.AppDatabase
import com.example.data.preferences.SettingsRepository
import com.example.data.remote.GeminiCommentClient
import com.example.data.repository.EngagementRepository

class LinkPulseApp : Application() {
  lateinit var database: AppDatabase
    private set

  lateinit var settingsRepository: SettingsRepository
    private set

  lateinit var engagementRepository: EngagementRepository
    private set

  lateinit var geminiCommentClient: GeminiCommentClient
    private set

  override fun onCreate() {
    super.onCreate()
    database = AppDatabase.getInstance(this)
    settingsRepository = SettingsRepository(this)
    engagementRepository =
      EngagementRepository(
        processedPostDao = database.processedPostDao(),
        debugLogDao = database.debugLogDao(),
      )
    geminiCommentClient = GeminiCommentClient()
  }
}
