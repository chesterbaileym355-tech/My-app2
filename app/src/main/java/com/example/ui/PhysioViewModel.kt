package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.PhysioDatabase
import com.example.data.local.ThemeModePreference
import com.example.data.local.ThemePreferences
import com.example.data.parser.QuestionNormalizer
import com.example.data.repository.ImportResult
import com.example.data.repository.PhysioRepository
import com.example.domain.model.Question
import com.example.domain.model.QuestionProgress
import com.example.domain.model.QuizConfig
import com.example.domain.model.QuizFilter
import com.example.domain.model.QuizMode
import com.example.domain.model.QuizSessionRecord
import com.example.domain.model.SectionStats
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ActiveQuizState(
    val config: QuizConfig,
    val questions: List<Question>,
    val currentIndex: Int = 0,
    val selectedAnswers: Map<String, Int> = emptyMap(),
    val strikethroughs: Map<String, Set<Int>> = emptyMap(),
    val highlightedWords: Map<String, Set<Int>> = emptyMap(),
    val flaggedIds: Set<String> = emptySet(),
    val isSubmitted: Boolean = false,
    val elapsedSeconds: Int = 0,
    val remainingSeconds: Int = 0
) {
    val currentQuestion: Question? get() = questions.getOrNull(currentIndex)
    val answeredCount: Int get() = selectedAnswers.size
}

data class DashboardOverview(
    val totalQuestions: Int = 0,
    val solvedQuestions: Int = 0,
    val correctQuestions: Int = 0,
    val wrongQuestions: Int = 0,
    val favoritesCount: Int = 0,
    val clubQuestionsCount: Int = 0,
    val weakSectionsCount: Int = 0
) {
    val accuracyPercent: Int
        get() = if (solvedQuestions == 0) 0 else ((correctQuestions * 100f) / solvedQuestions).toInt()
}

class PhysioViewModel(application: Application) : AndroidViewModel(application) {
    private val db = PhysioDatabase.getInstance(application)
    private val repository = PhysioRepository(application, db.physioDao())
    private val prefs = ThemePreferences(application)

