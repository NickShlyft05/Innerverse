package com.innerverse.app.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "user_facts",
    indices = [Index(value = ["factKey"], unique = true)]
)
data class UserFactEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val factKey: String,
    val label: String,
    val value: String,
    val category: String,
    val updatedAt: Long
)

@Entity(
    tableName = "questionnaire_responses",
    indices = [Index(value = ["dimension"]), Index(value = ["questionId"])]
)
data class QuestionnaireResponseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val questionId: String,
    val dimension: String,
    val questionType: String,
    val promptSnapshot: String,
    val answerText: String,
    val normalizedScore: Float?,
    val answeredAt: Long
)

@Entity(
    tableName = "personality_hypotheses",
    indices = [Index(value = ["dimension"], unique = true)]
)
data class PersonalityHypothesisEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dimension: String,
    val title: String,
    val interpretation: String,
    val supportingEvidence: String,
    val uncertaintyNote: String,
    val confidenceLabel: String,
    val responseCount: Int,
    val spectrumScore: Float,
    val updatedAt: Long
)

@Entity(tableName = "memory_records")
data class MemoryRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String,
    val content: String,
    val source: String,
    val evidence: String,
    val confidenceLabel: String,
    val createdAt: Long,
    val updatedAt: Long,
    val isConfirmed: Boolean,
    val privacyLevel: String
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val role: String,
    val content: String,
    val timestamp: Long,
    val regenerationCount: Int,
    val sourcePrompt: String?,
    val referencedSignalsSerialized: String,
    val suggestedMemoryContent: String?,
    val suggestedMemoryCategory: String?,
    val savedMemoryId: Long?
)
