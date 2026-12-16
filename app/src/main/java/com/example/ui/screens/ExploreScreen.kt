package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.domain.model.Question
import com.example.domain.model.QuestionProgress
import com.example.domain.model.QuestionSource
import com.example.domain.model.QuizFilter
import com.example.domain.model.SectionStats
import com.example.ui.theme.EnglishMedicalFontFamily
import com.example.ui.theme.LocalPhysioColors
import com.example.ui.theme.MedicalExplanationTextStyle
import com.example.ui.theme.MedicalOptionTextStyle
import com.example.ui.theme.MedicalStemTextStyle

@Composable
fun ExploreScreen(
    allQuestions: List<Question>,
    progressMap: Map<String, QuestionProgress>,
    sectionStats: List<SectionStats>,
    onToggleFavorite: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    var selectedSectionId by remember { mutableStateOf<Int?>(null) }
    var selectedFilter by remember { mutableStateOf(QuizFilter.ALL) }
    var expandedId by remember { mutableStateOf<String?>(null) }

    val filtered = remember(allQuestions, progressMap, query, selectedSectionId, selectedFilter) {
        val qLower = query.trim().lowercase()
        allQuestions.filter { item ->
            if (selectedSectionId != null && item.sectionId != selectedSectionId) return@filter false
            val p = progressMap[item.id]
            val passesStatus = when (selectedFilter) {
                QuizFilter.ALL -> true
                QuizFilter.UNSOLVED -> p == null || p.attemptsCount == 0
                QuizFilter.WRONG -> p != null && (p.isCorrectLast == false || p.wrongCount > 0)
                QuizFilter.FAVORITES -> p != null && p.isFavorite
            }
            if (!passesStatus) return@filter false
            if (qLower.isEmpty()) return@filter true
            item.stem.lowercase().contains(qLower) ||
                item.explanation.lowercase().contains(qLower) ||
                item.sectionName.lowercase().contains(qLower) ||
                item.options.any { it.lowercase().contains(qLower) }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "تصفح والبحث الفوري",
                style = MaterialTheme.typography.headlineMedium
            )

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("ابحث في نصوص الأسئلة، الخيارات، أو التعليل...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Clear, contentDescription = "مسح البحث")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("explore_search_input")
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val statuses = listOf(
                    QuizFilter.ALL to "الكل",
                    QuizFilter.UNSOLVED to "غير محلولة",
                    QuizFilter.WRONG to "الأخطاء",
                    QuizFilter.FAVORITES to "المفضلة"
                )
                items(statuses) { (filter, label) ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        label = { Text(label) }
                    )
                }
            }

            if (sectionStats.size > 1) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedSectionId == null,
                            onClick = { selectedSectionId = null },
                            label = { Text("كل الأقسام") }
                        )
                    }
                    items(sectionStats, key = { it.sectionId }) { sec ->
                        FilterChip(
                            selected = selectedSectionId == sec.sectionId,
                            onClick = {
                                selectedSectionId = if (selectedSectionId == sec.sectionId) null else sec.sectionId
                            },
                            label = {
                                Text(
                                    text = "${sec.sectionId}. ${sec.sectionName}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = EnglishMedicalFontFamily)
                                )
                            }
                        )
                    }
                }
            }

            Text(
                text = "النتائج: ${filtered.size} سؤال",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (filtered.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "لا توجد أسئلة مطابقة لبحثك",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "جرّب كلمات مفتاحية بالإنجليزية أو قم بتغيير التصفية.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filtered, key = { it.id }) { q ->
                    val isExpanded = expandedId == q.id
                    val isFav = progressMap[q.id]?.isFavorite == true
                    ExploreQuestionCard(
                        question = q,
                        isExpanded = isExpanded,
                        isFavorite = isFav,
                        onToggleExpand = { expandedId = if (isExpanded) null else q.id },
                        onToggleFavorite = { onToggleFavorite(q.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ExploreQuestionCard(
    question: Question,
    isExpanded: Boolean,
    isFavorite: Boolean,
    onToggleExpand: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val physioColors = LocalPhysioColors.current
    val letters = listOf("A", "B", "C", "D")

    OutlinedCard(
        onClick = onToggleExpand,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = if (question.source == QuestionSource.CLUB) "${question.sectionName} • النادي" else question.sectionName,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onToggleFavorite) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = "حفظ في المفضلة",
                            tint = if (isFavorite) physioColors.warning else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = question.stem,
                    style = MedicalStemTextStyle.copy(fontSize = MaterialTheme.typography.bodyLarge.fontSize),
                    color = MaterialTheme.colorScheme.onSurface
                )

                AnimatedVisibility(visible = isExpanded) {
                    Column(
                        modifier = Modifier.padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        question.options.forEachIndexed { idx, opt ->
                            val isCorrect = idx == question.correctIndex
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isCorrect) physioColors.successContainer.copy(alpha = 0.7f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "${letters.getOrElse(idx) { "" }}. $opt",
                                    style = MedicalOptionTextStyle,
                                    fontWeight = if (isCorrect) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isCorrect) physioColors.success else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                )
                            }
                        }
                        if (question.explanation.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Explanation: ${question.explanation}",
                                style = MedicalExplanationTextStyle,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}
