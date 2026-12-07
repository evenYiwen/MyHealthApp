package com.example.myhealthapp.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.myhealthapp.data.remote.AiProviderProtocol
import com.example.myhealthapp.data.remote.DEFAULT_OPENAI_BASE_URL
import com.example.myhealthapp.data.remote.DEFAULT_OPENAI_MODEL
import com.example.myhealthapp.data.remote.GarminApiClient
import com.example.myhealthapp.data.remote.GarminServerRegion
import com.example.myhealthapp.data.remote.GeminiApiClient
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.healthSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "health_user_preferences"
)

const val DEFAULT_GEMINI_MODEL = "gemini-3.8-flash-lite"

data class UserProfileSettings(
    val aiProviderProtocol: AiProviderProtocol = AiProviderProtocol.GEMINI_NATIVE,
    val geminiApiKey: String = "",
    val geminiModelName: String = DEFAULT_GEMINI_MODEL,
    val openAiBaseUrl: String = DEFAULT_OPENAI_BASE_URL,
    val openAiApiKey: String = "",
    val openAiModelName: String = DEFAULT_OPENAI_MODEL,
    val garminApiKey: String = "",
    val garminRegion: GarminServerRegion = GarminServerRegion.GLOBAL,
    val garminApiBaseUrl: String = GarminApiClient.GLOBAL_API_DOMAIN,
    val targetCalories: Int = 1800,
    val targetProteinGrams: Int = 120,
    val personalNote: String = "减脂期，希望控制精制碳水并保证优质蛋白摄入"
) {
    val hasActiveAiConfig: Boolean
        get() = when (aiProviderProtocol) {
            AiProviderProtocol.GEMINI_NATIVE -> geminiApiKey.isNotBlank()
            AiProviderProtocol.OPENAI_COMPATIBLE ->
                openAiApiKey.isNotBlank() && openAiBaseUrl.isNotBlank() && openAiModelName.isNotBlank()
        }

    val activeAiModelDisplayName: String
        get() = when (aiProviderProtocol) {
            AiProviderProtocol.GEMINI_NATIVE -> geminiModelName
            AiProviderProtocol.OPENAI_COMPATIBLE -> openAiModelName.ifBlank { DEFAULT_OPENAI_MODEL }
        }

    val targetCarbsGrams: Int
        get() {
            val remaining = (targetCalories - targetProteinGrams * 4).coerceAtLeast(300)
            return ((remaining * 0.55) / 4.0).toInt().coerceAtLeast(50)
        }

    val targetFatGrams: Int
        get() {
            val remaining = (targetCalories - targetProteinGrams * 4).coerceAtLeast(300)
            return ((remaining * 0.45) / 9.0).toInt().coerceAtLeast(25)
        }
}

data class CachedGarminToken(
    val accessToken: String,
    val expiresAtMillis: Long
) {
    fun isValid(nowMillis: Long = System.currentTimeMillis()): Boolean {
        return accessToken.isNotBlank() && nowMillis < expiresAtMillis
    }
}

class UserPreferencesStore(private val context: Context) {

    private object Keys {
        val AI_PROVIDER_PROTOCOL = stringPreferencesKey("ai_provider_protocol")
        val GEMINI_API_KEY = stringPreferencesKey("gemini_api_key")
        val GEMINI_MODEL_NAME = stringPreferencesKey("gemini_model_name")
        val OPENAI_BASE_URL = stringPreferencesKey("openai_base_url")
        val OPENAI_API_KEY = stringPreferencesKey("openai_api_key")
        val OPENAI_MODEL_NAME = stringPreferencesKey("openai_model_name")
        val GARMIN_API_KEY = stringPreferencesKey("garmin_api_key")
        val GARMIN_SERVER_REGION = stringPreferencesKey("garmin_server_region")
        val GARMIN_API_BASE_URL = stringPreferencesKey("garmin_api_base_url")
        val GARMIN_CACHED_TOKEN = stringPreferencesKey("garmin_cached_access_token")
        val GARMIN_TOKEN_EXPIRES_AT = longPreferencesKey("garmin_token_expires_at")
        val GARMIN_TOKEN_OWNER_KEY = stringPreferencesKey("garmin_token_owner_key")
        val GARMIN_TOKEN_BASE_URL = stringPreferencesKey("garmin_token_base_url")
        val TARGET_CALORIES = intPreferencesKey("target_calories")
        val TARGET_PROTEIN = intPreferencesKey("target_protein")
        val PERSONAL_NOTE = stringPreferencesKey("personal_note")
    }

