package com.example.data.dao

import androidx.room.*
import com.example.data.model.Question
import kotlinx.coroutines.flow.Flow

@Dao
interface QuestionDao {
    @Query("SELECT * FROM questions WHERE examId = :examId")
    fun getQuestionsForExam(examId: Int): Flow<List<Question>>

    @Query("SELECT * FROM questions WHERE examId = :examId")
    suspend fun getQuestionsForExamSync(examId: Int): List<Question>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuestions(questions: List<Question>)

    @Query("DELETE FROM questions WHERE examId = :examId")
    suspend fun deleteQuestionsForExam(examId: Int)
}
