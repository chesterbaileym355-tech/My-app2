package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.domain.model.Question
import com.example.domain.model.QuestionProgress
import com.example.domain.model.QuizConfig
import com.example.domain.model.QuizFilter
import com.example.domain.model.QuizMode
import com.example.domain.model.SectionStats
import com.example.ui.theme.EnglishMedicalFontFamily
import com.example.ui.theme.TabularMonoStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuizBuilderScreen(
    sectionStats: List<SectionStats>,
    allQuestions: List<Question>,
    progressMap: Map<String, QuestionProgress>,
    defaultSecondsPerQuestion: Int,
    onStartQuiz: (QuizConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSectionIds by remember(sectionStats) {
        mutableStateOf(sectionStats.map { it.sectionId }.toSet())
    }
    var selectedFilter by remember { mutableStateOf(QuizFilter.ALL) }
    var selectedMode by remember { mutableStateOf(QuizMode.TUTOR) }
    var selectedCountText by remember { mutableStateOf("28") }
    var secondsPerQ by remember(defaultSecondsPerQuestion) { mutableIntStateOf(defaultSecondsPerQuestion) }
    var customMinutesText by remember { mutableStateOf("") }

    val availableQuestionsCount = remember(allQuestions, progressMap, selectedSectionIds, selectedFilter) {
        allQuestions.count { q ->
            val inSec = selectedSectionIds.isEmpty() || q.sectionId in selectedSectionIds
            if (!inSec) return@count false
            val p = progressMap[q.id]
            when (selectedFilter) {
                QuizFilter.ALL -> true
                QuizFilter.UNSOLVED -> p == null || p.attemptsCount == 0
                QuizFilter.WRONG -> p != null && (p.isCorrectLast == false || p.wrongCount > 0)
                QuizFilter.FAVORITES -> p != null && p.isFavorite
            }
        }
    }

    val parsedCount = (selectedCountText.toIntOrNull() ?: availableQuestionsCount)
        .coerceIn(1, availableQuestionsCount.coerceAtLeast(1))

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "منشئ الاختبار المخصص",
                    style = MaterialTheme.typography.headlineMedium
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "يعتمد المحرك على السحب المتساوي (Stratified Sampling) لضمان تمثيل عادل لكل قسم مختار.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Mode Selection
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("وضع المذاكرة", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ModeOptionCard(
                            title = "وضع التدريب",
                            subtitle = "تصحيح وتعليل فوري",
                            icon = Icons.Rounded.School,
                            selected = selectedMode == QuizMode.TUTOR,
                            onClick = { selectedMode = QuizMode.TUTOR },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mode_tutor_card")
                        )
                        ModeOptionCard(
                            title = "الامتحان المؤقت",
                            subtitle = "مؤقت وخريطة أسئلة",
                            icon = Icons.Rounded.Timer,
                            selected = selectedMode == QuizMode.TIMED,
                            onClick = { selectedMode = QuizMode.TIMED },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mode_timed_card")
                        )
                    }

                    if (selectedMode == QuizMode.TIMED) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "مدة الامتحان",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = customMinutesText.isBlank() && secondsPerQ == 60,
                                onClick = {
                                    customMinutesText = ""
                                    secondsPerQ = 60
                                },
                                label = { Text("دقيقة / سؤال") }
                            )
                            FilterChip(
                                selected = customMinutesText.isBlank() && secondsPerQ == 90,
                                onClick = {
                                    customMinutesText = ""
                                    secondsPerQ = 90
                                },
                                label = { Text("90 ثانية / سؤال") }
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = customMinutesText,
                            onValueChange = { customMinutesText = it.filter { ch -> ch.isDigit() }.take(3) },
                            label = { Text("أو أدخل مدة مخصصة بالدقائق (اختياري)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Smart Filter
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text("تصفية ذكية للأسئلة", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val filters = listOf(
                            QuizFilter.ALL to "الكل",
                            QuizFilter.UNSOLVED to "غير المحلولة فقط",
                            QuizFilter.WRONG to "الأخطاء السابقة",
                            QuizFilter.FAVORITES to "المفضلة"
                        )
                        filters.forEach { (filter, label) ->
                            FilterChip(
                                selected = selectedFilter == filter,
                                onClick = { selectedFilter = filter },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }
        }

        // Question Count
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("عدد الأسئلة", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "المتاح: $availableQuestionsCount",
                            style = TabularMonoStyle,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(14, 28, 42, 70, 140).forEach { preset ->
                            FilterChip(
                                selected = selectedCountText == preset.toString(),
                                onClick = { selectedCountText = preset.toString() },
                                label = { Text("$preset", style = TabularMonoStyle) }
                            )
                        }
                        FilterChip(
                            selected = selectedCountText == availableQuestionsCount.toString(),
                            onClick = { selectedCountText = availableQuestionsCount.coerceAtLeast(1).toString() },
                            label = { Text("الكل ($availableQuestionsCount)") }
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = selectedCountText,
                        onValueChange = { selectedCountText = it.filter { ch -> ch.isDigit() }.take(4) },
                        label = { Text("عدد مخصص") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Sections Selector + Comprehensive Button
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("اختيار الأقسام", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    selectedSectionIds = if (selectedSectionIds.size == sectionStats.size) {
                                        emptySet()
                                    } else {
                                        sectionStats.map { it.sectionId }.toSet()
                                    }
                                },
                                modifier = Modifier.testTag("comprehensive_toggle_button")
                            ) {
                                Icon(Icons.Rounded.AllInclusive, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    if (selectedSectionIds.size == sectionStats.size) "إلغاء الكل" else "الامتحان الشامل"
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))

                    sectionStats.forEach { sec ->
                        val checked = sec.sectionId in selectedSectionIds
                        Surface(
                            onClick = {
                                selectedSectionIds = if (checked) {
                                    selectedSectionIds - sec.sectionId
                                } else {
                                    selectedSectionIds + sec.sectionId
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (checked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = null
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = "${sec.sectionId}. ${sec.sectionName}",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = EnglishMedicalFontFamily,
                                            fontWeight = FontWeight.Medium
                                        ),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Text(
                                    text = "${sec.totalQuestions} س",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Start CTA
        item {
            val customSeconds = (customMinutesText.toIntOrNull() ?: 0) * 60
            val title = when {
                selectedSectionIds.size == sectionStats.size && sectionStats.size > 1 -> "الامتحان الشامل"
                selectedSectionIds.size == 1 -> {
                    val s = sectionStats.firstOrNull { it.sectionId in selectedSectionIds }
                    s?.sectionName ?: "اختبار مخصص"
                }
                else -> "اختبار مخصص (${selectedSectionIds.size} أقسام)"
            }
            Button(
                onClick = {
                    onStartQuiz(
                        QuizConfig(
                            title = title,
                            sectionIds = selectedSectionIds,
                            questionCount = parsedCount,
                            mode = selectedMode,
                            filter = selectedFilter,
                            timedDurationSeconds = if (selectedMode == QuizMode.TIMED) {
                                if (customSeconds > 0) customSeconds else parsedCount * secondsPerQ
                            } else 0
                        )
                    )
                },
                enabled = availableQuestionsCount > 0 && selectedSectionIds.isNotEmpty(),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("start_custom_quiz_button")
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (availableQuestionsCount > 0) {
                        "بدء الاختبار ($parsedCount سؤالاً)"
                    } else {
                        "لا توجد أسئلة مطابقة"
                    },
                    style = MaterialTheme.typography.titleMedium
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun ModeOptionCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        ),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