    val settingsFlow: Flow<UserProfileSettings> = context.healthSettingsDataStore.data.map { prefs ->
        val resolvedRegion = GarminServerRegion.fromBaseUrlOrId(
            regionId = prefs[Keys.GARMIN_SERVER_REGION],
            legacyBaseUrl = prefs[Keys.GARMIN_API_BASE_URL]
        )
        UserProfileSettings(
            aiProviderProtocol = AiProviderProtocol.fromId(prefs[Keys.AI_PROVIDER_PROTOCOL]),
            geminiApiKey = prefs[Keys.GEMINI_API_KEY] ?: "",
            geminiModelName = GeminiApiClient.resolveModelId(
                prefs[Keys.GEMINI_MODEL_NAME] ?: DEFAULT_GEMINI_MODEL
            ),
            openAiBaseUrl = (prefs[Keys.OPENAI_BASE_URL] ?: DEFAULT_OPENAI_BASE_URL)
                .trim()
                .ifBlank { DEFAULT_OPENAI_BASE_URL },
            openAiApiKey = prefs[Keys.OPENAI_API_KEY] ?: "",
            openAiModelName = (prefs[Keys.OPENAI_MODEL_NAME] ?: DEFAULT_OPENAI_MODEL)
                .trim()
                .ifBlank { DEFAULT_OPENAI_MODEL },
            garminApiKey = prefs[Keys.GARMIN_API_KEY] ?: "",
            garminRegion = resolvedRegion,
            garminApiBaseUrl = resolvedRegion.baseUrl,
            targetCalories = prefs[Keys.TARGET_CALORIES] ?: 1800,
            targetProteinGrams = prefs[Keys.TARGET_PROTEIN] ?: 120,
            personalNote = prefs[Keys.PERSONAL_NOTE] ?: "减脂期，希望控制精制碳水并保证优质蛋白摄入"
        )
    }

    suspend fun getSettings(): UserProfileSettings = settingsFlow.first()

    suspend fun saveSettings(settings: UserProfileSettings) {
        val trimmedGarminKey = settings.garminApiKey.trim()
        val newRegion = settings.garminRegion
        context.healthSettingsDataStore.edit { prefs ->
            val previousGarminKey = prefs[Keys.GARMIN_API_KEY] ?: ""
            val previousRegion = GarminServerRegion.fromBaseUrlOrId(
                regionId = prefs[Keys.GARMIN_SERVER_REGION],
                legacyBaseUrl = prefs[Keys.GARMIN_API_BASE_URL]
            )
            prefs[Keys.AI_PROVIDER_PROTOCOL] = settings.aiProviderProtocol.id
            prefs[Keys.GEMINI_API_KEY] = settings.geminiApiKey.trim()
            prefs[Keys.GEMINI_MODEL_NAME] = GeminiApiClient.resolveModelId(settings.geminiModelName)
            prefs[Keys.OPENAI_BASE_URL] = settings.openAiBaseUrl.trim()
                .ifBlank { DEFAULT_OPENAI_BASE_URL }
            prefs[Keys.OPENAI_API_KEY] = settings.openAiApiKey.trim()
            prefs[Keys.OPENAI_MODEL_NAME] = settings.openAiModelName.trim()
                .ifBlank { DEFAULT_OPENAI_MODEL }
            prefs[Keys.GARMIN_API_KEY] = trimmedGarminKey
            prefs[Keys.GARMIN_SERVER_REGION] = newRegion.id
            prefs[Keys.GARMIN_API_BASE_URL] = newRegion.baseUrl
            prefs[Keys.TARGET_CALORIES] = settings.targetCalories.coerceIn(800, 6000)
            prefs[Keys.TARGET_PROTEIN] = settings.targetProteinGrams.coerceIn(20, 400)
            prefs[Keys.PERSONAL_NOTE] = settings.personalNote.trim()
            if (previousGarminKey != trimmedGarminKey || previousRegion != newRegion) {
                clearTokenKeys(prefs)
            }
        }
    }

