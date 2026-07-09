package com.example.data.repository

import com.example.data.dao.AttemptDao
import com.example.data.dao.ExamDao
import com.example.data.dao.QuestionDao
import com.example.data.model.Attempt
import com.example.data.model.Exam
import com.example.data.model.Question
import kotlinx.coroutines.flow.Flow

class ExamRepository(
    private val examDao: ExamDao,
    private val questionDao: QuestionDao,
    private val attemptDao: AttemptDao
) {
    val allExams: Flow<List<Exam>> = examDao.getAllExams()
    val allAttempts: Flow<List<Attempt>> = attemptDao.getAllAttempts()

    suspend fun getExamById(id: Int): Exam? = examDao.getExamById(id)

    suspend fun insertExam(exam: Exam): Long = examDao.insertExam(exam)

    suspend fun deleteExam(exam: Exam) = examDao.deleteExam(exam)

    fun getQuestionsForExam(examId: Int): Flow<List<Question>> = questionDao.getQuestionsForExam(examId)

    suspend fun getQuestionsForExamSync(examId: Int): List<Question> = questionDao.getQuestionsForExamSync(examId)

    suspend fun insertQuestions(questions: List<Question>) = questionDao.insertQuestions(questions)

    suspend fun deleteQuestionsForExam(examId: Int) = questionDao.deleteQuestionsForExam(examId)

    fun getAttemptsForExam(examId: Int): Flow<List<Attempt>> = attemptDao.getAttemptsForExam(examId)

    suspend fun getAttemptByStudentAndExam(examId: Int, studentName: String): Attempt? {
        return attemptDao.getAttemptByStudentAndExam(examId, studentName)
    }

    suspend fun insertAttempt(attempt: Attempt) {
        val existing = attemptDao.getAttemptByStudentAndExam(attempt.examId, attempt.studentName)
        if (existing != null) {
            // Overwrite existing attempt to implement retakes without duplicates
            val updated = attempt.copy(id = existing.id)
            attemptDao.insertAttempt(updated)
        } else {
            attemptDao.insertAttempt(attempt)
        }
    }
}
