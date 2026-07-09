package com.example.ui

import android.app.Application
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.api.GeminiService
import com.example.data.database.AppDatabase
import com.example.data.model.Attempt
import com.example.data.model.Exam
import com.example.data.model.Question
import com.example.data.repository.ExamRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONObject

enum class Screen {
    Welcome,
    StudentDashboard,
    ExamAttempt,
    ExamResults,
    AdminDashboard,
    CreateExam
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: ExamRepository

    init {
        val database = AppDatabase.getDatabase(application)
        repository = ExamRepository(
            database.examDao(),
            database.questionDao(),
            database.attemptDao()
        )
    }

    val exams: StateFlow<List<Exam>> = repository.allExams
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val attempts: StateFlow<List<Attempt>> = repository.allAttempts
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // UI Navigation state
    var currentScreen by mutableStateOf(Screen.Welcome)
    var isAdminMode by mutableStateOf(false)

    // Current student information
    var studentName by mutableStateOf("")

    // Active exam state
    var activeExam by mutableStateOf<Exam?>(null)
    var activeQuestions by mutableStateOf<List<Question>>(emptyList())
    var currentQuestionIndex by mutableStateOf(0)
    
    // Track selected answers: Map of question Index to selected option ("A", "B", "C", "D")
    var selectedAnswers = mutableStateOf<Map<Int, String>>(emptyMap())

    // Active attempt result state (to show results at the end)
    var activeAttempt by mutableStateOf<Attempt?>(null)

    // Admin login password tracking
    var adminPasswordInput by mutableStateOf("")
    var adminLoginError by mutableStateOf(false)

    // Creating Exam state
    var newExamTitle by mutableStateOf("")
    var newExamDescription by mutableStateOf("")
    var newExamExpectedCandidates by mutableStateOf("") // Comma-separated names
    var newExamQuestions = mutableStateOf<List<Question>>(emptyList())

    // Parsing document states
    var documentTextToParse by mutableStateOf("")
    var isGeneratingQuestions by mutableStateOf(false)
    var generationError by mutableStateOf<String?>(null)

    // Filtered lists for admin reports
    private val _examAttempts = MutableStateFlow<List<Attempt>>(emptyList())
    val examAttempts: StateFlow<List<Attempt>> = _examAttempts.asStateFlow()

    // Load attempts specifically for an exam
    fun loadExamAttempts(examId: Int) {
        viewModelScope.launch {
            repository.getAttemptsForExam(examId).collect {
                _examAttempts.value = it
            }
        }
    }

    // Login logic
    fun loginAsAdmin(): Boolean {
        return if (adminPasswordInput == "1968") {
            isAdminMode = true
            currentScreen = Screen.AdminDashboard
            adminLoginError = false
            true
        } else {
            adminLoginError = true
            false
        }
    }

    fun logout() {
        isAdminMode = false
        currentScreen = Screen.Welcome
        adminPasswordInput = ""
        studentName = ""
    }

    // Start exam session
    fun startExam(exam: Exam) {
        activeExam = exam
        currentQuestionIndex = 0
        selectedAnswers.value = emptyMap()
        activeAttempt = null
        
        viewModelScope.launch {
            val dbQuestions = repository.getQuestionsForExamSync(exam.id)
            activeQuestions = dbQuestions
            currentScreen = Screen.ExamAttempt
        }
    }

    // Handle student option selection
    fun selectOption(questionIndex: Int, option: String) {
        val currentAnswers = selectedAnswers.value.toMutableMap()
        currentAnswers[questionIndex] = option
        selectedAnswers.value = currentAnswers
    }

    // Submit exam
    fun submitExam() {
        val exam = activeExam ?: return
        viewModelScope.launch {
            var score = 0
            val answersJsonObject = JSONObject()
            
            activeQuestions.forEachIndexed { index, question ->
                val selected = selectedAnswers.value[index] ?: ""
                answersJsonObject.put(index.toString(), selected)
                if (selected.uppercase().trim() == question.correctOption.uppercase().trim()) {
                    score++
                }
            }

            val studentKey = studentName.trim().ifEmpty { "Anonymous Student" }
            val attempt = Attempt(
                examId = exam.id,
                studentName = studentKey,
                score = score,
                totalQuestions = activeQuestions.size,
                answersJson = answersJsonObject.toString()
            )

            // Save in DB (will overwrite if same student and exam to prevent duplicates)
            repository.insertAttempt(attempt)

            // Re-fetch latest updated attempt to show correct stats in the result screen
            val finalAttempt = repository.getAttemptByStudentAndExam(exam.id, studentKey) ?: attempt
            activeAttempt = finalAttempt
            currentScreen = Screen.ExamResults
        }
    }

