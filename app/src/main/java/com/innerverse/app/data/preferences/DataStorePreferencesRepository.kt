package com.innerverse.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.innerverse.app.domain.model.AiEngineMode
import com.innerverse.app.domain.model.ThemeMode
import com.innerverse.app.domain.model.UserPreferences
import com.innerverse.app.domain.repository.PreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.innerverseDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "innerverse_preferences"
)

class DataStorePreferencesRepository(
    private val context: Context
) : PreferencesRepository {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val COMPANION_CONTEXT_ENABLED = booleanPreferencesKey("companion_context_enabled")
        val SYMBOLIC_COSMOS_ENABLED = booleanPreferencesKey("symbolic_cosmos_enabled")
        val DEMO_PROFILE_LOADED = booleanPreferencesKey("demo_profile_loaded")
        val AI_ENGINE_MODE = stringPreferencesKey("ai_engine_mode")
        val CLOUD_SYNC_ENABLED = booleanPreferencesKey("cloud_sync_enabled")
        val LAST_SYNC_TIMESTAMP = longPreferencesKey("last_sync_timestamp")
    }

    override val preferences: Flow<UserPreferences> = context.innerverseDataStore.data.map { prefs ->
        val themeStr = prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name
        val theme = runCatching { ThemeMode.valueOf(themeStr) }.getOrDefault(ThemeMode.DARK)
        val engineStr = prefs[Keys.AI_ENGINE_MODE] ?: AiEngineMode.GEMINI_CLOUD.name
        val engine = runCatching { AiEngineMode.valueOf(engineStr) }.getOrDefault(AiEngineMode.GEMINI_CLOUD)
        UserPreferences(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            themeMode = theme,
            companionContextEnabled = prefs[Keys.COMPANION_CONTEXT_ENABLED] ?: true,
            symbolicCosmosEnabled = prefs[Keys.SYMBOLIC_COSMOS_ENABLED] ?: true,
            demoProfileLoaded = prefs[Keys.DEMO_PROFILE_LOADED] ?: false,
            aiEngineMode = engine,
            cloudSyncEnabled = prefs[Keys.CLOUD_SYNC_ENABLED] ?: false,
            lastSyncTimestamp = prefs[Keys.LAST_SYNC_TIMESTAMP]
        )
    }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        context.innerverseDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        context.innerverseDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    override suspend fun setCompanionContextEnabled(enabled: Boolean) {
        context.innerverseDataStore.edit { it[Keys.COMPANION_CONTEXT_ENABLED] = enabled }
    }

    override suspend fun setSymbolicCosmosEnabled(enabled: Boolean) {
        context.innerverseDataStore.edit { it[Keys.SYMBOLIC_COSMOS_ENABLED] = enabled }
    }

    override suspend fun setDemoProfileLoaded(loaded: Boolean) {
        context.innerverseDataStore.edit { it[Keys.DEMO_PROFILE_LOADED] = loaded }
    }

    override suspend fun setAiEngineMode(mode: AiEngineMode) {
        context.innerverseDataStore.edit { it[Keys.AI_ENGINE_MODE] = mode.name }
    }

    override suspend fun setCloudSyncEnabled(enabled: Boolean) {
        context.innerverseDataStore.edit { it[Keys.CLOUD_SYNC_ENABLED] = enabled }
    }

    override suspend fun setLastSyncTimestamp(timestampMillis: Long?) {
        context.innerverseDataStore.edit { prefs ->
            if (timestampMillis == null) {
                prefs.remove(Keys.LAST_SYNC_TIMESTAMP)
            } else {
                prefs[Keys.LAST_SYNC_TIMESTAMP] = timestampMillis
            }
        }
    }

    override suspend fun resetPreferences() {
        context.innerverseDataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_COMPLETED] = false
            prefs[Keys.DEMO_PROFILE_LOADED] = false
            prefs[Keys.COMPANION_CONTEXT_ENABLED] = true
            prefs[Keys.SYMBOLIC_COSMOS_ENABLED] = true
            prefs[Keys.CLOUD_SYNC_ENABLED] = false
            prefs.remove(Keys.LAST_SYNC_TIMESTAMP)
        }
    }
}
