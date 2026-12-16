package com.example.data.repository

import android.content.Context
import com.example.data.local.ClubQuestionEntity
import com.example.data.local.PhysioDao
import com.example.data.local.QuestionProgressEntity
import com.example.data.local.QuizSessionEntity
import com.example.data.parser.QuestionNormalizer
import com.example.domain.model.Question
import com.example.domain.model.QuestionProgress
import com.example.domain.model.QuestionSource
import com.example.domain.model.QuizConfig
import com.example.domain.model.QuizFilter
import com.example.domain.model.QuizSessionRecord
import com.example.domain.model.SectionStats
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID

data class ImportResult(
    val importedCount: Int,
    val skippedDuplicates: Int
)

class PhysioRepository(
    private val context: Context,
    private val dao: PhysioDao
) {
    private val builtinQuestionsFlow = MutableStateFlow<List<Question>>(emptyList())

    suspend fun loadBuiltinAssets() = withContext(Dispatchers.IO) {
        if (builtinQuestionsFlow.value.isNotEmpty()) return@withContext
        val assetManager = context.assets
        val sectionFiles = (assetManager.list("sections") ?: emptyArray())
            .filter { it.endsWith(".json", ignoreCase = true) }
            .sorted()

        val loaded = mutableListOf<Question>()
        sectionFiles.forEachIndexed { idx, filename ->
            val raw = assetManager.open("sections/$filename").bufferedReader().use { it.readText() }
            val fallbackName = filename.removeSuffix(".json")
            loaded += QuestionNormalizer.parseJsonQuestions(
                rawJson = raw,
                defaultSectionId = idx + 1,
                defaultSectionName = fallbackName,
                forcedSource = QuestionSource.BUILTIN
            )
        }
        builtinQuestionsFlow.value = loaded
    }

    val allQuestions: Flow<List<Question>> = combine(
        builtinQuestionsFlow,
        dao.observeClubQuestions()
    ) { builtin, clubEntities ->
        val clubQuestions = clubEntities.map { it.toDomain() }
        builtin + clubQuestions
    }

    val progressMap: Flow<Map<String, QuestionProgress>> =
        dao.observeAllProgress().map { list ->
            list.associate { entity ->
                entity.questionId to entity.toDomain()
            }
        }

    val quizSessions: Flow<List<QuizSessionRecord>> =
        dao.observeQuizSessions().map { list ->
            list.map {
                QuizSessionRecord(
                    id = it.id,
                    mode = it.mode,
                    title = it.title,
                    totalQuestions = it.totalQuestions,
                    correctCount = it.correctCount,
                    durationSeconds = it.durationSeconds,
                    createdAt = it.createdAt
                )
            }
        }

    val sectionStats: Flow<List<SectionStats>> = combine(allQuestions, progressMap) { questions, progress ->
        questions.groupBy { it.sectionId }
            .toSortedMap()
            .map { (sectionId, secQuestions) ->
                val secName = secQuestions.firstOrNull()?.sectionName ?: "Section $sectionId"
                var solved = 0
                var correct = 0
                var wrongQuestions = 0
                var favCount = 0
                secQuestions.forEach { q ->
                    val p = progress[q.id]
                    if (p != null) {
                        if (p.attemptsCount > 0) solved++
                        if (p.isCorrectLast == true) correct++
                        if (p.wrongCount > 0) wrongQuestions++
                        if (p.isFavorite) favCount++
                    }
                }
                SectionStats(
                    sectionId = sectionId,
                    sectionName = secName,
                    totalQuestions = secQuestions.size,
                    solvedCount = solved,
                    correctCount = correct,
                    wrongQuestionsCount = wrongQuestions,
                    favoriteCount = favCount
                )
            }
    }

    suspend fun recordAnswer(questionId: String, selectedIndex: Int, isCorrect: Boolean) {
        val current = dao.getProgressById(questionId) ?: QuestionProgressEntity(questionId = questionId)
        dao.upsertProgress(
            current.copy(
                attemptsCount = current.attemptsCount + 1,
                correctCount = current.correctCount + if (isCorrect) 1 else 0,
                wrongCount = current.wrongCount + if (isCorrect) 0 else 1,
                lastSelectedIndex = selectedIndex,
                isCorrectLast = isCorrect,
                lastAttemptAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun toggleFavorite(questionId: String) {
        val current = dao.getProgressById(questionId) ?: QuestionProgressEntity(questionId = questionId)
        dao.upsertProgress(current.copy(isFavorite = !current.isFavorite))
    }

    suspend fun saveQuizSession(
        mode: String,
        title: String,
        totalQuestions: Int,
        correctCount: Int,
        durationSeconds: Int
    ) {
        dao.insertQuizSession(
            QuizSessionEntity(
                mode = mode,
                title = title,
                totalQuestions = totalQuestions,
                correctCount = correctCount,
                durationSeconds = durationSeconds,
                createdAt = System.currentTimeMillis()
            )
        )
    }

    /**
     * Stratified Sampling with Fisher-Yates shuffle inside each selected section.
     */
    fun buildQuizQuestions(
        config: QuizConfig,
        allQuestions: List<Question>,
        progress: Map<String, QuestionProgress>
    ): List<Question> {
        val filtered = allQuestions.filter { q ->
            val inSection = config.sectionIds.isEmpty() || q.sectionId in config.sectionIds
            if (!inSection) return@filter false
            val p = progress[q.id]
            when (config.filter) {
                QuizFilter.ALL -> true
                QuizFilter.UNSOLVED -> p == null || p.attemptsCount == 0
                QuizFilter.WRONG -> p != null && (p.isCorrectLast == false || p.wrongCount > 0)
                QuizFilter.FAVORITES -> p != null && p.isFavorite
            }
        }

        if (filtered.isEmpty()) return emptyList()

        val bySection = filtered.groupBy { it.sectionId }
            .mapValues { (_, list) -> fisherYatesShuffle(list).toMutableList() }
            .toMutableMap()

        val targetCount = config.questionCount.coerceIn(1, filtered.size)
        val picked = mutableListOf<Question>()
        val sectionKeys = fisherYatesShuffle(bySection.keys.toList())

        // Round-robin equal stratified draw across sections
        while (picked.size < targetCount) {
            var addedInRound = false
            for (secId in sectionKeys) {
                if (picked.size >= targetCount) break
                val bucket = bySection[secId]
                if (!bucket.isNullOrEmpty()) {
                    picked += bucket.removeAt(0)
                    addedInRound = true
                }
            }
            if (!addedInRound) break
        }
        return fisherYatesShuffle(picked)
    }

    fun buildSmartWeakSpotQuestions(
        allQuestions: List<Question>,
        progress: Map<String, QuestionProgress>,
        stats: List<SectionStats>,
        maxCount: Int = 28
    ): List<Question> {
        val weakSectionIds = stats.filter { it.isWeakSpot }.map { it.sectionId }.toSet()
        val wrongQuestions = allQuestions.filter { q ->
            val p = progress[q.id]
            p != null && (p.isCorrectLast == false || p.wrongCount > 0)
        }
        val weakSectionQuestions = allQuestions.filter { q ->
            q.sectionId in weakSectionIds && wrongQuestions.none { it.id == q.id }
        }
        val pool = (fisherYatesShuffle(wrongQuestions) + fisherYatesShuffle(weakSectionQuestions))
            .distinctBy { it.id }

        if (pool.isNotEmpty()) {
            return pool.take(maxCount.coerceAtMost(pool.size))
        }
        // Fallback if student has zero mistakes so far: unsolved questions
        val unsolved = allQuestions.filter { (progress[it.id]?.attemptsCount ?: 0) == 0 }
        return fisherYatesShuffle(unsolved.ifEmpty { allQuestions }).take(maxCount.coerceAtMost(allQuestions.size))
    }

    suspend fun upsertClubQuestion(
        existingId: String?,
        sectionId: Int,
        sectionName: String,
        stem: String,
        options: List<String>,
        correctIndex: Int,
        explanation: String
    ) {
        val id = existingId ?: "club_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        dao.upsertClubQuestion(
            ClubQuestionEntity(
                id = id,
                sectionId = sectionId.coerceAtLeast(1),
                sectionName = sectionName.trim(),
                stem = stem.trim(),
                optionA = options[0].trim(),
                optionB = options[1].trim(),
                optionC = options[2].trim(),
                optionD = options[3].trim(),
                correctIndex = correctIndex.coerceIn(0, 3),
                explanation = explanation.trim()
            )
        )
    }

    suspend fun deleteClubQuestion(id: String) {
        dao.deleteClubQuestion(id)
    }

    suspend fun importClubQuestionsFromJson(rawJson: String): ImportResult {
        val existingBuiltins = builtinQuestionsFlow.value
        val existingClub = dao.getAllClubQuestionsOnce().map { it.toDomain() }
        val existingStems = (existingBuiltins + existingClub).map { normalizeStem(it.stem) }.toHashSet()
        val existingIds = (existingBuiltins + existingClub).map { it.id }.toHashSet()

        val parsed = QuestionNormalizer.parseJsonQuestions(
            rawJson = rawJson,
            defaultSectionId = 15,
            defaultSectionName = "Club Additions",
            forcedSource = QuestionSource.CLUB
        )

        val toInsert = mutableListOf<ClubQuestionEntity>()
        var duplicates = 0
        parsed.forEach { q ->
            val norm = normalizeStem(q.stem)
            if (norm in existingStems || q.id in existingIds) {
                duplicates++
            } else {
                existingStems += norm
                existingIds += q.id
                toInsert += q.toClubEntity()
            }
        }
        if (toInsert.isNotEmpty()) {
            dao.upsertClubQuestions(toInsert)
        }
        return ImportResult(importedCount = toInsert.size, skippedDuplicates = duplicates)
    }

    suspend fun importClubQuestionsFromCsv(rawCsv: String): ImportResult {
        val existingBuiltins = builtinQuestionsFlow.value
        val existingClub = dao.getAllClubQuestionsOnce().map { it.toDomain() }
        val sectionLookup = (existingBuiltins + existingClub)
            .associate { it.sectionName.lowercase() to it.sectionId }
        val existingStems = (existingBuiltins + existingClub).map { normalizeStem(it.stem) }.toHashSet()

        val parsed = QuestionNormalizer.parseCsvQuestions(rawCsv, sectionLookup)
        val toInsert = mutableListOf<ClubQuestionEntity>()
        var duplicates = 0
        parsed.forEach { q ->
            val norm = normalizeStem(q.stem)
            if (norm in existingStems) {
                duplicates++
            } else {
                existingStems += norm
                toInsert += q.toClubEntity()
            }
        }
        if (toInsert.isNotEmpty()) {
            dao.upsertClubQuestions(toInsert)
        }
        return ImportResult(importedCount = toInsert.size, skippedDuplicates = duplicates)
    }

    suspend fun exportClubQuestionsJson(): String {
        val club = dao.getAllClubQuestionsOnce().map { it.toDomain() }
        return QuestionNormalizer.exportClubQuestionsJson(club)
    }

    suspend fun exportProgressBackupJson(): String {
        val progress = dao.getAllProgressOnce()
        val sessions = dao.getAllQuizSessionsOnce()
        val club = dao.getAllClubQuestionsOnce()
        return QuestionNormalizer.exportProgressBackupJson(progress, sessions, club)
    }

    suspend fun importProgressBackupJson(rawJson: String): Boolean {
        val payload = QuestionNormalizer.parseProgressBackupJson(rawJson) ?: return false
        if (payload.progress.isNotEmpty()) {
            dao.upsertProgressList(payload.progress)
        }
        if (payload.sessions.isNotEmpty()) {
            dao.insertQuizSessions(payload.sessions)
        }
        if (payload.clubQuestions.isNotEmpty()) {
            val existingStems = (builtinQuestionsFlow.value + dao.getAllClubQuestionsOnce().map { it.toDomain() })
                .map { normalizeStem(it.stem) }
                .toHashSet()
            val nonDupClub = payload.clubQuestions.filter { normalizeStem(it.stem) !in existingStems }
            if (nonDupClub.isNotEmpty()) {
                dao.upsertClubQuestions(nonDupClub)
            }
        }
        return true
    }

    suspend fun resetAllStats() {
        dao.clearAllProgress()
        dao.clearAllSessions()
    }

    private fun normalizeStem(stem: String): String =
        stem.trim().lowercase().replace(Regex("\\s+"), " ")

    private fun <T> fisherYatesShuffle(items: List<T>): List<T> {
        val copy = items.toMutableList()
        for (i in copy.size - 1 downTo 1) {
            val j = (0..i).random()
            val tmp = copy[i]
            copy[i] = copy[j]
            copy[j] = tmp
        }
        return copy
    }
}

private fun ClubQuestionEntity.toDomain() = Question(
    id = id,
    sectionId = sectionId,
    sectionName = sectionName,
    stem = stem,
    options = listOf(optionA, optionB, optionC, optionD),
    correctIndex = correctIndex.coerceIn(0, 3),
    explanation = explanation,
    source = QuestionSource.CLUB
)

private fun Question.toClubEntity() = ClubQuestionEntity(
    id = id,
    sectionId = sectionId,
    sectionName = sectionName,
    stem = stem,
    optionA = options.getOrElse(0) { "" },
    optionB = options.getOrElse(1) { "" },
    optionC = options.getOrElse(2) { "" },
    optionD = options.getOrElse(3) { "" },
    correctIndex = correctIndex.coerceIn(0, 3),
    explanation = explanation
)

private fun QuestionProgressEntity.toDomain() = QuestionProgress(
    questionId = questionId,
    attemptsCount = attemptsCount,
    correctCount = correctCount,
    wrongCount = wrongCount,
    lastSelectedIndex = lastSelectedIndex,
    isCorrectLast = isCorrectLast,
    isFavorite = isFavorite,
    lastAttemptAt = lastAttemptAt
)
