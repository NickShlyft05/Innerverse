package com.innerverse.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration

@Database(
    entities = [
        UserFactEntity::class,
        QuestionnaireResponseEntity::class,
        PersonalityHypothesisEntity::class,
        MemoryRecordEntity::class,
        ChatMessageEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class InnerverseDatabase : RoomDatabase() {
    abstract fun innerverseDao(): InnerverseDao

    companion object {
        private const val DB_NAME = "innerverse_local.db"

        /**
         * Explicit Room schema migrations preserving local user data across version upgrades.
         * Never use `fallbackToDestructiveMigration` in production builds.
         *
         * When bumping `version` (e.g., 1 -> 2), add a `Migration(1, 2)` instance here and keep
         * the KSP-exported schema JSON files under `app/schemas/` checked into version control.
         */
        val ALL_MIGRATIONS: Array<Migration> = emptyArray()

        @Volatile
        private var instance: InnerverseDatabase? = null

        fun getInstance(context: Context): InnerverseDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    InnerverseDatabase::class.java,
                    DB_NAME
                )
                    .addMigrations(*ALL_MIGRATIONS)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
