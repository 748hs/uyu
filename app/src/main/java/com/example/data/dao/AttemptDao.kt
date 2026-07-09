package com.example.data.dao

import androidx.room.*
import com.example.data.model.Attempt
import kotlinx.coroutines.flow.Flow

@Dao
interface AttemptDao {
    @Query("SELECT * FROM attempts ORDER BY timestamp DESC")
    fun getAllAttempts(): Flow<List<Attempt>>

    @Query("SELECT * FROM attempts WHERE examId = :examId ORDER BY score DESC")
    fun getAttemptsForExam(examId: Int): Flow<List<Attempt>>

    @Query("SELECT * FROM attempts WHERE examId = :examId AND studentName = :studentName LIMIT 1")
    suspend fun getAttemptByStudentAndExam(examId: Int, studentName: String): Attempt?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttempt(attempt: Attempt)

    @Query("DELETE FROM attempts WHERE id = :id")
    suspend fun deleteAttemptById(id: Int)
}
