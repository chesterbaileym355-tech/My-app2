package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.domain.model.QuizFilter
import com.example.domain.model.QuizSessionRecord
import com.example.domain.model.SectionStats
import com.example.ui.DashboardOverview
import com.example.ui.components.MedicalHeroBanner
import com.example.ui.theme.EnglishMedicalFontFamily
import com.example.ui.theme.LocalPhysioColors
import com.example.ui.theme.TabularMonoStyle

@Composable
fun DashboardScreen(
    overview: DashboardOverview,
    sectionStats: List<SectionStats>,
    recentSessions: List<QuizSessionRecord>,
    onStartWeakSpotQuiz: () -> Unit,
    onStartQuickReview: (QuizFilter, String) -> Unit,
    onOpenBuilder: () -> Unit,
    onStartSectionQuiz: (SectionStats) -> Unit,
    modifier: Modifier = Modifier
) {
    val physioColors = LocalPhysioColors.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            MedicalHeroBanner(
                totalQuestions = overview.totalQuestions,
                sectionsCount = sectionStats.size
            )
        }

        // Smart Weak-Spot Quiz CTA
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "اختبار علاج نقاط الضعف الذكي",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (overview.wrongQuestions > 0 || overview.weakSectionsCount > 0) {
                            "جلسة مركزة تستهدف أخطاءك السابقة (${overview.wrongQuestions}) والأقسام التي تقل دقتها عن 60%."
                        } else {
                            "ابدأ جلسة تدريبية ذكية لبناء سجل أدائك واكتشاف نقاط القوة والضعف."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onStartWeakSpotQuiz,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.onPrimary,
                                contentColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("weak_spot_quiz_button")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ابدأ الآن")
                        }
                        Button(
                            onClick = onOpenBuilder,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f),
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.testTag("open_builder_cta_button")
                        ) {
                            Icon(Icons.Rounded.Quiz, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("تخصيص اختبار")
                        }
                    }
                }
            }
        }

        // KPI Summary Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiCard(
                    title = "المحلولة",
                    value = "${overview.solvedQuestions}/${overview.totalQuestions}",
                    icon = Icons.Rounded.CheckCircle,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                KpiCard(
                    title = "الدقة",
                    value = "${overview.accuracyPercent}%",
                    icon = Icons.Rounded.AutoAwesome,
                    tint = physioColors.success,
                    modifier = Modifier.weight(1f)
                )
                KpiCard(
                    title = "الأخطاء",
                    value = "${overview.wrongQuestions}",
                    icon = Icons.Rounded.ErrorOutline,
                    tint = MaterialTheme.colorScheme.error,
                    onClick = { onStartQuickReview(QuizFilter.WRONG, "مراجعة الأخطاء السابقة") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("review_wrong_card")
                )
                KpiCard(
                    title = "المفضلة",
                    value = "${overview.favoritesCount}",
                    icon = Icons.Rounded.Bookmark,
                    tint = physioColors.warning,
                    onClick = { onStartQuickReview(QuizFilter.FAVORITES, "مراجعة الأسئلة المفضلة") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("review_favorites_card")
                )
            }
        }

        // Sections Performance Header
        item {
            Text(
                text = "أقسام المادة والأداء (${sectionStats.size})",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        items(sectionStats, key = { it.sectionId }) { section ->
            SectionPerformanceCard(
                section = section,
                onClick = { onStartSectionQuiz(section) }
            )
        }

        if (recentSessions.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "آخر الجلسات",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
            items(recentSessions.take(4), key = { it.id }) { session ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = session.title,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "${session.correctCount} صحيح من ${session.totalQuestions} سؤال",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (session.accuracyPercent >= 60) physioColors.successContainer else MaterialTheme.colorScheme.errorContainer
                        ) {
                            Text(
                                text = "${session.accuracyPercent}%",
                                style = TabularMonoStyle,
                                color = if (session.accuracyPercent >= 60) physioColors.success else MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val content: @Composable () -> Unit = {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = TabularMonoStyle,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = modifier
        ) { content() }
    } else {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = modifier
        ) { content() }
    }
}

@Composable
private fun SectionPerformanceCard(
    section: SectionStats,
    onClick: () -> Unit
) {
    val physioColors = LocalPhysioColors.current
    val progressFraction = if (section.totalQuestions == 0) 0f else section.solvedCount.toFloat() / section.totalQuestions.toFloat()

    OutlinedCard(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("section_card_${section.sectionId}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Section ${section.sectionId}: ${section.sectionName}",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = EnglishMedicalFontFamily),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                if (section.isWeakSpot) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = physioColors.warningContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = physioColors.warning,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "نقطة ضعف",
                                style = MaterialTheme.typography.labelSmall,
                                color = physioColors.warning
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LinearProgressIndicator(
                progress = { progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(50)),
                color = if (section.isWeakSpot) physioColors.warning else MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "تم حل ${section.solvedCount} من ${section.totalQuestions} سؤالاً",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (section.solvedCount > 0) "الدقة: ${section.accuracyPercent}%" else "اضغط للتدريب",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (section.isWeakSpot) physioColors.warning else MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