    val allQuestions: StateFlow<List<Question>> = repository.allQuestions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val progressMap: StateFlow<Map<String, QuestionProgress>> = repository.progressMap
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val sectionStats: StateFlow<List<SectionStats>> = repository.sectionStats
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val quizSessions: StateFlow<List<QuizSessionRecord>> = repository.quizSessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val themeMode: StateFlow<ThemeModePreference> = prefs.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ThemeModePreference.SYSTEM)

    val secondsPerQuestion: StateFlow<Int> = prefs.secondsPerQuestion
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 90)

    val overview: StateFlow<DashboardOverview> = combine(
        allQuestions,
        progressMap,
        sectionStats
    ) { questions, progress, stats ->
        var solved = 0
        var correct = 0
        var wrong = 0
        var favorites = 0
        var clubCount = 0
        questions.forEach { q ->
            if (q.source.wireValue == "club") clubCount++
            val p = progress[q.id]
            if (p != null) {
                if (p.attemptsCount > 0) solved++
                if (p.isCorrectLast == true) correct++
                if (p.isCorrectLast == false || p.wrongCount > 0) wrong++
                if (p.isFavorite) favorites++
            }
        }
        DashboardOverview(
            totalQuestions = questions.size,
            solvedQuestions = solved,
            correctQuestions = correct,
            wrongQuestions = wrong,
            favoritesCount = favorites,
            clubQuestionsCount = clubCount,
            weakSectionsCount = stats.count { it.isWeakSpot }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardOverview())

    private val _activeQuiz = MutableStateFlow<ActiveQuizState?>(null)
    val activeQuiz: StateFlow<ActiveQuizState?> = _activeQuiz.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private var timerJob: Job? = null

    init {
        viewModelScope.launch {
            repository.loadBuiltinAssets()
        }
    }

    fun showStatusMessage(message: String) {
        _statusMessage.value = message
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun setThemeMode(mode: ThemeModePreference) {
        viewModelScope.launch { prefs.setThemeMode(mode) }
    }

    fun setSecondsPerQuestion(seconds: Int) {
        viewModelScope.launch { prefs.setSecondsPerQuestion(seconds) }
    }

    fun toggleFavorite(questionId: String) {
        viewModelScope.launch { repository.toggleFavorite(questionId) }
    }

    fun startCustomQuiz(config: QuizConfig): Boolean {
        val picked = repository.buildQuizQuestions(
            config = config,
            allQuestions = allQuestions.value,
            progress = progressMap.value
        )
        if (picked.isEmpty()) {
            _statusMessage.value = "لا توجد أسئلة مطابقة للتصفية المختارة حالياً."
            return false
        }
        val duration = if (config.mode == QuizMode.TIMED) {
            if (config.timedDurationSeconds > 0) config.timedDurationSeconds
            else picked.size * secondsPerQuestion.value
        } else 0

        launchQuizState(config.copy(questionCount = picked.size), picked, duration)
        return true
    }

    fun startWeakSpotQuiz(): Boolean {
        val picked = repository.buildSmartWeakSpotQuestions(
            allQuestions = allQuestions.value,
            progress = progressMap.value,
            stats = sectionStats.value,
            maxCount = 28
        )
        if (picked.isEmpty()) {
            _statusMessage.value = "لا توجد أسئلة متاحة لإنشاء جلسة نقاط الضعف."
            return false
        }
        val config = QuizConfig(
            title = "اختبار علاج نقاط الضعف",
            sectionIds = picked.map { it.sectionId }.toSet(),
            questionCount = picked.size,
            mode = QuizMode.TUTOR,
            filter = QuizFilter.ALL,
            isWeakSpotQuiz = true
        )
        launchQuizState(config, picked, 0)
        return true
    }

    fun startQuickReview(filter: QuizFilter, title: String): Boolean {
        val config = QuizConfig(
            title = title,
            sectionIds = emptySet(),
            questionCount = allQuestions.value.size.coerceAtLeast(1),
            mode = QuizMode.TUTOR,
            filter = filter
        )
        return startCustomQuiz(config)
    }

    private fun launchQuizState(
        config: QuizConfig,
        questions: List<Question>,
        timedSeconds: Int
    ) {
        timerJob?.cancel()
        _activeQuiz.value = ActiveQuizState(
            config = config,
            questions = questions,
            remainingSeconds = timedSeconds
        )
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val current = _activeQuiz.value ?: break
                if (current.isSubmitted) break
                if (current.config.mode == QuizMode.TIMED) {
                    val nextRemaining = (current.remainingSeconds - 1).coerceAtLeast(0)
                    _activeQuiz.update {
                        it?.copy(
                            elapsedSeconds = it.elapsedSeconds + 1,
                            remainingSeconds = nextRemaining
                        )
                    }
                    if (nextRemaining == 0) {
                        submitActiveQuiz()
                        break
                    }
                } else {
                    _activeQuiz.update {
                        it?.copy(elapsedSeconds = it.elapsedSeconds + 1)
                    }
                }
            }
        }
    }

    fun selectAnswer(questionId: String, optionIndex: Int) {
        val current = _activeQuiz.value ?: return
        if (current.isSubmitted) return

        // In Tutor mode, lock answer per question once chosen so explanation shows cleanly
        if (current.config.mode == QuizMode.TUTOR && current.selectedAnswers.containsKey(questionId)) {
            return
        }

        val question = current.questions.firstOrNull { it.id == questionId } ?: return
        _activeQuiz.update { state ->
            state?.copy(
                selectedAnswers = state.selectedAnswers + (questionId to optionIndex)
            )
        }

        if (current.config.mode == QuizMode.TUTOR) {
            val isCorrect = optionIndex == question.correctIndex
            viewModelScope.launch {
                repository.recordAnswer(questionId, optionIndex, isCorrect)
            }
        }
    }

    fun toggleStrikethrough(questionId: String, optionIndex: Int) {
        _activeQuiz.update { state ->
            if (state == null) return@update null
            val existing = state.strikethroughs[questionId].orEmpty()
            val updated = if (optionIndex in existing) existing - optionIndex else existing + optionIndex
            state.copy(strikethroughs = state.strikethroughs + (questionId to updated))
        }
    }

    fun toggleWordHighlight(questionId: String, wordIndex: Int) {
        _activeQuiz.update { state ->
            if (state == null) return@update null
            val existing = state.highlightedWords[questionId].orEmpty()
            val updated = if (wordIndex in existing) existing - wordIndex else existing + wordIndex
            state.copy(highlightedWords = state.highlightedWords + (questionId to updated))
        }
    }

    fun toggleFlag(questionId: String) {
        _activeQuiz.update { state ->
            if (state == null) return@update null
            val updated = if (questionId in state.flaggedIds) state.flaggedIds - questionId else state.flaggedIds + questionId
            state.copy(flaggedIds = updated)
        }
    }

    fun goToQuestion(index: Int) {
        _activeQuiz.update { state ->
            if (state == null) return@update null
            state.copy(currentIndex = index.coerceIn(0, (state.questions.size - 1).coerceAtLeast(0)))
        }
    }

    fun submitActiveQuiz() {
        val current = _activeQuiz.value ?: return
        if (current.isSubmitted) return
        timerJob?.cancel()

        val correctCount = current.questions.count { q ->
            current.selectedAnswers[q.id] == q.correctIndex
        }

        _activeQuiz.update { it?.copy(isSubmitted = true) }

        viewModelScope.launch {
            if (current.config.mode == QuizMode.TIMED) {
                current.questions.forEach { q ->
                    val selected = current.selectedAnswers[q.id]
                    if (selected != null) {
                        repository.recordAnswer(q.id, selected, selected == q.correctIndex)
                    }
                }
            }
            if (current.selectedAnswers.isNotEmpty() || current.config.mode == QuizMode.TIMED) {
                repository.saveQuizSession(
                    mode = if (current.config.isWeakSpotQuiz) "WEAK_SPOT" else current.config.mode.name,
                    title = current.config.title,
                    totalQuestions = current.questions.size,
                    correctCount = correctCount,
                    durationSeconds = current.elapsedSeconds
                )
            }
        }
    }

    fun closeActiveQuiz() {
        timerJob?.cancel()
        val current = _activeQuiz.value
        if (current != null && !current.isSubmitted && current.config.mode == QuizMode.TUTOR && current.selectedAnswers.isNotEmpty()) {
            val correctCount = current.questions.count { q ->
                current.selectedAnswers[q.id] == q.correctIndex
            }
            viewModelScope.launch {
                repository.saveQuizSession(
                    mode = if (current.config.isWeakSpotQuiz) "WEAK_SPOT" else "TUTOR",
                    title = current.config.title,
                    totalQuestions = current.selectedAnswers.size,
                    correctCount = correctCount,
                    durationSeconds = current.elapsedSeconds
                )
            }
        }
        _activeQuiz.value = null
    }

    fun saveClubQuestion(
        existingId: String?,
        sectionId: Int,
        sectionName: String,
        stem: String,
        options: List<String>,
        correctIndex: Int,
        explanation: String
    ) {
        viewModelScope.launch {
            repository.upsertClubQuestion(
                existingId = existingId,
                sectionId = sectionId,
                sectionName = sectionName,
                stem = stem,
                options = options,
                correctIndex = correctIndex,
                explanation = explanation
            )
            _statusMessage.value = if (existingId == null) "تمت إضافة السؤال لبنك النادي بنجاح." else "تم تحديث السؤال بنجاح."
        }
    }

    fun deleteClubQuestion(id: String) {
        viewModelScope.launch {
            repository.deleteClubQuestion(id)
            _statusMessage.value = "تم حذف السؤال من بنك النادي."
        }
    }

    fun importClubJson(rawJson: String) {
        viewModelScope.launch {
            runCatching { repository.importClubQuestionsFromJson(rawJson) }
                .onSuccess { res -> _statusMessage.value = formatImportMessage(res) }
                .onFailure { _statusMessage.value = "تعذر قراءة ملف JSON. تأكد من سلامة التنسيق." }
        }
    }

    fun importClubCsv(rawCsv: String) {
        viewModelScope.launch {
            runCatching { repository.importClubQuestionsFromCsv(rawCsv) }
                .onSuccess { res -> _statusMessage.value = formatImportMessage(res) }
                .onFailure { _statusMessage.value = "تعذر قراءة ملف CSV. استخدم القالب القياسي." }
        }
    }

    private fun formatImportMessage(res: ImportResult): String {
        return when {
            res.importedCount == 0 && res.skippedDuplicates == 0 -> "لم يتم العثور على أسئلة صالحة في الملف."
            res.skippedDuplicates > 0 -> "تم استيراد ${res.importedCount} سؤالاً، وتخطي ${res.skippedDuplicates} سؤالاً مكرراً."
            else -> "تم استيراد ${res.importedCount} سؤالاً بنجاح بدون اتصال!"
        }
    }

    suspend fun getClubExportJson(): String = repository.exportClubQuestionsJson()

    fun getBlankCsvTemplate(): String = QuestionNormalizer.buildBlankCsvTemplate()

    suspend fun getProgressBackupJson(): String = repository.exportProgressBackupJson()

    fun restoreProgressBackup(rawJson: String) {
        viewModelScope.launch {
            runCatching { repository.importProgressBackupJson(rawJson) }
                .onSuccess { ok ->
                    _statusMessage.value = if (ok) {
                        "تمت استعادة التقدم وسجل الجلسات بنجاح."
                    } else {
                        "ملف النسخة الاحتياطية غير صالح."
                    }
                }
                .onFailure {
                    _statusMessage.value = "فشلت قراءة النسخة الاحتياطية."
                }
        }
    }

    fun resetAllStats() {
        viewModelScope.launch {
            repository.resetAllStats()
            _statusMessage.value = "تم تصفير جميع الإحصائيات وسجل المحاولات."
        }
    }
}
