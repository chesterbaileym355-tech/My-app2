package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PhysioDao {
    @Query("SELECT * FROM club_questions ORDER BY sectionId ASC, createdAt DESC")
    fun observeClubQuestions(): Flow<List<ClubQuestionEntity>>

    @Query("SELECT * FROM club_questions")
    suspend fun getAllClubQuestionsOnce(): List<ClubQuestionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertClubQuestion(question: ClubQuestionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertClubQuestions(questions: List<ClubQuestionEntity>)

    @Query("DELETE FROM club_questions WHERE id = :id")
    suspend fun deleteClubQuestion(id: String)

    @Query("SELECT * FROM question_progress")
    fun observeAllProgress(): Flow<List<QuestionProgressEntity>>

    @Query("SELECT * FROM question_progress")
    suspend fun getAllProgressOnce(): List<QuestionProgressEntity>

    @Query("SELECT * FROM question_progress WHERE questionId = :questionId")
    suspend fun getProgressById(questionId: String): QuestionProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgress(progress: QuestionProgressEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgressList(items: List<QuestionProgressEntity>)

    @Query("DELETE FROM question_progress")
    suspend fun clearAllProgress()

    @Query("SELECT * FROM quiz_sessions ORDER BY createdAt DESC LIMIT 50")
    fun observeQuizSessions(): Flow<List<QuizSessionEntity>>

    @Query("SELECT * FROM quiz_sessions ORDER BY createdAt DESC")
    suspend fun getAllQuizSessionsOnce(): List<QuizSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuizSession(session: QuizSessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuizSessions(sessions: List<QuizSessionEntity>)

    @Query("DELETE FROM quiz_sessions")
    suspend fun clearAllSessions()
}
