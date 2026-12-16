package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "club_questions")
data class ClubQuestionEntity(
    @PrimaryKey val id: String,
    val sectionId: Int,
    val sectionName: String,
    val stem: String,
    val optionA: String,
    val optionB: String,
    val optionC: String,
    val optionD: String,
    val correctIndex: Int,
    val explanation: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "question_progress")
data class QuestionProgressEntity(
    @PrimaryKey val questionId: String,
    val attemptsCount: Int = 0,
    val correctCount: Int = 0,
    val wrongCount: Int = 0,
    val lastSelectedIndex: Int? = null,
    val isCorrectLast: Boolean? = null,
    val isFavorite: Boolean = false,
    val lastAttemptAt: Long = 0L
)

@Entity(tableName = "quiz_sessions")
data class QuizSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val mode: String,
    val title: String,
    val totalQuestions: Int,
    val correctCount: Int,
    val durationSeconds: Int,
    val createdAt: Long = System.currentTimeMillis()
)