    // Delete an Exam
    fun deleteExam(exam: Exam) {
        viewModelScope.launch {
            repository.deleteExam(exam)
        }
    }

    // Create custom questions
    fun addEmptyQuestion() {
        val list = newExamQuestions.value.toMutableList()
        list.add(
            Question(
                examId = 0,
                questionText = "",
                optionA = "",
                optionB = "",
                optionC = "",
                optionD = "",
                correctOption = "A"
            )
        )
        newExamQuestions.value = list
    }

    fun removeQuestionAt(index: Int) {
        val list = newExamQuestions.value.toMutableList()
        if (index in list.indices) {
            list.removeAt(index)
            newExamQuestions.value = list
        }
    }

    fun updateQuestionAt(index: Int, updated: Question) {
        val list = newExamQuestions.value.toMutableList()
        if (index in list.indices) {
            list[index] = updated
            newExamQuestions.value = list
        }
    }

    // Manual/Offline Exam Generator (Offline backup or easy sample generator)
    fun createSampleOfflineExam() {
        viewModelScope.launch {
            val exam = Exam(
                title = "Science Mock Exam (Offline)",
                description = "An offline interactive 30-question science and biology trivia challenge.",
                expectedCandidates = "Amo, Thabo, Mary, David, Sarah"
            )
            val examId = repository.insertExam(exam).toInt()
            
            val sampleQuestions = mutableListOf<Question>()
            val topics = listOf(
                "What is the chemical symbol for gold?" to ("AU" to "AG" to "GD" to "GL" to "A"),
                "Which planet is known as the Red Planet?" to ("Venus" to "Saturn" to "Mars" to "Jupiter" to "C"),
                "What is the powerhouse of the cell?" to ("Nucleus" to "Mitochondria" to "Ribosome" to "Chloroplast" to "B"),
                "What is the speed of light in a vacuum?" to ("300,000 km/s" to "150,000 km/s" to "500,000 km/s" to "1,000,000 km/s" to "A"),
                "How many elements are in the periodic table?" to ("108" to "115" to "118" to "120" to "C")
            )
            
            for (i in 1..30) {
                val topicIdx = (i - 1) % topics.size
                val item = topics[topicIdx]
                val details = item.second
                val questionText = "Q$i: ${item.first} (Practice Scenario $i)"
                sampleQuestions.add(
                    Question(
                        examId = examId,
                        questionText = questionText,
                        optionA = details.first.first.first.first,
                        optionB = details.first.first.first.second,
                        optionC = details.first.first.second,
                        optionD = details.first.second,
                        correctOption = details.second
                    )
                )
            }
            repository.insertQuestions(sampleQuestions)
        }
    }

    // Parse Document text via Gemini API
    fun parseDocumentWithGemini() {
        if (documentTextToParse.trim().isEmpty()) {
            generationError = "Please enter or paste some content first."
            return
        }

        isGeneratingQuestions = true
        generationError = null

        viewModelScope.launch {
            try {
                val questions = GeminiService.generate30QuestionsFromText(documentTextToParse)
                newExamQuestions.value = questions
                generationError = null
            } catch (e: Exception) {
                generationError = e.message ?: "Failed to generate questions. Please ensure your Gemini API Key is configured."
                Log.e("MainViewModel", "Gemini parsing error", e)
            } finally {
                isGeneratingQuestions = false
            }
        }
    }

    // Save newly created exam
    fun saveNewExam() {
        if (newExamTitle.trim().isEmpty()) return
        
        viewModelScope.launch {
            val exam = Exam(
                title = newExamTitle.trim(),
                description = newExamDescription.trim(),
                expectedCandidates = newExamExpectedCandidates.trim()
            )
            val examId = repository.insertExam(exam).toInt()
            
            val questionsWithExamId = newExamQuestions.value.map {
                it.copy(examId = examId)
            }
            repository.insertQuestions(questionsWithExamId)

            // Clear creating state
            newExamTitle = ""
            newExamDescription = ""
            newExamExpectedCandidates = ""
            newExamQuestions.value = emptyList()
            documentTextToParse = ""

            currentScreen = Screen.AdminDashboard
        }
    }
}