    suspend fun saveGarminConfig(apiKey: String, region: GarminServerRegion) {
        val trimmedKey = apiKey.trim()
        context.healthSettingsDataStore.edit { prefs ->
            val previousKey = prefs[Keys.GARMIN_API_KEY] ?: ""
            val previousRegion = GarminServerRegion.fromBaseUrlOrId(
                regionId = prefs[Keys.GARMIN_SERVER_REGION],
                legacyBaseUrl = prefs[Keys.GARMIN_API_BASE_URL]
            )
            prefs[Keys.GARMIN_API_KEY] = trimmedKey
            prefs[Keys.GARMIN_SERVER_REGION] = region.id
            prefs[Keys.GARMIN_API_BASE_URL] = region.baseUrl
            // Clear cached access_token whenever user saves config or switches region/key
            if (previousKey != trimmedKey || previousRegion != region || trimmedKey.isNotBlank()) {
                clearTokenKeys(prefs)
            }
        }
    }

    suspend fun switchGarminRegion(region: GarminServerRegion) {
        context.healthSettingsDataStore.edit { prefs ->
            val previousRegion = GarminServerRegion.fromBaseUrlOrId(
                regionId = prefs[Keys.GARMIN_SERVER_REGION],
                legacyBaseUrl = prefs[Keys.GARMIN_API_BASE_URL]
            )
            prefs[Keys.GARMIN_SERVER_REGION] = region.id
            prefs[Keys.GARMIN_API_BASE_URL] = region.baseUrl
            if (previousRegion != region) {
                clearTokenKeys(prefs)
            }
        }
    }

    suspend fun getCachedGarminToken(forApiKey: String, forBaseUrl: String): CachedGarminToken? {
        val prefs = context.healthSettingsDataStore.data.first()
        val ownerKey = prefs[Keys.GARMIN_TOKEN_OWNER_KEY].orEmpty()
        val cachedBaseUrl = prefs[Keys.GARMIN_TOKEN_BASE_URL].orEmpty()
        val token = prefs[Keys.GARMIN_CACHED_TOKEN].orEmpty()
        val expiresAt = prefs[Keys.GARMIN_TOKEN_EXPIRES_AT] ?: 0L
        if (ownerKey != forApiKey.trim() ||
            cachedBaseUrl != forBaseUrl.trimEnd('/') ||
            token.isBlank()
        ) {
            return null
        }
        return CachedGarminToken(accessToken = token, expiresAtMillis = expiresAt)
    }

    suspend fun saveCachedGarminToken(
        forApiKey: String,
        forBaseUrl: String,
        accessToken: String,
        expiresAtMillis: Long
    ) {
        context.healthSettingsDataStore.edit { prefs ->
            prefs[Keys.GARMIN_TOKEN_OWNER_KEY] = forApiKey.trim()
            prefs[Keys.GARMIN_TOKEN_BASE_URL] = forBaseUrl.trimEnd('/')
            prefs[Keys.GARMIN_CACHED_TOKEN] = accessToken
            prefs[Keys.GARMIN_TOKEN_EXPIRES_AT] = expiresAtMillis
        }
    }

    suspend fun clearCachedGarminToken() {
        context.healthSettingsDataStore.edit { prefs ->
            clearTokenKeys(prefs)
        }
    }

    private fun clearTokenKeys(prefs: androidx.datastore.preferences.core.MutablePreferences) {
        prefs.remove(Keys.GARMIN_CACHED_TOKEN)
        prefs.remove(Keys.GARMIN_TOKEN_EXPIRES_AT)
        prefs.remove(Keys.GARMIN_TOKEN_OWNER_KEY)
        prefs.remove(Keys.GARMIN_TOKEN_BASE_URL)
    }
}
