package com.innerverse.app.domain.repository

import android.content.Context
import com.innerverse.app.domain.model.AiEngineMode
import com.innerverse.app.domain.model.AuthUserSummary
import com.innerverse.app.domain.model.ChatMessage
import com.innerverse.app.domain.model.CloudSyncState
import com.innerverse.app.domain.model.MemoryRecord
import com.innerverse.app.domain.model.PersonalityHypothesis
import com.innerverse.app.domain.model.PrivacyLevel
import com.innerverse.app.domain.model.QuestionnaireResponse
import com.innerverse.app.domain.model.RemoteCloudSnapshot
import com.innerverse.app.domain.model.SyncSummary
import com.innerverse.app.domain.model.ThemeMode
import com.innerverse.app.domain.model.UserFact
import com.innerverse.app.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface InnerverseRepository {
    val userFacts: Flow<List<UserFact>>
    val questionnaireResponses: Flow<List<QuestionnaireResponse>>
    val personalityHypotheses: Flow<List<PersonalityHypothesis>>
    val memoryRecords: Flow<List<MemoryRecord>>
    val chatMessages: Flow<List<ChatMessage>>

    suspend fun upsertFact(fact: UserFact)
    suspend fun upsertFacts(facts: List<UserFact>)
    suspend fun deleteFactByKey(key: String)

    suspend fun saveQuestionnaireResponse(response: QuestionnaireResponse)
    suspend fun upsertHypothesis(hypothesis: PersonalityHypothesis)

    suspend fun saveMemory(memory: MemoryRecord): Long
    suspend fun updateMemoryConfirmation(id: Long, confirmed: Boolean)
    suspend fun updateMemoryPrivacy(id: Long, privacyLevel: PrivacyLevel)
    suspend fun updateMemoryDetails(
        id: Long,
        category: String,
        content: String,
        privacyLevel: PrivacyLevel
    )
    suspend fun deleteMemory(id: Long)

    suspend fun insertChatMessage(message: ChatMessage): Long
    suspend fun updateChatMessage(message: ChatMessage)
    suspend fun markMessageMemorySaved(messageId: Long, memoryId: Long)
    suspend fun clearChatHistory()

    suspend fun mergeRemoteSnapshot(snapshot: RemoteCloudSnapshot): Int
    suspend fun exportAllDataAsJson(): String
    suspend fun clearAllLocalData()
    suspend fun loadDemoProfileData()
}

interface PreferencesRepository {
    val preferences: Flow<UserPreferences>
    suspend fun setOnboardingCompleted(completed: Boolean)
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setCompanionContextEnabled(enabled: Boolean)
    suspend fun setSymbolicCosmosEnabled(enabled: Boolean)
    suspend fun setDemoProfileLoaded(loaded: Boolean)
    suspend fun setAiEngineMode(mode: AiEngineMode)
    suspend fun setCloudSyncEnabled(enabled: Boolean)
    suspend fun setLastSyncTimestamp(timestampMillis: Long?)
    suspend fun resetPreferences()
}

/**
 * Optional Cloud Firestore sync gateway.
 * Strictly gated behind an authenticated Google user; local-only mode never invokes cloud I/O.
 */
interface CloudSyncGateway {
    val isConfigured: Boolean
    val statusDescription: String
    val syncState: StateFlow<CloudSyncState>

    suspend fun syncLocalSnapshot(
        facts: List<UserFact>,
        responses: List<QuestionnaireResponse>,
        hypotheses: List<PersonalityHypothesis>,
        memories: List<MemoryRecord>
    ): Result<SyncSummary>

    suspend fun pullRemoteSnapshot(): Result<RemoteCloudSnapshot>
}

/**
 * Optional Identity gateway using Firebase Auth + Jetpack Credential Manager (Google Sign-In).
 */
interface AuthGateway {
    val currentUser: StateFlow<AuthUserSummary?>
    val isSignedIn: Boolean
    val statusDescription: String

    suspend fun signInWithGoogle(activityContext: Context): Result<AuthUserSummary>
    suspend fun signOut(context: Context): Result<Unit>
}
