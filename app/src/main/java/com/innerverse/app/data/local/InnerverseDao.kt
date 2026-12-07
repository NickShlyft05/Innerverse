package com.innerverse.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface InnerverseDao {
    // --- User Facts ---
    @Query("SELECT * FROM user_facts ORDER BY category ASC, label ASC")
    fun observeUserFacts(): Flow<List<UserFactEntity>>

    @Query("SELECT * FROM user_facts ORDER BY category ASC, label ASC")
    suspend fun getAllUserFactsOnce(): List<UserFactEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUserFact(entity: UserFactEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUserFacts(entities: List<UserFactEntity>)

    @Query("DELETE FROM user_facts WHERE factKey = :factKey")
    suspend fun deleteUserFactByKey(factKey: String)

    @Query("DELETE FROM user_facts")
    suspend fun clearUserFacts()

    // --- Questionnaire Responses ---
    @Query("SELECT * FROM questionnaire_responses ORDER BY answeredAt DESC")
    fun observeResponses(): Flow<List<QuestionnaireResponseEntity>>

    @Query("SELECT * FROM questionnaire_responses ORDER BY answeredAt DESC")
    suspend fun getAllResponsesOnce(): List<QuestionnaireResponseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResponse(entity: QuestionnaireResponseEntity): Long

    @Query("DELETE FROM questionnaire_responses")
    suspend fun clearResponses()

    // --- Personality Hypotheses ---
    @Query("SELECT * FROM personality_hypotheses ORDER BY updatedAt DESC")
    fun observeHypotheses(): Flow<List<PersonalityHypothesisEntity>>

    @Query("SELECT * FROM personality_hypotheses ORDER BY updatedAt DESC")
    suspend fun getAllHypothesesOnce(): List<PersonalityHypothesisEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHypothesis(entity: PersonalityHypothesisEntity)

    @Query("DELETE FROM personality_hypotheses")
    suspend fun clearHypotheses()

    // --- Memory Records ---
    @Query("SELECT * FROM memory_records ORDER BY isConfirmed DESC, updatedAt DESC")
    fun observeMemories(): Flow<List<MemoryRecordEntity>>

    @Query("SELECT * FROM memory_records ORDER BY updatedAt DESC")
    suspend fun getAllMemoriesOnce(): List<MemoryRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemory(entity: MemoryRecordEntity): Long

    @Query("UPDATE memory_records SET isConfirmed = :confirmed, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateMemoryConfirmation(id: Long, confirmed: Boolean, updatedAt: Long)

    @Query("UPDATE memory_records SET privacyLevel = :privacyLevel, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateMemoryPrivacy(id: Long, privacyLevel: String, updatedAt: Long)

    @Query(
        "UPDATE memory_records SET category = :category, content = :content, privacyLevel = :privacyLevel, updatedAt = :updatedAt WHERE id = :id"
    )
    suspend fun updateMemoryDetails(
        id: Long,
        category: String,
        content: String,
        privacyLevel: String,
        updatedAt: Long
    )

    @Query("DELETE FROM memory_records WHERE id = :id")
    suspend fun deleteMemoryById(id: Long)

    @Query("DELETE FROM memory_records")
    suspend fun clearMemories()

    // --- Chat Messages ---
    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC, id ASC")
    fun observeChatMessages(): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC, id ASC")
    suspend fun getAllChatMessagesOnce(): List<ChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChatMessage(entity: ChatMessageEntity): Long

    @Update
    suspend fun updateChatMessage(entity: ChatMessageEntity)

    @Query("UPDATE chat_messages SET savedMemoryId = :memoryId WHERE id = :messageId")
    suspend fun markMessageMemorySaved(messageId: Long, memoryId: Long)

    @Query("DELETE FROM chat_messages")
    suspend fun clearChatMessages()
}
