package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalPhysioColors
import com.example.ui.theme.MonoFontFamily

@Composable
fun MedicalHeroBanner(
    totalQuestions: Int,
    sectionsCount: Int,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = LocalPhysioColors.current.success
    val surface = MaterialTheme.colorScheme.surface
    val outline = MaterialTheme.colorScheme.outline

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        primary.copy(alpha = 0.14f),
                        secondary.copy(alpha = 0.08f),
                        surface
                    )
                )
            )
            .border(1.dp, outline, RoundedCornerShape(24.dp))
            .padding(20.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = LocalPhysioColors.current.successContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(secondary)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Rounded.WifiOff,
                            contentDescription = null,
                            tint = secondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "يعمل 100% بدون إنترنت",
                            style = MaterialTheme.typography.labelMedium,
                            color = secondary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Text(
                    text = "</> PHYSIO",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                    color = primary,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "بنك الأسئلة (فسيولوجي)",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "تصميم نادي البرمجة كلية الطب",
                        style = MaterialTheme.typography.titleSmall,
                        color = primary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "مادة علم وظائف الأعضاء العام — $totalQuestions سؤالاً في $sectionsCount أقسام متاحة دون اتصال",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                EcgCodeEmblem(
                    primaryColor = primary,
                    accentColor = secondary,
                    modifier = Modifier.size(88.dp)
                )
            }
        }
    }
}

@Composable
fun EcgCodeEmblem(
    primaryColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val centerY = h * 0.5f

        // Subtle medical grid
        val step = w / 4f
        for (i in 1..3) {
            drawLine(
                color = primaryColor.copy(alpha = 0.14f),
                start = Offset(step * i, h * 0.1f),
                end = Offset(step * i, h * 0.9f),
                strokeWidth = 1.5f
            )
            drawLine(
                color = primaryColor.copy(alpha = 0.14f),
                start = Offset(w * 0.1f, step * i),
                end = Offset(w * 0.9f, step * i),
                strokeWidth = 1.5f
            )
        }

        // Outer cell membrane ring
        drawCircle(
            color = primaryColor.copy(alpha = 0.28f),
            radius = w * 0.44f,
            style = Stroke(width = 4f)
        )

        // ECG pulse wave morphing across the left-center
        val ecgPath = Path().apply {
            moveTo(w * 0.12f, centerY)
            lineTo(w * 0.24f, centerY)
            lineTo(w * 0.29f, centerY - h * 0.08f)
            lineTo(w * 0.34f, centerY + h * 0.08f)
            lineTo(w * 0.41f, centerY - h * 0.26f)
            lineTo(w * 0.47f, centerY + h * 0.22f)
            lineTo(w * 0.52f, centerY)
            lineTo(w * 0.60f, centerY)
        }
        drawPath(
            path = ecgPath,
            color = primaryColor,
            style = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Code brackets </> on the right side
        val bracketPath = Path().apply {
            // <
            moveTo(w * 0.67f, centerY - h * 0.13f)
            lineTo(w * 0.59f, centerY)
            lineTo(w * 0.67f, centerY + h * 0.13f)
            // /
            moveTo(w * 0.77f, centerY - h * 0.15f)
            lineTo(w * 0.71f, centerY + h * 0.15f)
            // >
            moveTo(w * 0.81f, centerY - h * 0.13f)
            lineTo(w * 0.89f, centerY)
            lineTo(w * 0.81f, centerY + h * 0.13f)
        }
        drawPath(
            path = bracketPath,
            color = accentColor,
            style = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}
