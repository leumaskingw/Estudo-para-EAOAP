package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [QuestionProgressEntity::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun questionProgressDao(): QuestionProgressDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `question_progress_v2` (
                        `examId` TEXT NOT NULL,
                        `questionId` INTEGER NOT NULL,
                        `selected` TEXT,
                        `checked` INTEGER NOT NULL,
                        `errorTag` TEXT,
                        `mastered` INTEGER NOT NULL,
                        `timeSpentSec` INTEGER NOT NULL,
                        `eliminatedOptionsCsv` TEXT NOT NULL,
                        `flagged` INTEGER NOT NULL,
                        `srsIntervalDays` INTEGER NOT NULL,
                        `srsEaseFactor` REAL NOT NULL,
                        `srsRepetitions` INTEGER NOT NULL,
                        `srsNextReviewEpochDay` INTEGER,
                        `srsLastRatedAt` INTEGER,
                        PRIMARY KEY(`examId`, `questionId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO `question_progress_v2` (
                        `examId`, `questionId`, `selected`, `checked`, `errorTag`, `mastered`,
                        `timeSpentSec`, `eliminatedOptionsCsv`, `flagged`, `srsIntervalDays`,
                        `srsEaseFactor`, `srsRepetitions`, `srsNextReviewEpochDay`, `srsLastRatedAt`
                    )
                    SELECT
                        'EAOAP_2027_ANS_A', `questionId`, `selected`, `checked`, `errorTag`, `mastered`,
                        `timeSpentSec`, `eliminatedOptionsCsv`, `flagged`, `srsIntervalDays`,
                        `srsEaseFactor`, `srsRepetitions`, `srsNextReviewEpochDay`, `srsLastRatedAt`
                    FROM `question_progress`
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE `question_progress`")
                db.execSQL("ALTER TABLE `question_progress_v2` RENAME TO `question_progress`")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "mentor_eaoap_2027.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
