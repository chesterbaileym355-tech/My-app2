package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Biotech
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.FormatStrikethrough
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.HighlightOff
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.OutlinedFlag
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.domain.model.QuestionProgress
import com.example.domain.model.QuestionSource
import com.example.domain.model.QuizMode
import com.example.ui.ActiveQuizState
import com.example.ui.components.LabValuesBottomSheet
import com.example.ui.theme.EnglishMedicalFontFamily
import com.example.ui.theme.LocalPhysioColors
import com.example.ui.theme.MedicalExplanationTextStyle
import com.example.ui.theme.MedicalOptionTextStyle
import com.example.ui.theme.MedicalStemTextStyle
import com.example.ui.theme.TabularMonoStyle

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun QuizScreen(
    state: ActiveQuizState,
    progressMap: Map<String, QuestionProgress>,
    onSelectAnswer: (String, Int) -> Unit,
    onToggleStrikethrough: (String, Int) -> Unit,
    onToggleHighlightWord: (String, Int) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onToggleFlag: (String) -> Unit,
    onGoToQuestion: (Int) -> Unit,
    onSubmitQuiz: () -> Unit,
    onExitQuiz: () -> Unit
) {
    val question = state.currentQuestion ?: return
    val physioColors = LocalPhysioColors.current
    var showLabValues by remember { mutableStateOf(false) }
    var showNavigator by remember { mutableStateOf(false) }
    var highlightMode by remember { mutableStateOf(false) }
    var showConfirmExit by remember { mutableStateOf(false) }

    val selectedOption = state.selectedAnswers[question.id]
    val struckOptions = state.strikethroughs[question.id].orEmpty()
    val highlightedWords = state.highlightedWords[question.id].orEmpty()
    val isFlagged = question.id in state.flaggedIds
    val isFavorite = progressMap[question.id]?.isFavorite == true

    val showFeedback = when (state.config.mode) {
        QuizMode.TUTOR -> selectedOption != null || state.isSubmitted
        QuizMode.TIMED -> state.isSubmitted
    }

    val totalQuestions = state.questions.size
    val displayTimeSeconds = if (state.config.mode == QuizMode.TIMED) state.remainingSeconds else state.elapsedSeconds
    val timeFormatted = remember(displayTimeSeconds) {
        val mins = displayTimeSeconds / 60
        val secs = displayTimeSeconds % 60
        "${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}"
    }
    val isLowTime = state.config.mode == QuizMode.TIMED && !state.isSubmitted && state.remainingSeconds <= 60

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (state.isSubmitted || state.selectedAnswers.isEmpty()) onExitQuiz()
                            else showConfirmExit = true
                        },
                        modifier = Modifier.testTag("quiz_exit_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "إنهاء والعودة")
                    }
                },
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isLowTime) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Timer,
                                    contentDescription = null,
                                    tint = if (isLowTime) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = timeFormatted,
                                    style = TabularMonoStyle,
                                    color = if (isLowTime) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        Text(
                            text = "${state.currentIndex + 1}/$totalQuestions",
                            style = TabularMonoStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showLabValues = true },
                        modifier = Modifier.testTag("lab_values_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Biotech,
                            contentDescription = "القيم المعملية الطبيعية"
                        )
                    }
                    IconButton(
                        onClick = { showNavigator = true },
                        modifier = Modifier.testTag("question_navigator_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GridView,
                            contentDescription = "خريطة الأسئلة"
                        )
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 3.dp,
                shadowElevation = 6.dp,
                color = MaterialTheme.colorScheme.surface
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { onGoToQuestion(state.currentIndex - 1) },
                        enabled = state.currentIndex > 0,
                        modifier = Modifier.testTag("prev_question_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("السابق")
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    if (!state.isSubmitted && (state.config.mode == QuizMode.TIMED || state.currentIndex == totalQuestions - 1)) {
                        Button(
                            onClick = onSubmitQuiz,
                            modifier = Modifier.testTag("submit_quiz_button")
                        ) {
                            Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (state.config.mode == QuizMode.TIMED) "تسليم الامتحان" else "عرض النتيجة")
                        }
                    }

                    if (state.currentIndex < totalQuestions - 1) {
                        Button(
                            onClick = { onGoToQuestion(state.currentIndex + 1) },
                            modifier = Modifier.testTag("next_question_button")
                        ) {
                            Text("التالي")
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            LinearProgressIndicator(
                progress = { (state.currentIndex + 1).toFloat() / totalQuestions.coerceAtLeast(1) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
            )

            // Results Summary Card when submitted
            if (state.isSubmitted) {
                val correctCount = state.questions.count { state.selectedAnswers[it.id] == it.correctIndex }
                val scorePct = if (totalQuestions == 0) 0 else ((correctCount * 100f) / totalQuestions).toInt()
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (scorePct >= 60) physioColors.successContainer else MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "النتيجة النهائية",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "أجبت بشكل صحيح على $correctCount من أصل $totalQuestions سؤالاً",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Text(
                            text = "$scorePct%",
                            style = MaterialTheme.typography.headlineMedium.copy(fontFamily = TabularMonoStyle.fontFamily),
                            color = if (scorePct >= 60) physioColors.success else MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            // Section & Medical Tools Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "${question.sectionName}${if (question.source == QuestionSource.CLUB) " • Club" else ""}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = EnglishMedicalFontFamily),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onToggleFlag(question.id) },
                        modifier = Modifier.testTag("flag_question_button")
                    ) {
                        Icon(
                            imageVector = if (isFlagged) Icons.Rounded.Flag else Icons.Rounded.OutlinedFlag,
                            contentDescription = "تعليم للمراجعة",
                            tint = if (isFlagged) physioColors.warning else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { onToggleFavorite(question.id) },
                        modifier = Modifier.testTag("favorite_question_button")
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = "حفظ في المفضلة",
                            tint = if (isFavorite) physioColors.warning else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Highlight Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = highlightMode,
                    onClick = { highlightMode = !highlightMode },
                    leadingIcon = {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = {
                        Text(if (highlightMode) "وضع التظليل مفعّل (اضغط الكلمات)" else "تظليل الكلمات المفتاحية")
                    },
                    modifier = Modifier.testTag("toggle_highlight_mode_chip")
                )
                if (highlightedWords.isNotEmpty()) {
                    TextButton(onClick = {
                        highlightedWords.forEach { wIdx -> onToggleHighlightWord(question.id, wIdx) }
                    }) {
                        Icon(Icons.Rounded.HighlightOff, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("مسح")
                    }
                }
            }

            // Question Stem Card (Strictly LTR for medical English)
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        val words = remember(question.id, question.stem) { question.stem.split(" ") }
                        if (highlightMode) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                words.forEachIndexed { idx, word ->
                                    val isHighlighted = idx in highlightedWords
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(
                                                if (isHighlighted) physioColors.highlightBg
                                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                            )
                                            .clickable { onToggleHighlightWord(question.id, idx) }
                                            .padding(horizontal = 6.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = word,
                                            style = MedicalStemTextStyle,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        } else {
                            val annotatedStem = remember(words, highlightedWords, physioColors.highlightBg) {
                                buildAnnotatedString {
                                    words.forEachIndexed { idx, word ->
                                        if (idx > 0) append(" ")
                                        if (idx in highlightedWords) {
                                            withStyle(SpanStyle(background = physioColors.highlightBg)) {
                                                append(word)
                                            }
                                        } else {
                                            append(word)
                                        }
                                    }
                                }
                            }
                            Text(
                                text = annotatedStem,
                                style = MedicalStemTextStyle,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Options A, B, C, D (Strictly LTR)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val letters = listOf("A", "B", "C", "D")
                    question.options.forEachIndexed { idx, optionText ->
                        val isSelected = selectedOption == idx
                        val isCorrectOption = idx == question.correctIndex
                        val isStruck = idx in struckOptions

                        val borderColor = when {
                            showFeedback && isCorrectOption -> physioColors.success
                            showFeedback && isSelected && !isCorrectOption -> MaterialTheme.colorScheme.error
                            isSelected -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.outline
                        }
                        val bgColor = when {
                            showFeedback && isCorrectOption -> physioColors.successContainer.copy(alpha = 0.65f)
                            showFeedback && isSelected && !isCorrectOption -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)
                            isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            else -> MaterialTheme.colorScheme.surface
                        }

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = bgColor,
                            border = BorderStroke(if (isSelected || (showFeedback && isCorrectOption)) 1.8.dp else 1.dp, borderColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .combinedClickable(
                                    onClick = { onSelectAnswer(question.id, idx) },
                                    onLongClick = { onToggleStrikethrough(question.id, idx) }
                                )
                                .testTag("option_card_${letters.getOrElse(idx) { idx.toString() }}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                showFeedback && isCorrectOption -> physioColors.success
                                                showFeedback && isSelected && !isCorrectOption -> MaterialTheme.colorScheme.error
                                                isSelected -> MaterialTheme.colorScheme.primary
                                                else -> MaterialTheme.colorScheme.surfaceVariant
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = letters.getOrElse(idx) { "${idx + 1}" },
                                        style = TabularMonoStyle,
                                        color = if (isSelected || (showFeedback && isCorrectOption)) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Text(
                                    text = optionText,
                                    style = MedicalOptionTextStyle.copy(
                                        textDecoration = if (isStruck) TextDecoration.LineThrough else TextDecoration.None
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier
                                        .weight(1f)
                                        .alpha(if (isStruck) 0.45f else 1f)
                                )

                                if (showFeedback && isCorrectOption) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Correct option",
                                        tint = physioColors.success,
                                        modifier = Modifier.padding(horizontal = 4.dp)
                                    )
                                } else if (showFeedback && isSelected && !isCorrectOption) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Incorrect option",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.padding(horizontal = 4.dp)
                                    )
                                }

                                IconButton(
                                    onClick = { onToggleStrikethrough(question.id, idx) },
                                    modifier = Modifier.testTag("strike_option_$idx")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.FormatStrikethrough,
                                        contentDescription = "شطب الخيار",
                                        tint = if (isStruck) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Explanation Card
            AnimatedVisibility(visible = showFeedback && question.explanation.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.Lightbulb,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "التعليل العلمي (Explanation)",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = question.explanation,
                                style = MedicalExplanationTextStyle,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    if (showLabValues) {
        LabValuesBottomSheet(onDismiss = { showLabValues = false })
    }

    if (showNavigator) {
        val navSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showNavigator = false },
            sheetState = navSheetState
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                Text("خريطة الأسئلة", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "تمت الإجابة على ${state.answeredCount} من $totalQuestions • المعلمة للمراجعة: ${state.flaggedIds.size}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(14.dp))
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 52.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    modifier = Modifier.height(280.dp)
                ) {
                    items(totalQuestions) { idx ->
                        val q = state.questions[idx]
                        val ans = state.selectedAnswers[q.id]
                        val flagged = q.id in state.flaggedIds
                        val isCurrent = idx == state.currentIndex

                        val cellColor = when {
                            state.isSubmitted && ans == q.correctIndex -> physioColors.successContainer
                            state.isSubmitted && ans != null -> MaterialTheme.colorScheme.errorContainer
                            ans != null -> MaterialTheme.colorScheme.primaryContainer
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }

                        Surface(
                            onClick = {
                                onGoToQuestion(idx)
                                showNavigator = false
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = cellColor,
                            border = if (isCurrent) BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                            else if (flagged) BorderStroke(1.5.dp, physioColors.warning)
                            else null,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${idx + 1}",
                                    style = TabularMonoStyle
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showConfirmExit) {
        AlertDialog(
            onDismissRequest = { showConfirmExit = false },
            title = { Text("إنهاء الجلسة الحالية؟") },
            text = { Text("سيتم حفظ الأسئلة التي تم حلها في سجل التدريب، أو يمكنك مواصلة الاختبار.") },
            confirmButton = {
                Button(onClick = {
                    showConfirmExit = false
                    onExitQuiz()
                }) {
                    Text("خروج")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmExit = false }) {
                    Text("متابعة")
                }
            }
        )
    }
}
