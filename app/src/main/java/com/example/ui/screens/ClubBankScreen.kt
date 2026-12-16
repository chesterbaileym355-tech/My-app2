package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.domain.model.Question
import com.example.domain.model.QuestionSource
import com.example.domain.model.SectionStats
import com.example.ui.theme.EnglishMedicalFontFamily
import com.example.ui.theme.MedicalStemTextStyle
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClubBankScreen(
    allQuestions: List<Question>,
    sectionStats: List<SectionStats>,
    onSaveClubQuestion: (
        existingId: String?,
        sectionId: Int,
        sectionName: String,
        stem: String,
        options: List<String>,
        correctIndex: Int,
        explanation: String
    ) -> Unit,
    onDeleteClubQuestion: (String) -> Unit,
    onImportJson: (String) -> Unit,
    onImportCsv: (String) -> Unit,
    getBlankCsvTemplate: () -> String,
    getClubExportJson: suspend () -> String,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clubQuestions = remember(allQuestions) { allQuestions.filter { it.source == QuestionSource.CLUB } }
    val builtinCount = remember(allQuestions) { allQuestions.count { it.source == QuestionSource.BUILTIN } }

    var editingQuestion by remember { mutableStateOf<Question?>(null) }
    var showEditorDialog by remember { mutableStateOf(false) }

    val jsonImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
            }.onSuccess { text ->
                if (text.isNotBlank()) onImportJson(text)
            }.onFailure {
                onShowMessage("تعذر فتح ملف JSON.")
            }
        }
    }

    val csvImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
            }.onSuccess { text ->
                if (text.isNotBlank()) onImportCsv(text)
            }.onFailure {
                onShowMessage("تعذر فتح ملف CSV.")
            }
        }
    }

    val csvTemplateExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(getBlankCsvTemplate().toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                onShowMessage("تم حفظ نموذج Excel / CSV الفارغ بنجاح.")
            }.onFailure {
                onShowMessage("تعذر حفظ النموذج.")
            }
        }
    }

    val jsonExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val payload = getClubExportJson()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(payload.toByteArray(Charsets.UTF_8))
                    }
                }.onSuccess {
                    onShowMessage("تم تصدير حزمة أسئلة النادي بنجاح.")
                }.onFailure {
                    onShowMessage("تعذر تصدير ملف JSON.")
                }
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("إدارة بنك النادي (أوفلاين)", style = MaterialTheme.typography.headlineMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "أضف أسئلة جديدة أو شارك حزم JSON وملفات Excel/CSV مع زملائك دون اتصال. الأسئلة الأساسية ($builtinCount) محمية للقراءة فقط.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Read-only notice + Add button
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text(
                            text = "الأسئلة الأساسية: $builtinCount (للقراءة فقط) • إضافات النادي: ${clubQuestions.size}",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }

                    Button(
                        onClick = {
                            editingQuestion = null
                            showEditorDialog = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_club_question_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("إضافة سؤال جديد يدوياً")
                    }
                }
            }
        }

        // Offline Import / Export Panel
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("استيراد وتصدير الحزم (JSON / Excel CSV)", style = MaterialTheme.typography.titleMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { jsonImportLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                            modifier = Modifier.testTag("import_json_button")
                        ) {
                            Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("استيراد JSON")
                        }
                        OutlinedButton(
                            onClick = { csvImportLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain", "*/*")) },
                            modifier = Modifier.testTag("import_csv_button")
                        ) {
                            Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("استيراد CSV / Excel")
                        }
                        OutlinedButton(
                            onClick = { csvTemplateExportLauncher.launch("physio_questions_template.csv") },
                            modifier = Modifier.testTag("download_csv_template_button")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("تحميل نموذج Excel فارغ")
                        }
                        OutlinedButton(
                            onClick = { jsonExportLauncher.launch("club_physio_questions.json") },
                            enabled = clubQuestions.isNotEmpty(),
                            modifier = Modifier.testTag("export_club_json_button")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("تصدير أسئلة النادي JSON")
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "أسئلة النادي المضافة (${clubQuestions.size})",
                style = MaterialTheme.typography.titleLarge
            )
        }

        if (clubQuestions.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("لا توجد أسئلة مضافة للنادي بعد", style = MaterialTheme.typography.titleSmall)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "يمكنك إضافة أسئلة جديدة يدوياً أو استيراد حزم JSON / CSV من زملائك.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(clubQuestions, key = { it.id }) { q ->
                OutlinedCard(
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
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = "${q.sectionId}. ${q.sectionName}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = EnglishMedicalFontFamily),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Row {
                                IconButton(
                                    onClick = {
                                        editingQuestion = q
                                        showEditorDialog = true
                                    },
                                    modifier = Modifier.testTag("edit_club_q_${q.id}")
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "تعديل السؤال")
                                }
                                IconButton(
                                    onClick = { onDeleteClubQuestion(q.id) },
                                    modifier = Modifier.testTag("delete_club_q_${q.id}")
                                ) {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = "حذف السؤال",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = q.stem,
                                style = MedicalStemTextStyle.copy(fontSize = MaterialTheme.typography.bodyLarge.fontSize)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showEditorDialog) {
        ClubQuestionEditorDialog(
            initial = editingQuestion,
            sectionStats = sectionStats,
            onDismiss = { showEditorDialog = false },
            onSave = { secId, secName, stem, options, correctIdx, explanation ->
                onSaveClubQuestion(
                    editingQuestion?.id,
                    secId,
                    secName,
                    stem,
                    options,
                    correctIdx,
                    explanation
                )
                showEditorDialog = false
            }
        )
    }
}

@Composable
private fun ClubQuestionEditorDialog(
    initial: Question?,
    sectionStats: List<SectionStats>,
    onDismiss: () -> Unit,
    onSave: (Int, String, String, List<String>, Int, String) -> Unit
) {
    val defaultSec = sectionStats.firstOrNull()
    var sectionId by remember { mutableIntStateOf(initial?.sectionId ?: defaultSec?.sectionId ?: 1) }
    var sectionName by remember { mutableStateOf(initial?.sectionName ?: defaultSec?.sectionName ?: "The Receptors") }
    var stem by remember { mutableStateOf(initial?.stem.orEmpty()) }
    var optA by remember { mutableStateOf(initial?.options?.getOrNull(0).orEmpty()) }
    var optB by remember { mutableStateOf(initial?.options?.getOrNull(1).orEmpty()) }
    var optC by remember { mutableStateOf(initial?.options?.getOrNull(2).orEmpty()) }
    var optD by remember { mutableStateOf(initial?.options?.getOrNull(3).orEmpty()) }
    var correctIdx by remember { mutableIntStateOf(initial?.correctIndex ?: 0) }
    var explanation by remember { mutableStateOf(initial?.explanation.orEmpty()) }

    val canSave = stem.isNotBlank() && optA.isNotBlank() && optB.isNotBlank() && optC.isNotBlank() && optD.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "إضافة سؤال جديد" else "تعديل سؤال النادي") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = sectionName,
                    onValueChange = { sectionName = it },
                    label = { Text("Section Name (English)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = stem,
                    onValueChange = { stem = it },
                    label = { Text("Question Stem (English)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = optA, onValueChange = { optA = it }, label = { Text("Option A") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = optB, onValueChange = { optB = it }, label = { Text("Option B") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = optC, onValueChange = { optC = it }, label = { Text("Option C") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = optD, onValueChange = { optD = it }, label = { Text("Option D") }, modifier = Modifier.fillMaxWidth())

                Text("الإجابة الصحيحة:", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("A", "B", "C", "D").forEachIndexed { idx, letter ->
                        FilterChip(
                            selected = correctIdx == idx,
                            onClick = { correctIdx = idx },
                            label = { Text(letter, fontWeight = FontWeight.Bold) }
                        )
                    }
                }

                OutlinedTextField(
                    value = explanation,
                    onValueChange = { explanation = it },
                    label = { Text("Explanation (English)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(sectionId, sectionName.ifBlank { "Club Additions" }, stem, listOf(optA, optB, optC, optD), correctIdx, explanation)
                },
                enabled = canSave
            ) {
                Text("حفظ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}
