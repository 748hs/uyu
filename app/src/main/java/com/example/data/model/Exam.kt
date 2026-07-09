package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "exams")
data class Exam(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val description: String,
    val expectedCandidates: String = "", // Comma-separated list of expected student names
    val createdAt: Long = System.currentTimeMillis()
)
