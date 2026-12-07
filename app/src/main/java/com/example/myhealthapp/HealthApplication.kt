package com.example.myhealthapp

import android.app.Application
import com.example.myhealthapp.data.local.HealthDatabase
import com.example.myhealthapp.data.local.UserPreferencesStore
import com.example.myhealthapp.data.remote.GarminApiClient
import com.example.myhealthapp.data.remote.GeminiApiClient
import com.example.myhealthapp.data.remote.OpenAiCompatibleApiClient
import com.example.myhealthapp.data.repository.HealthRepository

class HealthApplication : Application() {

    lateinit var repository: HealthRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val database = HealthDatabase.getInstance(this)
        val preferencesStore = UserPreferencesStore(this)
        val geminiApiClient = GeminiApiClient()
        val garminApiClient = GarminApiClient()
        val openAiApiClient = OpenAiCompatibleApiClient()

        repository = HealthRepository(
            foodEntryDao = database.foodEntryDao(),
            customFoodDao = database.customFoodDao(),
            dailyAdviceDao = database.dailyAdviceDao(),
            dailyActivityDao = database.dailyActivityDao(),
            weeklyReportDao = database.weeklyReportDao(),
            preferencesStore = preferencesStore,
            geminiApiClient = geminiApiClient,
            garminApiClient = garminApiClient,
            openAiApiClient = openAiApiClient
        )
    }
}
