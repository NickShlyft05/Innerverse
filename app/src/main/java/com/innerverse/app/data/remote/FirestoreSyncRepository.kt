package com.innerverse.app.data.remote

import android.content.Context
import androidx.annotation.Keep
import com.innerverse.app.domain.model.CloudSyncState
import com.innerverse.app.domain.model.CloudSyncStatus
import com.innerverse.app.domain.model.ConfidenceLabel
import com.innerverse.app.domain.model.DiscoveryDimension
import com.innerverse.app.domain.model.FactCategory
import com.innerverse.app.domain.model.FactKeys
import com.innerverse.app.domain.model.MemoryRecord
import com.innerverse.app.domain.model.MemorySource
import com.innerverse.app.domain.model.PersonalityHypothesis
import com.innerverse.app.domain.model.PrivacyLevel
import com.innerverse.app.domain.model.QuestionType
import com.innerverse.app.domain.model.QuestionnaireResponse
import com.innerverse.app.domain.model.RemoteCloudSnapshot
import com.innerverse.app.domain.model.SyncSummary
import com.innerverse.app.domain.model.UserFact
import com.innerverse.app.domain.repository.CloudSyncGateway
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.WriteBatch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await

@Keep
@IgnoreExtraProperties
data class FirestoreUserProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val preferredName: String = "",
    val pronouns: String = "",
    val birthDateIso: String = "",
    val birthTimeIso: String = "",
    val birthTimeUnknown: Boolean = true,
    val birthPlace: String = "",
    val interests: String = "",
    val explorationGoals: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreResponseDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val questionId: String = "",
    val dimension: String = DiscoveryDimension.CURIOSITY.name,
    val questionType: String = QuestionType.FREE_TEXT.name,
    val promptSnapshot: String = "",
    val answerText: String = "",
    val normalizedScore: Double? = null,
    val answeredAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreMemoryDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = "",
    val content: String = "",
    val source: String = MemorySource.USER_MANUAL.name,
    val evidence: String = "",
    val confidenceLabel: String = ConfidenceLabel.EXPLICIT_FACT.name,
    val confirmed: Boolean = true,
    val privacyLevel: String = PrivacyLevel.COMPANION_CONTEXT.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreHypothesisDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dimension: String = DiscoveryDimension.CURIOSITY.name,
    val title: String = "",
    val interpretation: String = "",
    val supportingEvidence: String = "",
    val uncertaintyNote: String = "",
    val confidenceLabel: String = ConfidenceLabel.EARLY_HYPOTHESIS.name,
    val responseCount: Int = 0,
    val spectrumScore: Double = 0.5,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

/**
 * Optional Cloud Firestore sync repository using the provisioned named database ID.
 *
 * - Strictly gated behind an authenticated Google user (`currentUser != null && uid.isNotBlank()`).
 * - Private (`PRIVATE_DEVICE_ONLY`) and unconfirmed (`!isConfirmed`) memories are never uploaded.
 * - Uses 4 parallel existence reads + chunked Firestore `WriteBatch` commits (450 ops/batch) with
 *   `SetOptions.merge()` on existing docs and full create payloads on new docs, eliminating N+1
 *   sequential round-trips while preserving `firestore.rules` immutable `userId` and `createdAt`.
 * - Degrades gracefully if `app/google-services.json` is absent in a local checkout.
 */
