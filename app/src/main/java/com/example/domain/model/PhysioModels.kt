package com.example.domain.model

enum class QuestionSource(val wireValue: String) {
    BUILTIN("builtin"),
    CLUB("club");

    companion object {
        fun fromWire(value: String?): QuestionSource =
            if (value.equals("club", ignoreCase = true)) CLUB else BUILTIN
    }
}

data class Question(
    val id: String,
    val sectionId: Int,
    val sectionName: String,
    val stem: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val source: QuestionSource
)

data class QuestionProgress(
    val questionId: String,
    val attemptsCount: Int = 0,
    val correctCount: Int = 0,
    val wrongCount: Int = 0,
    val lastSelectedIndex: Int? = null,
    val isCorrectLast: Boolean? = null,
    val isFavorite: Boolean = false,
    val lastAttemptAt: Long = 0L
) {
    val isSolved: Boolean get() = attemptsCount > 0
    val hasMistake: Boolean get() = wrongCount > 0
}

data class SectionStats(
    val sectionId: Int,
    val sectionName: String,
    val totalQuestions: Int,
    val solvedCount: Int,
    val correctCount: Int,
    val wrongQuestionsCount: Int,
    val favoriteCount: Int
) {
    val accuracyPercent: Int
        get() = if (solvedCount == 0) 0 else ((correctCount * 100f) / solvedCount).toInt()

    val isWeakSpot: Boolean
        get() = solvedCount > 0 && accuracyPercent < 60
}

enum class QuizMode {
    TUTOR,
    TIMED
}

enum class QuizFilter {
    ALL,
    UNSOLVED,
    WRONG,
    FAVORITES
}

data class QuizConfig(
    val title: String,
    val sectionIds: Set<Int>,
    val questionCount: Int,
    val mode: QuizMode,
    val filter: QuizFilter = QuizFilter.ALL,
    val timedDurationSeconds: Int = 0,
    val isWeakSpotQuiz: Boolean = false
)

data class QuizSessionRecord(
    val id: Long = 0L,
    val mode: String,
    val title: String,
    val totalQuestions: Int,
    val correctCount: Int,
    val durationSeconds: Int,
    val createdAt: Long
) {
    val accuracyPercent: Int
        get() = if (totalQuestions == 0) 0 else ((correctCount * 100f) / totalQuestions).toInt()
}
