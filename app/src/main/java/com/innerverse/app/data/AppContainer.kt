package com.innerverse.app.data

import android.content.Context
import com.innerverse.app.ai.AiProvider
import com.innerverse.app.ai.GeminiAiProvider
import com.innerverse.app.ai.OfflineDemoAiProvider
import com.innerverse.app.data.local.InnerverseDatabase
import com.innerverse.app.data.preferences.DataStorePreferencesRepository
import com.innerverse.app.data.remote.FirebaseAuthManager
import com.innerverse.app.data.remote.FirestoreSyncRepository
import com.innerverse.app.data.repository.LocalInnerverseRepository
import com.innerverse.app.domain.repository.AuthGateway
import com.innerverse.app.domain.repository.CloudSyncGateway
import com.innerverse.app.domain.repository.InnerverseRepository
import com.innerverse.app.domain.repository.PreferencesRepository

/**
 * Lightweight constructor-injection container keeping local Room/DataStore persistence
 * decoupled from Firebase AI Logic, Auth, and optional Firestore sync.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val database: InnerverseDatabase = InnerverseDatabase.getInstance(appContext)

    val innerverseRepository: InnerverseRepository = LocalInnerverseRepository(database.innerverseDao())
    val preferencesRepository: PreferencesRepository = DataStorePreferencesRepository(appContext)

    val offlineAiProvider: AiProvider = OfflineDemoAiProvider()
    val geminiAiProvider: AiProvider = GeminiAiProvider(
        dailyFallback = offlineAiProvider as OfflineDemoAiProvider
    )

    val authGateway: AuthGateway by lazy { FirebaseAuthManager() }
    val cloudSyncGateway: CloudSyncGateway by lazy { FirestoreSyncRepository(appContext) }
}