class FirestoreSyncRepository(
    private val context: Context
) : CloudSyncGateway {

    private val databaseId: String by lazy {
        val resId = context.resources.getIdentifier(
            "firestore_database_id",
            "string",
            context.packageName
        )
        if (resId != 0) context.getString(resId) else ""
    }

    private fun requireFirestore(): FirebaseFirestore {
        check(FirebaseApp.getApps(context.applicationContext).isNotEmpty()) {
            "Firebase is not configured in this build. Place google-services.json for com.innerverse.app inside app/ to enable Cloud Firestore sync; local-only mode remains active."
        }
        check(databaseId.isNotBlank()) { "firestore_database_id string resource is missing." }
        return FirebaseFirestore.getInstance(databaseId)
    }

    override val isConfigured: Boolean
        get() = FirebaseApp.getApps(context.applicationContext).isNotEmpty() && databaseId.isNotBlank()

    private val _syncState = MutableStateFlow(CloudSyncState())
    override val syncState: StateFlow<CloudSyncState> = _syncState.asStateFlow()

    override val statusDescription: String
        get() = _syncState.value.message

    private fun requireSignedInUid(): String {
        check(FirebaseApp.getApps(context.applicationContext).isNotEmpty()) {
            "Firebase is not configured in this build. Place google-services.json for com.innerverse.app inside app/ to enable Cloud Firestore sync; local-only mode remains active."
        }
        val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
        require(!uid.isNullOrBlank()) { "Sign in with Google first to use optional Cloud Firestore sync." }
        return uid
    }

    override suspend fun syncLocalSnapshot(
        facts: List<UserFact>,
        responses: List<QuestionnaireResponse>,
        hypotheses: List<PersonalityHypothesis>,
        memories: List<MemoryRecord>
    ): Result<SyncSummary> {
        val uid = try {
            requireSignedInUid()
        } catch (e: Exception) {
            _syncState.value = CloudSyncState(
                status = CloudSyncStatus.SIGNED_OUT,
                message = e.message ?: "Sign in with Google to sync.",
                lastSyncedAtMillis = _syncState.value.lastSyncedAtMillis
            )
            return Result.failure(e)
        }

        _syncState.value = CloudSyncState(
            status = CloudSyncStatus.SYNCING,
            message = "Batch-syncing profile, responses, hypotheses, and confirmed memories...",
            lastSyncedAtMillis = _syncState.value.lastSyncedAtMillis
        )

        var currentPath = "users/$uid"
        return try {
            val firestore = requireFirestore()
            val profileRef = firestore.collection("users").document(uid)

            // 1. Resolve existing document IDs in O(1) parallel collection reads instead of per-item N+1 gets
            val (profileExists, existingResponseIds, existingMemoryIds, existingHypothesisIds) = coroutineScope {
                val profileDeferred = async { profileRef.get().await().exists() }
                val responsesDeferred = async {
                    profileRef.collection("responses").get().await().documents.mapTo(HashSet()) { it.id }
                }
                val memoriesDeferred = async {
                    profileRef.collection("memories").get().await().documents.mapTo(HashSet()) { it.id }
                }
                val hypothesesDeferred = async {
                    profileRef.collection("hypotheses").get().await().documents.mapTo(HashSet()) { it.id }
                }
                ExistingCloudIds(
                    profileExists = profileDeferred.await(),
                    responseIds = responsesDeferred.await(),
                    memoryIds = memoriesDeferred.await(),
                    hypothesisIds = hypothesesDeferred.await()
                )
            }

            // 2. Chunked Firestore WriteBatch helper (max 450 ops/batch, strictly under 500-op Firestore limit)
            var activeBatch: WriteBatch = firestore.batch()
            var opsInBatch = 0

            suspend fun commitActiveBatchIfNeeded() {
                if (opsInBatch > 0) {
                    activeBatch.commit().await()
                    activeBatch = firestore.batch()
                    opsInBatch = 0
                }
            }

            suspend fun enqueueUpsert(
                ref: DocumentReference,
                docExists: Boolean,
                mutableFields: Map<String, Any>
            ) {
                if (docExists) {
                    // Merge only mutable fields so immutable `userId` and `createdAt` stay untouched for firestore.rules
                    activeBatch.set(ref, mutableFields, SetOptions.merge())
                } else {
                    val createPayload = mutableFields.toMutableMap().apply {
                        put("userId", uid)
                        put("createdAt", FieldValue.serverTimestamp())
                    }
                    activeBatch.set(ref, createPayload)
                }
                opsInBatch++
                if (opsInBatch >= MAX_BATCH_OPS) {
                    commitActiveBatchIfNeeded()
                }
            }

            // 3. Queue /users/{uid} profile upsert
            val factsMap = facts.associateBy { it.key }
            val birthTimeUnknown = factsMap[FactKeys.BIRTH_TIME_UNKNOWN]?.value?.toBooleanStrictOrNull() ?: true
            val mutableProfileFields = buildMap<String, Any> {
                put("preferredName", factsMap[FactKeys.PREFERRED_NAME]?.value?.take(80).orEmpty())
                put("pronouns", factsMap[FactKeys.PRONOUNS]?.value?.take(40).orEmpty())
                put("birthDateIso", factsMap[FactKeys.BIRTH_DATE]?.value?.take(20).orEmpty())
                put("birthTimeIso", if (birthTimeUnknown) "" else factsMap[FactKeys.BIRTH_TIME]?.value?.take(16).orEmpty())
                put("birthTimeUnknown", birthTimeUnknown)
                put("birthPlace", factsMap[FactKeys.BIRTH_PLACE]?.value?.take(120).orEmpty())
                put("interests", factsMap[FactKeys.INTERESTS]?.value?.take(500).orEmpty())
                put("explorationGoals", factsMap[FactKeys.EXPLORATION_GOALS]?.value?.take(500).orEmpty())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            enqueueUpsert(profileRef, profileExists, mutableProfileFields)

            // 4. Queue QuestionnaireResponses -> /users/{uid}/responses/{responseId}
            currentPath = "users/$uid/responses"
            var syncedResponses = 0
            responses.forEach { r ->
                val docId = sanitizeDocId("resp_${r.questionId}_${r.answeredAt}")
                val ref = profileRef.collection("responses").document(docId)
                val mutableFields = buildMap<String, Any> {
                    put("questionId", r.questionId.take(64).ifBlank { "unknown" })
                    put("dimension", r.dimension.name)
                    put("questionType", r.questionType.name)
                    put("promptSnapshot", r.promptSnapshot.take(400).ifBlank { "Reflection" })
                    put("answerText", r.answerText.take(2000).ifBlank { "-" })
                    r.normalizedScore?.toDouble()?.coerceIn(0.0, 1.0)?.let { put("normalizedScore", it) }
                    put("answeredAtMillis", r.answeredAt.coerceAtLeast(1L))
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                enqueueUpsert(ref, docId in existingResponseIds, mutableFields)
                syncedResponses++
            }

            // 5. Queue ONLY confirmed, non-private MemoryRecords -> /users/{uid}/memories/{memoryId}
            currentPath = "users/$uid/memories"
            val eligibleMemories = memories.filter {
                it.isConfirmed && it.privacyLevel != PrivacyLevel.PRIVATE_DEVICE_ONLY
            }
            var syncedMemories = 0
            eligibleMemories.forEach { m ->
                val docId = sanitizeDocId("mem_${m.id}_${m.createdAt}")
                val ref = profileRef.collection("memories").document(docId)
                val mutableFields = buildMap<String, Any> {
                    put("category", m.category.take(60).ifBlank { "Reflection" })
                    put("content", m.content.take(1000).ifBlank { "-" })
                    put("source", m.source.name)
                    put("evidence", m.evidence.take(500))
                    put("confidenceLabel", m.confidenceLabel.name)
                    put("confirmed", true)
                    put("privacyLevel", m.privacyLevel.name)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                enqueueUpsert(ref, docId in existingMemoryIds, mutableFields)
                syncedMemories++
            }

            // 6. Queue Working Hypotheses -> /users/{uid}/hypotheses/{dimensionId}
            currentPath = "users/$uid/hypotheses"
            var syncedHypotheses = 0
            hypotheses.forEach { h ->
                val docId = sanitizeDocId(h.dimension.name)
                val ref = profileRef.collection("hypotheses").document(docId)
                val mutableFields = buildMap<String, Any> {
                    put("dimension", h.dimension.name)
                    put("title", h.title.take(120).ifBlank { h.dimension.shortLabel })
                    put("interpretation", h.interpretation.take(1000).ifBlank { "Working hypothesis." })
                    put("supportingEvidence", h.supportingEvidence.take(600).ifBlank { "Derived from Discover reflections." })
                    put("uncertaintyNote", h.uncertaintyNote.take(600).ifBlank { "Tentative working hypothesis." })
                    put("confidenceLabel", h.confidenceLabel.name)
                    put("responseCount", h.responseCount.coerceIn(0, 1000))
                    put("spectrumScore", h.spectrumScore.toDouble().coerceIn(0.0, 1.0))
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                enqueueUpsert(ref, docId in existingHypothesisIds, mutableFields)
                syncedHypotheses++
            }

            // 7. Commit any remaining batched operations
            currentPath = "users/$uid (batch commit)"
            commitActiveBatchIfNeeded()

            val syncedAt = System.currentTimeMillis()
            val summary = SyncSummary(
                profileSynced = true,
                responsesSynced = syncedResponses,
                confirmedMemoriesSynced = syncedMemories,
                hypothesesSynced = syncedHypotheses,
                syncedAtMillis = syncedAt
            )
            _syncState.value = CloudSyncState(
                status = CloudSyncStatus.SUCCESS,
                message = "Synced profile, $syncedResponses responses, $syncedHypotheses hypotheses, and $syncedMemories confirmed memories.",
                lastSyncedAtMillis = syncedAt
            )
            Result.success(summary)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val wrapped = handleFirestoreError(e, OperationType.WRITE, currentPath)
            _syncState.value = CloudSyncState(
                status = CloudSyncStatus.ERROR,
                message = wrapped.message ?: "Cloud sync failed.",
                lastSyncedAtMillis = _syncState.value.lastSyncedAtMillis
            )
            Result.failure(wrapped)
        }
    }

    override suspend fun pullRemoteSnapshot(): Result<RemoteCloudSnapshot> {
        val uid = try {
            requireSignedInUid()
        } catch (e: Exception) {
            return Result.failure(e)
        }

        _syncState.value = CloudSyncState(
            status = CloudSyncStatus.SYNCING,
            message = "Pulling cloud records from Firestore...",
            lastSyncedAtMillis = _syncState.value.lastSyncedAtMillis
        )

        val currentPath = "users/$uid"
        return try {
            val firestore = requireFirestore()
            val profileRef = firestore.collection("users").document(uid)

            // Fetch profile + all 3 subcollections concurrently
            val (profileSnap, responsesSnap, hypothesesSnap, memoriesSnap) = coroutineScope {
                val p = async { profileRef.get().await() }
                val r = async { profileRef.collection("responses").get().await() }
                val h = async { profileRef.collection("hypotheses").get().await() }
                val m = async { profileRef.collection("memories").get().await() }
                PulledSnapshots(p.await(), r.await(), h.await(), m.await())
            }

            // 1. Profile -> UserFacts
            val profileDoc = if (profileSnap.exists()) {
                profileSnap.toObject(
                    FirestoreUserProfileDoc::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            } else {
                null
            }

            val pulledFacts = mutableListOf<UserFact>()
            if (profileDoc != null) {
                val ts = profileDoc.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                fun addIfNonBlank(key: String, label: String, value: String, category: FactCategory) {
                    if (value.isNotBlank()) {
                        pulledFacts.add(UserFact(0, key, label, value, category, ts))
                    }
                }
                addIfNonBlank(FactKeys.PREFERRED_NAME, "Preferred Name", profileDoc.preferredName, FactCategory.IDENTITY)
                addIfNonBlank(FactKeys.PRONOUNS, "Pronouns", profileDoc.pronouns, FactCategory.IDENTITY)
                addIfNonBlank(FactKeys.BIRTH_DATE, "Date of Birth", profileDoc.birthDateIso, FactCategory.BIRTH)
                addIfNonBlank(FactKeys.BIRTH_TIME, "Birth Time", profileDoc.birthTimeIso, FactCategory.BIRTH)
                pulledFacts.add(
                    UserFact(0, FactKeys.BIRTH_TIME_UNKNOWN, "Birth Time Unknown", profileDoc.birthTimeUnknown.toString(), FactCategory.BIRTH, ts)
                )
                addIfNonBlank(FactKeys.BIRTH_PLACE, "Birthplace", profileDoc.birthPlace, FactCategory.BIRTH)
                addIfNonBlank(FactKeys.INTERESTS, "Interests", profileDoc.interests, FactCategory.INTERESTS)
                addIfNonBlank(FactKeys.EXPLORATION_GOALS, "Exploration Goals", profileDoc.explorationGoals, FactCategory.GOALS)
            }

            // 2. Responses
            val pulledResponses = responsesSnap.documents.mapNotNull { doc ->
                val dto = doc.toObject(
                    FirestoreResponseDoc::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: return@mapNotNull null
                val dim = runCatching { DiscoveryDimension.valueOf(dto.dimension) }.getOrNull() ?: return@mapNotNull null
                val qt = runCatching { QuestionType.valueOf(dto.questionType) }.getOrDefault(QuestionType.FREE_TEXT)
                QuestionnaireResponse(
                    questionId = dto.questionId,
                    dimension = dim,
                    questionType = qt,
                    promptSnapshot = dto.promptSnapshot,
                    answerText = dto.answerText,
                    normalizedScore = dto.normalizedScore?.toFloat(),
                    answeredAt = dto.answeredAtMillis
                )
            }

            // 3. Hypotheses
            val pulledHypotheses = hypothesesSnap.documents.mapNotNull { doc ->
                val dto = doc.toObject(
                    FirestoreHypothesisDoc::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: return@mapNotNull null
                val dim = runCatching { DiscoveryDimension.valueOf(dto.dimension) }.getOrNull() ?: return@mapNotNull null
                val conf = runCatching { ConfidenceLabel.valueOf(dto.confidenceLabel) }
                    .getOrDefault(ConfidenceLabel.EARLY_HYPOTHESIS)
                PersonalityHypothesis(
                    dimension = dim,
                    title = dto.title,
                    interpretation = dto.interpretation,
                    supportingEvidence = dto.supportingEvidence,
                    uncertaintyNote = dto.uncertaintyNote,
                    confidenceLabel = conf,
                    responseCount = dto.responseCount,
                    spectrumScore = dto.spectrumScore.toFloat().coerceIn(0f, 1f),
                    updatedAt = dto.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                )
            }

            // 4. Confirmed Memories
            val pulledMemories = memoriesSnap.documents.mapNotNull { doc ->
                val dto = doc.toObject(
                    FirestoreMemoryDoc::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: return@mapNotNull null
                val src = runCatching { MemorySource.valueOf(dto.source) }.getOrDefault(MemorySource.USER_MANUAL)
                val conf = runCatching { ConfidenceLabel.valueOf(dto.confidenceLabel) }
                    .getOrDefault(ConfidenceLabel.EXPLICIT_FACT)
                val priv = runCatching { PrivacyLevel.valueOf(dto.privacyLevel) }
                    .getOrDefault(PrivacyLevel.COMPANION_CONTEXT)
                val created = dto.createdAt?.toDate()?.time ?: System.currentTimeMillis()
                val updated = dto.updatedAt?.toDate()?.time ?: created
                MemoryRecord(
                    category = dto.category,
                    content = dto.content,
                    source = src,
                    evidence = dto.evidence,
                    confidenceLabel = conf,
                    createdAt = created,
                    updatedAt = updated,
                    isConfirmed = dto.confirmed,
                    privacyLevel = priv
                )
            }

            val now = System.currentTimeMillis()
            _syncState.value = CloudSyncState(
                status = CloudSyncStatus.SUCCESS,
                message = "Pulled ${pulledFacts.size} facts, ${pulledResponses.size} responses, ${pulledHypotheses.size} hypotheses, and ${pulledMemories.size} confirmed memories.",
                lastSyncedAtMillis = now
            )

            Result.success(
                RemoteCloudSnapshot(
                    facts = pulledFacts,
                    responses = pulledResponses,
                    hypotheses = pulledHypotheses,
                    confirmedMemories = pulledMemories
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val wrapped = handleFirestoreError(e, OperationType.LIST, currentPath)
            _syncState.value = CloudSyncState(
                status = CloudSyncStatus.ERROR,
                message = wrapped.message ?: "Failed to pull cloud records.",
                lastSyncedAtMillis = _syncState.value.lastSyncedAtMillis
            )
            Result.failure(wrapped)
        }
    }

    private fun sanitizeDocId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(120)
        return cleaned.ifBlank { "doc_${System.currentTimeMillis()}" }
    }

    private data class ExistingCloudIds(
        val profileExists: Boolean,
        val responseIds: Set<String>,
        val memoryIds: Set<String>,
        val hypothesisIds: Set<String>
    )

    private data class PulledSnapshots(
        val profileSnap: DocumentSnapshot,
        val responsesSnap: com.google.firebase.firestore.QuerySnapshot,
        val hypothesesSnap: com.google.firebase.firestore.QuerySnapshot,
        val memoriesSnap: com.google.firebase.firestore.QuerySnapshot
    )

    companion object {
        // Safely below Firestore's hard limit of 500 writes per WriteBatch
        private const val MAX_BATCH_OPS = 450
    }
}
