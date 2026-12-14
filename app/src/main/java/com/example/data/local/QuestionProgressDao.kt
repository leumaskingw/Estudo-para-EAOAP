package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface QuestionProgressDao {
    @Query("SELECT * FROM question_progress")
    fun observeAll(): Flow<List<QuestionProgressEntity>>

    @Query("SELECT * FROM question_progress WHERE examId = :examId")
    fun observeByExam(examId: String): Flow<List<QuestionProgressEntity>>

    @Query("SELECT * FROM question_progress WHERE examId = :examId")
    suspend fun getSnapshotByExam(examId: String): List<QuestionProgressEntity>

    @Query("SELECT * FROM question_progress")
    suspend fun getAllSnapshot(): List<QuestionProgressEntity>

    @Query("SELECT * FROM question_progress WHERE examId = :examId AND questionId = :questionId")
    suspend fun getById(examId: String, questionId: Int): QuestionProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: QuestionProgressEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<QuestionProgressEntity>)

    @Query("DELETE FROM question_progress WHERE examId = :examId")
    suspend fun clearByExam(examId: String)

    @Query("DELETE FROM question_progress")
    suspend fun clearAll()
}
