package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.ThemeModePreference
import com.example.ui.theme.LocalPhysioColors
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    themeMode: ThemeModePreference,
    secondsPerQuestion: Int,
    onSetThemeMode: (ThemeModePreference) -> Unit,
    onSetSecondsPerQuestion: (Int) -> Unit,
    getProgressBackupJson: suspend () -> String,
    onRestoreBackupJson: (String) -> Unit,
    onResetAllStats: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val physioColors = LocalPhysioColors.current
    var resetConfirmStep by remember { mutableIntStateOf(0) }

    val backupExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = getProgressBackupJson()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    }
                }.onSuccess {
                    onShowMessage("تم حفظ النسخة الاحتياطية لتقدمك بنجاح.")
                }.onFailure {
                    onShowMessage("تعذر إنشاء النسخة الاحتياطية.")
                }
            }
        }
    }

    val backupRestoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
            }.onSuccess { text ->
                if (text.isNotBlank()) onRestoreBackupJson(text)
            }.onFailure {
                onShowMessage("تعذر قراءة ملف النسخة الاحتياطية.")
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("الإعدادات والنسخ الاحتياطي", style = MaterialTheme.typography.headlineMedium)
        }

        // Theme Mode
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("المظهر (الوضع الليلي والنهاري)", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = themeMode == ThemeModePreference.SYSTEM,
                            onClick = { onSetThemeMode(ThemeModePreference.SYSTEM) },
                            label = { Text("تلقائي") }
                        )
                        FilterChip(
                            selected = themeMode == ThemeModePreference.LIGHT,
                            onClick = { onSetThemeMode(ThemeModePreference.LIGHT) },
                            label = { Text("نهاري") }
                        )
                        FilterChip(
                            selected = themeMode == ThemeModePreference.DARK,
                            onClick = { onSetThemeMode(ThemeModePreference.DARK) },
                            label = { Text("ليلي") }
                        )
                    }
                }
            }
        }

        // Default Timed Pace
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("المؤقت الافتراضي للامتحان", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = secondsPerQuestion == 60,
                            onClick = { onSetSecondsPerQuestion(60) },
                            label = { Text("60 ثانية / سؤال") }
                        )
                        FilterChip(
                            selected = secondsPerQuestion == 90,
                            onClick = { onSetSecondsPerQuestion(90) },
                            label = { Text("90 ثانية / سؤال") }
                        )
                    }
                }
            }
        }

        // Progress Backup & Restore
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("النسخ الاحتياطي لتقدم الطالب", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "احفظ سجل إجاباتك، الأخطاء، المفضلة، والجلسات في ملف JSON محلي لاستعادتها على أي جهاز آخر بدون حسابات.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = { backupExportLauncher.launch("physio_progress_backup.json") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("export_backup_button")
                    ) {
                        Icon(Icons.Rounded.Backup, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("تصدير نسخة احتياطية (JSON)")
                    }
                    OutlinedButton(
                        onClick = { backupRestoreLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("restore_backup_button")
                    ) {
                        Icon(Icons.Rounded.Restore, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("استيراد نسخة احتياطية")
                    }
                }
            }
        }

        // Danger Zone: Double-confirm Reset
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "إعادة ضبط الإحصائيات",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    Text(
                        text = "يمسح سجل المحاولات والأخطاء والمفضلة، دون مساس بالأسئلة.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = { resetConfirmStep = 1 },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.testTag("reset_stats_button")
                    ) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("إعادة ضبط الإحصائيات")
                    }
                }
            }
        }

        // Offline Guarantee & Club Credits
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = physioColors.successContainer.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.WifiOff, contentDescription = null, tint = physioColors.success)
                        Text("تطبيق يعمل 100% في وضع الطيران", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Code, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("بنك الأسئلة (فسيولوجي) — تصميم نادي البرمجة كلية الطب", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }

    if (resetConfirmStep == 1) {
        AlertDialog(
            onDismissRequest = { resetConfirmStep = 0 },
            title = { Text("تأكيد الخطوة الأولى") },
            text = { Text("هل أنت متأكد من رغبتك في مسح سجل إجاباتك والمفضلة بالكامل؟") },
            confirmButton = {
                Button(
                    onClick = { resetConfirmStep = 2 },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("نعم، متابعة") }
            },
            dismissButton = {
                TextButton(onClick = { resetConfirmStep = 0 }) { Text("إلغاء") }
            }
        )
    } else if (resetConfirmStep == 2) {
        AlertDialog(
            onDismissRequest = { resetConfirmStep = 0 },
            title = { Text("التأكيد النهائي") },
            text = { Text("لا يمكن التراجع عن هذا الإجراء ما لم تكن قد صدّرت نسخة احتياطية. هل تريد التصفير الآن؟") },
            confirmButton = {
                Button(
                    onClick = {
                        resetConfirmStep = 0
                        onResetAllStats()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("تأكيد المسح النهائي") }
            },
            dismissButton = {
                TextButton(onClick = { resetConfirmStep = 0 }) { Text("تراجع") }
            }
        )
    }
}
